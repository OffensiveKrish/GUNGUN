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
import com.gungun.music.models.HomePersonalization
import com.gungun.music.models.MusicGenres
import com.gungun.music.models.MusicLanguage
import com.gungun.music.models.MusicLanguages
import com.gungun.music.models.NewReleasesRepository
import com.gungun.music.models.NewReleasesRepository.ContinuationToken
import com.gungun.music.utils.dataStore
import com.gungun.music.utils.reportException
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@HiltViewModel
class NewReleaseViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val newReleasesRepository: NewReleasesRepository,
) : ViewModel() {

    val newReleaseSongs = MutableStateFlow<List<SongItem>>(emptyList())
    val selectedLanguageCode = MutableStateFlow<String?>(null)
    val userLanguages = MutableStateFlow<Set<String>>(emptySet())
    val userGenres = MutableStateFlow<Set<String>>(emptySet())
    val isLoading = MutableStateFlow(true)
    val isRefreshing = MutableStateFlow(false)
    val isLoadingMore = MutableStateFlow(false)
    val canLoadMore = MutableStateFlow(false)
    val error = MutableStateFlow<Throwable?>(null)

    private var loadJob: Job? = null
    private val loadGeneration = AtomicLong(0L)
    private val pendingContinuations = ArrayDeque<ContinuationToken>()
    private val collectedCandidates = ArrayList<SongItem>()
    private var displayLimit = INITIAL_DISPLAY_LIMIT

    private companion object {
        const val INITIAL_DISPLAY_LIMIT = 40
        const val PAGE_INCREMENT = 25
        const val QUERY_TIMEOUT_MS = 6_000L
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            var isFirst = true
            context.dataStore.data
                .map { prefs ->
                    val langs = MusicLanguages.sanitize(prefs[MusicLanguagesKey] ?: emptySet())
                    val genres = MusicGenres.sanitize(prefs[MusicGenresKey] ?: emptySet())
                    langs to genres
                }
                .distinctUntilChanged()
                .collect { (langs, genres) ->
                    userLanguages.value = langs
                    userGenres.value = genres
                    if (isFirst) {
                        isFirst = false
                        loadNewReleases(force = false)
                    } else {
                        newReleasesRepository.clear()
                        loadNewReleases(force = true)
                    }
                }
        }
    }

    fun selectLanguage(langCode: String?) {
        if (selectedLanguageCode.value == langCode) return
        selectedLanguageCode.value = langCode
        // Clear stale tracks immediately so language switches show loading shimmer cleanly
        newReleaseSongs.value = emptyList()
        loadNewReleases(force = false)
    }

    fun loadNewReleases(
        force: Boolean = false,
        isRefresh: Boolean = false,
    ) {
        loadJob?.cancel()
        val generation = loadGeneration.incrementAndGet()
        val langFilter = selectedLanguageCode.value

        loadJob = viewModelScope.launch(Dispatchers.IO) {
            val prefs = context.dataStore.data.first()
            val cleanLangs = MusicLanguages.sanitize(prefs[MusicLanguagesKey] ?: emptySet())
            val cleanGenres = MusicGenres.sanitize(prefs[MusicGenresKey] ?: emptySet())
            val hideExplicit = prefs[HideExplicitKey] ?: false
            val hideVideoSongs = prefs[HideVideoSongsKey] ?: false
            val hideYoutubeShorts = prefs[HideYoutubeShortsKey] ?: false
            val countryCode = prefs[ContentCountryKey]?.takeIf { it != SYSTEM_DEFAULT }
                ?: Locale.getDefault().country

            userLanguages.value = cleanLangs
            userGenres.value = cleanGenres

            val repoKey = buildRepoKey(langFilter, cleanLangs, cleanGenres)
            displayLimit = INITIAL_DISPLAY_LIMIT

            if (!force) {
                val cached = if (langFilter == null) {
                    newReleasesRepository.getFreshPersonalized(repoKey)
                } else {
                    newReleasesRepository.getFreshLanguageSnapshot(langFilter, repoKey)
                }
                if (cached != null && cached.songs.isNotEmpty()) {
                    if (loadGeneration.get() != generation) return@launch
                    synchronized(pendingContinuations) {
                        pendingContinuations.clear()
                        pendingContinuations.addAll(cached.continuations)
                        collectedCandidates.clear()
                        collectedCandidates.addAll(cached.songs)
                    }
                    newReleaseSongs.value = cached.songs
                    canLoadMore.value = cached.continuations.isNotEmpty()
                    isLoading.value = false
                    isRefreshing.value = false
                    error.value = null
                    return@launch
                }
            }

            if (isRefresh && newReleaseSongs.value.isNotEmpty()) {
                isRefreshing.value = true
            } else {
                isLoading.value = true
                if (force) newReleaseSongs.value = emptyList()
            }
            error.value = null
            synchronized(pendingContinuations) {
                pendingContinuations.clear()
                if (force || langFilter != null) {
                    collectedCandidates.clear()
                }
            }

            try {
                val referenceDate = LocalDate.now()
                val targetLanguages: List<MusicLanguage> = if (langFilter != null) {
                    listOfNotNull(MusicLanguages.getByCode(langFilter))
                } else {
                    val effective = cleanLangs.ifEmpty {
                        MusicLanguages.defaultForRegion(countryCode, Locale.getDefault().language)
                    }
                    MusicLanguages.SUPPORTED.filter { it.code in effective }
                        .ifEmpty { MusicLanguages.SUPPORTED.take(2) }
                        .take(3)
                }

                val activeGenres = MusicGenres.SUPPORTED.filter { it.id in cleanGenres }.take(2)
                val includeOfficialHub =
                    langFilter == null || langFilter.equals("en", ignoreCase = true)

                val fetchResult = newReleasesRepository.fetchNewReleases(
                    targetLanguages = targetLanguages,
                    activeGenres = activeGenres,
                    includeOfficialHub = includeOfficialHub,
                    hideExplicit = hideExplicit,
                    hideVideoSongs = hideVideoSongs,
                    hideYoutubeShorts = hideYoutubeShorts,
                    referenceDate = referenceDate,
                    maxToInspect = 42,
                )

                if (loadGeneration.get() != generation) return@launch

                val sorted = HomePersonalization.selectVerifiedNewReleaseSongs(
                    candidates = fetchResult.enrichedCandidates,
                    preferredGenres = cleanGenres,
                    referenceDate = referenceDate,
                    limit = displayLimit,
                )

                synchronized(pendingContinuations) {
                    collectedCandidates.clear()
                    collectedCandidates.addAll(fetchResult.enrichedCandidates)
                    pendingContinuations.clear()
                    pendingContinuations.addAll(fetchResult.continuations)
                }

                newReleaseSongs.value = sorted
                canLoadMore.value = fetchResult.continuations.isNotEmpty()
                if (sorted.isNotEmpty()) {
                    if (langFilter == null) {
                        newReleasesRepository.updatePersonalized(repoKey, sorted, fetchResult.continuations)
                    } else {
                        newReleasesRepository.updateLanguageSnapshot(langFilter, repoKey, sorted, fetchResult.continuations)
                    }
                    error.value = null
                } else {
                    error.value = IllegalStateException("No new releases found")
                }
            } catch (t: Throwable) {
                reportException(t)
                if (loadGeneration.get() == generation && newReleaseSongs.value.isEmpty()) {
                    error.value = t
                }
            } finally {
                if (loadGeneration.get() == generation) {
                    isLoading.value = false
                    isRefreshing.value = false
                }
            }
        }
    }

    fun loadMore() {
        if (isLoading.value || isLoadingMore.value) return
        val tokensToFetch = synchronized(pendingContinuations) {
            buildList {
                repeat(2) {
                    val next = pendingContinuations.removeFirstOrNull() ?: return@repeat
                    add(next)
                }
            }
        }
        if (tokensToFetch.isEmpty()) {
            canLoadMore.value = false
            return
        }

        val generation = loadGeneration.get()
        val langFilter = selectedLanguageCode.value
        isLoadingMore.value = true

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val prefs = context.dataStore.data.first()
                val hideExplicit = prefs[HideExplicitKey] ?: false
                val hideVideoSongs = prefs[HideVideoSongsKey] ?: false
                val hideYoutubeShorts = prefs[HideYoutubeShortsKey] ?: false
                val cleanGenres = MusicGenres.sanitize(prefs[MusicGenresKey] ?: emptySet())
                val cleanLangs = MusicLanguages.sanitize(prefs[MusicLanguagesKey] ?: emptySet())
                val referenceDate = LocalDate.now()

                val fetchedSongs = mutableListOf<SongItem>()
                val nextTokens = mutableListOf<ContinuationToken>()

                coroutineScope {
                    tokensToFetch.map { token ->
                        async(Dispatchers.IO) {
                            when (token) {
                                is ContinuationToken.Playlist -> {
                                    val page = withTimeoutOrNull(QUERY_TIMEOUT_MS) {
                                        YouTube.playlistContinuation(token.token).getOrNull()
                                    }
                                    page to true
                                }
                                is ContinuationToken.Search -> {
                                    val res = withTimeoutOrNull(QUERY_TIMEOUT_MS) {
                                        YouTube.searchContinuation(token.token).getOrNull()
                                    }
                                    res to false
                                }
                            }
                        }
                    }.forEach { job ->
                        val (result, isPlaylist) = job.await()
                        if (isPlaylist) {
                            val page = result as? com.gungun.innertube.pages.PlaylistContinuationPage
                            if (page != null) {
                                fetchedSongs.addAll(page.songs)
                                page.continuation?.takeIf { it.isNotBlank() }?.let {
                                    nextTokens.add(ContinuationToken.Playlist(it))
                                }
                            }
                        } else {
                            val search = result as? com.gungun.innertube.pages.SearchResult
                            if (search != null) {
                                fetchedSongs.addAll(search.items.filterIsInstance<SongItem>())
                                search.continuation?.takeIf { it.isNotBlank() }?.let {
                                    nextTokens.add(ContinuationToken.Search(it))
                                }
                            }
                        }
                    }
                }

                if (loadGeneration.get() != generation) return@launch

                val existingIds = synchronized(pendingContinuations) {
                    collectedCandidates.mapTo(HashSet()) { it.id }
                }
                val newTracks = fetchedSongs
                    .filter { !it.isEpisode && it.id !in existingIds }
                    .filterExplicit(hideExplicit)
                    .filterVideoSongs(hideVideoSongs)
                    .filterYoutubeShorts(hideYoutubeShorts)
                    .distinctBy { it.id }

                val enrichedNew = if (newTracks.isNotEmpty()) {
                    newReleasesRepository.enrichWithReleaseDates(
                        candidates = newTracks,
                        referenceDate = referenceDate,
                        maxToInspect = 36,
                    )
                } else emptyList()

                val updatedSongs: List<SongItem>
                val hasMore: Boolean
                synchronized(pendingContinuations) {
                    collectedCandidates.addAll(enrichedNew)
                    nextTokens.forEach { next ->
                        if (!pendingContinuations.contains(next)) {
                            pendingContinuations.addLast(next)
                        }
                    }
                    displayLimit += PAGE_INCREMENT
                    updatedSongs = HomePersonalization.selectVerifiedNewReleaseSongs(
                        candidates = collectedCandidates,
                        preferredGenres = cleanGenres,
                        referenceDate = referenceDate,
                        limit = displayLimit,
                    )
                    hasMore = pendingContinuations.isNotEmpty()
                }

                if (loadGeneration.get() != generation) return@launch

                newReleaseSongs.value = updatedSongs
                canLoadMore.value = hasMore
                val repoKey = buildRepoKey(langFilter, cleanLangs, cleanGenres)
                if (updatedSongs.isNotEmpty()) {
                    val remainingTokens = synchronized(pendingContinuations) { pendingContinuations.toList() }
                    if (langFilter == null) {
                        newReleasesRepository.updatePersonalized(repoKey, updatedSongs, remainingTokens)
                    } else {
                        newReleasesRepository.updateLanguageSnapshot(langFilter, repoKey, updatedSongs, remainingTokens)
                    }
                }
            } catch (t: Throwable) {
                reportException(t)
            } finally {
                if (loadGeneration.get() == generation) {
                    isLoadingMore.value = false
                }
            }
        }
    }

    private fun buildRepoKey(
        langFilter: String?,
        cleanLangs: Set<String>,
        cleanGenres: Set<String>,
    ): String =
        if (langFilter == null) {
            "${cleanLangs.sorted().joinToString(",")}:${cleanGenres.sorted().joinToString(",")}"
        } else {
            "lang:$langFilter:${cleanGenres.sorted().joinToString(",")}"
        }
}
