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
import com.gungun.innertube.models.EpisodeItem
import com.gungun.innertube.models.PlaylistItem
import com.gungun.innertube.models.PodcastItem
import com.gungun.innertube.models.SongItem
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.combine
import com.gungun.innertube.models.WatchEndpoint
import com.gungun.innertube.models.YouTubeLocale
import com.gungun.innertube.models.BrowseEndpoint
import com.gungun.innertube.models.YTItem
import com.gungun.innertube.models.filterExplicit
import com.gungun.innertube.models.filterVideoSongs
import com.gungun.innertube.models.filterYoutubeShorts
import com.gungun.innertube.pages.ChartsPage
import com.gungun.innertube.pages.ExplorePage
import com.gungun.innertube.pages.HomePage
import com.gungun.innertube.pages.MoodAndGenres
import com.gungun.innertube.utils.completed
import com.gungun.music.models.RadioStationSpec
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
import com.gungun.music.constants.MusicGenresKey
import com.gungun.music.constants.MusicLanguagesKey
import com.gungun.music.constants.SYSTEM_DEFAULT
import com.gungun.music.models.DiscoverySectionsRepository
import com.gungun.music.models.HomeGenreMoodCard
import com.gungun.music.models.HomePersonalization
import com.gungun.music.models.MusicGenres
import com.gungun.music.models.MusicLanguages
import com.gungun.music.models.NewReleasesRepository
import com.gungun.music.models.TrendingRepository
import com.gungun.music.playback.queues.Queue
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
    private val trendingRepository: TrendingRepository,
    private val newReleasesRepository: NewReleasesRepository,
    private val discoverySectionsRepository: DiscoverySectionsRepository,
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
    val chipLanguageSections = MutableStateFlow<List<HomePage.Section>>(emptyList())
    private val chipLanguageCache = ConcurrentHashMap<String, List<HomePage.Section>>()
    private val chipGeneration = AtomicLong(0L)
    val selectedMusicLanguages = MutableStateFlow<Set<String>>(emptySet())
    val selectedMusicGenres = MutableStateFlow<Set<String>>(emptySet())
    val genreFeedSections = MutableStateFlow<List<HomePage.Section>>(emptyList())
    val languageFeedSections = MutableStateFlow<List<HomePage.Section>>(emptyList())

    // Ordered Home Discovery Sections 1..10 (strictly typed & personalized)
    val trendingSongs = MutableStateFlow<List<SongItem>>(emptyList())
    val newReleaseSongs = MutableStateFlow<List<SongItem>>(emptyList())
    val topChartCollections = MutableStateFlow<List<PlaylistItem>>(emptyList())
    val topPlaylists = MutableStateFlow<List<PlaylistItem>>(emptyList())
    val homePodcastShows = MutableStateFlow<List<YTItem>>(emptyList())
    val homeTopArtists = MutableStateFlow<List<ArtistItem>>(emptyList())
    val homeRadioStations = MutableStateFlow<List<RadioStationSpec>>(emptyList())
    val homeTopAlbums = MutableStateFlow<List<AlbumItem>>(emptyList())
    val homeMoodsAndGenres = MutableStateFlow<List<MoodAndGenres.Item>>(emptyList())
    val homeGenreMoodCards = MutableStateFlow<List<HomeGenreMoodCard>>(emptyList())

    private data class HomeDiscoveryBundle(
        val chartSongs: List<SongItem>,
        val apiTrendingSongs: List<SongItem>,
        val apiNewReleaseSongs: List<SongItem>,
        val apiChartCollections: List<PlaylistItem>,
        val apiPlaylists: List<PlaylistItem>,
        val apiPodcasts: List<YTItem>,
        val apiArtists: List<ArtistItem>,
        val apiAlbums: List<AlbumItem>,
        val fetchedAtMs: Long = System.currentTimeMillis(),
    )

    @Volatile private var cachedDefaultLanguages: Set<String> = MusicLanguages.defaultForRegion("IN", "en")
    @Volatile private var rawBrowseTrendingSongs: List<SongItem> = emptyList()
    @Volatile private var rawBrowseNewReleaseSongs: List<SongItem> = emptyList()
    @Volatile private var rawBrowseChartCollections: List<PlaylistItem> = emptyList()
    @Volatile private var rawBrowsePlaylists: List<PlaylistItem> = emptyList()
    @Volatile private var rawBrowseArtists: List<ArtistItem> = emptyList()
    @Volatile private var rawBrowseAlbums: List<AlbumItem> = emptyList()
    @Volatile private var rawApiChartSongs: List<SongItem> = emptyList()
    @Volatile private var rawApiTrendingSongs: List<SongItem> = emptyList()
    @Volatile private var rawApiNewReleaseSongs: List<SongItem> = emptyList()
    @Volatile private var rawNewReleaseContinuations: List<NewReleasesRepository.ContinuationToken> = emptyList()
    @Volatile private var rawApiChartCollections: List<PlaylistItem> = emptyList()
    @Volatile private var rawApiPlaylists: List<PlaylistItem> = emptyList()
    @Volatile private var rawApiPodcasts: List<YTItem> = emptyList()
    @Volatile private var rawApiArtists: List<ArtistItem> = emptyList()
    @Volatile private var rawApiAlbums: List<AlbumItem> = emptyList()
    @Volatile private var rawPreferredArtists: List<ArtistItem> = emptyList()
    @Volatile private var rawEnrichedRadioStations: Map<String, RadioStationSpec> = emptyMap()
    private val browseDiscoveryGeneration = AtomicLong(0L)
    private var browseDiscoveryJob: Job? = null
    private val discoveryBundleCache = ConcurrentHashMap<String, HomeDiscoveryBundle>()
    @Volatile private var lastTrendingRefreshMs: Long = 0L
    @Volatile private var lastNewReleasesRefreshMs: Long = 0L

    private companion object {
        const val TRENDING_REFRESH_INTERVAL_MS = 10 * 60 * 1000L
    }

    val isLanguageFeedLoading = MutableStateFlow(false)
    val languageFeedFailed = MutableStateFlow(false)
    private var languageFeedJob: Job? = null
    private val languageFeedGeneration = AtomicLong(0L)
    private var genreFeedJob: Job? = null
    private val genreFeedGeneration = AtomicLong(0L)
    private val genreFeedCache = ConcurrentHashMap<String, List<HomePage.Section>>()
    @Volatile
    private var lastLoadedLanguageSet: Set<String>? = null
    @Volatile
    private var lastLoadedGenreKey: String? = null
    private var rawExploreMoods: List<com.gungun.innertube.pages.MoodAndGenres.Item>? = null
    @Volatile private var rawCatalogMoodCategories: List<MoodAndGenres> = emptyList()
    @Volatile private var cachedHideExplicit: Boolean = false
    @Volatile private var cachedHideYoutubeShorts: Boolean = false
    private val moodCatalogCache = ConcurrentHashMap<String, List<MoodAndGenres>>()
    private val genreMoodPlaylistsCache = ConcurrentHashMap<String, List<PlaylistItem>>()
    private val previousHomePage = MutableStateFlow<HomePage?>(null)

    // Official API data for podcast sections + public trending fallback when signed out
    val savedPodcastShows = MutableStateFlow<List<com.gungun.innertube.models.PodcastItem>>(emptyList())
    val episodesForLater = MutableStateFlow<List<SongItem>>(emptyList())
    val trendingPodcasts = MutableStateFlow<List<YTItem>>(emptyList())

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
            recentlyPlayed,
        ) { pinned, keepListening, quick, home, recent ->
            val raw =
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
            HomePersonalization.excludeUnpinnedRecent(
                speedDialItems = raw,
                pinnedIds = pinned.map { it.id }.toSet(),
                recentIds = recent.map { it.id }.toSet(),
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
        syncYouTubeLocaleFromPrefs()
        val prefs = context.dataStore.data.first()
        val hideExplicit = prefs[HideExplicitKey] ?: false
        val hideVideoSongs = prefs[HideVideoSongsKey] ?: false
        val hideYoutubeShorts = prefs[HideYoutubeShortsKey] ?: false
        val initialLanguages = MusicLanguages.sanitize(prefs[MusicLanguagesKey] ?: emptySet())
        val initialGenres = MusicGenres.sanitize(prefs[MusicGenresKey] ?: emptySet())
        selectedMusicLanguages.value = initialLanguages
        selectedMusicGenres.value = initialGenres
        com.gungun.music.jiosaavn.SaavnService.preferredLanguages = initialLanguages.toList()
        val fromTimeStamp = LocalDateTime.now().minusWeeks(2)

        // Phase 1: Fast local DB reads complete in <50ms so the UI and personalized Radio appear immediately.
        coroutineScope {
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
                val monthAgo = LocalDateTime.now().minusMonths(1)
                rawPreferredArtists = database.mostPlayedArtists(monthAgo, limit = 10).first()
                    .filter { it.artist.isYouTubeArtist && it.artist.name.isNotBlank() && !it.artist.thumbnailUrl.isNullOrBlank() }
                    .map { artist ->
                        ArtistItem(
                            id = artist.id,
                            title = artist.artist.name,
                            thumbnail = artist.artist.thumbnailUrl,
                            shuffleEndpoint = null,
                            radioEndpoint = null,
                        )
                    }
                publishDiscoverySections()
            }
        }

        allLocalItems.value = (quickPicks.value.orEmpty() + forgottenFavorites.value.orEmpty() + keepListening.value.orEmpty())
            .filter { it is Song || it is Album }
        isLoading.value = false

        // Phase 2: Fire discovery Sections 1-7, language/genre feeds, and YouTube home/quick-picks
        // concurrently so personalized Sections 1-7 never wait on YouTube.home() or related().
        val hasExplicitPersonalization = initialLanguages.isNotEmpty() || initialGenres.isNotEmpty()

        browseDiscoveryJob?.cancel()
        browseDiscoveryJob = viewModelScope.launch(Dispatchers.IO) {
            loadDiscoveryBrowseSections(
                languages = initialLanguages,
                genres = initialGenres,
                hideExplicit = hideExplicit,
                hideVideoSongs = hideVideoSongs,
                hideYoutubeShorts = hideYoutubeShorts,
                force = false,
            )
        }
        viewModelScope.launch(Dispatchers.IO) { reloadLanguageFeeds(initialLanguages, force = false) }
        viewModelScope.launch(Dispatchers.IO) { reloadGenreFeeds(initialLanguages, initialGenres, force = false) }

        viewModelScope.launch(Dispatchers.IO) {
            YouTube.home().onSuccess { page ->
                homeLoadFailed.value = false
                homePage.value = page.copy(
                    chips = prioritizeChips(page.chips, selectedMusicGenres.value),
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
        viewModelScope.launch(Dispatchers.IO) { getQuickPicks() }
        viewModelScope.launch(Dispatchers.IO) { getDailyDiscover() }

        if (YouTube.cookie != null) {
            viewModelScope.launch(Dispatchers.IO) { loadAccountInfo() }
            viewModelScope.launch(Dispatchers.IO) { loadAccountPlaylists() }
        }

        if (!hasExplicitPersonalization) {
            viewModelScope.launch(Dispatchers.IO) { getCommunityPlaylists() }
        }

        if (!hasExplicitPersonalization) {
            viewModelScope.launch(Dispatchers.IO) {
                loadExplorePage(hideExplicit)
            }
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
                            .filterYoutubeShorts(hideYoutubeShorts)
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
                            .filterYoutubeShorts(hideYoutubeShorts)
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
                            .filterYoutubeShorts(hideYoutubeShorts)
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
        if (chip == null || (chip == selectedChip.value && previousHomePage.value != null)) {
            chipGeneration.incrementAndGet()
            chipLanguageSections.value = emptyList()
            homePage.value = previousHomePage.value
            previousHomePage.value = null
            selectedChip.value = null
            return
        }

        if (selectedChip.value == null) {
            previousHomePage.value = homePage.value
        }

        val generation = chipGeneration.incrementAndGet()
        chipLanguageSections.value = emptyList()

        viewModelScope.launch(Dispatchers.IO) {
            isChipLoading.value = true
            try {
                val hideExplicit = context.dataStore.get(HideExplicitKey, false)
                val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
                val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)
                val isPodcastChip = chip.title.contains("Podcast", ignoreCase = true)

                val activeLangCodes = selectedMusicLanguages.value.ifEmpty {
                    resolveDefaultLanguages()
                }
                val langJob =
                    if (!isPodcastChip && activeLangCodes.isNotEmpty()) {
                        launch(Dispatchers.IO) {
                            loadMoodLanguageSections(
                                chipTitle = chip.title,
                                languageCodes = activeLangCodes,
                                hideExplicit = hideExplicit,
                                hideVideoSongs = hideVideoSongs,
                                hideYoutubeShorts = hideYoutubeShorts,
                                generation = generation,
                            )
                        }
                    } else {
                        null
                    }

                val nextSections = YouTube.home(params = chip.endpoint?.params).getOrNull()
                if (chipGeneration.get() != generation) return@launch

                if (nextSections != null) {
                    homePage.value = nextSections.copy(
                        chips = homePage.value?.chips,
                        sections = nextSections.sections.mapNotNull { section ->
                            val filtered = section.items
                                .filterOutNulls()
                                .filterExplicit(hideExplicit)
                                .filterVideoSongs(hideVideoSongs)
                                .filterYoutubeShorts(hideYoutubeShorts)
                            if (filtered.isEmpty()) null else section.copy(items = filtered)
                        }
                    )
                    selectedChip.value = chip
                } else if (langJob != null) {
                    // Still switch into the selected mood if language-specific results loaded.
                    selectedChip.value = chip
                }

                // Fetch podcast-specific data when podcasts chip is selected
                if (isPodcastChip) {
                    fetchPodcastData()
                }
                langJob?.join()
            } finally {
                if (chipGeneration.get() == generation) {
                    isChipLoading.value = false
                }
            }
        }
    }

    private suspend fun resolveDefaultLanguages(): Set<String> {
        val settings = context.dataStore.data.first()
        val contentCountry = settings[ContentCountryKey]?.takeIf { it != SYSTEM_DEFAULT }
        val appLanguage = settings[AppLanguageKey]?.takeIf { it != SYSTEM_DEFAULT }
        val systemLocale = Locale.getDefault()
        val effectiveAppLocale = appLanguage?.let { Locale.forLanguageTag(it) } ?: systemLocale
        val resolvedCountry = contentCountry ?: effectiveAppLocale.country.ifBlank { systemLocale.country }
        val resolvedLang = effectiveAppLocale.language.ifBlank { systemLocale.language }
        return MusicLanguages.defaultForRegion(resolvedCountry, resolvedLang)
    }

    private suspend fun loadMoodLanguageSections(
        chipTitle: String,
        languageCodes: Set<String>,
        hideExplicit: Boolean,
        hideVideoSongs: Boolean,
        hideYoutubeShorts: Boolean,
        generation: Long,
    ) {
        val entries = MusicLanguages.SUPPORTED.filter { it.code in languageCodes }.take(3)
        if (entries.isEmpty()) return

        val sectionsByIndex = ConcurrentHashMap<Int, List<HomePage.Section>>()
        coroutineScope {
            entries.mapIndexed { idx, lang ->
                launch(Dispatchers.IO) {
                    if (chipGeneration.get() != generation) return@launch
                    val cacheKey = "${lang.code}:${chipTitle.lowercase()}"
                    val cached = chipLanguageCache[cacheKey]
                    if (!cached.isNullOrEmpty()) {
                        sectionsByIndex[idx] = cached
                        if (chipGeneration.get() == generation) {
                            chipLanguageSections.value = entries.indices.flatMap { sectionsByIndex[it].orEmpty() }
                        }
                        return@launch
                    }

                    val query = "${lang.name} $chipTitle Songs"
                    // Debounce rapid mood-chip taps so stale selections cancel before firing search calls.
                    kotlinx.coroutines.delay(250L)
                    if (chipGeneration.get() != generation) return@launch
                    val summaryResult = withTimeoutOrNull(8_000L) {
                        YouTube.searchSummary(query)
                    }
                    summaryResult?.onFailure { err ->
                        Timber.w(err, "Mood language feed failed for query=%s", query)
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
                        val built = listOf(
                            HomePage.Section(
                                title = chipTitle,
                                label = lang.name,
                                thumbnail = null,
                                endpoint = null,
                                items = distinctItems,
                            ),
                        )
                        chipLanguageCache[cacheKey] = built
                        sectionsByIndex[idx] = built
                        if (chipGeneration.get() == generation) {
                            chipLanguageSections.value = entries.indices.flatMap { sectionsByIndex[it].orEmpty() }
                        }
                    }
                }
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

        // Public Trending Podcasts fallback so signed-out or new users see real podcast shows & episodes
        if (savedPodcastShows.value.isEmpty() && trendingPodcasts.value.isEmpty()) {
            val activeLangCodes = selectedMusicLanguages.value.ifEmpty { resolveDefaultLanguages() }
            val activeLangs = MusicLanguages.SUPPORTED.filter { it.code in activeLangCodes }.ifEmpty {
                MusicLanguages.SUPPORTED.take(2)
            }
            val hideExplicit = context.dataStore.get(HideExplicitKey, false)
            val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
            val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)
            val podcasts = discoverySectionsRepository.fetchTrendingPodcasts(
                langs = activeLangs,
                hideExplicit = hideExplicit,
                hideVideoSongs = hideVideoSongs,
                hideYoutubeShorts = hideYoutubeShorts,
            )
            trendingPodcasts.value = podcasts.items.take(20)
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
        genreFeedCache.clear()
        chipLanguageCache.clear()
        discoveryBundleCache.clear()
        trendingRepository.clear()
        newReleasesRepository.clear()
        discoverySectionsRepository.clear()
        moodCatalogCache.clear()
        genreMoodPlaylistsCache.clear()
        lastLoadedLanguageSet = null
        lastLoadedGenreKey = null
        viewModelScope.launch(Dispatchers.IO) {
            // If a chip is selected, reload both universal chip shelves and language-matched shelves
            val currentChip = selectedChip.value
            if (currentChip != null) {
                val hideExplicit = context.dataStore.get(HideExplicitKey, false)
                val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
                val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)
                val isPodcastChip = currentChip.title.contains("Podcast", ignoreCase = true)
                val gen = chipGeneration.incrementAndGet()
                val langJob =
                    if (isPodcastChip) {
                        trendingPodcasts.value = emptyList()
                        launch(Dispatchers.IO) { fetchPodcastData() }
                    } else {
                        val activeLangCodes = selectedMusicLanguages.value.ifEmpty { resolveDefaultLanguages() }
                        launch(Dispatchers.IO) {
                            loadMoodLanguageSections(
                                chipTitle = currentChip.title,
                                languageCodes = activeLangCodes,
                                hideExplicit = hideExplicit,
                                hideVideoSongs = hideVideoSongs,
                                hideYoutubeShorts = hideYoutubeShorts,
                                generation = gen,
                            )
                        }
                    }
                val nextSections = YouTube.home(params = currentChip.endpoint?.params).getOrNull()
                if (nextSections != null && chipGeneration.get() == gen) {
                    homePage.value = nextSections.copy(
                        chips = homePage.value?.chips,
                        sections = nextSections.sections.mapNotNull { section ->
                            val filtered = section.items
                                .filterOutNulls()
                                .filterExplicit(hideExplicit)
                                .filterVideoSongs(hideVideoSongs)
                                .filterYoutubeShorts(hideYoutubeShorts)
                            if (filtered.isEmpty()) null else section.copy(items = filtered)
                        }
                    )
                }
                langJob.join()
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

        // Listen for MusicGenresKey preference changes and update chip order, Explore moods, and genre shelves
        viewModelScope.launch(Dispatchers.IO) {
            context.dataStore.data
                .map { it[MusicGenresKey] ?: emptySet() }
                .distinctUntilChanged()
                .drop(1)
                .collect { rawGenres ->
                    val genres = MusicGenres.sanitize(rawGenres)
                    selectedMusicGenres.value = genres
                    homePage.value = homePage.value?.let { page ->
                        page.copy(chips = prioritizeChips(page.chips, genres))
                    }
                    previousHomePage.value = previousHomePage.value?.let { page ->
                        page.copy(chips = prioritizeChips(page.chips, genres))
                    }
                    rawExploreMoods?.let { rawMoods ->
                        explorePage.value = explorePage.value?.copy(
                            moodAndGenres = HomePersonalization.personalizeMoodItems(
                                items = rawMoods,
                                selectedLanguages = selectedMusicLanguages.value,
                                selectedGenres = genres,
                            ),
                        )
                    }
                    if (languageFeedSections.value.isNotEmpty()) {
                        languageFeedSections.value = HomePersonalization.prioritizeSections(
                            sections = languageFeedSections.value,
                            selectedGenres = genres,
                        )
                    }
                    if (genres.isEmpty() && selectedMusicLanguages.value.isEmpty()) {
                        if (communityPlaylists.value.isNullOrEmpty()) {
                            viewModelScope.launch(Dispatchers.IO) { getCommunityPlaylists() }
                        }
                        if (explorePage.value == null) {
                            val hideExplicit = context.dataStore.get(HideExplicitKey, false)
                            viewModelScope.launch(Dispatchers.IO) { loadExplorePage(hideExplicit) }
                        }
                    }
                    reloadGenreFeeds(selectedMusicLanguages.value, genres, force = false)
                    discoveryBundleCache.clear()
                    trendingRepository.clear()
                    newReleasesRepository.clear()
                    discoverySectionsRepository.clear()
                    val hideExplicit = context.dataStore.get(HideExplicitKey, false)
                    val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
                    val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)
                    cachedHideExplicit = hideExplicit
                    cachedHideYoutubeShorts = hideYoutubeShorts
                    publishDiscoverySections()
                    browseDiscoveryJob?.cancel()
                    browseDiscoveryJob = viewModelScope.launch(Dispatchers.IO) {
                        loadDiscoveryBrowseSections(
                            languages = selectedMusicLanguages.value,
                            genres = genres,
                            hideExplicit = hideExplicit,
                            hideVideoSongs = hideVideoSongs,
                            hideYoutubeShorts = hideYoutubeShorts,
                            force = true,
                        )
                    }
                }
        }

        // Listen for MusicLanguagesKey preference changes and dynamically update language + genre feeds
        viewModelScope.launch(Dispatchers.IO) {
            context.dataStore.data
                .map { it[MusicLanguagesKey] ?: emptySet() }
                .distinctUntilChanged()
                .drop(1)
                .collect { rawLanguages ->
                    val languages = MusicLanguages.sanitize(rawLanguages)
                    selectedMusicLanguages.value = languages
                    trendingPodcasts.value = emptyList()
                    com.gungun.music.jiosaavn.SaavnService.preferredLanguages = languages.toList()
                    rawExploreMoods?.let { rawMoods ->
                        explorePage.value = explorePage.value?.copy(
                            moodAndGenres = HomePersonalization.personalizeMoodItems(
                                items = rawMoods,
                                selectedLanguages = languages,
                                selectedGenres = selectedMusicGenres.value,
                            ),
                        )
                    }
                    if (languages.isEmpty() && selectedMusicGenres.value.isEmpty()) {
                        if (communityPlaylists.value.isNullOrEmpty()) {
                            viewModelScope.launch(Dispatchers.IO) { getCommunityPlaylists() }
                        }
                        if (explorePage.value == null) {
                            val hideExplicit = context.dataStore.get(HideExplicitKey, false)
                            viewModelScope.launch(Dispatchers.IO) { loadExplorePage(hideExplicit) }
                        }
                    }
                    reloadLanguageFeeds(languages)
                    reloadGenreFeeds(languages, selectedMusicGenres.value, force = false)
                    discoveryBundleCache.clear()
                    trendingRepository.clear()
                    newReleasesRepository.clear()
                    discoverySectionsRepository.clear()
                    moodCatalogCache.clear()
                    genreMoodPlaylistsCache.clear()
                    syncYouTubeLocaleFromPrefs()
                    val hideExplicit = context.dataStore.get(HideExplicitKey, false)
                    val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
                    val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)
                    cachedHideExplicit = hideExplicit
                    cachedHideYoutubeShorts = hideYoutubeShorts
                    publishDiscoverySections()
                    browseDiscoveryJob?.cancel()
                    browseDiscoveryJob = viewModelScope.launch(Dispatchers.IO) {
                        loadDiscoveryBrowseSections(
                            languages = languages,
                            genres = selectedMusicGenres.value,
                            hideExplicit = hideExplicit,
                            hideVideoSongs = hideVideoSongs,
                            hideYoutubeShorts = hideYoutubeShorts,
                            force = true,
                        )
                    }
                    val activeChip = selectedChip.value
                    if (activeChip != null && !activeChip.title.contains("Podcast", ignoreCase = true)) {
                        val gen = chipGeneration.incrementAndGet()
                        chipLanguageSections.value = emptyList()
                        viewModelScope.launch(Dispatchers.IO) {
                            loadMoodLanguageSections(
                                chipTitle = activeChip.title,
                                languageCodes = languages.ifEmpty { resolveDefaultLanguages() },
                                hideExplicit = context.dataStore.get(HideExplicitKey, false),
                                hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false),
                                hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false),
                                generation = gen,
                            )
                        }
                    }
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
        val selectedLangs = MusicLanguages.sanitize(settings[MusicLanguagesKey] ?: emptySet())
        val systemLocale = Locale.getDefault()
        val effectiveAppLocale =
            appLanguage
                ?.takeUnless { it == SYSTEM_DEFAULT }
                ?.let { Locale.forLanguageTag(it) }
                ?: systemLocale
        val prefersIndianRegion =
            effectiveAppLocale.country.equals("IN", ignoreCase = true) ||
                systemLocale.country.equals("IN", ignoreCase = true) ||
                selectedLangs.isEmpty() ||
                selectedLangs.any { MusicLanguages.getByCode(it) != null }

        YouTube.locale =
            YouTubeLocale(
                gl =
                    contentCountry?.takeIf { it != SYSTEM_DEFAULT }
                        ?: (if (prefersIndianRegion) "IN" else null)
                        ?: effectiveAppLocale.country.takeIf { it in CountryCodeToName }
                        ?: systemLocale.country.takeIf { it in CountryCodeToName }
                        ?: "IN",
                hl =
                    contentLanguage?.takeIf { it != SYSTEM_DEFAULT }
                        ?: effectiveAppLocale.toLanguageTag().takeIf { it in LanguageCodeToName }
                        ?: effectiveAppLocale.language.takeIf { it in LanguageCodeToName }
                        ?: "en",
            )
    }

    private fun prioritizeChips(
        chips: List<HomePage.Chip>?,
        genres: Set<String>,
    ): List<HomePage.Chip>? {
        if (chips.isNullOrEmpty() || genres.isEmpty()) return chips
        val (matching, others) = chips.partition { MusicGenres.matchesChipTitle(it.title, genres) }
        return matching + others
    }

    suspend fun loadRadioStationTracks(station: RadioStationSpec): List<SongItem> =
        HomePersonalization.fetchRadioStationTracks(context, station.query)

    suspend fun loadRadioQueue(station: RadioStationSpec): Queue? =
        discoverySectionsRepository.buildRadioQueue(context, station)

    private suspend fun loadDiscoveryBrowseSections(
        languages: Set<String>,
        genres: Set<String>,
        hideExplicit: Boolean,
        hideVideoSongs: Boolean,
        hideYoutubeShorts: Boolean,
        force: Boolean,
    ) {
        val generation = browseDiscoveryGeneration.incrementAndGet()
        cachedHideExplicit = hideExplicit
        cachedHideYoutubeShorts = hideYoutubeShorts
        val cleanLangs = MusicLanguages.sanitize(languages)
        val effectiveLangs = cleanLangs.ifEmpty { resolveDefaultLanguages() }
        cachedDefaultLanguages = effectiveLangs
        val cleanGenres = MusicGenres.sanitize(genres)
        val activeLangs =
            MusicLanguages.SUPPORTED.filter { it.code in effectiveLangs }
                .ifEmpty { MusicLanguages.SUPPORTED.take(2) }
                .take(3)
        val leadLang = activeLangs.first()
        val leadGenre = MusicGenres.SUPPORTED.firstOrNull { it.id in cleanGenres }

        // Publish personalized Radio & listening artists immediately (0ms wait)
        publishDiscoverySections()

        val cacheKey =
            "${activeLangs.joinToString(",") { it.code }}:${cleanGenres.sorted().joinToString(",")}:$hideExplicit:$hideVideoSongs:$hideYoutubeShorts"
        if (!force) {
            val bundle = discoveryBundleCache[cacheKey]
            val isFresh = bundle != null &&
                (System.currentTimeMillis() - bundle.fetchedAtMs) < TRENDING_REFRESH_INTERVAL_MS
            if (isFresh) {
                if (browseDiscoveryGeneration.get() != generation) return
                rawApiChartSongs = bundle.chartSongs
                rawApiTrendingSongs = bundle.apiTrendingSongs
                rawApiNewReleaseSongs = bundle.apiNewReleaseSongs
                rawApiChartCollections = bundle.apiChartCollections
                rawApiPlaylists = bundle.apiPlaylists
                rawApiPodcasts = bundle.apiPodcasts
                rawApiArtists = bundle.apiArtists
                rawApiAlbums = bundle.apiAlbums
                publishDiscoverySections()
                return
            }
        }

        val semaphore = Semaphore(6)

        suspend fun searchSongs(query: String, limit: Int): List<SongItem> =
            semaphore.withPermit {
                val res = withTimeoutOrNull(6_000L) {
                    YouTube.search(query, YouTube.SearchFilter.FILTER_SONG).getOrNull()
                }
                res?.items
                    .orEmpty()
                    .filterIsInstance<SongItem>()
                    .filter { !it.isEpisode }
                    .filterExplicit(hideExplicit)
                    .filterVideoSongs(hideVideoSongs)
                    .filterYoutubeShorts(hideYoutubeShorts)
                    .distinctBy { it.id }
                    .take(limit)
            }

        suspend fun searchPlaylists(
            query: String,
            filter: YouTube.SearchFilter,
            limit: Int,
        ): List<PlaylistItem> =
            semaphore.withPermit {
                val res = withTimeoutOrNull(6_000L) {
                    YouTube.search(query, filter).getOrNull()
                }
                res?.items
                    .orEmpty()
                    .filterIsInstance<PlaylistItem>()
                    .filterExplicit(hideExplicit)
                    .filterYoutubeShorts(hideYoutubeShorts)
                    .distinctBy { it.id }
                    .take(limit)
            }

        coroutineScope {
            // 1. Trending Now (live India Charts songs + multi-language & preferred-genre trending songs)
            launch(Dispatchers.IO) {
                val page = semaphore.withPermit {
                    withTimeoutOrNull(8_000L) { YouTube.getChartsPage().getOrNull() }
                }
                val pageSongs = HomePersonalization.extractTrendingChartSongs(
                    page = page,
                    hideExplicit = hideExplicit,
                    hideVideoSongs = hideVideoSongs,
                    hideYoutubeShorts = hideYoutubeShorts,
                )
                val indiaFallbackSongs = if (pageSongs.isEmpty()) {
                    searchSongs("India Top Trending Songs", 20)
                } else {
                    emptyList()
                }
                val finalChartSongs = (pageSongs + indiaFallbackSongs).distinctBy { it.id }
                val pagePlaylists = page?.sections
                    .orEmpty()
                    .flatMap { it.items }
                    .filterOutNulls()
                    .filterIsInstance<PlaylistItem>()
                    .filterExplicit(hideExplicit)
                    .filterYoutubeShorts(hideYoutubeShorts)
                    .distinctBy { it.id }
                if (browseDiscoveryGeneration.get() == generation) {
                    synchronized(this@HomeViewModel) {
                        rawApiChartSongs = finalChartSongs
                        trendingRepository.updateIndiaCharts(finalChartSongs, page?.continuation)
                        if (pagePlaylists.isNotEmpty()) {
                            rawApiChartCollections = (rawApiChartCollections + pagePlaylists).distinctBy { it.id }
                        }
                        lastTrendingRefreshMs = System.currentTimeMillis()
                        publishDiscoverySections()
                    }
                }
            }

            launch(Dispatchers.IO) {
                val activeGenres = MusicGenres.SUPPORTED.filter { it.id in cleanGenres }.take(2)
                val perLanguageLists = coroutineScope {
                    activeLangs.take(3).mapIndexed { index, lang ->
                        async(Dispatchers.IO) {
                            val genre = activeGenres.getOrNull(index % activeGenres.size.coerceAtLeast(1))
                            val query =
                                when {
                                    lang.code.equals("en", ignoreCase = true) && genre != null ->
                                        "Trending ${genre.queryKeyword} Hit Songs"
                                    lang.code.equals("en", ignoreCase = true) ->
                                        "India Top Trending Songs"
                                    genre != null ->
                                        "${lang.name} ${genre.queryKeyword} Trending Songs"
                                    else ->
                                        "${lang.name} Trending Songs"
                                }
                            val primary = searchSongs(query, 14)
                            if (primary.isNotEmpty() || genre == null) {
                                primary
                            } else {
                                val fallbackQ =
                                    if (lang.code.equals("en", ignoreCase = true)) {
                                        "India Top Trending Songs"
                                    } else {
                                        "${lang.name} Trending Songs"
                                    }
                                searchSongs(fallbackQ, 14)
                            }
                        }
                    }.map { it.await() }
                }
                val apiTrending = HomePersonalization.interleaveSongs(perLanguageLists)
                    .distinctBy { it.id }
                    .take(24)
                if (browseDiscoveryGeneration.get() == generation && apiTrending.isNotEmpty()) {
                    synchronized(this@HomeViewModel) {
                        rawApiTrendingSongs = apiTrending
                        lastTrendingRefreshMs = System.currentTimeMillis()
                        publishDiscoverySections()
                    }
                }
            }

            // 2. New Releases (Songs) - individual newly released tracks sorted strictly newest first
            launch(Dispatchers.IO) {
                val activeGenres = MusicGenres.SUPPORTED.filter { it.id in cleanGenres }.take(2)
                val fetchResult = newReleasesRepository.fetchNewReleases(
                    targetLanguages = activeLangs.take(3),
                    activeGenres = activeGenres,
                    includeOfficialHub = true,
                    hideExplicit = hideExplicit,
                    hideVideoSongs = hideVideoSongs,
                    hideYoutubeShorts = hideYoutubeShorts,
                    referenceDate = LocalDate.now(),
                    maxToInspect = 32,
                )
                if (browseDiscoveryGeneration.get() == generation && fetchResult.enrichedCandidates.isNotEmpty()) {
                    synchronized(this@HomeViewModel) {
                        rawApiNewReleaseSongs = fetchResult.enrichedCandidates
                        rawNewReleaseContinuations = fetchResult.continuations
                        lastNewReleasesRefreshMs = System.currentTimeMillis()
                        publishDiscoverySections()
                    }
                }
            }

            // 3. Top Charts (Top Music Charts: India chart collections & language-wise charts)
            launch(Dispatchers.IO) {
                val collected = mutableListOf<PlaylistItem>()
                coroutineScope {
                    val hubJob = async(Dispatchers.IO) {
                        discoverySectionsRepository.fetchIndiaChartsHub(force = force).chartPlaylists
                    }
                    val langCharts = activeLangs.take(2).map { lang ->
                        async(Dispatchers.IO) {
                            searchPlaylists("${lang.name} Top 50 Chart", YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST, 4)
                        }
                    }
                    val mostStreamed = async(Dispatchers.IO) {
                        searchPlaylists("Most Streamed ${leadLang.name} Songs Playlist", YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST, 4)
                    }
                    val hubCharts = hubJob.await()
                    val matchingLangHub = hubCharts.filter { pl ->
                        val lower = pl.title.lowercase(Locale.ENGLISH)
                        activeLangs.any { lower.contains(it.name.lowercase(Locale.ENGLISH)) }
                    }
                    val indiaHub = hubCharts.filter { pl ->
                        pl.title.lowercase(Locale.ENGLISH).contains("india")
                    }
                    collected.addAll(matchingLangHub)
                    collected.addAll(indiaHub)
                    langCharts.forEach { collected.addAll(it.await()) }
                    collected.addAll(mostStreamed.await())
                    collected.addAll(hubCharts)
                }
                val fetchedCharts = collected.distinctBy { it.id }.take(20)
                if (browseDiscoveryGeneration.get() == generation && fetchedCharts.isNotEmpty()) {
                    synchronized(this@HomeViewModel) {
                        rawApiChartCollections = (fetchedCharts + rawApiChartCollections).distinctBy { it.id }
                        publishDiscoverySections()
                    }
                }
            }

            // 4. Top Playlists - personalized playlists per language & genre
            launch(Dispatchers.IO) {
                val playlistsPage = discoverySectionsRepository.fetchTopPlaylists(
                    langs = activeLangs,
                    genres = cleanGenres,
                    excludeChartIds = (rawApiChartCollections + rawBrowseChartCollections).mapTo(HashSet()) { it.id },
                    hideExplicit = hideExplicit,
                    hideYoutubeShorts = hideYoutubeShorts,
                    limit = 24,
                )
                if (browseDiscoveryGeneration.get() == generation && playlistsPage.items.isNotEmpty()) {
                    synchronized(this@HomeViewModel) {
                        rawApiPlaylists = playlistsPage.items
                        publishDiscoverySections()
                    }
                }
            }

            // 5. Trending Podcasts - popular podcast shows & episodes in India / selected languages
            launch(Dispatchers.IO) {
                if (YouTube.cookie != null && savedPodcastShows.value.isEmpty()) {
                    YouTube.savedPodcastShows().onSuccess { shows ->
                        savedPodcastShows.value = shows.filterOutNulls()
                    }
                }
                val podcastsPage = discoverySectionsRepository.fetchTrendingPodcasts(
                    langs = activeLangs,
                    hideExplicit = hideExplicit,
                    hideVideoSongs = hideVideoSongs,
                    hideYoutubeShorts = hideYoutubeShorts,
                )
                if (browseDiscoveryGeneration.get() == generation && podcastsPage.items.isNotEmpty()) {
                    synchronized(this@HomeViewModel) {
                        rawApiPodcasts = podcastsPage.items.take(20)
                        publishDiscoverySections()
                    }
                }
            }

            // 6. Top Artists - popular artists matching selected Indian languages & India charts
            launch(Dispatchers.IO) {
                val artistsPage = discoverySectionsRepository.fetchTopArtists(
                    langs = activeLangs,
                    preferredArtists = emptyList(),
                    includeIndiaChartArtists = true,
                    hideExplicit = hideExplicit,
                    limit = 20,
                )
                if (browseDiscoveryGeneration.get() == generation && artistsPage.items.isNotEmpty()) {
                    synchronized(this@HomeViewModel) {
                        rawApiArtists = artistsPage.items
                        publishDiscoverySections()
                    }
                }
            }

            // 7. Radio - enrich personalized & regional stations with YouTube Music seed artwork
            launch(Dispatchers.IO) {
                val baseStations = HomePersonalization.buildRadioStations(
                    selectedLanguages = effectiveLangs,
                    selectedGenres = cleanGenres,
                    favoriteArtistNames = rawPreferredArtists.map { it.title },
                )
                val enriched = discoverySectionsRepository.enrichRadioStationsWithArtwork(
                    stations = baseStations,
                    activeLangs = activeLangs,
                )
                if (browseDiscoveryGeneration.get() == generation && enriched.isNotEmpty()) {
                    synchronized(this@HomeViewModel) {
                        rawEnrichedRadioStations = enriched.associateBy { it.id }
                        publishDiscoverySections()
                    }
                }
            }

            // 8. Top Albums - popular albums matching selected Indian languages & genres
            launch(Dispatchers.IO) {
                val collected = mutableListOf<AlbumItem>()
                coroutineScope {
                    val langAlbums = activeLangs.take(2).map { lang ->
                        async(Dispatchers.IO) {
                            semaphore.withPermit {
                                val res = withTimeoutOrNull(6_000L) {
                                    YouTube.search("${lang.name} Top Albums", YouTube.SearchFilter.FILTER_ALBUM).getOrNull()
                                }
                                res?.items
                                    .orEmpty()
                                    .filterIsInstance<AlbumItem>()
                                    .filterExplicit(hideExplicit)
                                    .filterYoutubeShorts(hideYoutubeShorts)
                            }
                        }
                    }
                    val genreAlbums = leadGenre?.let { genre ->
                        async(Dispatchers.IO) {
                            semaphore.withPermit {
                                val res = withTimeoutOrNull(6_000L) {
                                    YouTube.search("${leadLang.name} ${genre.queryKeyword} Albums", YouTube.SearchFilter.FILTER_ALBUM).getOrNull()
                                }
                                res?.items
                                    .orEmpty()
                                    .filterIsInstance<AlbumItem>()
                                    .filterExplicit(hideExplicit)
                                    .filterYoutubeShorts(hideYoutubeShorts)
                            }
                        }
                    }
                    genreAlbums?.let { collected.addAll(it.await()) }
                    langAlbums.forEach { collected.addAll(it.await()) }
                }
                val apiAlbums = collected.distinctBy { it.id }.take(20)
                if (browseDiscoveryGeneration.get() == generation && apiAlbums.isNotEmpty()) {
                    rawApiAlbums = apiAlbums
                    publishDiscoverySections()
                }
            }
            // 9. Top Genres & Moods - YouTube Music Moods & Genres catalog + localized playlists
            launch(Dispatchers.IO) {
                loadTopGenresAndMoodsCatalog(
                    activeLangs = activeLangs,
                    cleanGenres = cleanGenres,
                    hideExplicit = hideExplicit,
                    hideYoutubeShorts = hideYoutubeShorts,
                    force = force,
                    generation = generation,
                )
            }
        }

        if (browseDiscoveryGeneration.get() == generation) {
            val nowMs = System.currentTimeMillis()
            lastTrendingRefreshMs = nowMs
            lastNewReleasesRefreshMs = nowMs
            discoveryBundleCache[cacheKey] = HomeDiscoveryBundle(
                chartSongs = rawApiChartSongs,
                apiTrendingSongs = rawApiTrendingSongs,
                apiNewReleaseSongs = rawApiNewReleaseSongs,
                apiChartCollections = rawApiChartCollections,
                apiPlaylists = rawApiPlaylists,
                apiPodcasts = rawApiPodcasts,
                apiArtists = rawApiArtists,
                apiAlbums = rawApiAlbums,
                fetchedAtMs = nowMs,
            )
            publishDiscoverySections()
        }
    }

    private fun moodPlaylistCachePrefix(
        langs: List<com.gungun.music.models.MusicLanguage>,
        hideExplicit: Boolean,
        hideYoutubeShorts: Boolean,
    ): String =
        "${langs.joinToString(",") { it.code }}:$hideExplicit:$hideYoutubeShorts"

    private suspend fun loadTopGenresAndMoodsCatalog(
        activeLangs: List<com.gungun.music.models.MusicLanguage>,
        cleanGenres: Set<String>,
        hideExplicit: Boolean,
        hideYoutubeShorts: Boolean,
        force: Boolean,
        generation: Long,
    ) {
        val semaphore = Semaphore(4)
        val catalogKey = "${YouTube.locale.gl}:${YouTube.locale.hl}"
        if (force || moodCatalogCache[catalogKey].isNullOrEmpty()) {
            coroutineScope {
                val catalogJob = async(Dispatchers.IO) {
                    semaphore.withPermit {
                        withTimeoutOrNull(8_000L) { YouTube.moodAndGenres().getOrNull() }
                    }
                }
                val exploreJob = if (force || rawExploreMoods.isNullOrEmpty()) {
                    async(Dispatchers.IO) {
                        semaphore.withPermit {
                            withTimeoutOrNull(8_000L) { YouTube.explore().getOrNull() }
                        }
                    }
                } else {
                    null
                }
                val catalog = catalogJob.await()
                if (!catalog.isNullOrEmpty() && browseDiscoveryGeneration.get() == generation) {
                    rawCatalogMoodCategories = catalog
                    moodCatalogCache[catalogKey] = catalog
                }
                val explore = exploreJob?.await()
                if (explore != null && browseDiscoveryGeneration.get() == generation) {
                    val moods = explore.moodAndGenres.filterOutNulls()
                    rawExploreMoods = moods
                    explorePage.value = explore.copy(
                        newReleaseAlbums = explore.newReleaseAlbums.filterOutNulls().filterExplicit(hideExplicit),
                        moodAndGenres = HomePersonalization.personalizeMoodItems(
                            items = moods,
                            selectedLanguages = selectedMusicLanguages.value,
                            selectedGenres = cleanGenres,
                        ),
                    )
                }
            }
            if (browseDiscoveryGeneration.get() == generation) {
                publishDiscoverySections()
            }
        } else {
            rawCatalogMoodCategories = moodCatalogCache[catalogKey].orEmpty()
            publishDiscoverySections()
        }

        if (browseDiscoveryGeneration.get() != generation) return
        val cardsToEnrich = homeGenreMoodCards.value.take(14)
        val prefix = moodPlaylistCachePrefix(activeLangs, hideExplicit, hideYoutubeShorts)

        suspend fun enrichBatch(batch: List<Pair<Int, HomeGenreMoodCard>>) {
            coroutineScope {
                batch.map { (index, card) ->
                    launch(Dispatchers.IO) {
                        if (browseDiscoveryGeneration.get() != generation) return@launch
                        val cacheKey = "${card.id}|$prefix"
                        if (!force && !genreMoodPlaylistsCache[cacheKey].isNullOrEmpty()) {
                            return@launch
                        }

                        val targetLang =
                            card.targetLanguageCode?.let { MusicLanguages.getByCode(it) }
                                ?: activeLangs[index % activeLangs.size]

                        val fetched = semaphore.withPermit {
                            coroutineScope {
                                val browseDeferred = card.browseEndpoint?.let { endpoint ->
                                    async(Dispatchers.IO) {
                                        val browse = withTimeoutOrNull(8_000L) {
                                            YouTube.browse(endpoint.browseId, endpoint.params).getOrNull()
                                        }
                                        val allBrowseItems = browse?.items
                                            .orEmpty()
                                            .flatMap { it.items }
                                            .filterExplicit(hideExplicit)
                                            .filterYoutubeShorts(hideYoutubeShorts)
                                        allBrowseItems.filterIsInstance<PlaylistItem>()
                                    }
                                }
                                val localizedDeferred = async(Dispatchers.IO) {
                                    val community = withTimeoutOrNull(7_000L) {
                                        YouTube.search(
                                            "${targetLang.name} ${card.queryKeyword} Playlist",
                                            YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST,
                                        ).getOrNull()
                                    }?.items
                                        .orEmpty()
                                        .filterIsInstance<PlaylistItem>()
                                        .filterExplicit(hideExplicit)
                                        .filterYoutubeShorts(hideYoutubeShorts)
                                    if (community.isNotEmpty()) {
                                        community
                                    } else {
                                        val featured = withTimeoutOrNull(6_000L) {
                                            YouTube.search(
                                                "${targetLang.name} ${card.queryKeyword}",
                                                YouTube.SearchFilter.FILTER_FEATURED_PLAYLIST,
                                            ).getOrNull()
                                        }?.items
                                            .orEmpty()
                                            .filterIsInstance<PlaylistItem>()
                                            .filterExplicit(hideExplicit)
                                            .filterYoutubeShorts(hideYoutubeShorts)
                                        if (featured.isNotEmpty()) {
                                            featured
                                        } else {
                                            val summaryItems = withTimeoutOrNull(6_000L) {
                                                YouTube.searchSummary("${targetLang.name} ${card.queryKeyword}").getOrNull()
                                            }?.summaries
                                                .orEmpty()
                                                .flatMap { it.items }
                                                .filterExplicit(hideExplicit)
                                                .filterYoutubeShorts(hideYoutubeShorts)
                                            summaryItems.filterIsInstance<PlaylistItem>()
                                        }
                                    }
                                }

                                val localized = localizedDeferred.await()
                                val fromBrowse = browseDeferred?.await().orEmpty()
                                (localized + fromBrowse)
                                    .filter { !it.thumbnail.isNullOrBlank() }
                                    .distinctBy { it.id }
                                    .take(10)
                            }
                        }

                        if (fetched.isNotEmpty() && browseDiscoveryGeneration.get() == generation) {
                            genreMoodPlaylistsCache[cacheKey] = fetched
                            publishDiscoverySections()
                        }
                    }
                }
            }
        }

        // Enrich first 5 visible cards first so artwork appears rapidly without rate throttling
        val indexed = cardsToEnrich.mapIndexed { idx, card -> idx to card }
        enrichBatch(indexed.take(5))
        if (browseDiscoveryGeneration.get() == generation) {
            enrichBatch(indexed.drop(5))
        }
    }

    private suspend fun loadExplorePage(hideExplicit: Boolean) {
        YouTube.explore().onSuccess { page ->
            val rawMoods = page.moodAndGenres.filterOutNulls()
            rawExploreMoods = rawMoods
            explorePage.value = page.copy(
                newReleaseAlbums = page.newReleaseAlbums.filterOutNulls().filterExplicit(hideExplicit),
                moodAndGenres = HomePersonalization.personalizeMoodItems(
                    items = rawMoods,
                    selectedLanguages = selectedMusicLanguages.value,
                    selectedGenres = selectedMusicGenres.value,
                ),
            )
            publishDiscoverySections()
        }.onFailure { reportException(it) }
    }

    @Synchronized
    private fun publishDiscoverySections() {
        val cleanLangs = MusicLanguages.sanitize(selectedMusicLanguages.value)
        val hasExplicitLanguages = cleanLangs.isNotEmpty()
        val effectiveLangs = cleanLangs.ifEmpty { cachedDefaultLanguages }
        val cleanGenres = MusicGenres.sanitize(selectedMusicGenres.value)

        val mergedTrendingLangSongs = (rawApiTrendingSongs + rawBrowseTrendingSongs)
        val hasIndianRegionalLangs = cleanLangs.any { !it.equals("en", ignoreCase = true) }
        val selectedTrending = HomePersonalization.selectTrendingSongs(
            hasExplicitLanguages = hasIndianRegionalLangs,
            languageSongs = if (hasIndianRegionalLangs) mergedTrendingLangSongs else rawApiChartSongs,
            chartSongs = if (hasIndianRegionalLangs) rawApiChartSongs else mergedTrendingLangSongs,
            limit = 20,
            includeIndiaChartsFallback = true,
        )
        val repoKey =
            "${cleanLangs.sorted().joinToString(",")}:${cleanGenres.sorted().joinToString(",")}"
        trendingSongs.value = selectedTrending
        if (selectedTrending.isNotEmpty()) {
            trendingRepository.updatePersonalized(repoKey, selectedTrending)
        }

        val trendingIds = selectedTrending.mapTo(HashSet()) { it.id }
        val trendingKeys = selectedTrending.mapTo(HashSet()) {
            HomePersonalization.normalizedTrackKey(it.title, it.artists.firstOrNull()?.name)
        }
        val combinedNewReleaseCandidates = (rawApiNewReleaseSongs + rawBrowseNewReleaseSongs)
            .distinctBy { it.id }
        val selectedNewReleases = HomePersonalization.selectVerifiedNewReleaseSongs(
            candidates = combinedNewReleaseCandidates,
            excludeSongIds = trendingIds,
            excludeTrackKeys = trendingKeys,
            preferredGenres = cleanGenres,
            limit = 20,
        )
        newReleaseSongs.value = selectedNewReleases
        val repositoryNewReleases = HomePersonalization.selectVerifiedNewReleaseSongs(
            candidates = combinedNewReleaseCandidates,
            preferredGenres = cleanGenres,
            limit = 40,
        )
        if (repositoryNewReleases.isNotEmpty()) {
            newReleasesRepository.updatePersonalized(
                key = repoKey,
                songs = repositoryNewReleases,
                continuations = rawNewReleaseContinuations,
            )
        }

        val (charts, playlists) = HomePersonalization.separateChartsAndPlaylists(
            chartCollections = rawApiChartCollections + rawBrowseChartCollections,
            playlistCollections = rawApiPlaylists + rawBrowsePlaylists,
            limit = 18,
        )
        topChartCollections.value = charts
        topPlaylists.value = playlists
        discoverySectionsRepository.recordHomeChartIds(charts)
        if (playlists.isNotEmpty()) {
            discoverySectionsRepository.updatePlaylistsSnapshot(
                repoKey,
                DiscoverySectionsRepository.PagedResult(playlists),
            )
        }

        val excludedCollectionIds = charts.mapTo(HashSet()) { it.id } + playlists.map { it.id }
        val seenPodcastIds = HashSet<String>(excludedCollectionIds)
        val seenPodcastTitles = HashSet<String>()
        val cleanPodcasts = (savedPodcastShows.value + rawApiPodcasts).filter { item ->
            if (item !is PodcastItem && item !is EpisodeItem) return@filter false
            val titleKey = item.title.trim().lowercase()
            seenPodcastIds.add(item.id) && (titleKey.isEmpty() || seenPodcastTitles.add(titleKey))
        }.take(18)
        homePodcastShows.value = cleanPodcasts
        if (cleanPodcasts.isNotEmpty()) {
            discoverySectionsRepository.updatePodcastsSnapshot(
                repoKey,
                DiscoverySectionsRepository.PagedResult(cleanPodcasts),
            )
        }

        val seenArtistIds = HashSet<String>()
        val seenArtistNames = HashSet<String>()
        val cleanArtists = (rawPreferredArtists + rawBrowseArtists + rawApiArtists).filter { artist ->
            val nameKey = artist.title.trim().lowercase()
            seenArtistIds.add(artist.id) && (nameKey.isEmpty() || seenArtistNames.add(nameKey))
        }.take(18)
        homeTopArtists.value = cleanArtists
        if (cleanArtists.isNotEmpty()) {
            discoverySectionsRepository.updateArtistsSnapshot(
                repoKey,
                DiscoverySectionsRepository.PagedResult(cleanArtists),
            )
        }

        val builtStations = HomePersonalization.buildRadioStations(
            selectedLanguages = effectiveLangs,
            selectedGenres = cleanGenres,
            favoriteArtistNames = rawPreferredArtists.map { it.title },
        ).map { spec ->
            rawEnrichedRadioStations[spec.id]?.let { enriched ->
                spec.copy(
                    thumbnailUrl = enriched.thumbnailUrl,
                    seedVideoId = enriched.seedVideoId,
                )
            } ?: spec
        }
        homeRadioStations.value = builtStations
        if (builtStations.any { !it.thumbnailUrl.isNullOrBlank() }) {
            discoverySectionsRepository.updateRadioSnapshot(repoKey, builtStations)
        }

        val fallbackExploreAlbums =
            if (!hasExplicitLanguages || (rawBrowseAlbums.isEmpty() && rawApiAlbums.isEmpty())) {
                explorePage.value?.newReleaseAlbums.orEmpty()
            } else {
                emptyList()
            }
        homeTopAlbums.value = HomePersonalization.selectTopAlbums(
            primaryAlbums = rawBrowseAlbums + rawApiAlbums,
            fallbackAlbums = fallbackExploreAlbums,
            limit = 18,
        )

        val exploreMoods = rawExploreMoods.orEmpty()
        if (exploreMoods.isNotEmpty()) {
            homeMoodsAndGenres.value = HomePersonalization.personalizeMoodItems(
                items = exploreMoods,
                selectedLanguages = effectiveLangs,
                selectedGenres = cleanGenres,
            ).take(16)
        }

        val activeLangs =
            MusicLanguages.SUPPORTED.filter { it.code in effectiveLangs }
                .ifEmpty { MusicLanguages.SUPPORTED.take(2) }
                .take(3)
        val prefix = moodPlaylistCachePrefix(
            langs = activeLangs,
            hideExplicit = cachedHideExplicit,
            hideYoutubeShorts = cachedHideYoutubeShorts,
        )
        val playlistMap = HashMap<String, List<PlaylistItem>>()
        for ((cacheKey, list) in genreMoodPlaylistsCache) {
            if (cacheKey.endsWith("|$prefix")) {
                playlistMap[cacheKey.substringBefore('|')] = list
            }
        }
        val builtCards = HomePersonalization.buildTopGenreMoodCards(
            catalogCategories = rawCatalogMoodCategories,
            exploreItems = exploreMoods,
            selectedLanguages = cleanLangs,
            defaultLanguages = cachedDefaultLanguages,
            selectedGenres = cleanGenres,
            playlistsByCardId = playlistMap,
            limit = 16,
        )
        homeGenreMoodCards.value = builtCards
        if (builtCards.isNotEmpty()) {
            discoverySectionsRepository.updateGenreMoodCardsSnapshot(repoKey, builtCards)
        }
    }

    fun updateSelectedMusicLanguages(languages: Set<String>) {
        val sanitized = MusicLanguages.sanitize(languages)
        languageFeedCache.clear()
        languageBrowseCache.clear()
        genreFeedCache.clear()
        chipLanguageCache.clear()
        discoveryBundleCache.clear()
        trendingRepository.clear()
        newReleasesRepository.clear()
        discoverySectionsRepository.clear()
        moodCatalogCache.clear()
        genreMoodPlaylistsCache.clear()
        lastLoadedLanguageSet = null
        lastLoadedGenreKey = null
        viewModelScope.launch(Dispatchers.IO) {
            context.safeDataStoreEdit {
                it[MusicLanguagesKey] = sanitized
            }
        }
    }

    private suspend fun reloadGenreFeeds(
        languages: Set<String>,
        genres: Set<String>,
        force: Boolean = false,
    ) {
        val cleanGenres = MusicGenres.sanitize(genres)
        if (cleanGenres.isEmpty()) {
            genreFeedJob?.cancel()
            lastLoadedGenreKey = null
            genreFeedSections.value = emptyList()
            return
        }

        val cleanLanguages = MusicLanguages.sanitize(languages).ifEmpty { resolveDefaultLanguages() }
        val langEntries = MusicLanguages.SUPPORTED.filter { it.code in cleanLanguages }.take(2)
        val genreEntries = MusicGenres.SUPPORTED.filter { it.id in cleanGenres }.take(2)
        if (langEntries.isEmpty() || genreEntries.isEmpty()) {
            genreFeedSections.value = emptyList()
            return
        }

        val key = "${langEntries.joinToString(",") { it.code }}|${genreEntries.joinToString(",") { it.id }}"
        if (!force && key == lastLoadedGenreKey && (genreFeedJob?.isActive == true || genreFeedSections.value.isNotEmpty())) {
            return
        }

        lastLoadedGenreKey = key
        genreFeedJob?.cancel()
        val generation = genreFeedGeneration.incrementAndGet()
        if (force) {
            genreFeedSections.value = emptyList()
        }

        // Pair each preferred genre with a selected language (max 2 requests) to avoid search rate limits.
        val specs = genreEntries.mapIndexed { idx, genre ->
            val lang = langEntries[idx % langEntries.size]
            lang to genre
        }

        genreFeedJob = viewModelScope.launch(Dispatchers.IO) {
            val hideExplicit = context.dataStore.get(HideExplicitKey, false)
            val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
            val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)
            val semaphore = Semaphore(2)
            val built = ConcurrentHashMap<Int, List<HomePage.Section>>()

            fun publish() {
                if (genreFeedGeneration.get() != generation) return
                val ordered = specs.indices.flatMap { built[it].orEmpty() }
                val dedupedGenres = HomePersonalization.deduplicateSections(
                    sections = ordered,
                    excludeIds = recentlyPlayed.value.map { it.id }.toSet(),
                )
                genreFeedSections.value = dedupedGenres
                val currentLangSections = languageFeedSections.value
                if (currentLangSections.isNotEmpty() && dedupedGenres.isNotEmpty()) {
                    val genreIds = dedupedGenres.flatMap { section -> section.items.map { it.id } }.toSet()
                    languageFeedSections.value = HomePersonalization.deduplicateSections(
                        sections = currentLangSections,
                        excludeIds = recentlyPlayed.value.map { it.id }.toSet() + genreIds,
                    )
                }
            }

            coroutineScope {
                specs.mapIndexed { idx, (lang, genre) ->
                    launch(Dispatchers.IO) {
                        semaphore.withPermit {
                            if (genreFeedGeneration.get() != generation) return@withPermit
                            val cacheKey = "${lang.code}:${genre.id}"
                            val cached = if (!force) genreFeedCache[cacheKey] else null
                            if (!cached.isNullOrEmpty()) {
                                built[idx] = cached
                                publish()
                                return@withPermit
                            }

                            val query = "${lang.name} ${genre.queryKeyword} Songs"
                            val summary = withTimeoutOrNull(8_000L) {
                                YouTube.searchSummary(query).getOrNull()
                            } ?: return@withPermit

                            val items = summary.summaries
                                .flatMap { it.items }
                                .filterOutNulls()
                                .filterExplicit(hideExplicit)
                                .filterVideoSongs(hideVideoSongs)
                                .filterYoutubeShorts(hideYoutubeShorts)
                                .distinctBy { it.id }
                                .take(15)

                            if (items.isNotEmpty() && genreFeedGeneration.get() == generation) {
                                val sections = listOf(
                                    HomePage.Section(
                                        title = genre.label,
                                        label = lang.name,
                                        thumbnail = null,
                                        endpoint = null,
                                        items = items,
                                    ),
                                )
                                genreFeedCache[cacheKey] = sections
                                built[idx] = sections
                                publish()
                            }
                        }
                    }
                }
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
                    val (langTrendingShelves, nonTrendingShelves) = ordered.partition { section ->
                        val t = section.title.lowercase()
                        t.contains("trending") || t.contains("chart") || t.contains("top songs") ||
                            t.contains("hotlist") || t.contains("viral") || t.contains("top tracks")
                    }
                    val prioritized = HomePersonalization.prioritizeSections(
                        sections = nonTrendingShelves,
                        selectedGenres = selectedMusicGenres.value,
                    )
                    val browseTrendingSongs = langTrendingShelves
                        .flatMap { it.items }
                        .filterIsInstance<SongItem>()
                        .distinctBy { it.id }
                    rawBrowseTrendingSongs = browseTrendingSongs.ifEmpty {
                        prioritized
                            .flatMap { shelf -> shelf.items.filterIsInstance<SongItem>().take(4) }
                            .distinctBy { it.id }
                            .take(16)
                    }
                    val browseNewReleaseSections = ordered.filter { section ->
                        val t = section.title.lowercase()
                        t.contains("new") || t.contains("latest") || t.contains("fresh") || t.contains("release")
                    }
                    val browseNewReleaseDirect = browseNewReleaseSections
                        .flatMap { it.items }
                        .filterIsInstance<SongItem>()
                        .distinctBy { it.id }
                    val browseNewReleaseAlbums = browseNewReleaseSections
                        .flatMap { it.items }
                        .filterIsInstance<AlbumItem>()
                        .distinctBy { it.browseId }
                    rawBrowseNewReleaseSongs = browseNewReleaseDirect
                    if (browseNewReleaseDirect.isNotEmpty() || browseNewReleaseAlbums.isNotEmpty()) {
                        viewModelScope.launch(Dispatchers.IO) {
                            val unpackedBrowseSongs = newReleasesRepository.unpackSingleReleaseTracks(
                                albums = browseNewReleaseAlbums,
                                hideExplicit = hideExplicit,
                                hideVideoSongs = hideVideoSongs,
                                hideYoutubeShorts = hideYoutubeShorts,
                                maxAlbums = 4,
                            )
                            val enrichedBrowseSongs = newReleasesRepository.enrichWithReleaseDates(
                                candidates = (browseNewReleaseDirect + unpackedBrowseSongs).distinctBy { it.id },
                                maxToInspect = 24,
                            )
                            if (languageFeedGeneration.get() == generation && enrichedBrowseSongs.isNotEmpty()) {
                                synchronized(this@HomeViewModel) {
                                    rawBrowseNewReleaseSongs = enrichedBrowseSongs
                                    publishDiscoverySections()
                                }
                            }
                        }
                    }
                    rawBrowseChartCollections = langTrendingShelves
                        .flatMap { it.items }
                        .filterIsInstance<PlaylistItem>()
                        .distinctBy { it.id }
                    rawBrowsePlaylists = prioritized
                        .flatMap { it.items }
                        .filterIsInstance<PlaylistItem>()
                        .distinctBy { it.id }
                    rawBrowseArtists = ordered
                        .flatMap { it.items }
                        .filterIsInstance<ArtistItem>()
                        .distinctBy { it.id }
                    rawBrowseAlbums = ordered
                        .flatMap { it.items }
                        .filterIsInstance<AlbumItem>()
                        .distinctBy { it.id }

                    publishDiscoverySections()
                    val excludeIds =
                        recentlyPlayed.value.map { it.id }.toSet() +
                            genreFeedSections.value.flatMap { section -> section.items.map { it.id } } +
                            trendingSongs.value.map { it.id } +
                            newReleaseSongs.value.map { it.id } +
                            topChartCollections.value.map { it.id } +
                            topPlaylists.value.map { it.id } +
                            homePodcastShows.value.map { it.id }
                    languageFeedSections.value = HomePersonalization.deduplicateSections(
                        sections = prioritized,
                        excludeIds = excludeIds,
                    )
                }

                coroutineScope {
                    selectedEntries.mapIndexed { langIndex, lang ->
                        launch(Dispatchers.IO) {
                            semaphore.withPermit {
                                if (languageFeedGeneration.get() != generation) return@withPermit

                                val code = lang.code.lowercase()
                                val browseParams = MusicLanguages.BROWSE_PARAMS[code]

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

    fun refreshTrendingIfStale() {
        if (!isHomeDataLoaded || isRefreshing.value) return
        val nowMs = System.currentTimeMillis()
        val trendingAgeMs = nowMs - lastTrendingRefreshMs
        val newReleasesAgeMs = nowMs - lastNewReleasesRefreshMs
        val trendingFresh = lastTrendingRefreshMs > 0L && trendingAgeMs < TRENDING_REFRESH_INTERVAL_MS
        val newReleasesFresh = lastNewReleasesRefreshMs > 0L && newReleasesAgeMs < TRENDING_REFRESH_INTERVAL_MS
        if (trendingFresh && newReleasesFresh) return
        if (browseDiscoveryJob?.isActive == true) return
        viewModelScope.launch(Dispatchers.IO) {
            syncYouTubeLocaleFromPrefs()
            val prefs = context.dataStore.data.first()
            val hideExplicit = prefs[HideExplicitKey] ?: false
            val hideVideoSongs = prefs[HideVideoSongsKey] ?: false
            val hideYoutubeShorts = prefs[HideYoutubeShortsKey] ?: false
            val languages = MusicLanguages.sanitize(prefs[MusicLanguagesKey] ?: emptySet())
            val genres = MusicGenres.sanitize(prefs[MusicGenresKey] ?: emptySet())
            discoveryBundleCache.clear()
            browseDiscoveryJob?.cancel()
            browseDiscoveryJob = viewModelScope.launch(Dispatchers.IO) {
                loadDiscoveryBrowseSections(
                    languages = languages,
                    genres = genres,
                    hideExplicit = hideExplicit,
                    hideVideoSongs = hideVideoSongs,
                    hideYoutubeShorts = hideYoutubeShorts,
                    force = true,
                )
            }
        }
    }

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
