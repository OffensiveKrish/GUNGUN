/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gungun.innertube.YouTube
import com.gungun.innertube.models.AlbumItem
import com.gungun.innertube.models.Artist
import com.gungun.innertube.models.ArtistItem
import com.gungun.innertube.models.PlaylistItem
import com.gungun.innertube.models.SongItem
import kotlinx.coroutines.flow.combine
import com.gungun.innertube.models.WatchEndpoint
import com.gungun.innertube.models.YouTubeLocale
import com.gungun.innertube.models.BrowseEndpoint
import com.gungun.innertube.models.YTItem
import com.gungun.innertube.models.filterExplicit
import com.gungun.innertube.models.filterVideoSongs
import com.gungun.innertube.models.filterYoutubeShorts
import com.gungun.innertube.pages.ExplorePage
import com.gungun.innertube.pages.HomePage
import com.gungun.innertube.utils.completed
import com.gungun.music.constants.AccountNameKey
import com.gungun.music.constants.AppLanguageKey
import com.gungun.music.constants.ContentCountryKey
import com.gungun.music.constants.ContentLanguageKey
import com.gungun.music.constants.CountryCodeToName
import com.gungun.music.constants.HideExplicitKey
import com.gungun.music.constants.HideVideoSongsKey
import com.gungun.music.constants.HideYoutubeShortsKey
import com.gungun.music.constants.InnerTubeCookieKey
import com.gungun.music.constants.LanguageCodeToName
import com.gungun.music.constants.MusicLanguagesKey
import com.gungun.music.constants.SYSTEM_DEFAULT
import com.gungun.music.models.MusicLanguages
import kotlinx.coroutines.Job
import com.gungun.music.constants.QuickPicks
import com.gungun.music.constants.QuickPicksKey
import com.gungun.music.constants.ShowWrappedCardKey
import com.gungun.music.constants.WrappedSeenYearKey
import com.gungun.music.db.MusicDatabase
import com.gungun.music.db.entities.Album
import com.gungun.music.db.entities.LocalItem
import com.gungun.music.db.entities.Song
import com.gungun.music.db.entities.SpeedDialItem
import com.gungun.music.extensions.filterVideoSongs
import com.gungun.music.extensions.toEnum
import com.gungun.music.models.SimilarRecommendation
import com.gungun.music.ui.screens.wrapped.WrappedAudioService
import com.gungun.music.ui.screens.wrapped.WrappedManager
import com.gungun.music.utils.NetworkConnectivityObserver
import com.gungun.music.utils.SyncUtils
import com.gungun.music.utils.dataStore
import com.gungun.music.utils.safeDataStoreEdit
import com.gungun.music.utils.get
import com.gungun.music.utils.reportException
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import kotlin.random.Random

data class DailyDiscoverItem(
    val seed: Song,
    val recommendation: YTItem,
    val relatedEndpoint: BrowseEndpoint?
)

data class CommunityPlaylistItem(
    val playlist: PlaylistItem,
    val songs: List<SongItem>
)

internal fun buildSpeedDialItems(
    pinned: List<YTItem>,
    keepListening: List<YTItem>,
    quickPicks: List<YTItem>,
    home: List<YTItem>,
): List<YTItem> =
    (pinned + keepListening + quickPicks + home)
        .distinctBy { it.id }
        .take(27)

