/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gungun.innertube.YouTube
import com.gungun.innertube.models.SongItem
import com.gungun.innertube.models.YouTubeLocale
import com.gungun.innertube.models.filterExplicit
import com.gungun.innertube.models.filterVideoSongs
import com.gungun.innertube.models.filterYoutubeShorts
import com.gungun.music.constants.AppLanguageKey
import com.gungun.music.constants.ContentCountryKey
import com.gungun.music.constants.ContentLanguageKey
import com.gungun.music.constants.CountryCodeToName
import com.gungun.music.constants.HideExplicitKey
import com.gungun.music.constants.HideVideoSongsKey
import com.gungun.music.constants.HideYoutubeShortsKey
import com.gungun.music.constants.LanguageCodeToName
import com.gungun.music.constants.MusicGenresKey
import com.gungun.music.constants.MusicLanguagesKey
import com.gungun.music.constants.SYSTEM_DEFAULT
import com.gungun.music.models.HomePersonalization
import com.gungun.music.models.MusicGenres
import com.gungun.music.models.MusicLanguages
import com.gungun.music.models.TrendingRepository
import com.gungun.music.utils.dataStore
import com.gungun.music.utils.get
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject

@HiltViewModel
class TrendingNowViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val trendingRepository: TrendingRepository,
) : ViewModel() {

    companion object {
        const val FILTER_INDIA = "__india__"
        private const val CACHE_TTL_MS = 10 * 60 * 1000L
        private const val MAX_TRENDING_SONGS = 120
    }

    private data class CachedPage(
        val songs: List<SongItem>,
        val searchContinuations: List<String>,
        val chartsContinuation: String?,
        val fetchedAtMs: Long = System.currentTimeMillis(),
    )

    private val _selectedFilter = MutableStateFlow<String?>(null)
    val selectedFilter = _selectedFilter.asStateFlow()

    private val _userLanguages = MutableStateFlow<Set<String>>(emptySet())
    val userLanguages = _userLanguages.asStateFlow()

    private val _userGenres = MutableStateFlow<Set<String>>(emptySet())
    val userGenres = _userGenres.asStateFlow()

    private val _songs = MutableStateFlow<List<SongItem>>(emptyList())
    val songs = _songs.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing = _isRefreshing.asStateFlow()

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore = _isLoadingMore.asStateFlow()

    private val _canLoadMore = MutableStateFlow(false)
    val canLoadMore = _canLoadMore.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    private val cache = ConcurrentHashMap<String, CachedPage>()
    private val loadGeneration = AtomicLong(0L)
    @Volatile private var activeSearchContinuations: List<String> = emptyList()
    @Volatile private var activeChartsContinuation: String? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val prefs = context.dataStore.data.first()
            _userLanguages.value = MusicLanguages.sanitize(prefs[MusicLanguagesKey] ?: emptySet())
            _userGenres.value = MusicGenres.sanitize(prefs[MusicGenresKey] ?: emptySet())
            load(force = false)

            context.dataStore.data
                .map {
                    MusicLanguages.sanitize(it[MusicLanguagesKey] ?: emptySet()) to
                        MusicGenres.sanitize(it[MusicGenresKey] ?: emptySet())
                }
                .distinctUntilChanged()
                .drop(1)
                .collect { (langs, genres) ->
                    _userLanguages.value = langs
                    _userGenres.value = genres
                    cache.clear()
                    load(force = true)
                }
        }
    }

    fun selectFilter(filter: String?) {
        val clean =
            when {
                filter == null -> null
                filter == FILTER_INDIA -> FILTER_INDIA
                else -> filter.lowercase().takeIf { MusicLanguages.getByCode(it) != null }
            }
        if (_selectedFilter.value == clean && _songs.value.isNotEmpty()) return
        _selectedFilter.value = clean
        load(force = false)
    }

    fun refresh() {
        trendingRepository.clear()
        load(force = true)
    }

    private fun currentRepoKey(): String =
        "${_userLanguages.value.sorted().joinToString(",")}:${_userGenres.value.sorted().joinToString(",")}"

    private fun currentCacheKey(filter: String?): String =
        "${filter ?: "for_you"}:${currentRepoKey()}"

    private suspend fun ensureIndiaAwareLocale() {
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
        val selectedLangs = _userLanguages.value
        val prefersIndianRegion =
            effectiveAppLocale.country.equals("IN", ignoreCase = true) ||
                systemLocale.country.equals("IN", ignoreCase = true) ||
                selectedLangs.isEmpty() ||
                selectedLangs.any { MusicLanguages.getByCode(it) != null }

        YouTube.locale = YouTubeLocale(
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

    fun load(force: Boolean = false) {
        val filter = _selectedFilter.value
        val generation = loadGeneration.incrementAndGet()
        val cacheKey = currentCacheKey(filter)

        viewModelScope.launch(Dispatchers.IO) {
            var seededForCurrentFilter = emptyList<SongItem>()
            if (!force) {
                val cached = cache[cacheKey]
                val isFresh = cached != null && (System.currentTimeMillis() - cached.fetchedAtMs) < CACHE_TTL_MS
                if (isFresh && cached.songs.isNotEmpty()) {
                    if (loadGeneration.get() != generation) return@launch
                    _songs.value = cached.songs
                    activeSearchContinuations = cached.searchContinuations
                    activeChartsContinuation = cached.chartsContinuation
                    _canLoadMore.value =
                        cached.songs.size < MAX_TRENDING_SONGS &&
                            (cached.searchContinuations.isNotEmpty() || cached.chartsContinuation != null)
                    _error.value = null
                    _isLoading.value = false
                    _isRefreshing.value = false
                    return@launch
                }

                // Instant 0ms seed from shared Home session cache while background calls expand continuations
                if (filter == null) {
                    val repoSeed = trendingRepository.getFreshPersonalized(currentRepoKey())
                    val indiaSnap = trendingRepository.getFreshIndiaCharts()
                    if (!repoSeed.isNullOrEmpty()) {
                        if (loadGeneration.get() != generation) return@launch
                        val seeded = HomePersonalization.selectTrendingSongs(
                            hasExplicitLanguages = _userLanguages.value.any { !it.equals("en", ignoreCase = true) },
                            languageSongs = repoSeed,
                            chartSongs = indiaSnap?.songs.orEmpty(),
                            limit = 60,
                            includeIndiaChartsFallback = true,
                        )
                        seededForCurrentFilter = seeded
                        _songs.value = seeded
                        activeChartsContinuation = indiaSnap?.continuation
                        _canLoadMore.value = activeChartsContinuation != null
                        _error.value = null
                        _isLoading.value = false
                        _isRefreshing.value = false
                    }
                } else if (filter == FILTER_INDIA) {
                    val indiaSnap = trendingRepository.getFreshIndiaCharts()
                    if (indiaSnap != null && indiaSnap.songs.isNotEmpty()) {
                        if (loadGeneration.get() != generation) return@launch
                        seededForCurrentFilter = indiaSnap.songs
                        _songs.value = indiaSnap.songs
                        activeChartsContinuation = indiaSnap.continuation
                        _canLoadMore.value = indiaSnap.continuation != null
                        _error.value = null
                        _isLoading.value = false
                        _isRefreshing.value = false
                    }
                }
            }

            if (force && _songs.value.isNotEmpty()) {
                _isRefreshing.value = true
            } else {
                if (seededForCurrentFilter.isEmpty()) {
                    _songs.value = emptyList()
                    _isLoading.value = true
                }
            }
            _error.value = null

            ensureIndiaAwareLocale()

            val hideExplicit = context.dataStore.get(HideExplicitKey, false)
            val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
            val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)
            val semaphore = Semaphore(3)

            var localizedSongs = emptyList<SongItem>()
            var chartSongsAccumulator = emptyList<SongItem>()
            val continuationBag = mutableListOf<String>()
            var chartsCont: String? = null
            val publishLock = Any()

            fun publishIncremental(markFinal: Boolean = false) {
                synchronized(publishLock) {
                    if (loadGeneration.get() != generation) return
                    val hasRegionalLangs =
                        when (filter) {
                            null -> _userLanguages.value.any { !it.equals("en", ignoreCase = true) }
                            FILTER_INDIA -> false
                            else -> true
                        }
                    val merged = HomePersonalization.selectTrendingSongs(
                        hasExplicitLanguages = hasRegionalLangs,
                        languageSongs = if (hasRegionalLangs || filter != null) localizedSongs else (chartSongsAccumulator + seededForCurrentFilter),
                        chartSongs = if (hasRegionalLangs || filter != null) (chartSongsAccumulator + seededForCurrentFilter) else localizedSongs,
                        limit = 60,
                        includeIndiaChartsFallback = filter == null,
                    )
                    if (merged.isNotEmpty()) {
                        _songs.value = merged
                        activeSearchContinuations = continuationBag.distinct()
                        activeChartsContinuation = chartsCont
                        _canLoadMore.value =
                            merged.size < MAX_TRENDING_SONGS &&
                                (activeSearchContinuations.isNotEmpty() || activeChartsContinuation != null)
                        _isLoading.value = false
                        cache[cacheKey] = CachedPage(
                            songs = merged,
                            searchContinuations = activeSearchContinuations,
                            chartsContinuation = activeChartsContinuation,
                        )
                    } else if (markFinal) {
                        _error.value = "Failed to load"
                    }
                    if (markFinal) {
                        _isLoading.value = false
                        _isRefreshing.value = false
                    }
                }
            }

            suspend fun fetchSongSearch(query: String): Pair<List<SongItem>, String?> =
                semaphore.withPermit {
                    val res = withTimeoutOrNull(7_500L) {
                        YouTube.search(query, YouTube.SearchFilter.FILTER_SONG).getOrNull()
                    }
                    val filtered = res?.items
                        .orEmpty()
                        .filterIsInstance<SongItem>()
                        .filter { !it.isEpisode }
                        .filterExplicit(hideExplicit)
                        .filterVideoSongs(hideVideoSongs)
                        .filterYoutubeShorts(hideYoutubeShorts)
                        .distinctBy { it.id }
                    filtered to res?.continuation?.takeIf { it.isNotBlank() && filtered.isNotEmpty() }
                }

            when (filter) {
                FILTER_INDIA -> {
                    coroutineScope {
                        launch(Dispatchers.IO) {
                            val page = semaphore.withPermit {
                                withTimeoutOrNull(8_500L) { YouTube.getChartsPage().getOrNull() }
                            }
                            val extracted = HomePersonalization.extractTrendingChartSongs(
                                page = page,
                                hideExplicit = hideExplicit,
                                hideVideoSongs = hideVideoSongs,
                                hideYoutubeShorts = hideYoutubeShorts,
                            )
                            val cont = page?.continuation?.takeIf { it.isNotBlank() }
                            if (extracted.isNotEmpty()) {
                                trendingRepository.updateIndiaCharts(extracted, cont)
                            }
                            synchronized(publishLock) {
                                chartSongsAccumulator = (extracted + chartSongsAccumulator).distinctBy { it.id }
                                if (cont != null) chartsCont = cont
                            }
                            publishIncremental()
                        }
                        launch(Dispatchers.IO) {
                            val (indiaHits, cont) = fetchSongSearch("India Top Trending Songs")
                            synchronized(publishLock) {
                                localizedSongs = (localizedSongs + indiaHits).distinctBy { it.id }
                                cont?.let { continuationBag.add(it) }
                            }
                            publishIncremental()
                        }
                    }
                }

                null -> {
                    val cleanLangs = _userLanguages.value
                    val systemLocale = Locale.getDefault()
                    val effectiveLangs = cleanLangs.ifEmpty {
                        MusicLanguages.defaultForRegion(
                            systemLocale.country.ifBlank { "IN" },
                            systemLocale.language,
                        )
                    }
                    val targetLangs = MusicLanguages.SUPPORTED.filter { it.code in effectiveLangs }.take(3)
                    val activeGenres = MusicGenres.SUPPORTED.filter { it.id in _userGenres.value }.take(2)
                    val perLangMap = ConcurrentHashMap<Int, List<SongItem>>()

                    coroutineScope {
                        launch(Dispatchers.IO) {
                            val page = semaphore.withPermit {
                                withTimeoutOrNull(8_500L) { YouTube.getChartsPage().getOrNull() }
                            }
                            val extracted = HomePersonalization.extractTrendingChartSongs(
                                page = page,
                                hideExplicit = hideExplicit,
                                hideVideoSongs = hideVideoSongs,
                                hideYoutubeShorts = hideYoutubeShorts,
                            )
                            val cont = page?.continuation?.takeIf { it.isNotBlank() }
                            if (extracted.isNotEmpty()) {
                                trendingRepository.updateIndiaCharts(extracted, cont)
                            }
                            synchronized(publishLock) {
                                chartSongsAccumulator = (extracted + chartSongsAccumulator).distinctBy { it.id }
                                if (cont != null) chartsCont = cont
                            }
                            publishIncremental()
                        }

                        targetLangs.forEachIndexed { idx, lang ->
                            launch(Dispatchers.IO) {
                                val genre = activeGenres.getOrNull(idx % activeGenres.size.coerceAtLeast(1))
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
                                val primary = fetchSongSearch(query)
                                val resolved =
                                    if (primary.first.isNotEmpty() || genre == null) {
                                        primary
                                    } else {
                                        val fallbackQ =
                                            if (lang.code.equals("en", ignoreCase = true)) {
                                                "India Top Trending Songs"
                                            } else {
                                                "${lang.name} Trending Songs"
                                            }
                                        fetchSongSearch(fallbackQ)
                                    }
                                perLangMap[idx] = resolved.first
                                synchronized(publishLock) {
                                    localizedSongs = HomePersonalization.interleaveSongs(
                                        targetLangs.indices.mapNotNull { perLangMap[it] },
                                    )
                                    resolved.second?.let { continuationBag.add(it) }
                                }
                                publishIncremental()
                            }
                        }

                        launch(Dispatchers.IO) {
                            val (indiaSearchSongs, indiaSearchCont) = fetchSongSearch("India Top Trending Songs")
                            synchronized(publishLock) {
                                chartSongsAccumulator = (chartSongsAccumulator + indiaSearchSongs).distinctBy { it.id }
                                indiaSearchCont?.let { continuationBag.add(it) }
                            }
                            publishIncremental()
                        }
                    }
                }

                else -> {
                    val lang = MusicLanguages.getByCode(filter)
                    if (lang != null) {
                        val activeGenres = MusicGenres.SUPPORTED.filter { it.id in _userGenres.value }.take(2)
                        val browseParams = MusicLanguages.BROWSE_PARAMS[lang.code]
                        val bucketMap = ConcurrentHashMap<Int, List<SongItem>>()

                        coroutineScope {
                            if (browseParams != null) {
                                launch(Dispatchers.IO) {
                                    val browseSongs = semaphore.withPermit {
                                        val browse = withTimeoutOrNull(8_500L) {
                                            YouTube.browse("FEmusic_moods_and_genres_category", browseParams).getOrNull()
                                        }
                                        browse?.items
                                            .orEmpty()
                                            .flatMap { it.items }
                                            .filterIsInstance<SongItem>()
                                            .filter { !it.isEpisode }
                                            .filterExplicit(hideExplicit)
                                            .filterVideoSongs(hideVideoSongs)
                                            .filterYoutubeShorts(hideYoutubeShorts)
                                            .distinctBy { it.id }
                                    }
                                    bucketMap[1] = browseSongs
                                    synchronized(publishLock) {
                                        localizedSongs = HomePersonalization.interleaveSongs(
                                            listOfNotNull(bucketMap[0], bucketMap[1], bucketMap[2]),
                                        )
                                    }
                                    publishIncremental()
                                }
                            }

                            launch(Dispatchers.IO) {
                                val genre = activeGenres.firstOrNull()
                                val query =
                                    when {
                                        lang.code.equals("en", ignoreCase = true) && genre != null ->
                                            "Trending ${genre.queryKeyword} Hit Songs"
                                        lang.code.equals("en", ignoreCase = true) ->
                                            "Trending Pop Hit Songs"
                                        genre != null ->
                                            "${lang.name} ${genre.queryKeyword} Trending Songs"
                                        else ->
                                            "${lang.name} Trending Songs"
                                    }
                                val primary = fetchSongSearch(query)
                                val resolved =
                                    if (primary.first.isNotEmpty() || genre == null) {
                                        primary
                                    } else {
                                        fetchSongSearch("${lang.name} Trending Songs")
                                    }
                                bucketMap[0] = resolved.first
                                synchronized(publishLock) {
                                    localizedSongs = HomePersonalization.interleaveSongs(
                                        listOfNotNull(bucketMap[0], bucketMap[1], bucketMap[2]),
                                    )
                                    resolved.second?.let { continuationBag.add(it) }
                                }
                                publishIncremental()
                            }

                            launch(Dispatchers.IO) {
                                val extraQuery =
                                    if (lang.code.equals("en", ignoreCase = true)) {
                                        "Global Top Trending English Songs"
                                    } else {
                                        "${lang.name} Top Trending Hits"
                                    }
                                val (lSongs, lCont) = fetchSongSearch(extraQuery)
                                bucketMap[2] = lSongs
                                synchronized(publishLock) {
                                    localizedSongs = HomePersonalization.interleaveSongs(
                                        listOfNotNull(bucketMap[0], bucketMap[1], bucketMap[2]),
                                    )
                                    lCont?.let { continuationBag.add(it) }
                                }
                                publishIncremental()
                            }
                        }
                    }
                }
            }

            publishIncremental(markFinal = true)
        }
    }

    fun loadMore() {
        if (_isLoading.value || _isLoadingMore.value) return
        val currentSongs = _songs.value
        if (currentSongs.size >= MAX_TRENDING_SONGS) {
            _canLoadMore.value = false
            return
        }
        val searchConts = activeSearchContinuations
        val chartsCont = activeChartsContinuation
        if (searchConts.isEmpty() && chartsCont == null) {
            _canLoadMore.value = false
            return
        }

        val generation = loadGeneration.get()
        val filter = _selectedFilter.value
        val cacheKey = currentCacheKey(filter)

        viewModelScope.launch(Dispatchers.IO) {
            _isLoadingMore.value = true
            try {
                val hideExplicit = context.dataStore.get(HideExplicitKey, false)
                val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
                val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)

                val incomingSongs = mutableListOf<SongItem>()
                val nextSearchConts = mutableListOf<String>()
                var nextChartsCont: String? = null

                coroutineScope {
                    val searchPageJobs = searchConts.take(3).map { token ->
                        async(Dispatchers.IO) {
                            withTimeoutOrNull(8_000L) {
                                YouTube.searchContinuation(token).getOrNull()
                            }
                        }
                    }
                    val chartsPageJob = chartsCont?.let { token ->
                        async(Dispatchers.IO) {
                            withTimeoutOrNull(8_000L) {
                                YouTube.getChartsPage(token).getOrNull()
                            }
                        }
                    }

                    searchPageJobs.forEach { job ->
                        job.await()?.let { res ->
                            val pageSongs = res.items
                                .filterIsInstance<SongItem>()
                                .filter { !it.isEpisode }
                                .filterExplicit(hideExplicit)
                                .filterVideoSongs(hideVideoSongs)
                                .filterYoutubeShorts(hideYoutubeShorts)
                            incomingSongs.addAll(pageSongs)
                            res.continuation?.takeIf { it.isNotBlank() && pageSongs.isNotEmpty() }?.let {
                                nextSearchConts.add(it)
                            }
                        }
                    }

                    chartsPageJob?.await()?.let { page ->
                        val pageSongs = HomePersonalization.extractTrendingChartSongs(
                            page = page,
                            hideExplicit = hideExplicit,
                            hideVideoSongs = hideVideoSongs,
                            hideYoutubeShorts = hideYoutubeShorts,
                        )
                        incomingSongs.addAll(pageSongs)
                        nextChartsCont = page.continuation?.takeIf { it.isNotBlank() && pageSongs.isNotEmpty() }
                    }
                }

                if (loadGeneration.get() != generation) return@launch

                val merged = HomePersonalization.selectTrendingSongs(
                    hasExplicitLanguages = false,
                    languageSongs = currentSongs,
                    chartSongs = incomingSongs,
                    limit = MAX_TRENDING_SONGS,
                )

                val addedNew = merged.size > currentSongs.size
                _songs.value = merged
                activeSearchContinuations = if (addedNew) nextSearchConts.distinct() else emptyList()
                activeChartsContinuation = if (addedNew) nextChartsCont else null
                _canLoadMore.value =
                    merged.size < MAX_TRENDING_SONGS &&
                        (activeSearchContinuations.isNotEmpty() || activeChartsContinuation != null)

                cache[cacheKey] = CachedPage(
                    songs = merged,
                    searchContinuations = activeSearchContinuations,
                    chartsContinuation = activeChartsContinuation,
                )
            } finally {
                if (loadGeneration.get() == generation) {
                    _isLoadingMore.value = false
                }
            }
        }
    }
}
