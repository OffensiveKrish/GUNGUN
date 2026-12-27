/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.screens.library

import com.gungun.music.constants.MixSortType
import com.gungun.music.db.entities.ArtistEntity
import com.gungun.music.db.entities.PodcastEntity
import com.gungun.music.db.entities.Song
import com.gungun.music.db.entities.SongEntity
import org.junit.Assert.assertEquals
import org.junit.Test
import java.text.Collator
import java.time.LocalDateTime
import java.util.Locale

class LibraryOrganizerTest {
    private val collator: Collator = Collator.getInstance(Locale.ENGLISH).apply {
        strength = Collator.PRIMARY
    }

    @Test
    fun applyCardOrder_prioritizesSavedIdsAndAppendsNewItems() {
        val entries = listOf("smart:liked", "smart:downloaded", "smart:recent", "smart:playlists")
        val result = LibraryOrganizer.applyCardOrder(
            entries = entries,
            rawOrder = "smart:playlists,smart:removed,smart:liked",
            idOf = { it },
        )
        assertEquals(
            listOf("smart:playlists", "smart:liked", "smart:downloaded", "smart:recent"),
            result,
        )
    }

    @Test
    fun filterAndSortSongs_excludesPodcastEpisodesAndDeduplicatesIds() {
        val musicA = song("s1", "Arijit Hit", isEpisode = false, inLibrary = LocalDateTime.of(2026, 1, 2, 10, 0))
        val musicADup = song("s1", "Arijit Hit", isEpisode = false, inLibrary = LocalDateTime.of(2026, 1, 2, 10, 0))
        val episode = song("e1", "Podcast Ep 1", isEpisode = true, inLibrary = LocalDateTime.of(2026, 1, 3, 10, 0))
        val musicB = song("s2", "Bengali Breeze", isEpisode = false, inLibrary = LocalDateTime.of(2026, 1, 1, 10, 0))

        val result = LibraryOrganizer.filterAndSortSongs(
            songs = listOf(musicA, musicADup, episode, musicB),
            normalizedQuery = "",
            sortType = MixSortType.NAME,
            sortDescending = false,
            collator = collator,
        )
        assertEquals(listOf("s1", "s2"), result.map { it.id })
    }

    @Test
    fun filterAndSortSongs_respectsCreateDateAndDescendingOrder() {
        val older = song("s1", "Alpha", inLibrary = LocalDateTime.of(2026, 1, 1, 8, 0))
        val newer = song("s2", "Beta", inLibrary = LocalDateTime.of(2026, 2, 1, 8, 0))

        val desc = LibraryOrganizer.filterAndSortSongs(
            songs = listOf(older, newer),
            normalizedQuery = "",
            sortType = MixSortType.CREATE_DATE,
            sortDescending = true,
            collator = collator,
        )
        val asc = LibraryOrganizer.filterAndSortSongs(
            songs = listOf(older, newer),
            normalizedQuery = "",
            sortType = MixSortType.CREATE_DATE,
            sortDescending = false,
            collator = collator,
        )
        assertEquals(listOf("s2", "s1"), desc.map { it.id })
        assertEquals(listOf("s1", "s2"), asc.map { it.id })
    }

    @Test
    fun filterAndSortSongs_offlineOnlyFiltersStrictlyGenuineDownloads() {
        val downloaded = song("s1", "Downloaded Track", isDownloaded = true)
        val streamedOnly = song("s2", "Streamed Track", isDownloaded = false)

        val allSongs = LibraryOrganizer.filterAndSortSongs(
            songs = listOf(downloaded, streamedOnly),
            normalizedQuery = "",
            sortType = MixSortType.NAME,
            sortDescending = false,
            collator = collator,
            downloadedIds = setOf("s1"),
            offlineOnly = false,
        )
        val offlineSongs = LibraryOrganizer.filterAndSortSongs(
            songs = listOf(downloaded, streamedOnly),
            normalizedQuery = "",
            sortType = MixSortType.NAME,
            sortDescending = false,
            collator = collator,
            downloadedIds = setOf("s1"),
            offlineOnly = true,
        )
        assertEquals(listOf("s1", "s2"), allSongs.map { it.id })
        assertEquals(listOf("s1"), offlineSongs.map { it.id })
    }

    @Test
    fun filterAndSortSongs_languageFilterNeverHidesSavedSongsWhenAllSelected() {
        val bengali = song("s1", "আমার গান")
        val hindi = song("s2", "मेरा गीत")
        val english = song("s3", "Midnight Groove")

        val all = LibraryOrganizer.filterAndSortSongs(
            songs = listOf(bengali, hindi, english),
            normalizedQuery = "",
            sortType = MixSortType.NAME,
            sortDescending = false,
            collator = collator,
            languageCode = null,
        )
        val onlyBengali = LibraryOrganizer.filterAndSortSongs(
            songs = listOf(bengali, hindi, english),
            normalizedQuery = "",
            sortType = MixSortType.NAME,
            sortDescending = false,
            collator = collator,
            languageCode = "bn",
        )
        assertEquals(3, all.size)
        assertEquals(listOf("s1"), onlyBengali.map { it.id })
        assertEquals(listOf("bn", "hi", "en"), LibraryOrganizer.availableScriptLanguageCodes(listOf(bengali, hindi, english)) { listOf(it.song.title) })
    }

    @Test
    fun filterAndSortPodcastsAndEpisodes_keepPodcastsOrganizableSeparately() {
        val podA = PodcastEntity(
            id = "p1",
            title = "Tech Pulse",
            author = "Krish",
            bookmarkedAt = LocalDateTime.of(2026, 1, 5, 9, 0),
            lastUpdateTime = LocalDateTime.of(2026, 3, 1, 9, 0),
        )
        val podB = PodcastEntity(
            id = "p2",
            title = "Story Hour",
            author = "Ananya",
            bookmarkedAt = LocalDateTime.of(2026, 1, 10, 9, 0),
            lastUpdateTime = LocalDateTime.of(2026, 2, 1, 9, 0),
        )
        val ep = song("e1", "Episode 1: Audio Craft", isEpisode = true)

        val byAuthor = LibraryOrganizer.filterAndSortPodcasts(
            podcasts = listOf(podA, podB),
            normalizedQuery = "ananya",
            sortType = MixSortType.NAME,
            sortDescending = false,
            collator = collator,
        )
        assertEquals(listOf("p2"), byAuthor.map { it.id })

        val episodes = LibraryOrganizer.filterAndSortEpisodes(
            episodes = listOf(ep),
            normalizedQuery = "audio",
            sortType = MixSortType.NAME,
            sortDescending = false,
            collator = collator,
        )
        assertEquals(listOf("e1"), episodes.map { it.id })
    }

    private fun song(
        id: String,
        title: String,
        isEpisode: Boolean = false,
        isDownloaded: Boolean = false,
        inLibrary: LocalDateTime? = null,
    ): Song = Song(
        song = SongEntity(
            id = id,
            title = title,
            isEpisode = isEpisode,
            isDownloaded = isDownloaded,
            inLibrary = inLibrary,
        ),
        artists = listOf(ArtistEntity(id = "a1", name = "Artist One")),
    )
}
