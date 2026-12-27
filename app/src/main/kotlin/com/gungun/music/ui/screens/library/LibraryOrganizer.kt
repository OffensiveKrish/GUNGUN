/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.screens.library

import com.gungun.music.constants.MixSortType
import com.gungun.music.db.entities.Album
import com.gungun.music.db.entities.Artist
import com.gungun.music.db.entities.Playlist
import com.gungun.music.db.entities.PodcastEntity
import com.gungun.music.db.entities.Song
import com.gungun.music.extensions.matchesNormalizedQuery
import com.gungun.music.extensions.reversed
import java.text.Collator
import java.time.LocalDateTime

enum class LibraryRootTab {
    MUSIC,
    PODCASTS,
}

enum class LibraryMusicSection {
    OVERVIEW,
    PLAYLISTS,
    SONGS,
    ALBUMS,
    ARTISTS,
}

object LibraryOrganizer {
    private val SCRIPT_LANGUAGE_CODEPOINTS: List<Pair<String, IntRange>> = listOf(
        "hi" to (0x0900..0x097F), // Devanagari
        "bn" to (0x0980..0x09FF), // Bengali / Assamese
        "pa" to (0x0A00..0x0A7F), // Gurmukhi
        "gu" to (0x0A80..0x0AFF), // Gujarati
        "or" to (0x0B00..0x0B7F), // Odia
        "ta" to (0x0B80..0x0BFF), // Tamil
        "te" to (0x0C00..0x0C7F), // Telugu
        "kn" to (0x0C80..0x0CFF), // Kannada
        "ml" to (0x0D00..0x0D7F), // Malayalam
        "ur" to (0x0600..0x06FF), // Urdu / Arabic script
    )

    fun <T> applyCardOrder(
        entries: List<T>,
        rawOrder: String,
        idOf: (T) -> String,
    ): List<T> {
        val savedIds = rawOrder.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (savedIds.isEmpty()) return entries
        val byId = entries.associateBy(idOf)
        val ordered = savedIds.mapNotNull { byId[it] }
        val orderedIds = ordered.map(idOf).toSet()
        return ordered + entries.filter { idOf(it) !in orderedIds }
    }

    /**
     * Detects explicit script language codes (plus "en" for Latin letters) from text
     * so users can optionally filter saved items by language without ever hiding
     * saved music when "All" is selected.
     */
    fun detectScriptLanguageCodes(vararg texts: String?): Set<String> {
        val found = linkedSetOf<String>()
        var hasLatinLetter = false
        for (raw in texts) {
            val text = raw ?: continue
            for (ch in text) {
                val code = ch.code
                val matched = SCRIPT_LANGUAGE_CODEPOINTS.firstOrNull { (_, range) -> code in range }
                if (matched != null) {
                    found.add(matched.first)
                } else if ((ch in 'A'..'Z') || (ch in 'a'..'z')) {
                    hasLatinLetter = true
                }
            }
        }
        if (hasLatinLetter && found.isEmpty()) {
            found.add("en")
        }
        return found
    }

    fun <T> availableScriptLanguageCodes(
        items: List<T>,
        textExtractor: (T) -> List<String?>,
    ): List<String> {
        val found = linkedSetOf<String>()
        items.forEach { item ->
            found.addAll(detectScriptLanguageCodes(*textExtractor(item).toTypedArray()))
        }
        return if (found.size >= 2) found.toList() else emptyList()
    }

    fun matchesLanguageFilter(
        languageCode: String?,
        vararg texts: String?,
    ): Boolean {
        if (languageCode.isNullOrBlank()) return true
        return languageCode in detectScriptLanguageCodes(*texts)
    }

    fun filterAndSortPlaylists(
        playlists: List<Playlist>,
        normalizedQuery: String,
        sortType: MixSortType,
        sortDescending: Boolean,
        collator: Collator,
    ): List<Playlist> {
        val filtered =
            playlists
                .filter { matchesNormalizedQuery(normalizedQuery, it.playlist.name) }
                .distinctBy { it.id }
        return sortByMixType(
            items = filtered,
            sortType = sortType,
            sortDescending = sortDescending,
            collator = collator,
            createDateOf = { it.playlist.createdAt },
            lastUpdatedOf = { it.playlist.lastUpdateTime },
            nameOf = { it.playlist.name },
        )
    }

