/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.viewmodels

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gungun.innertube.YouTube
import com.gungun.innertube.models.AlbumItem
import com.gungun.innertube.models.ArtistItem
import com.gungun.innertube.models.EpisodeItem
import com.gungun.innertube.models.PlaylistItem
import com.gungun.innertube.models.PodcastItem
import com.gungun.innertube.models.SongItem
import com.gungun.innertube.models.YTItem
import com.gungun.innertube.models.filterExplicit
import com.gungun.innertube.models.filterVideoSongs
import com.gungun.innertube.models.filterYoutubeShorts
import com.gungun.music.constants.ContentCountryKey
import com.gungun.music.constants.HideExplicitKey
import com.gungun.music.constants.HideVideoSongsKey
import com.gungun.music.constants.HideYoutubeShortsKey
import com.gungun.music.constants.MusicGenresKey
import com.gungun.music.constants.MusicLanguagesKey
import com.gungun.music.constants.SYSTEM_DEFAULT
import com.gungun.music.db.MusicDatabase
import com.gungun.music.models.DiscoverySectionsRepository
import com.gungun.music.models.DiscoverySectionsRepository.PageContinuation
import com.gungun.music.models.DiscoverySectionsRepository.PagedResult
import com.gungun.music.models.HomePersonalization
import com.gungun.music.models.MusicGenres
import com.gungun.music.models.MusicLanguage
import com.gungun.music.models.MusicLanguages
import com.gungun.music.models.RadioCategory
import com.gungun.music.models.RadioStationSpec
import com.gungun.music.playback.queues.Queue
import com.gungun.music.utils.dataStore
import com.gungun.music.utils.reportException
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDateTime
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@HiltViewModel
class DiscoverCategoryViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle,
    private val database: MusicDatabase,
    private val discoverySectionsRepository: DiscoverySectionsRepository,
) : ViewModel() {

    enum class SortMode { RECOMMENDED, AZ }
    enum class PodcastFilter { ALL, SHOWS, EPISODES }
    enum class RadioFilter { ALL, REGIONAL, GENRE, ARTIST }

    val category: String = savedStateHandle.get<String>("category").orEmpty().lowercase()

    private val _selectedLanguageCode = MutableStateFlow<String?>(null)
    val selectedLanguageCode = _selectedLanguageCode.asStateFlow()

    private val _userLanguages = MutableStateFlow<Set<String>>(emptySet())
    val userLanguages = _userLanguages.asStateFlow()

    private val _userGenres = MutableStateFlow<Set<String>>(emptySet())
    val userGenres = _userGenres.asStateFlow()

    private val _sortMode = MutableStateFlow(SortMode.RECOMMENDED)
    val sortMode = _sortMode.asStateFlow()

    private val _podcastFilter = MutableStateFlow(PodcastFilter.ALL)
    val podcastFilter = _podcastFilter.asStateFlow()

    private val _radioFilter = MutableStateFlow(RadioFilter.ALL)
    val radioFilter = _radioFilter.asStateFlow()

    private val _selectedGenreId = MutableStateFlow<String?>(null)
    val selectedGenreId = _selectedGenreId.asStateFlow()

    private val _rawItems = MutableStateFlow<List<YTItem>>(emptyList())
    private val _rawRadioStations = MutableStateFlow<List<RadioStationSpec>>(emptyList())

    val items: StateFlow<List<YTItem>> =
        combine(_rawItems, _sortMode, _podcastFilter, _selectedGenreId) { raw, sort, podFilter, genreId ->
            val filtered = when (category) {
                "podcasts" -> when (podFilter) {
                    PodcastFilter.ALL -> raw.filter { it is PodcastItem || it is EpisodeItem }
                    PodcastFilter.SHOWS -> raw.filterIsInstance<PodcastItem>()
                    PodcastFilter.EPISODES -> raw.filterIsInstance<EpisodeItem>()
                }
                "top_playlists" -> {
                    val base = raw.filterIsInstance<PlaylistItem>()
                    val genre = genreId?.let { MusicGenres.getById(it) }
                    if (genre == null) {
                        base
                    } else {
                        val token = genre.queryKeyword.lowercase(Locale.ENGLISH)
                        val label = genre.label.lowercase(Locale.ENGLISH)
                        val matched = base.filter {
                            val title = it.title.lowercase(Locale.ENGLISH)
                            title.contains(token) || title.contains(label)
                        }
                        matched.ifEmpty { base }
                    }
                }
                "top_artists" -> raw.filterIsInstance<ArtistItem>()
                "top_albums" -> raw.filterIsInstance<AlbumItem>()
                else -> raw
            }

            when (sort) {
                SortMode.RECOMMENDED -> filtered.distinctBy { it.id }
                SortMode.AZ -> filtered.distinctBy { it.id }.sortedBy { it.title.trim().lowercase(Locale.ENGLISH) }
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val radioStations: StateFlow<List<RadioStationSpec>> =
        combine(_rawRadioStations, _radioFilter) { raw, filter ->
            when (filter) {
                RadioFilter.ALL -> raw
                RadioFilter.REGIONAL -> raw.filter { it.category == RadioCategory.LANGUAGE }
                RadioFilter.GENRE -> raw.filter { it.category == RadioCategory.GENRE }
                RadioFilter.ARTIST -> raw.filter { it.category == RadioCategory.ARTIST }
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _isLoading = MutableStateFlow(true)
    val isLoading = _isLoading.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing = _isRefreshing.asStateFlow()

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore = _isLoadingMore.asStateFlow()

    private val _canLoadMore = MutableStateFlow(false)
    val canLoadMore = _canLoadMore.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    private var loadJob: Job? = null
    private var radioEnrichJob: Job? = null
    private val generation = AtomicLong(0L)
    private val pendingContinuations = ArrayDeque<PageContinuation>()
    private val localCache = ConcurrentHashMap<String, PagedResult<YTItem>>()
    private val localRadioCache = ConcurrentHashMap<String, List<RadioStationSpec>>()

    private companion object {
        const val TIMEOUT_MS = 7_000L
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            var isFirst = true
            context.dataStore.data
                .map { prefs ->
                    MusicLanguages.sanitize(prefs[MusicLanguagesKey] ?: emptySet()) to
                        MusicGenres.sanitize(prefs[MusicGenresKey] ?: emptySet())
                }
                .distinctUntilChanged()
                .collect { (langs, genres) ->
                    _userLanguages.value = langs
                    _userGenres.value = genres
                    if (isFirst) {
                        isFirst = false
                        load(force = false)
                    } else {
                        localCache.clear()
                        localRadioCache.clear()
                        load(force = true)
                    }
                }
        }
    }

    fun selectLanguage(code: String?) {
        val clean = code?.lowercase()?.takeIf { MusicLanguages.getByCode(it) != null }
        if (_selectedLanguageCode.value == clean &&
            (category == "radio_stations" && _rawRadioStations.value.isNotEmpty() || _rawItems.value.isNotEmpty())
        ) {
            return
        }
        _selectedLanguageCode.value = clean
        if (category != "radio_stations") {
            _rawItems.value = emptyList()
        }
        load(force = false)
    }

    fun setSortMode(mode: SortMode) {
        _sortMode.value = mode
    }

    fun setPodcastFilter(filter: PodcastFilter) {
        _podcastFilter.value = filter
    }

    fun setRadioFilter(filter: RadioFilter) {
        _radioFilter.value = filter
    }

    fun selectGenreFilter(genreId: String?) {
        _selectedGenreId.value = if (_selectedGenreId.value == genreId) null else genreId
    }

    suspend fun loadStationTracks(station: RadioStationSpec): List<SongItem> =
        HomePersonalization.fetchRadioStationTracks(context, station.query)

    suspend fun loadStationQueue(station: RadioStationSpec): Queue? =
        discoverySectionsRepository.buildRadioQueue(context, station)

    fun load(
        force: Boolean = false,
        isRefresh: Boolean = false,
    ) {
        if (category == "radio_stations") {
            loadRadioStations(force = force, isRefresh = isRefresh)
            return
        }

        loadJob?.cancel()
        val gen = generation.incrementAndGet()
        val langCode = _selectedLanguageCode.value

        loadJob = viewModelScope.launch(Dispatchers.IO) {
            val prefs = context.dataStore.data.first()
            val cleanLangs = MusicLanguages.sanitize(prefs[MusicLanguagesKey] ?: emptySet())
            val cleanGenres = MusicGenres.sanitize(prefs[MusicGenresKey] ?: emptySet())
            val hideExplicit = prefs[HideExplicitKey] ?: false
            val hideVideoSongs = prefs[HideVideoSongsKey] ?: false
            val hideYoutubeShorts = prefs[HideYoutubeShortsKey] ?: false
            val country = prefs[ContentCountryKey]?.takeIf { it != SYSTEM_DEFAULT }
                ?: Locale.getDefault().country

            _userLanguages.value = cleanLangs
            _userGenres.value = cleanGenres

            val prefKey = "${cleanLangs.sorted().joinToString(",")}:${cleanGenres.sorted().joinToString(",")}"
            val cacheKey = "$category:${langCode ?: "for_you"}:$prefKey:$hideExplicit:$hideVideoSongs:$hideYoutubeShorts"

            if (!force) {
                val repoSnap: PagedResult<out YTItem>? =
                    localCache[cacheKey] ?: if (langCode == null) {
                        when (category) {
                            "top_playlists" -> discoverySectionsRepository.getFreshPlaylistsSnapshot(prefKey)
                            "podcasts" -> discoverySectionsRepository.getFreshPodcastsSnapshot(prefKey)
                            "top_artists" -> discoverySectionsRepository.getFreshArtistsSnapshot(prefKey)
                            else -> null
                        }
                    } else null

                if (repoSnap != null && repoSnap.items.isNotEmpty()) {
                    if (generation.get() != gen) return@launch
                    _rawItems.value = repoSnap.items
                    if (repoSnap.continuations.isNotEmpty()) {
                        synchronized(pendingContinuations) {
                            pendingContinuations.clear()
                            pendingContinuations.addAll(repoSnap.continuations)
                        }
                        _canLoadMore.value = true
                        _isLoading.value = false
                        _isRefreshing.value = false
                        _error.value = null
                        return@launch
                    } else {
                        // Show cached Home snapshot silently without flashing refresh spinner, then fetch full page
                        _isLoading.value = false
                    }
                }
            }

            if (isRefresh && _rawItems.value.isNotEmpty()) {
                _isRefreshing.value = true
            } else if (_rawItems.value.isEmpty()) {
                _isLoading.value = true
            }
            _error.value = null

            val effectiveLangs = if (langCode != null) {
                listOfNotNull(MusicLanguages.getByCode(langCode))
            } else {
                val resolved = cleanLangs.ifEmpty {
                    MusicLanguages.defaultForRegion(country, Locale.getDefault().language)
                }
                MusicLanguages.SUPPORTED.filter { it.code in resolved }
                    .ifEmpty { MusicLanguages.SUPPORTED.take(2) }
                    .take(3)
            }

            try {
                val fetched: PagedResult<out YTItem> = when (category) {
                    "top_playlists" -> discoverySectionsRepository.fetchTopPlaylists(
                        langs = effectiveLangs,
                        genres = cleanGenres,
                        excludeChartIds = discoverySectionsRepository.getRecordedChartIds(),
                        hideExplicit = hideExplicit,
                        hideYoutubeShorts = hideYoutubeShorts,
                        limit = 40,
                    )

                    "podcasts" -> discoverySectionsRepository.fetchTrendingPodcasts(
                        langs = effectiveLangs,
                        hideExplicit = hideExplicit,
                        hideVideoSongs = hideVideoSongs,
                        hideYoutubeShorts = hideYoutubeShorts,
                        includeCategoryEpisodes = true,
                    )

                    "top_artists" -> {
                        val preferred = if (langCode == null) loadPreferredArtists() else emptyList()
                        discoverySectionsRepository.fetchTopArtists(
                            langs = effectiveLangs,
                            preferredArtists = preferred,
                            includeIndiaChartArtists = true,
                            hideExplicit = hideExplicit,
                            limit = 40,
                        )
                    }

                    "top_albums" -> fetchTopAlbums(
                        langs = effectiveLangs,
                        hideExplicit = hideExplicit,
                        hideYoutubeShorts = hideYoutubeShorts,
                    )

                    else -> PagedResult(emptyList())
                }

                if (generation.get() != gen) return@launch

                if (fetched.items.isNotEmpty()) {
                    @Suppress("UNCHECKED_CAST")
                    val typedPage = fetched as PagedResult<YTItem>
                    localCache[cacheKey] = typedPage
                    when {
                        category == "top_playlists" && langCode == null -> {
                            @Suppress("UNCHECKED_CAST")
                            discoverySectionsRepository.updatePlaylistsSnapshot(prefKey, fetched as PagedResult<PlaylistItem>)
                        }
                        category == "podcasts" && langCode == null ->
                            discoverySectionsRepository.updatePodcastsSnapshot(prefKey, typedPage)
                        category == "top_artists" && langCode == null -> {
                            @Suppress("UNCHECKED_CAST")
                            discoverySectionsRepository.updateArtistsSnapshot(prefKey, fetched as PagedResult<ArtistItem>)
                        }
                        category == "top_albums" && langCode == null -> {
                            @Suppress("UNCHECKED_CAST")
                            discoverySectionsRepository.updateAlbumsSnapshot(prefKey, fetched as PagedResult<AlbumItem>)
                        }
                    }

                    synchronized(pendingContinuations) {
                        pendingContinuations.clear()
                        pendingContinuations.addAll(fetched.continuations)
                    }
                    _rawItems.value = fetched.items
                    _canLoadMore.value = fetched.continuations.isNotEmpty()
                    _error.value = null
                } else if (_rawItems.value.isEmpty()) {
                    _error.value = "Nothing found"
                }
            } catch (t: Throwable) {
                reportException(t)
                if (generation.get() == gen && _rawItems.value.isEmpty()) {
                    _error.value = t.message ?: "Failed to load"
                }
            } finally {
                if (generation.get() == gen) {
                    _isLoading.value = false
                    _isRefreshing.value = false
                }
            }
        }
    }

    fun loadMore() {
        if (category == "radio_stations" || _isLoading.value || _isLoadingMore.value) return
        val nextToken = synchronized(pendingContinuations) { pendingContinuations.removeFirstOrNull() }
        if (nextToken == null) {
            _canLoadMore.value = false
            return
        }

        val gen = generation.get()
        _isLoadingMore.value = true

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val prefs = context.dataStore.data.first()
                val hideExplicit = prefs[HideExplicitKey] ?: false
                val hideVideoSongs = prefs[HideVideoSongsKey] ?: false
                val hideYoutubeShorts = prefs[HideYoutubeShortsKey] ?: false

                val newItems = mutableListOf<YTItem>()
                var followUp: PageContinuation? = null

                if (nextToken is PageContinuation.Search) {
                    val res = withTimeoutOrNull(TIMEOUT_MS) {
                        YouTube.searchContinuation(nextToken.token).getOrNull()
                    }
                    if (res != null) {
                        val typed = when (category) {
                            "top_playlists" -> res.items.filterIsInstance<PlaylistItem>()
                            "podcasts" -> res.items.filter { it is PodcastItem || it is EpisodeItem }
                            "top_artists" -> res.items.filterIsInstance<ArtistItem>()
                            "top_albums" -> res.items.filterIsInstance<AlbumItem>()
                            else -> emptyList()
                        }
                        newItems.addAll(
                            typed
                                .filterExplicit(hideExplicit)
                                .filterVideoSongs(hideVideoSongs)
                                .filterYoutubeShorts(hideYoutubeShorts),
                        )
                        res.continuation?.takeIf { it.isNotBlank() }?.let {
                            followUp = PageContinuation.Search(it)
                        }
                    }
                }

                if (generation.get() != gen) return@launch

                if (followUp != null) {
                    synchronized(pendingContinuations) {
                        pendingContinuations.addLast(followUp)
                    }
                }

                val current = _rawItems.value
                val excludeIds = if (category == "top_playlists") {
                    discoverySectionsRepository.getRecordedChartIds()
                } else emptySet()
                val seenIds = HashSet<String>(excludeIds).apply {
                    current.forEach { add(it.id) }
                }
                val filteredAppend = newItems.filter { item ->
                    if (item is ArtistItem && item.thumbnail.isNullOrBlank()) return@filter false
                    seenIds.add(item.id)
                }

                if (filteredAppend.isNotEmpty()) {
                    _rawItems.value = current + filteredAppend
                }
                _canLoadMore.value = synchronized(pendingContinuations) { pendingContinuations.isNotEmpty() }
            } catch (t: Throwable) {
                reportException(t)
            } finally {
                if (generation.get() == gen) {
                    _isLoadingMore.value = false
                }
            }
        }
    }

    private fun loadRadioStations(force: Boolean, isRefresh: Boolean) {
        radioEnrichJob?.cancel()
        val gen = generation.incrementAndGet()
        val langCode = _selectedLanguageCode.value

        radioEnrichJob = viewModelScope.launch(Dispatchers.IO) {
            val prefs = context.dataStore.data.first()
            val cleanLangs = MusicLanguages.sanitize(prefs[MusicLanguagesKey] ?: emptySet())
            val cleanGenres = MusicGenres.sanitize(prefs[MusicGenresKey] ?: emptySet())
            val country = prefs[ContentCountryKey]?.takeIf { it != SYSTEM_DEFAULT }
                ?: Locale.getDefault().country

            _userLanguages.value = cleanLangs
            _userGenres.value = cleanGenres

            val prefKey = "${cleanLangs.sorted().joinToString(",")}:${cleanGenres.sorted().joinToString(",")}"
            val cacheKey = "${langCode ?: "for_you"}:$prefKey"

            val cached = if (!force) {
                localRadioCache[cacheKey]
                    ?: if (langCode == null) discoverySectionsRepository.getFreshRadioSnapshot(prefKey) else null
            } else null

            if (!cached.isNullOrEmpty() && cached.any { it.category == RadioCategory.ARTIST }) {
                _rawRadioStations.value = cached
                _isLoading.value = false
                _isRefreshing.value = false
                _error.value = null
                return@launch
            }

            if (isRefresh && _rawRadioStations.value.isNotEmpty()) {
                _isRefreshing.value = true
            }

            val activeLanguageCodes = if (langCode != null) {
                setOf(langCode)
            } else {
                cleanLangs.ifEmpty { MusicLanguages.defaultForRegion(country, Locale.getDefault().language) }
            }

            val activeLangs = MusicLanguages.SUPPORTED.filter { it.code in activeLanguageCodes }
                .ifEmpty { MusicLanguages.SUPPORTED.take(2) }

            val historyArtists = if (langCode == null) {
                loadPreferredArtists().map { it.title }
            } else emptyList()
            val fallbackArtists = if (historyArtists.size < 3) {
                val snapArtists = if (langCode == null) {
                    discoverySectionsRepository.getFreshArtistsSnapshot(prefKey)?.items
                } else null
                val resolvedArtists = snapArtists
                    ?: discoverySectionsRepository.fetchTopArtists(
                        langs = activeLangs,
                        preferredArtists = emptyList(),
                        includeIndiaChartArtists = langCode == null || !langCode.equals("en", ignoreCase = true),
                        hideExplicit = false,
                        limit = 6,
                    ).items
                resolvedArtists.map { it.title }
            } else emptyList()
            val radioArtists = (historyArtists + fallbackArtists)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }
                .take(4)

            val cachedById = cached.orEmpty().associateBy { it.id }
            val baseStations = HomePersonalization.buildRadioStations(
                selectedLanguages = activeLanguageCodes,
                selectedGenres = cleanGenres,
                favoriteArtistNames = radioArtists,
            ).map { spec ->
                cachedById[spec.id]?.takeIf { !it.thumbnailUrl.isNullOrBlank() } ?: spec
            }
            // Paint immediately with cached/themed vinyl discs, then attach live YouTube Music artwork
            _rawRadioStations.value = baseStations
            _isLoading.value = false
            _error.value = null

            val missingArtwork = baseStations.filter { it.thumbnailUrl.isNullOrBlank() }
            if (missingArtwork.isEmpty()) {
                localRadioCache[cacheKey] = baseStations
                if (langCode == null) {
                    discoverySectionsRepository.updateRadioSnapshot(prefKey, baseStations)
                }
                if (generation.get() == gen) {
                    _isRefreshing.value = false
                }
                return@launch
            }
            val enrichedMissing = discoverySectionsRepository.enrichRadioStationsWithArtwork(
                stations = missingArtwork,
                activeLangs = activeLangs,
            ).associateBy { it.id }
            val merged = baseStations.map { enrichedMissing[it.id] ?: it }
            if (generation.get() == gen && merged.isNotEmpty()) {
                _rawRadioStations.value = merged
                localRadioCache[cacheKey] = merged
                if (langCode == null) {
                    discoverySectionsRepository.updateRadioSnapshot(prefKey, merged)
                }
            }
            if (generation.get() == gen) {
                _isRefreshing.value = false
            }
        }
    }

    private suspend fun loadPreferredArtists(): List<ArtistItem> =
        try {
            val monthAgo = LocalDateTime.now().minusMonths(1)
            database.mostPlayedArtists(monthAgo, limit = 10).first()
                .filter {
                    it.artist.isYouTubeArtist &&
                        it.artist.name.isNotBlank() &&
                        !it.artist.thumbnailUrl.isNullOrBlank()
                }
                .map { artist ->
                    ArtistItem(
                        id = artist.id,
                        title = artist.artist.name,
                        thumbnail = artist.artist.thumbnailUrl,
                        shuffleEndpoint = null,
                        radioEndpoint = null,
                    )
                }
        } catch (_: Throwable) {
            emptyList()
        }

    private suspend fun fetchTopAlbums(
        langs: List<MusicLanguage>,
        hideExplicit: Boolean,
        hideYoutubeShorts: Boolean,
    ): PagedResult<AlbumItem> {
        val browseAlbums = mutableListOf<AlbumItem>()
        val searchAlbums = mutableListOf<AlbumItem>()
        val continuations = mutableListOf<PageContinuation>()

        coroutineScope {
            val categoryJobs = langs.take(3).mapNotNull { lang ->
                val bp = MusicLanguages.BROWSE_PARAMS[lang.code] ?: return@mapNotNull null
                async(Dispatchers.IO) {
                    withTimeoutOrNull(TIMEOUT_MS) {
                        YouTube.browse("FEmusic_moods_and_genres_category", bp).getOrNull()
                    }
                }
            }
            val searchJobs = langs.take(2).map { lang ->
                async(Dispatchers.IO) {
                    withTimeoutOrNull(TIMEOUT_MS) {
                        YouTube.search("${lang.name} Top Albums", YouTube.SearchFilter.FILTER_ALBUM).getOrNull()
                    }
                }
            }
            categoryJobs.forEach { job ->
                browseAlbums.addAll(
                    job.await()?.items.orEmpty().flatMap { it.items }.filterIsInstance<AlbumItem>(),
                )
            }
            searchJobs.forEach { job ->
                job.await()?.let { res ->
                    searchAlbums.addAll(res.items.filterIsInstance<AlbumItem>())
                    res.continuation?.takeIf { it.isNotBlank() }?.let { token ->
                        continuations.add(PageContinuation.Search(token))
                    }
                }
            }
        }

        val combined = (searchAlbums + browseAlbums)
            .filterExplicit(hideExplicit)
            .filterYoutubeShorts(hideYoutubeShorts)
            .distinctBy { it.id }
            .take(40)

        return PagedResult(
            items = combined,
            continuations = continuations.distinct(),
        )
    }
}
