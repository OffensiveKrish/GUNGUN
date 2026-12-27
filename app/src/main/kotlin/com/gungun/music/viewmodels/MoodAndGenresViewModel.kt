/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gungun.innertube.YouTube
import com.gungun.innertube.models.BrowseEndpoint
import com.gungun.innertube.models.PlaylistItem
import com.gungun.innertube.models.filterExplicit
import com.gungun.innertube.models.filterYoutubeShorts
import com.gungun.innertube.pages.MoodAndGenres
import com.gungun.music.constants.ContentCountryKey
import com.gungun.music.constants.HideExplicitKey
import com.gungun.music.constants.HideYoutubeShortsKey
import com.gungun.music.constants.MusicGenresKey
import com.gungun.music.constants.MusicLanguagesKey
import com.gungun.music.constants.SYSTEM_DEFAULT
import com.gungun.music.models.DiscoverySectionsRepository
import com.gungun.music.models.HomeGenreMoodCard
import com.gungun.music.models.HomePersonalization
import com.gungun.music.models.MusicGenres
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
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull

@HiltViewModel
class MoodAndGenresViewModel
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val discoverySectionsRepository: DiscoverySectionsRepository,
) : ViewModel() {

    val moodAndGenres = MutableStateFlow<List<MoodAndGenres>?>(null)

    private val _featuredCards = MutableStateFlow<List<HomeGenreMoodCard>>(emptyList())
    val featuredCards = _featuredCards.asStateFlow()

    private val _selectedLanguageCode = MutableStateFlow<String?>(null)
    val selectedLanguageCode = _selectedLanguageCode.asStateFlow()

    private val _userLanguages = MutableStateFlow<Set<String>>(emptySet())
    val userLanguages = _userLanguages.asStateFlow()

    private val _userGenres = MutableStateFlow<Set<String>>(emptySet())
    val userGenres = _userGenres.asStateFlow()

    val isLoading = MutableStateFlow(true)
    val isRefreshing = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)

    private var loadJob: Job? = null
    private val generation = AtomicLong(0L)
    private var rawCatalog: List<MoodAndGenres> = emptyList()
    private val artworkCache = ConcurrentHashMap<String, List<PlaylistItem>>()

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
                        loadMoodAndGenres(force = false)
                    } else {
                        artworkCache.clear()
                        loadMoodAndGenres(force = true)
                    }
                }
        }
    }

    fun selectLanguage(langCode: String?) {
        val clean = langCode?.lowercase()?.takeIf { MusicLanguages.getByCode(it) != null }
        if (_selectedLanguageCode.value == clean && moodAndGenres.value != null) return
        _selectedLanguageCode.value = clean
        loadMoodAndGenres(force = false)
    }

    fun loadMoodAndGenres(
        force: Boolean = false,
        isRefresh: Boolean = false,
    ) {
        loadJob?.cancel()
        val gen = generation.incrementAndGet()
        val langCode = _selectedLanguageCode.value

        loadJob = viewModelScope.launch(Dispatchers.IO) {
            val prefs = context.dataStore.data.first()
            val cleanLangs = MusicLanguages.sanitize(prefs[MusicLanguagesKey] ?: emptySet())
            val cleanGenres = MusicGenres.sanitize(prefs[MusicGenresKey] ?: emptySet())
            val hideExplicit = prefs[HideExplicitKey] ?: false
            val hideYoutubeShorts = prefs[HideYoutubeShortsKey] ?: false
            val country = prefs[ContentCountryKey]?.takeIf { it != SYSTEM_DEFAULT }
                ?: Locale.getDefault().country
            val effectiveDefaults = MusicLanguages.defaultForRegion(country, Locale.getDefault().language)

            _userLanguages.value = cleanLangs
            _userGenres.value = cleanGenres

            val prefKey = "${cleanLangs.sorted().joinToString(",")}:${cleanGenres.sorted().joinToString(",")}"
            if (!force && langCode == null) {
                discoverySectionsRepository.getFreshGenreMoodCardsSnapshot(prefKey)?.let { cachedCards ->
                    if (cachedCards.isNotEmpty()) {
                        _featuredCards.value = cachedCards
                    }
                }
            }

            if (isRefresh && (moodAndGenres.value != null || _featuredCards.value.isNotEmpty())) {
                isRefreshing.value = true
            } else if (moodAndGenres.value == null) {
                isLoading.value = true
            }
            error.value = null

            val effectiveLanguages = if (langCode != null) {
                setOf(langCode)
            } else {
                cleanLangs.ifEmpty { effectiveDefaults }
            }

            try {
                if (force || rawCatalog.isEmpty()) {
                    YouTube
                        .moodAndGenres()
                        .onSuccess { categories ->
                            rawCatalog = categories
                        }.onFailure { t ->
                            reportException(t)
                            if (rawCatalog.isEmpty()) {
                                error.value = t.message ?: "Failed to load"
                            }
                        }
                }

                if (generation.get() != gen) return@launch

                val catalog = rawCatalog
                val personalized = HomePersonalization.personalizeMoodAndGenres(
                    categories = catalog,
                    selectedLanguages = effectiveLanguages,
                    selectedGenres = cleanGenres,
                )
                val existingCanonical = personalized
                    .flatMap { it.items }
                    .mapTo(HashSet()) { MusicGenres.canonicalMoodKey(it.title) }

                val missingMoods = MusicGenres.ESSENTIAL_MOODS
                    .filter { it.id !in existingCanonical }
                    .map { mood ->
                        MoodAndGenres.Item(
                            title = mood.label,
                            stripeColor = mood.accentStart,
                            endpoint = BrowseEndpoint("custom_mood_genre", mood.queryKeyword),
                        )
                    }

                if (personalized.isNotEmpty() || missingMoods.isNotEmpty()) {
                    moodAndGenres.value = if (missingMoods.isNotEmpty()) {
                        personalized + MoodAndGenres(title = "Popular Indian Moods", items = missingMoods)
                    } else {
                        personalized
                    }
                }

                // Build featured visual cards immediately from catalog + local cache, then enrich artwork
                fun publishCards(limit: Int = 12) {
                    val activeLangs = MusicLanguages.SUPPORTED.filter { it.code in effectiveLanguages }
                        .ifEmpty { MusicLanguages.SUPPORTED.take(2) }
                        .take(3)
                    val prefix = "${activeLangs.joinToString(",") { it.code }}:$hideExplicit:$hideYoutubeShorts"
                    val playlistMap = HashMap<String, List<PlaylistItem>>()
                    for ((key, value) in artworkCache) {
                        if (key.endsWith("|$prefix")) {
                            playlistMap[key.substringBefore('|')] = value
                        }
                    }
                    val built = HomePersonalization.buildTopGenreMoodCards(
                        catalogCategories = catalog,
                        exploreItems = emptyList(),
                        selectedLanguages = effectiveLanguages,
                        defaultLanguages = effectiveDefaults,
                        selectedGenres = cleanGenres,
                        playlistsByCardId = playlistMap,
                        limit = limit,
                    )
                    if (built.isNotEmpty()) {
                        _featuredCards.value = built
                        if (langCode == null && built.any { !it.thumbnailUrl.isNullOrBlank() }) {
                            discoverySectionsRepository.updateGenreMoodCardsSnapshot(prefKey, built)
                        }
                    }
                }

                if (_featuredCards.value.isEmpty() || langCode != null) {
                    publishCards()
                }
                isLoading.value = false

                // Enrich missing card artwork in background without blocking screen interactivity
                val activeLangs = MusicLanguages.SUPPORTED.filter { it.code in effectiveLanguages }
                    .ifEmpty { MusicLanguages.SUPPORTED.take(2) }
                    .take(3)
                val prefix = "${activeLangs.joinToString(",") { it.code }}:$hideExplicit:$hideYoutubeShorts"
                val semaphore = Semaphore(4)
                val cardsToFetch = _featuredCards.value.take(10)
                coroutineScope {
                    cardsToFetch.mapIndexed { idx, card ->
                        async(Dispatchers.IO) {
                            if (generation.get() != gen) return@async
                            val cacheKey = "${card.id}|$prefix"
                            if (!force && (!card.thumbnailUrl.isNullOrBlank() || !artworkCache[cacheKey].isNullOrEmpty())) {
                                return@async
                            }
                            val targetLang = card.targetLanguageCode?.let { MusicLanguages.getByCode(it) }
                                ?: activeLangs[idx % activeLangs.size]
                            val playlists = semaphore.withPermit {
                                val fromBrowse = card.browseEndpoint?.let { ep ->
                                    withTimeoutOrNull(6_000L) {
                                        YouTube.browse(ep.browseId, ep.params).getOrNull()
                                    }?.items.orEmpty()
                                        .flatMap { it.items }
                                        .filterIsInstance<PlaylistItem>()
                                        .filterExplicit(hideExplicit)
                                        .filterYoutubeShorts(hideYoutubeShorts)
                                }.orEmpty()
                                val fromSearch = withTimeoutOrNull(6_000L) {
                                    YouTube.search(
                                        "${targetLang.name} ${card.queryKeyword} Playlist",
                                        YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST,
                                    ).getOrNull()
                                }?.items.orEmpty()
                                    .filterIsInstance<PlaylistItem>()
                                    .filterExplicit(hideExplicit)
                                    .filterYoutubeShorts(hideYoutubeShorts)
                                (fromSearch + fromBrowse)
                                    .filter { !it.thumbnail.isNullOrBlank() }
                                    .distinctBy { it.id }
                            }
                            if (playlists.isNotEmpty() && generation.get() == gen) {
                                artworkCache[cacheKey] = playlists
                                publishCards()
                            }
                        }
                    }.forEach { it.await() }
                }
            } catch (t: Throwable) {
                reportException(t)
                if (generation.get() == gen && moodAndGenres.value.isNullOrEmpty()) {
                    error.value = t.message ?: "Failed to load"
                }
            } finally {
                if (generation.get() == gen) {
                    isLoading.value = false
                    isRefreshing.value = false
                }
            }
        }
    }
}