@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext val context: Context,
    val database: MusicDatabase,
    val syncUtils: SyncUtils,
    val wrappedManager: WrappedManager,
    private val wrappedAudioService: WrappedAudioService,
    private val networkConnectivity: NetworkConnectivityObserver,
) : ViewModel() {
    val isRefreshing = MutableStateFlow(false)
    val isLoading = MutableStateFlow(false)
    val isChipLoading = MutableStateFlow(false)
    val isRandomizing = MutableStateFlow(false)
    val homeLoadFailed = MutableStateFlow(false)

    val isOnline: StateFlow<Boolean> = networkConnectivity.networkStatus

    val recentlyPlayed: StateFlow<List<Song>> =
        run {
            val today = LocalDate.now()
            val todayStart = today.atStartOfDay()
            val tomorrowStart = today.plusDays(1).atStartOfDay()
            val yesterdayStart = today.minusDays(1).atStartOfDay()
            val thisMondayStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).atStartOfDay()
            val lastMondayStart = thisMondayStart.minusWeeks(1)
            database.historyEvents(
                tomorrowStart = tomorrowStart,
                todayStart = todayStart,
                yesterdayStart = yesterdayStart,
                thisMondayStart = thisMondayStart,
                lastMondayStart = lastMondayStart,
            ).map { events ->
                events.map { it.song }.distinctBy { it.id }.take(20)
            }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
        }

    private val quickPicksEnum = context.dataStore.data.map {
        it[QuickPicksKey].toEnum(QuickPicks.QUICK_PICKS)
    }.distinctUntilChanged()

    val quickPicks = MutableStateFlow<List<Song>?>(null)
    val dailyDiscover = MutableStateFlow<List<DailyDiscoverItem>?>(null)
    val forgottenFavorites = MutableStateFlow<List<Song>?>(null)
    val keepListening = MutableStateFlow<List<LocalItem>?>(null)
    val similarRecommendations = MutableStateFlow<List<SimilarRecommendation>?>(null)
    val accountPlaylists = MutableStateFlow<List<PlaylistItem>?>(null)
    val homePage = MutableStateFlow<HomePage?>(null)
    val explorePage = MutableStateFlow<ExplorePage?>(null)
    val communityPlaylists = MutableStateFlow<List<CommunityPlaylistItem>?>(null)
    val selectedChip = MutableStateFlow<HomePage.Chip?>(null)
    val selectedMusicLanguages = MutableStateFlow<Set<String>>(emptySet())
    val languageFeedSections = MutableStateFlow<List<HomePage.Section>>(emptyList())
    val isLanguageFeedLoading = MutableStateFlow(false)
    val languageFeedFailed = MutableStateFlow(false)
    private var languageFeedJob: Job? = null
    private val languageFeedGeneration = AtomicLong(0L)
    @Volatile
    private var lastLoadedLanguageSet: Set<String>? = null
    private val previousHomePage = MutableStateFlow<HomePage?>(null)

    // Official API data for podcast sections
    val savedPodcastShows = MutableStateFlow<List<com.gungun.innertube.models.PodcastItem>>(emptyList())
    val episodesForLater = MutableStateFlow<List<SongItem>>(emptyList())

    val allLocalItems = MutableStateFlow<List<LocalItem>>(emptyList())
    val allYtItems = MutableStateFlow<List<YTItem>>(emptyList())

    val pinnedSpeedDialItems: StateFlow<List<SpeedDialItem>> =
        database.speedDialDao.getAll()
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val speedDialItems: StateFlow<List<YTItem>> =
        combine(
            database.speedDialDao.getAll(),
            keepListening,
            quickPicks,
            homePage,
        ) { pinned, keepListening, quick, home ->
            buildSpeedDialItems(
                pinned = pinned.map { it.toYTItem() },
                keepListening =
                    keepListening.orEmpty().mapNotNull { item ->
                        when (item) {
                            is Song ->
                                SongItem(
                                    id = item.id,
                                    title = item.title,
                                    artists = item.artists.map { Artist(name = it.name, id = it.id) },
                                    thumbnail = item.thumbnailUrl ?: "",
                                )

                            is Album ->
                                AlbumItem(
                                    browseId = item.id,
                                    playlistId = item.album.playlistId ?: "",
                                    title = item.title,
                                    artists = item.artists.map { Artist(name = it.name, id = it.id) },
                                    year = item.album.year,
                                    thumbnail = item.thumbnailUrl ?: "",
                                )

                            is com.gungun.music.db.entities.Artist ->
                                ArtistItem(
                                    id = item.id,
                                    title = item.title,
                                    thumbnail = item.thumbnailUrl,
                                    shuffleEndpoint = null,
                                    radioEndpoint = null,
                                )

                            else -> null
                        }
                    },
                quickPicks =
                    quick.orEmpty().map { song ->
                        SongItem(
                            id = song.id,
                            title = song.title,
                            artists = song.artists.map { Artist(name = it.name, id = it.id) },
                            thumbnail = song.thumbnailUrl ?: "",
                        )
                    },
                home = home?.sections.orEmpty().flatMap { it.items },
            )
        }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    suspend fun getRandomItem(): YTItem? {
        try {
            isRandomizing.value = true
            // Visual feedback for the animation
            kotlinx.coroutines.delay(1000)

            val userSongs = mutableListOf<YTItem>()
            val otherSources = mutableListOf<YTItem>()

            quickPicks.value?.let { songs ->
                userSongs.addAll(songs.map { song ->
                    SongItem(
                        id = song.id,
                        title = song.title,
                        artists = song.artists.map { Artist(name = it.name, id = it.id) },
                        thumbnail = song.thumbnailUrl ?: "",
                        explicit = false
                    )
                })
            }

            keepListening.value?.let { items ->
                items.forEach { item ->
                    when (item) {
                        is Song -> userSongs.add(SongItem(
                            id = item.id,
                            title = item.title,
                            artists = item.artists.map { Artist(name = it.name, id = it.id) },
                            thumbnail = item.thumbnailUrl ?: "",
                            explicit = false
                        ))
                        is Album -> otherSources.add(AlbumItem(
                            browseId = item.id,
                            playlistId = item.album.playlistId ?: "",
                            title = item.title,
                            artists = item.artists.map { Artist(name = it.name, id = it.id) },
                            year = item.album.year,
                            thumbnail = item.thumbnailUrl ?: ""
                        ))
                        is com.gungun.music.db.entities.Artist -> otherSources.add(ArtistItem(
                            id = item.id,
                            title = item.title,
                            thumbnail = item.thumbnailUrl,
                            shuffleEndpoint = null,
                            radioEndpoint = null
                        ))
                        else -> {}
                    }
                }
            }

            otherSources.addAll(allYtItems.value)

            // Probability: 80% User Songs, 20% Other Sources
            val item = if (userSongs.isNotEmpty() && (otherSources.isEmpty() || Random.nextFloat() < 0.8f)) {
                userSongs.distinctBy { it.id }.shuffled().firstOrNull()
            } else {
                otherSources.distinctBy { it.id }.shuffled().firstOrNull()
            } ?: userSongs.firstOrNull() ?: otherSources.firstOrNull()

            return item
        } finally {
            isRandomizing.value = false
        }
    }

    val accountName = MutableStateFlow("Guest")
    val accountImageUrl = MutableStateFlow<String?>(null)

    val showWrappedCard: StateFlow<Boolean> =
        kotlinx.coroutines.flow.combine(
            context.dataStore.data,
            database.getTotalPlayTimeInRange(
                fromTimeStamp = LocalDate.now().withDayOfYear(1).atStartOfDay(),
                toTimeStamp = LocalDate.now().atTime(23, 59, 59),
            ),
        ) { prefs, totalPlayTimeMs ->
            val currentYear = LocalDate.now().year
            val showWrappedPref = prefs[ShowWrappedCardKey] ?: false
            val welcomeSeen = prefs[com.gungun.music.constants.WelcomeSeenKey] ?: false
            val seenYear = prefs[WrappedSeenYearKey] ?: 0
            val month = LocalDate.now().monthValue
            val isRecapWindow = month == 12 || month == 1
            val hasListeningHistory = (totalPlayTimeMs ?: 0L) > 0L

            welcomeSeen && (showWrappedPref || (isRecapWindow && seenYear != currentYear && hasListeningHistory))
        }.stateIn(viewModelScope, SharingStarted.Lazily, false)

    val wrappedSeen: StateFlow<Boolean> = context.dataStore.data.map { prefs ->
        (prefs[WrappedSeenYearKey] ?: 0) == LocalDate.now().year
    }.stateIn(viewModelScope, SharingStarted.Lazily, false)

    fun markWrappedAsSeen() {
        val currentYear = LocalDate.now().year
        viewModelScope.launch(Dispatchers.IO) {
            context.safeDataStoreEdit {
                it[WrappedSeenYearKey] = currentYear
            }
        }
    }
    private suspend fun getDailyDiscover() {
        val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
        val likedSongs = database.likedSongsByCreateDateAsc().first()
        if (likedSongs.isEmpty()) return

        val seeds = likedSongs.shuffled().distinctBy { it.id }.take(5)
        
        // Use a synchronized list to collect results safely from concurrent coroutines
        val items = java.util.Collections.synchronizedList(mutableListOf<DailyDiscoverItem>())

        kotlinx.coroutines.coroutineScope {
            seeds.map { seed ->
                launch(Dispatchers.IO) {
                    val endpoint = YouTube.next(WatchEndpoint(videoId = seed.id)).getOrNull()?.relatedEndpoint
                    if (endpoint != null) {
                        YouTube.related(endpoint).onSuccess { page ->
                            val recommendations = page.songs
                                .filter { item ->
                                    if (hideVideoSongs && item.isVideoSong) return@filter false
                                    if (item.explicit) return@filter false
                                    true
                                }
                                .shuffled()

                            // Simple check to avoid immediate duplicate of seed
                            val recommendation = recommendations.firstOrNull { rec ->
                                rec.id != seed.id
                            }

                            if (recommendation != null) {
                                items.add(
                                    DailyDiscoverItem(
                                        seed = seed,
                                        recommendation = recommendation,
                                        relatedEndpoint = endpoint
                                    )
                                )
                            }
                        }
                    }
                }
            }.forEach { it.join() }
        }
        
        // Final deduplication just in case multiple seeds recommended the same song
        dailyDiscover.value = items.toList().distinctBy { it.recommendation.id }.shuffled()
    }

    private suspend fun getQuickPicks() {
        val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
        when (quickPicksEnum.first()) {
            QuickPicks.QUICK_PICKS -> {
                val relatedSongs = database.quickPicks().first().filterVideoSongs(hideVideoSongs)
                val forgotten = database.forgottenFavorites().first().filterVideoSongs(hideVideoSongs).take(8)

                // Get similar songs from YouTube based on recent listening
                val recentSong = database.latestEvent().first()?.song
                val ytSimilarSongs = mutableListOf<Song>()

                if (recentSong != null) {
                    val endpoint = YouTube.next(WatchEndpoint(videoId = recentSong.id)).getOrNull()?.relatedEndpoint
                    if (endpoint != null) {
                        YouTube.related(endpoint).onSuccess { page ->
                            // Convert YouTube songs to local Song format if they exist in database
                            page.songs.take(10).forEach { ytSong ->
                                database.song(ytSong.id).first()?.let { localSong ->
                                    if (!hideVideoSongs || !localSong.song.isVideo) {
                                        ytSimilarSongs.add(localSong)
                                    }
                                }
                            }
                        }
                    }
                }

                // Combine all sources and remove duplicates
                val combined = (relatedSongs + forgotten + ytSimilarSongs)
                    .distinctBy { it.id }
                    .shuffled()
                    .take(20)

                quickPicks.value = combined.ifEmpty { relatedSongs.shuffled().take(20) }
            }
            QuickPicks.LAST_LISTEN -> {
                val song = database.latestEvent().first()?.song
                if (song != null && database.hasRelatedSongs(song.id)) {
                    quickPicks.value = database.getRelatedSongs(song.id).first().filterVideoSongs(hideVideoSongs).shuffled().take(20)
                }
            }
        }
    }

    private suspend fun getCommunityPlaylists() {
        val fromTimeStamp = LocalDateTime.now().minusWeeks(4)
        val artistSeeds = database.mostPlayedArtists(fromTimeStamp, limit = 10).first()
            .filter { it.artist.isYouTubeArtist }
            .shuffled().take(3)
        val songSeeds = database.mostPlayedSongs(fromTimeStamp = fromTimeStamp, limit = 5, offset = 0, toTimeStamp = LocalDateTime.now()).first()
            .shuffled().take(2)

        val candidatePlaylists = java.util.Collections.synchronizedList(mutableListOf<PlaylistItem>())

        kotlinx.coroutines.coroutineScope {
            artistSeeds.map { seed ->
                launch(Dispatchers.IO) {
                    YouTube.artist(seed.id).onSuccess { page ->
                        page.sections.forEach { section ->
                            section.items.filterIsInstance<PlaylistItem>().forEach { playlist ->
                                if (playlist.author?.name != "YouTube Music" && 
                                    playlist.author?.name != "YouTube" && 
                                    playlist.author?.name != "Playlist" &&
                                    playlist.author?.name != seed.artist.name &&
                                    !playlist.id.startsWith("RD") &&
                                    !playlist.id.startsWith("OLAK")
                                ) {
                                    candidatePlaylists.add(playlist)
                                }
                            }
                        }
                    }
                }
            }
            
            songSeeds.map { seed ->
                launch(Dispatchers.IO) {
                    val endpoint = YouTube.next(WatchEndpoint(videoId = seed.id)).getOrNull()?.relatedEndpoint
                    if (endpoint != null) {
                        YouTube.related(endpoint).onSuccess { page ->
                            page.playlists.forEach { playlist ->
                                if (playlist.author?.name != "YouTube Music" && 
                                    playlist.author?.name != "YouTube" && 
                                    playlist.author?.name != "Playlist" &&
                                    !playlist.id.startsWith("RD") &&
                                    !playlist.id.startsWith("OLAK")
                                ) {
                                    candidatePlaylists.add(playlist)
                                }
                            }
                        }
                    }
                }
            }
        }

        val uniqueCandidates = candidatePlaylists.distinctBy { it.id }.shuffled().take(5)

        val playlists = java.util.Collections.synchronizedList(mutableListOf<CommunityPlaylistItem>())

        kotlinx.coroutines.coroutineScope {
            uniqueCandidates.map { playlist ->
                launch(Dispatchers.IO) {
                    YouTube.playlist(playlist.id).onSuccess { page ->
                        val songs = page.songs.take(10)
                        if (songs.isNotEmpty()) {
                            // Use song count from the playlist page if available, otherwise use original
                            val songCountText = page.playlist.songCountText ?: playlist.songCountText
                            val updatedPlaylist = playlist.copy(songCountText = songCountText)
                            playlists.add(CommunityPlaylistItem(updatedPlaylist, songs))
                        }
                    }
                }
            }.forEach { it.join() }
        }

        communityPlaylists.value = playlists.shuffled()
    }

    private suspend fun load() {
        isLoading.value = true
        val hideExplicit = context.dataStore.get(HideExplicitKey, false)
        val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
        val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)
        val fromTimeStamp = LocalDateTime.now().minusWeeks(2)

        // Phase 1: Load essential sections in parallel — local DB (fast) + YouTube home page.
        // isLoading is set to false as soon as all Phase 1 tasks complete so the UI appears quickly.
        coroutineScope {
            launch(Dispatchers.IO) { getQuickPicks() }

            launch(Dispatchers.IO) {
                forgottenFavorites.value = database.forgottenFavorites().first()
                    .filterVideoSongs(hideVideoSongs).shuffled().take(20)
            }

            launch(Dispatchers.IO) {
                val songs = database.mostPlayedSongs(fromTimeStamp = fromTimeStamp, limit = 15, offset = 5, toTimeStamp = LocalDateTime.now()).first()
                    .filterVideoSongs(hideVideoSongs).shuffled().take(10)
                val albums = database.mostPlayedAlbums(fromTimeStamp, limit = 8, offset = 2).first()
                    .filter { it.album.thumbnailUrl != null }.shuffled().take(5)
                val artists = database.mostPlayedArtists(fromTimeStamp).first()
                    .filter { it.artist.isYouTubeArtist && it.artist.thumbnailUrl != null }.shuffled().take(5)
                keepListening.value = (songs + albums + artists).shuffled()
            }

            launch(Dispatchers.IO) {
                YouTube.home().onSuccess { page ->
                    homeLoadFailed.value = false
                    homePage.value = page.copy(
                        sections = page.sections.mapNotNull { section ->
                            val filtered = section.items
                                .filterOutNulls()
                                .filterExplicit(hideExplicit)
                                .filterVideoSongs(hideVideoSongs)
                                .filterYoutubeShorts(hideYoutubeShorts)
                            if (filtered.isEmpty()) null else section.copy(items = filtered)
                        }
                    )
                }.onFailure {
                    homeLoadFailed.value = true
                    reportException(it)
                }
            }

            if (YouTube.cookie != null) {
                launch(Dispatchers.IO) { loadAccountInfo() }
                launch(Dispatchers.IO) { loadAccountPlaylists() }
            }
        }

        allLocalItems.value = (quickPicks.value.orEmpty() + forgottenFavorites.value.orEmpty() + keepListening.value.orEmpty())
            .filter { it is Song || it is Album }
        isLoading.value = false

        // Phase 2: Heavy multi-request operations — run in background without blocking the UI.
        viewModelScope.launch(Dispatchers.IO) { getDailyDiscover() }

        viewModelScope.launch(Dispatchers.IO) { getCommunityPlaylists() }

        viewModelScope.launch(Dispatchers.IO) { reloadLanguageFeeds(selectedMusicLanguages.value, force = false) }

        viewModelScope.launch(Dispatchers.IO) {
            YouTube.explore().onSuccess { page ->
                explorePage.value = page.copy(
                    newReleaseAlbums = page.newReleaseAlbums.filterOutNulls().filterExplicit(hideExplicit),
                    moodAndGenres = page.moodAndGenres.filterOutNulls()
                )
            }.onFailure { reportException(it) }
        }

        viewModelScope.launch(Dispatchers.IO) {
            val artistRecommendations = database.mostPlayedArtists(fromTimeStamp, limit = 15).first()
                .filter { it.artist.isYouTubeArtist }
                .shuffled().take(4)
                .mapNotNull {
                    val items = mutableListOf<YTItem>()
                    YouTube.artist(it.id).onSuccess { page ->
                        page.sections.takeLast(3).forEach { section -> items += section.items }
                    }
                    SimilarRecommendation(
                        title = it,
                        items = items
                            .distinctBy { item -> item.id }
                            .filterExplicit(hideExplicit)
                            .filterVideoSongs(hideVideoSongs)
                            .shuffled().take(12)
                            .ifEmpty { return@mapNotNull null }
                    )
                }

            val songRecommendations = database.mostPlayedSongs(fromTimeStamp = fromTimeStamp, limit = 15, offset = 0, toTimeStamp = LocalDateTime.now()).first()
                .filter { it.album != null }
                .shuffled().take(3)
                .mapNotNull { song ->
                    val endpoint = YouTube.next(WatchEndpoint(videoId = song.id)).getOrNull()?.relatedEndpoint
                        ?: return@mapNotNull null
                    val page = YouTube.related(endpoint).getOrNull() ?: return@mapNotNull null
                    SimilarRecommendation(
                        title = song,
                        items = (page.songs.shuffled().take(10) +
                                page.albums.shuffled().take(5) +
                                page.artists.shuffled().take(3) +
                                page.playlists.shuffled().take(3))
                            .distinctBy { it.id }
                            .filterExplicit(hideExplicit)
                            .filterVideoSongs(hideVideoSongs)
                            .shuffled()
                            .ifEmpty { return@mapNotNull null }
                    )
                }

            val albumRecommendations = database.mostPlayedAlbums(fromTimeStamp, limit = 10).first()
                .filter { it.album.thumbnailUrl != null }
                .shuffled().take(2)
                .mapNotNull { album ->
                    val items = mutableListOf<YTItem>()
                    YouTube.album(album.id).onSuccess { page ->
                        page.otherVersions.let { items += it }
                    }
                    album.artists.firstOrNull()?.id?.let { artistId ->
                        YouTube.artist(artistId).onSuccess { page ->
                            page.sections.lastOrNull()?.items?.let { items += it }
                        }
                    }
                    SimilarRecommendation(
                        title = album,
                        items = items
                            .distinctBy { it.id }
                            .filterExplicit(hideExplicit)
                            .filterVideoSongs(hideVideoSongs)
                            .shuffled().take(10)
                            .ifEmpty { return@mapNotNull null }
                    )
                }

            similarRecommendations.value = (artistRecommendations + songRecommendations + albumRecommendations).shuffled()
            allYtItems.value = similarRecommendations.value?.flatMap { it.items }.orEmpty() +
                    homePage.value?.sections?.flatMap { it.items }.orEmpty()
        }
    }

    private val _isLoadingMore = MutableStateFlow(false)
    fun loadMoreYouTubeItems(continuation: String?) {
        if (continuation == null || _isLoadingMore.value) return
        val hideExplicit = context.dataStore.get(HideExplicitKey, false)
        val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
        val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)

        viewModelScope.launch(Dispatchers.IO) {
            _isLoadingMore.value = true
            val nextSections = YouTube.home(continuation).getOrNull() ?: run {
                _isLoadingMore.value = false
                return@launch
            }

            homePage.value = nextSections.copy(
                chips = homePage.value?.chips,
                sections = (homePage.value?.sections.orEmpty() + nextSections.sections).mapNotNull { section ->
                    val filteredItems = section.items
                        .filterOutNulls()
                        .filterExplicit(hideExplicit)
                        .filterVideoSongs(hideVideoSongs)
                        .filterYoutubeShorts(hideYoutubeShorts)
                    if (filteredItems.isEmpty()) null else section.copy(items = filteredItems)
                }
            )
            _isLoadingMore.value = false
        }
    }

    fun toggleChip(chip: HomePage.Chip?) {
        if (chip == null || chip == selectedChip.value && previousHomePage.value != null) {
            homePage.value = previousHomePage.value
            previousHomePage.value = null
            selectedChip.value = null
            return
        }

        if (selectedChip.value == null) {
            previousHomePage.value = homePage.value
        }

        viewModelScope.launch(Dispatchers.IO) {
            isChipLoading.value = true
            try {
                val hideExplicit = context.dataStore.get(HideExplicitKey, false)
                val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
                val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)
                val nextSections = YouTube.home(params = chip.endpoint?.params).getOrNull() ?: return@launch

                homePage.value = nextSections.copy(
                    chips = homePage.value?.chips,
                    sections = nextSections.sections.mapNotNull { section ->
                        section.copy(items = section.items.filterOutNulls().filterExplicit(hideExplicit).filterVideoSongs(hideVideoSongs).filterYoutubeShorts(hideYoutubeShorts))
                    }
                )
                selectedChip.value = chip

                // Fetch podcast-specific data when podcasts chip is selected
                if (chip.title.contains("Podcast", ignoreCase = true)) {
                    fetchPodcastData()
                }
            } finally {
                isChipLoading.value = false
            }
        }
    }

    private suspend fun fetchPodcastData() {
        // Fetch saved podcast shows from official API
        YouTube.savedPodcastShows().onSuccess { shows ->
            savedPodcastShows.value = shows.filterOutNulls()
        }.onFailure {
            reportException(it)
        }

        // Fetch episodes for later from official API
        YouTube.episodesForLater().onSuccess { episodes ->
            episodesForLater.value = episodes.filterOutNulls()
        }.onFailure {
            reportException(it)
        }
    }

    private suspend fun loadAccountInfo() {
        YouTube.accountInfo().onSuccess { info ->
            accountName.value = info.name
            accountImageUrl.value = info.thumbnailUrl
        }.onFailure {
            reportException(it)
        }
    }

    private suspend fun loadAccountPlaylists() {
        val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)
        YouTube.library("FEmusic_liked_playlists").completed().onSuccess {
            accountPlaylists.value = it.items.filterIsInstance<PlaylistItem>()
                .filterOutNulls()
                .filterNot { it.id == "SE" }
                .filterYoutubeShorts(hideYoutubeShorts)
        }.onFailure {
            reportException(it)
        }
    }

    /**
     * Safely filters out null items from a list whose type says non-null
     * but may contain nulls at runtime due to JSON parsing.
     */
    @Suppress("UNCHECKED_CAST")
    private fun <T : Any> List<T>.filterOutNulls(): List<T> =
        (this as List<T?>).filterNotNull()

    fun refresh() {
        if (isRefreshing.value) return
        isRefreshing.value = true
        languageFeedCache.clear()
        languageBrowseCache.clear()
        lastLoadedLanguageSet = null
        viewModelScope.launch(Dispatchers.IO) {
            // If a chip is selected, reload the chip's content instead of the default home
            val currentChip = selectedChip.value
            if (currentChip != null) {
                val hideExplicit = context.dataStore.get(HideExplicitKey, false)
                val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
                val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)
                val nextSections = YouTube.home(params = currentChip.endpoint?.params).getOrNull()
                if (nextSections != null) {
                    homePage.value = nextSections.copy(
                        chips = homePage.value?.chips,
                        sections = nextSections.sections.mapNotNull { section ->
                            section.copy(items = section.items.filterOutNulls().filterExplicit(hideExplicit).filterVideoSongs(hideVideoSongs).filterYoutubeShorts(hideYoutubeShorts))
                        }
                    )
                }
            } else {
                load()
            }
            isRefreshing.value = false
        }
        // Run sync when user manually refreshes
        viewModelScope.launch(Dispatchers.IO) {
            syncUtils.tryAutoSync()
        }
    }

    override fun onCleared() {
        super.onCleared()
        wrappedManager.dispose()
    }

    init {
        // Run sync in separate coroutine with cooldown to avoid blocking UI
        viewModelScope.launch(Dispatchers.IO) {
            syncUtils.tryAutoSync()
        }

        var wasOffline = !networkConnectivity.networkStatus.value
        viewModelScope.launch(Dispatchers.IO) {
            networkConnectivity.networkStatus.collect { isConnected ->
                if (!isConnected) {
                    wasOffline = true
                } else if (wasOffline) {
                    wasOffline = false
                    refresh()
                }
            }
        }

        // Prepare wrapped data in background
        viewModelScope.launch(Dispatchers.IO) {
            showWrappedCard.collect { shouldShow ->
                if (shouldShow && !wrappedManager.state.value.isDataReady) {
                    try {
                        wrappedManager.prepare()
                        val state = wrappedManager.state.first { it.isDataReady }
                        val trackMap = state.trackMap
                        if (trackMap.isNotEmpty()) {
                            val firstTrackId = trackMap.entries.first().value
                            wrappedAudioService.prepareTrack(firstTrackId)
                        }
                    } catch (e: Exception) {
                        reportException(e)
                    }
                }
            }
        }

        // Listen for cookie changes and reload account data
        viewModelScope.launch(Dispatchers.IO) {
            context.dataStore.data
                .map { it[InnerTubeCookieKey] to it[AccountNameKey] }
                .distinctUntilChanged()
                .collect { (cookie, savedAccountName) ->
                    if (!cookie.isNullOrEmpty()) {
                        YouTube.cookie = cookie
                        accountName.value = savedAccountName.orEmpty().ifBlank { "Guest" }
                        loadAccountInfo()
                    } else {
                        accountName.value = "Guest"
                        accountImageUrl.value = null
                        accountPlaylists.value = null
                    }
                }
        }

        // Listen for HideYoutubeShorts preference changes and reload account playlists instantly
        viewModelScope.launch(Dispatchers.IO) {
            context.dataStore.data
                .map { it[HideYoutubeShortsKey] ?: false }
                .distinctUntilChanged()
                .collect {
                    if (YouTube.cookie != null && accountPlaylists.value != null) {
                        loadAccountPlaylists()
                    }
                }
        }

        // Listen for MusicLanguagesKey preference changes and dynamically update language feed
        viewModelScope.launch(Dispatchers.IO) {
            context.dataStore.data
                .map { it[MusicLanguagesKey] ?: emptySet() }
                .distinctUntilChanged()
                .collect { rawLanguages ->
                    val languages = MusicLanguages.sanitize(rawLanguages)
                    selectedMusicLanguages.value = languages
                    com.gungun.music.jiosaavn.SaavnService.preferredLanguages = languages.toList()
                    reloadLanguageFeeds(languages)
                }
        }

        // Listen for AppLanguageKey, ContentLanguageKey, and ContentCountryKey preference changes and reload home feed
        viewModelScope.launch(Dispatchers.IO) {
            context.dataStore.data
                .map {
                    Triple(
                        it[AppLanguageKey] ?: "",
                        it[ContentLanguageKey] ?: "",
                        it[ContentCountryKey] ?: "",
                    )
                }
                .distinctUntilChanged()
                .drop(1)
                .collect {
                    syncYouTubeLocaleFromPrefs()
                    load()
                }
        }
    }

    private suspend fun syncYouTubeLocaleFromPrefs() {
        val settings = context.dataStore.data.first()
        val contentCountry = settings[ContentCountryKey]
        val contentLanguage = settings[ContentLanguageKey]
        val appLanguage = settings[AppLanguageKey]
        val systemLocale = Locale.getDefault()
        val effectiveAppLocale =
            appLanguage
                ?.takeUnless { it == SYSTEM_DEFAULT }
                ?.let { Locale.forLanguageTag(it) }
                ?: systemLocale

        YouTube.locale =
            YouTubeLocale(
                gl =
                    contentCountry?.takeIf { it != SYSTEM_DEFAULT }
                        ?: effectiveAppLocale.country.takeIf { it in CountryCodeToName }
                        ?: systemLocale.country.takeIf { it in CountryCodeToName }
                        ?: "US",
                hl =
                    contentLanguage?.takeIf { it != SYSTEM_DEFAULT }
                        ?: effectiveAppLocale.toLanguageTag().takeIf { it in LanguageCodeToName }
                        ?: effectiveAppLocale.language.takeIf { it in LanguageCodeToName }
                        ?: "en",
            )
    }

    fun updateSelectedMusicLanguages(languages: Set<String>) {
        val sanitized = MusicLanguages.sanitize(languages)
        languageFeedCache.clear()
        languageBrowseCache.clear()
        lastLoadedLanguageSet = null
        viewModelScope.launch(Dispatchers.IO) {
            context.safeDataStoreEdit {
                it[MusicLanguagesKey] = sanitized
            }
        }
    }

    private data class LanguageCategorySpec(
        val title: String,
        val query: String,
        val label: String? = null,
    )

    private val languageFeedCache = ConcurrentHashMap<String, List<YTItem>>()
    private val languageBrowseCache = ConcurrentHashMap<String, List<HomePage.Section>>()

    /**
     * Native YouTube Music `FEmusic_moods_and_genres_category` browse params.
     * Each language loads all curated shelves (Songs, Playlists, Albums, Videos)
     * in a single fast request without triggering `youtubei/v1/search` rate limits.
     */
    private val languageBrowseParams = mapOf(
        "hi" to "ggMPOg1uX2ZvbzNJMzJwRkFT", // Hindi
        "bn" to "ggMPOg1uX1ZEZzBvYUp0TGNI", // Bengali
        "en" to "ggMPOg1uX1lLQkxHbHhWQUUy", // English (Pop)
        "ta" to "ggMPOg1uX2p2emtjU3J3ZVFB", // Tamil
        "te" to "ggMPOg1uX0syaEVmTXhSOVl6", // Telugu
        "pa" to "ggMPOg1uX1ZKNkRodjF2YWxv", // Punjabi
        "ml" to "ggMPOg1uX050dDRiSWN3R1ZN", // Malayalam
        "kn" to "ggMPOg1uX29zOEp0MzY3djA5", // Kannada
        "mr" to "ggMPOg1uX2Y4V2dyOWVRUHZm", // Marathi
        "gu" to "ggMPOg1uX0RXaUs0U3dTcWtD", // Gujarati
        "bho" to "ggMPOg1uX05iYWtoenBuUkZX", // Bhojpuri
        "bgc" to "ggMPOg1uXzVTb3lITFZwQ2w1", // Haryanvi
    )

    private fun getFallbackQueriesForLanguage(langCode: String, langName: String): List<LanguageCategorySpec> {
        val langTag = when (langCode.lowercase()) {
            "hi" -> "Hindi"
            "bn" -> "Bengali"
            "ta" -> "Tamil"
            "te" -> "Telugu"
            "pa" -> "Punjabi"
            "ml" -> "Malayalam"
            "kn" -> "Kannada"
            "mr" -> "Marathi"
            "gu" -> "Gujarati"
            "bho" -> "Bhojpuri"
            "as" -> "Assamese"
            "or" -> "Odia"
            "ur" -> "Urdu"
            "sa" -> "Sanskrit"
            "raj" -> "Rajasthani"
            "bgc" -> "Haryanvi"
            "en" -> "English"
            else -> langName
        }

        // Keep fallback strictly lightweight (max 2 queries) to avoid Google search rate limits.
        return listOf(
            LanguageCategorySpec("Top Hits", "$langTag Top Songs", langTag),
            LanguageCategorySpec("Playlists", "Best $langTag Playlists", langTag),
        )
    }

    private suspend fun reloadLanguageFeeds(
        languages: Set<String>,
        force: Boolean = false,
    ) {
        val settings = context.dataStore.data.first()
        val contentCountry = settings[ContentCountryKey]?.takeIf { it != SYSTEM_DEFAULT }
        val appLanguage = settings[AppLanguageKey]?.takeIf { it != SYSTEM_DEFAULT }
        val systemLocale = Locale.getDefault()
        val effectiveAppLocale = appLanguage?.let { Locale.forLanguageTag(it) } ?: systemLocale
        val resolvedCountry = contentCountry ?: effectiveAppLocale.country.ifBlank { systemLocale.country }
        val resolvedLang = effectiveAppLocale.language.ifBlank { systemLocale.language }
        val regionDefaults = MusicLanguages.defaultForRegion(resolvedCountry, resolvedLang)

        val sanitized = MusicLanguages.sanitize(languages)
        val effectiveLanguages = sanitized.ifEmpty { regionDefaults }

        if (
            !force &&
            effectiveLanguages == lastLoadedLanguageSet &&
            (languageFeedJob?.isActive == true || languageFeedSections.value.isNotEmpty())
        ) {
            return
        }

        lastLoadedLanguageSet = effectiveLanguages
        languageFeedJob?.cancel()
        val generation = languageFeedGeneration.incrementAndGet()
        languageFeedSections.value = emptyList()
        isLanguageFeedLoading.value = true
        languageFeedFailed.value = false

        languageFeedJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val hideExplicit = context.dataStore.get(HideExplicitKey, false)
                val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
                val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)

                val selectedEntries = MusicLanguages.SUPPORTED.filter { it.code in effectiveLanguages }
                val semaphore = Semaphore(3)
                val sectionsByLang = ConcurrentHashMap<Int, List<HomePage.Section>>()

                fun publishCurrentSections() {
                    if (languageFeedGeneration.get() != generation) return
                    val ordered = mutableListOf<HomePage.Section>()
                    val lists = selectedEntries.indices.mapNotNull { sectionsByLang[it] }
                    val maxDepth = lists.maxOfOrNull { it.size } ?: 0
                    for (depth in 0 until maxDepth) {
                        for (langList in lists) {
                            if (depth < langList.size) {
                                ordered.add(langList[depth])
                            }
                        }
                    }
                    languageFeedSections.value = ordered
                }

                coroutineScope {
                    selectedEntries.mapIndexed { langIndex, lang ->
                        launch(Dispatchers.IO) {
                            semaphore.withPermit {
                                if (languageFeedGeneration.get() != generation) return@withPermit

                                val code = lang.code.lowercase()
                                val browseParams = languageBrowseParams[code]

                                if (browseParams != null) {
                                    if (!force) {
                                        val cachedSections = languageBrowseCache[code]
                                        if (!cachedSections.isNullOrEmpty()) {
                                            sectionsByLang[langIndex] = cachedSections
                                            publishCurrentSections()
                                            return@withPermit
                                        }
                                    }

                                    val endpoint = BrowseEndpoint(
                                        browseId = "FEmusic_moods_and_genres_category",
                                        params = browseParams,
                                    )
                                    val browseResult = withTimeoutOrNull(12_000L) {
                                        YouTube.browse(endpoint.browseId, endpoint.params)
                                    }
                                    browseResult?.onFailure { err ->
                                        Timber.w(err, "Language browse failed for %s (%s)", lang.name, code)
                                    }

                                    val builtSections =
                                        browseResult?.getOrNull()
                                            ?.items
                                            .orEmpty()
                                            .mapNotNull { shelf ->
                                                val items =
                                                    shelf.items
                                                        .filterOutNulls()
                                                        .filterExplicit(hideExplicit)
                                                        .filterVideoSongs(hideVideoSongs)
                                                        .filterYoutubeShorts(hideYoutubeShorts)
                                                        .distinctBy { it.id }
                                                        .take(20)
                                                if (items.isEmpty()) {
                                                    null
                                                } else {
                                                    HomePage.Section(
                                                        title = shelf.title?.takeIf { it.isNotBlank() } ?: "Top Picks",
                                                        label = lang.name,
                                                        thumbnail = null,
                                                        endpoint = endpoint,
                                                        items = items,
                                                    )
                                                }
                                            }

                                    if (builtSections.isNotEmpty() && languageFeedGeneration.get() == generation) {
                                        languageBrowseCache[code] = builtSections
                                        sectionsByLang[langIndex] = builtSections
                                        publishCurrentSections()
                                        return@withPermit
                                    }
                                }

                                // Fallback strictly for languages without native browse params or if browse returned empty.
                                val fallbackSections = mutableListOf<HomePage.Section>()
                                for (spec in getFallbackQueriesForLanguage(code, lang.name)) {
                                    if (languageFeedGeneration.get() != generation) return@withPermit

                                    val cached = if (!force) languageFeedCache[spec.query] else null
                                    if (!cached.isNullOrEmpty()) {
                                        fallbackSections.add(
                                            HomePage.Section(
                                                title = spec.title,
                                                label = spec.label,
                                                thumbnail = null,
                                                endpoint = null,
                                                items = cached,
                                            ),
                                        )
                                        continue
                                    }

                                    val summaryResult = withTimeoutOrNull(10_000L) {
                                        YouTube.searchSummary(spec.query)
                                    }
                                    summaryResult?.onFailure { err ->
                                        Timber.w(err, "Language fallback search failed for query=%s", spec.query)
                                    }

                                    val items = mutableListOf<YTItem>()
                                    summaryResult?.getOrNull()?.summaries?.forEach { summary ->
                                        items.addAll(
                                            summary.items
                                                .filterOutNulls()
                                                .filterExplicit(hideExplicit)
                                                .filterVideoSongs(hideVideoSongs)
                                                .filterYoutubeShorts(hideYoutubeShorts),
                                        )
                                    }
                                    val distinctItems = items.distinctBy { it.id }.take(15)
                                    if (distinctItems.isNotEmpty()) {
                                        languageFeedCache[spec.query] = distinctItems
                                        fallbackSections.add(
                                            HomePage.Section(
                                                title = spec.title,
                                                label = spec.label,
                                                thumbnail = null,
                                                endpoint = null,
                                                items = distinctItems,
                                            ),
                                        )
                                    }
                                }

                                if (fallbackSections.isNotEmpty() && languageFeedGeneration.get() == generation) {
                                    sectionsByLang[langIndex] = fallbackSections
                                    publishCurrentSections()
                                }
                            }
                        }
                    }
                }

                if (languageFeedGeneration.get() == generation) {
                    languageFeedFailed.value = sectionsByLang.isEmpty()
                }
            } finally {
                if (languageFeedGeneration.get() == generation) {
                    isLanguageFeedLoading.value = false
                }
            }
        }
    }

    private var isHomeDataLoaded = false

    fun loadHomeData() {
        if (isHomeDataLoaded) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val cookie = context.dataStore.data
                    .map { it[InnerTubeCookieKey] }
                    .distinctUntilChanged()
                    .first()

                if (!cookie.isNullOrEmpty()) {
                    YouTube.cookie = cookie
                }

                isHomeDataLoaded = true
                load()
            } catch (e: Exception) {
                isHomeDataLoaded = false
                Timber.e(e, "Failed to load home data")
            }
        }
    }
}