    fun filterAndSortSongs(
        songs: List<Song>,
        normalizedQuery: String,
        sortType: MixSortType,
        sortDescending: Boolean,
        collator: Collator,
        downloadedIds: Set<String> = emptySet(),
        offlineOnly: Boolean = false,
        languageCode: String? = null,
    ): List<Song> {
        val filtered =
            songs
                .filterNot { it.song.isEpisode }
                .filter { item ->
                    if (offlineOnly && item.id !in downloadedIds && !item.song.isDownloaded) {
                        return@filter false
                    }
                    val artistNames = item.orderedArtists.map { it.name }.toTypedArray()
                    val queryMatch = matchesNormalizedQuery(
                        normalizedQuery,
                        item.song.title,
                        item.song.albumName,
                        *artistNames,
                    )
                    queryMatch && matchesLanguageFilter(languageCode, item.song.title, item.song.albumName, *artistNames)
                }.distinctBy { it.id }
        return sortByMixType(
            items = filtered,
            sortType = sortType,
            sortDescending = sortDescending,
            collator = collator,
            createDateOf = { it.song.inLibrary ?: it.song.likedDate ?: it.song.dateDownload ?: it.song.dateModified },
            lastUpdatedOf = { it.song.dateModified ?: it.song.inLibrary ?: it.song.likedDate ?: it.song.dateDownload },
            nameOf = { it.song.title },
        )
    }

    fun filterAndSortEpisodes(
        episodes: List<Song>,
        normalizedQuery: String,
        sortType: MixSortType,
        sortDescending: Boolean,
        collator: Collator,
    ): List<Song> {
        val filtered =
            episodes
                .filter { item ->
                    val artistNames = item.orderedArtists.map { it.name }.toTypedArray()
                    matchesNormalizedQuery(
                        normalizedQuery,
                        item.song.title,
                        item.song.albumName,
                        *artistNames,
                    )
                }.distinctBy { it.id }
        return sortByMixType(
            items = filtered,
            sortType = sortType,
            sortDescending = sortDescending,
            collator = collator,
            createDateOf = { it.song.inLibrary ?: it.song.dateDownload ?: it.song.dateModified },
            lastUpdatedOf = { it.song.dateModified ?: it.song.inLibrary ?: it.song.dateDownload },
            nameOf = { it.song.title },
        )
    }

    fun filterAndSortAlbums(
        albums: List<Album>,
        normalizedQuery: String,
        sortType: MixSortType,
        sortDescending: Boolean,
        collator: Collator,
        languageCode: String? = null,
    ): List<Album> {
        val filtered =
            albums
                .filter { item ->
                    val artistNames = item.artists.map { it.name }.toTypedArray()
                    matchesNormalizedQuery(normalizedQuery, item.album.title, *artistNames) &&
                        matchesLanguageFilter(languageCode, item.album.title, *artistNames)
                }.distinctBy { it.id }
        return sortByMixType(
            items = filtered,
            sortType = sortType,
            sortDescending = sortDescending,
            collator = collator,
            createDateOf = { it.album.bookmarkedAt },
            lastUpdatedOf = { it.album.lastUpdateTime },
            nameOf = { it.album.title },
        )
    }

    fun filterAndSortArtists(
        artists: List<Artist>,
        normalizedQuery: String,
        sortType: MixSortType,
        sortDescending: Boolean,
        collator: Collator,
        languageCode: String? = null,
    ): List<Artist> {
        val filtered =
            artists
                .filter { item ->
                    matchesNormalizedQuery(normalizedQuery, item.artist.name) &&
                        matchesLanguageFilter(languageCode, item.artist.name)
                }.distinctBy { it.id }
        return sortByMixType(
            items = filtered,
            sortType = sortType,
            sortDescending = sortDescending,
            collator = collator,
            createDateOf = { it.artist.bookmarkedAt },
            lastUpdatedOf = { it.artist.lastUpdateTime },
            nameOf = { it.artist.name },
        )
    }

    fun filterAndSortPodcasts(
        podcasts: List<PodcastEntity>,
        normalizedQuery: String,
        sortType: MixSortType,
        sortDescending: Boolean,
        collator: Collator,
    ): List<PodcastEntity> {
        val filtered =
            podcasts
                .filter { matchesNormalizedQuery(normalizedQuery, it.title, it.author) }
                .distinctBy { it.id }
        return sortByMixType(
            items = filtered,
            sortType = sortType,
            sortDescending = sortDescending,
            collator = collator,
            createDateOf = { it.bookmarkedAt ?: it.lastUpdateTime },
            lastUpdatedOf = { it.lastUpdateTime },
            nameOf = { it.title },
        )
    }

    private fun <T> sortByMixType(
        items: List<T>,
        sortType: MixSortType,
        sortDescending: Boolean,
        collator: Collator,
        createDateOf: (T) -> LocalDateTime?,
        lastUpdatedOf: (T) -> LocalDateTime?,
        nameOf: (T) -> String,
    ): List<T> {
        val sorted =
            when (sortType) {
                MixSortType.CREATE_DATE -> items.sortedBy { createDateOf(it) ?: LocalDateTime.MIN }
                MixSortType.LAST_UPDATED -> items.sortedBy { lastUpdatedOf(it) ?: LocalDateTime.MIN }
                MixSortType.NAME -> items.sortedWith(compareBy(collator) { nameOf(it) })
            }
        return sorted.reversed(sortDescending)
    }
}
