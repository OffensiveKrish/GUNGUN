/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gungun.innertube.YouTube
import com.gungun.innertube.models.PlaylistItem
import com.gungun.innertube.models.SongItem
import com.gungun.innertube.models.filterExplicit
import com.gungun.innertube.models.filterVideoSongs
import com.gungun.innertube.models.filterYoutubeShorts
import com.gungun.innertube.pages.ChartsPage
import com.gungun.music.constants.ContentCountryKey
import com.gungun.music.constants.HideExplicitKey
import com.gungun.music.constants.HideVideoSongsKey
import com.gungun.music.constants.HideYoutubeShortsKey
import com.gungun.music.constants.MusicLanguagesKey
import com.gungun.music.constants.SYSTEM_DEFAULT
import com.gungun.music.models.DiscoverySectionsRepository
import com.gungun.music.models.DiscoverySectionsRepository.PageContinuation
import com.gungun.music.models.MusicLanguages
import com.gungun.music.utils.dataStore
import com.gungun.music.utils.reportException
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@HiltViewModel
class ChartsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val discoverySectionsRepository: DiscoverySectionsRepository,
) : ViewModel() {

    private val _chartsPage = MutableStateFlow<ChartsPage?>(null)
    val chartsPage = _chartsPage.asStateFlow()

    private val _chartCollections = MutableStateFlow<List<PlaylistItem>>(emptyList())
    val chartCollections = _chartCollections.asStateFlow()

    private val _selectedLanguageCode = MutableStateFlow<String?>(null)
    val selectedLanguageCode = _selectedLanguageCode.asStateFlow()

    private val _userLanguages = MutableStateFlow<Set<String>>(emptySet())
    val userLanguages = _userLanguages.asStateFlow()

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
    private val generation = AtomicLong(0L)
    private val pendingContinuations = ArrayDeque<PageContinuation>()
    private val localCache = ConcurrentHashMap<String, DiscoverySectionsRepository.RankedChartsResult>()

    private companion object {
        const val TIMEOUT_MS = 7_000L
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            var isFirst = true
            context.dataStore.data
                .map { MusicLanguages.sanitize(it[MusicLanguagesKey] ?: emptySet()) }
                .distinctUntilChanged()
                .collect { langs ->
                    _userLanguages.value = langs
                    if (isFirst) {
                        isFirst = false
                        loadCharts(force = false)
                    } else {
                        localCache.clear()
                        loadCharts(force = true)
                    }
                }
        }
    }

    fun selectLanguage(code: String?) {
        val cleanCode = code?.lowercase()?.takeIf { MusicLanguages.getByCode(it) != null }
        if (_selectedLanguageCode.value == cleanCode && _chartsPage.value != null) return
        _selectedLanguageCode.value = cleanCode
        loadCharts(force = false)
    }

    fun loadCharts(
        force: Boolean = false,
        isRefresh: Boolean = false,
    ) {
        loadJob?.cancel()
        val gen = generation.incrementAndGet()
        val langCode = _selectedLanguageCode.value

        loadJob = viewModelScope.launch(Dispatchers.IO) {
            val prefs = context.dataStore.data.first()
            val cleanLangs = MusicLanguages.sanitize(prefs[MusicLanguagesKey] ?: emptySet())
            val country = prefs[ContentCountryKey]?.takeIf { it != SYSTEM_DEFAULT }
                ?: Locale.getDefault().country
            val hideExplicit = prefs[HideExplicitKey] ?: false
            val hideVideoSongs = prefs[HideVideoSongsKey] ?: false
            val hideYoutubeShorts = prefs[HideYoutubeShortsKey] ?: false

            _userLanguages.value = cleanLangs
            val cacheKey = "${langCode ?: "for_you"}:${cleanLangs.sorted().joinToString(",")}:$hideExplicit:$hideVideoSongs:$hideYoutubeShorts"

            if (!force) {
                val cached = localCache[cacheKey]
                    ?: discoverySectionsRepository.getFreshChartsSnapshot(cacheKey)
                if (cached != null && (cached.sections.isNotEmpty() || cached.chartCollections.isNotEmpty())) {
                    if (generation.get() != gen) return@launch
                    applyResult(cached)
                    _isLoading.value = false
                    _isRefreshing.value = false
                    _error.value = null
                    return@launch
                }
            }

            if (isRefresh && (_chartsPage.value != null || _chartCollections.value.isNotEmpty())) {
                _isRefreshing.value = true
            } else {
                _isLoading.value = true
                if (!isRefresh) {
                    _chartsPage.value = null
                    _chartCollections.value = emptyList()
                }
            }
            _error.value = null

            try {
                val data = if (langCode == null) {
                    val effective = cleanLangs.ifEmpty {
                        MusicLanguages.defaultForRegion(country, Locale.getDefault().language)
                    }
                    val activeLangs = MusicLanguages.SUPPORTED.filter { it.code in effective }
                        .ifEmpty { MusicLanguages.SUPPORTED.take(2) }
                        .take(3)
                    discoverySectionsRepository.fetchTopChartsForUser(
                        activeLangs = activeLangs,
                        hideExplicit = hideExplicit,
                        hideVideoSongs = hideVideoSongs,
                        hideYoutubeShorts = hideYoutubeShorts,
                    )
                } else {
                    val lang = MusicLanguages.getByCode(langCode)
                    if (lang == null) {
                        DiscoverySectionsRepository.RankedChartsResult(emptyList(), emptyList())
                    } else {
                        discoverySectionsRepository.fetchLanguageCharts(
                            lang = lang,
                            hideExplicit = hideExplicit,
                            hideVideoSongs = hideVideoSongs,
                            hideYoutubeShorts = hideYoutubeShorts,
                        )
                    }
                }

                if (generation.get() != gen) return@launch

                if (data.sections.isNotEmpty() || data.chartCollections.isNotEmpty()) {
                    localCache[cacheKey] = data
                    discoverySectionsRepository.updateChartsSnapshot(cacheKey, data)
                    applyResult(data)
                    _error.value = null
                } else {
                    _chartsPage.value = null
                    _chartCollections.value = emptyList()
                    _canLoadMore.value = false
                    _error.value = "No charts found"
                }
            } catch (t: Throwable) {
                reportException(t)
                if (generation.get() == gen && _chartsPage.value == null) {
                    _error.value = t.message ?: "Failed to load charts"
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
        if (_isLoading.value || _isLoadingMore.value) return
        val next = synchronized(pendingContinuations) { pendingContinuations.removeFirstOrNull() }
        if (next == null) {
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

                val newSongs = mutableListOf<SongItem>()
                var followUp: PageContinuation? = null

                when (next) {
                    is PageContinuation.Playlist -> {
                        val page = withTimeoutOrNull(TIMEOUT_MS) {
                            YouTube.playlistContinuation(next.token).getOrNull()
                        }
                        if (page != null) {
                            newSongs.addAll(
                                page.songs
                                    .filter { !it.isEpisode }
                                    .filterExplicit(hideExplicit)
                                    .filterVideoSongs(hideVideoSongs)
                                    .filterYoutubeShorts(hideYoutubeShorts),
                            )
                            page.continuation?.takeIf { it.isNotBlank() }?.let {
                                followUp = PageContinuation.Playlist(next.title, next.playlistId, it)
                            }
                        }
                    }

                    is PageContinuation.Search -> {
                        val res = withTimeoutOrNull(TIMEOUT_MS) {
                            YouTube.searchContinuation(next.token).getOrNull()
                        }
                        if (res != null) {
                            newSongs.addAll(
                                res.items
                                    .filterIsInstance<SongItem>()
                                    .filter { !it.isEpisode }
                                    .filterExplicit(hideExplicit)
                                    .filterVideoSongs(hideVideoSongs)
                                    .filterYoutubeShorts(hideYoutubeShorts),
                            )
                            res.continuation?.takeIf { it.isNotBlank() }?.let {
                                followUp = PageContinuation.Search(it)
                            }
                        }
                    }
                }

                if (generation.get() != gen) return@launch

                if (followUp != null) {
                    synchronized(pendingContinuations) {
                        pendingContinuations.addLast(followUp!!)
                    }
                }

                val currentSections = _chartsPage.value?.sections.orEmpty().toMutableList()
                if (newSongs.isNotEmpty() && currentSections.isNotEmpty()) {
                    val targetIdx = if (next is PageContinuation.Playlist) {
                        currentSections.indexOfFirst { it.title == next.title }.takeIf { it >= 0 } ?: 0
                    } else {
                        currentSections.lastIndex
                    }
                    val targetSection = currentSections[targetIdx]
                    val existingIds = targetSection.items.mapTo(HashSet()) { it.id }
                    val existingSize = targetSection.items.size
                    val appended = newSongs
                        .filter { existingIds.add(it.id) }
                        .mapIndexed { offset, song ->
                            song.copy(chartPosition = song.chartPosition ?: (existingSize + offset + 1))
                        }
                    if (appended.isNotEmpty()) {
                        currentSections[targetIdx] = targetSection.copy(
                            items = targetSection.items + appended,
                        )
                        _chartsPage.value = ChartsPage(sections = currentSections, continuation = null)
                    }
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

    private fun applyResult(data: DiscoverySectionsRepository.RankedChartsResult) {
        synchronized(pendingContinuations) {
            pendingContinuations.clear()
            pendingContinuations.addAll(data.continuations)
        }
        _chartCollections.value = data.chartCollections
        _chartsPage.value = ChartsPage(sections = data.sections, continuation = null)
        _canLoadMore.value = data.continuations.isNotEmpty()
    }
}
