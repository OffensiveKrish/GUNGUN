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
import com.gungun.innertube.models.PlaylistItem
import com.gungun.innertube.models.filterExplicit
import com.gungun.innertube.models.filterVideoSongs
import com.gungun.innertube.models.filterYoutubeShorts
import com.gungun.innertube.pages.BrowseResult
import com.gungun.music.constants.HideExplicitKey
import com.gungun.music.constants.HideVideoSongsKey
import com.gungun.music.constants.HideYoutubeShortsKey
import com.gungun.music.constants.MusicLanguagesKey
import com.gungun.music.models.MusicLanguages
import com.gungun.music.utils.dataStore
import com.gungun.music.utils.get
import com.gungun.music.utils.reportException
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class YouTubeBrowseViewModel
@Inject
constructor(
    @ApplicationContext val context: Context,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val browseId = savedStateHandle.get<String>("browseId").orEmpty()
    private val params = savedStateHandle.get<String>("params")
    val initialTitle: String? = savedStateHandle.get<String>("title")?.takeIf { it.isNotBlank() }
    private val queryArg: String? = savedStateHandle.get<String>("query")?.takeIf { it.isNotBlank() }

    val result = MutableStateFlow<BrowseResult?>(null)
    val isLoading = MutableStateFlow(true)

    init {
        load()
    }

    fun load() {
        viewModelScope.launch(Dispatchers.IO) {
            isLoading.value = true
            try {
                val hideExplicit = context.dataStore.get(HideExplicitKey, false)
                val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
                val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)
                val rawSelectedLangs = MusicLanguages.sanitize(context.dataStore.get(MusicLanguagesKey, emptySet()))
                val locale = Locale.getDefault()
                val effectiveLanguages = rawSelectedLangs.ifEmpty {
                    MusicLanguages.defaultForRegion(locale.country.ifBlank { "IN" }, locale.language)
                }
                val langEntries = MusicLanguages.SUPPORTED.filter { it.code in effectiveLanguages }.take(3)

                val isSyntheticCategory = browseId == "custom_mood_genre" || browseId.isBlank()
                val initialCategoryName = initialTitle ?: queryArg ?: ""
                val matchedLanguageCategory =
                    MusicLanguages.SUPPORTED.firstOrNull {
                        initialCategoryName.equals(it.name, ignoreCase = true) ||
                            initialCategoryName.equals("${it.name} Hits", ignoreCase = true)
                    }
                val searchBaseRaw = queryArg ?: initialTitle.orEmpty()
                val prefixedLang = MusicLanguages.SUPPORTED.firstOrNull {
                    searchBaseRaw.startsWith("${it.name} ", ignoreCase = true)
                }
                val searchBase = if (prefixedLang != null) {
                    searchBaseRaw.substring(prefixedLang.name.length).trim()
                } else {
                    searchBaseRaw
                }
                val shouldLocalizeCategoryPlaylists =
                    (isSyntheticCategory || browseId == "FEmusic_moods_and_genres_category") &&
                        searchBaseRaw.isNotBlank()

                val displayTitle = initialTitle?.takeIf { it.isNotBlank() } ?: searchBaseRaw.ifBlank { null }

                coroutineScope {
                    val browseDeferred = if (!isSyntheticCategory) {
                        async(Dispatchers.IO) {
                            withTimeoutOrNull(10_000L) {
                                YouTube.browse(browseId, params).getOrNull()
                            }?.filterExplicit(hideExplicit)
                                ?.filterVideoSongs(hideVideoSongs)
                                ?.filterYoutubeShorts(hideYoutubeShorts)
                        }
                    } else {
                        null
                    }

                    val localizedDeferred = if (shouldLocalizeCategoryPlaylists) {
                        val targetLangs = when {
                            matchedLanguageCategory != null -> listOf(matchedLanguageCategory)
                            prefixedLang != null -> listOf(prefixedLang)
                            else -> langEntries
                        }
                        async(Dispatchers.IO) {
                            coroutineScope {
                                targetLangs.map { lang ->
                                    async(Dispatchers.IO) {
                                        val effectiveQuery =
                                            if (matchedLanguageCategory != null) {
                                                "${lang.name} Top Hits Playlist"
                                            } else {
                                                "${lang.name} $searchBase Playlist"
                                            }
                                        val directPlaylists = withTimeoutOrNull(7_000L) {
                                            YouTube.search(
                                                effectiveQuery,
                                                YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST,
                                            ).getOrNull()
                                        }?.items
                                            .orEmpty()
                                            .filterIsInstance<PlaylistItem>()
                                            .filterExplicit(hideExplicit)
                                            .filterYoutubeShorts(hideYoutubeShorts)

                                        val featuredPlaylists = if (directPlaylists.size >= 4) {
                                            emptyList()
                                        } else {
                                            val fallbackFeaturedQuery =
                                                if (matchedLanguageCategory != null) {
                                                    "${lang.name} Hits"
                                                } else {
                                                    "${lang.name} $searchBase"
                                                }
                                            withTimeoutOrNull(6_000L) {
                                                YouTube.search(
                                                    fallbackFeaturedQuery,
                                                    YouTube.SearchFilter.FILTER_FEATURED_PLAYLIST,
                                                ).getOrNull()
                                            }?.items
                                                .orEmpty()
                                                .filterIsInstance<PlaylistItem>()
                                                .filterExplicit(hideExplicit)
                                                .filterYoutubeShorts(hideYoutubeShorts)
                                        }

                                        val combinedPlaylists = (directPlaylists + featuredPlaylists)
                                            .distinctBy { it.id }
                                            .take(16)

                                        val finalItems = if (combinedPlaylists.isNotEmpty()) {
                                            combinedPlaylists
                                        } else {
                                            val summary = withTimeoutOrNull(7_000L) {
                                                YouTube.searchSummary("${lang.name} ${if (matchedLanguageCategory != null) "Top" else searchBase} Playlists").getOrNull()
                                            }
                                            val summaryItems = summary?.summaries
                                                .orEmpty()
                                                .flatMap { it.items }
                                                .filterExplicit(hideExplicit)
                                                .filterVideoSongs(hideVideoSongs)
                                                .filterYoutubeShorts(hideYoutubeShorts)
                                                .distinctBy { it.id }
                                            val playlistsOnly = summaryItems.filterIsInstance<PlaylistItem>()
                                            playlistsOnly.take(16)
                                        }

                                        if (finalItems.isEmpty()) {
                                            null
                                        } else {
                                            BrowseResult.Item(
                                                title =
                                                    if (matchedLanguageCategory != null) {
                                                        "${lang.name} Top Playlists"
                                                    } else {
                                                        val cleanSubtitle = (searchBase.ifBlank { displayTitle.orEmpty() }).trim()
                                                        if (cleanSubtitle.startsWith("${lang.name} ", ignoreCase = true) ||
                                                            cleanSubtitle.equals(lang.name, ignoreCase = true)
                                                        ) {
                                                            "$cleanSubtitle Playlists"
                                                        } else {
                                                            "${lang.name} $cleanSubtitle Playlists".trim()
                                                        }
                                                    },
                                                items = finalItems,
                                            )
                                        }
                                    }
                                }.awaitAll().filterNotNull()
                            }
                        }
                    } else {
                        null
                    }

                    // Publish localized playlists as soon as ready (playlists first!), then merge YouTube browse shelves
                    val localizedShelves = localizedDeferred?.await().orEmpty()
                    if (localizedShelves.isNotEmpty()) {
                        result.value = BrowseResult(
                            title = displayTitle,
                            items = localizedShelves,
                        )
                    }

                    val baseResult = browseDeferred?.await()
                    val existingShelves = baseResult?.items.orEmpty()
                    val (playlistShelves, otherShelves) = existingShelves.partition { shelf ->
                        shelf.items.any { it is PlaylistItem }
                    }
                    val orderedExistingShelves = playlistShelves + otherShelves

                    val seenIds = HashSet<String>()
                    val mergedShelves = buildList {
                        for (shelf in localizedShelves) {
                            val unique = shelf.items.filter { seenIds.add(it.id) }
                            if (unique.isNotEmpty()) add(shelf.copy(items = unique))
                        }
                        for (shelf in orderedExistingShelves) {
                            val unique = shelf.items.filter { seenIds.add(it.id) }
                            if (unique.isNotEmpty()) add(shelf.copy(items = unique))
                        }
                    }

                    val finalTitle =
                        displayTitle
                            ?: baseResult?.title?.takeIf { it.isNotBlank() }
                    result.value = BrowseResult(
                        title = finalTitle,
                        items = mergedShelves,
                    )
                }
            } catch (e: Exception) {
                reportException(e)
                if (result.value == null) {
                    result.value = BrowseResult(title = initialTitle, items = emptyList())
                }
            } finally {
                isLoading.value = false
            }
        }
    }
}
