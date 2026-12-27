/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.models

import com.gungun.innertube.models.AlbumItem
import com.gungun.innertube.models.Artist
import com.gungun.innertube.models.BrowseEndpoint
import com.gungun.innertube.models.PlaylistItem
import com.gungun.innertube.models.SongItem
import com.gungun.innertube.pages.ChartsPage
import com.gungun.innertube.pages.HomePage
import com.gungun.innertube.pages.MoodAndGenres
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HomePersonalizationTest {
    private fun song(id: String, title: String = id) =
        SongItem(
            id = id,
            title = title,
            artists = listOf(Artist(name = "Artist", id = "a_$id")),
            thumbnail = "",
        )

    @Test
    fun prioritizeSectionsFloatsMatchingGenresFirst() {
        val sections = listOf(
            HomePage.Section("Trending Hits", "Bengali", null, null, listOf(song("1"))),
            HomePage.Section("Romantic Hits", "Bengali", null, null, listOf(song("2"))),
            HomePage.Section("Chill Vibes", "Hindi", null, null, listOf(song("3"))),
            HomePage.Section("Top Albums", "Hindi", null, null, listOf(song("4"))),
        )
        val ordered = HomePersonalization.prioritizeSections(sections, setOf("romance", "chill"))
        assertEquals(
            listOf("Romantic Hits", "Chill Vibes", "Trending Hits", "Top Albums"),
            ordered.map { it.title },
        )
    }

    @Test
    fun deduplicateSectionsRemovesCrossShelfAndExcludedDuplicates() {
        val sections = listOf(
            HomePage.Section("S1", "Bengali", null, null, listOf(song("a"), song("b"), song("c"))),
            HomePage.Section("S2", "Bengali", null, null, listOf(song("b"), song("c"), song("d"))),
            HomePage.Section("S3", "Bengali", null, null, listOf(song("a"), song("d"))),
        )
        val deduped = HomePersonalization.deduplicateSections(sections, excludeIds = setOf("a"))
        assertEquals(2, deduped.size)
        assertEquals(listOf("b", "c"), deduped[0].items.map { it.id })
        assertEquals(listOf("d"), deduped[1].items.map { it.id })
    }

    @Test
    fun excludeUnpinnedRecentKeepsPinnedAndDropsDuplicateRecent() {
        val items = listOf(song("pin"), song("recent"), song("fresh"))
        val result = HomePersonalization.excludeUnpinnedRecent(
            speedDialItems = items,
            pinnedIds = setOf("pin"),
            recentIds = setOf("pin", "recent"),
        )
        assertEquals(listOf("pin", "fresh"), result.map { it.id })
    }

    @Test
    fun excludeUnpinnedRecentFallsBackIfAllItemsWouldBeRemoved() {
        val items = listOf(song("r1"), song("r2"))
        val result = HomePersonalization.excludeUnpinnedRecent(
            speedDialItems = items,
            pinnedIds = emptySet(),
            recentIds = setOf("r1", "r2"),
        )
        assertEquals(listOf("r1", "r2"), result.map { it.id })
    }

    @Test
    fun shouldHideUniversalSectionWhenPersonalizedHomeLoaded() {
        assertTrue(HomePersonalization.shouldHideUniversalSection(true, true, false, false))
        assertTrue(HomePersonalization.shouldHideUniversalSection(true, false, true, false))
        assertFalse(HomePersonalization.shouldHideUniversalSection(false, true, true, false))
        assertFalse(HomePersonalization.shouldHideUniversalSection(true, true, true, true))
        assertFalse(HomePersonalization.shouldHideUniversalSection(true, false, false, false))
    }

    @Test
    fun personalizeMoodAndGenresRestrictsToApprovedLanguagesAndPrioritizesSelections() {
        val categories = listOf(
            MoodAndGenres(
                title = "Moods & moments",
                items = listOf(
                    MoodAndGenres.Item("Workout", 0L, BrowseEndpoint("FE", "1")),
                    MoodAndGenres.Item("Romance", 0L, BrowseEndpoint("FE", "2")),
                ),
            ),
            MoodAndGenres(
                title = "Languages",
                items = listOf(
                    MoodAndGenres.Item("Spanish", 0L, BrowseEndpoint("FE", "es")),
                    MoodAndGenres.Item("Hindi", 0L, BrowseEndpoint("FE", "hi")),
                    MoodAndGenres.Item("Japanese", 0L, BrowseEndpoint("FE", "ja")),
                    MoodAndGenres.Item("Bengali", 0L, BrowseEndpoint("FE", "bn")),
                ),
            ),
        )

        val result = HomePersonalization.personalizeMoodAndGenres(
            categories = categories,
            selectedLanguages = setOf("bn"),
            selectedGenres = setOf("romance"),
        )

        val langCategory = result.first { it.title == "Languages" }
        assertEquals(listOf("Bengali", "Hindi"), langCategory.items.map { it.title })

        val moodCategory = result.first { it.title == "Moods & moments" }
        assertEquals(listOf("Romance", "Workout"), moodCategory.items.map { it.title })
    }

    @Test
    fun personalizeMoodItemsDropsForeignLanguagesAndPrioritizesMatches() {
        val items = listOf(
            MoodAndGenres.Item("Workout", 0L, BrowseEndpoint("FE", "w")),
            MoodAndGenres.Item("K-Pop", 0L, BrowseEndpoint("FE", "kp")),
            MoodAndGenres.Item("Tamil", 0L, BrowseEndpoint("FE", "ta")),
            MoodAndGenres.Item("Bengali", 0L, BrowseEndpoint("FE", "bn")),
            MoodAndGenres.Item("Romance", 0L, BrowseEndpoint("FE", "r")),
            MoodAndGenres.Item("Spanish", 0L, BrowseEndpoint("FE", "es")),
        )

        val result = HomePersonalization.personalizeMoodItems(
            items = items,
            selectedLanguages = setOf("bn"),
            selectedGenres = setOf("romance"),
        )

        assertEquals(listOf("Bengali", "Romance", "Workout"), result.map { it.title })
    }

    @Test
    fun excludeIdsOrFallbackRemovesDuplicatesAndNeverReturnsEmpty() {
        val items = listOf(song("a"), song("b"), song("c"))
        assertEquals(
            listOf("b", "c"),
            HomePersonalization.excludeIdsOrFallback(items, setOf("a")) { it.id }.map { it.id },
        )
        assertEquals(
            listOf("a", "b", "c"),
            HomePersonalization.excludeIdsOrFallback(items, setOf("a", "b", "c")) { it.id }.map { it.id },
        )
    }

    @Test
    fun selectTrendingItemsKeepsStrictSelectedLanguagesWhenAvailable() {
        val langItems = listOf(song("bn1"), song("bn2"))
        val globalItems = listOf(song("en1"), song("en2"))

        assertEquals(
            listOf("bn1", "bn2"),
            HomePersonalization.selectTrendingItems(true, langItems, globalItems).map { it.id },
        )
        assertEquals(
            listOf("en1", "en2"),
            HomePersonalization.selectTrendingItems(true, emptyList(), globalItems).map { it.id },
        )
        assertEquals(
            listOf("bn1", "bn2", "en1", "en2"),
            HomePersonalization.selectTrendingItems(false, langItems, globalItems).map { it.id },
        )
    }

    private fun playlist(id: String, title: String) =
        PlaylistItem(
            id = id,
            title = title,
            author = Artist(name = "YouTube Music", id = null),
            songCountText = "50 songs",
            thumbnail = "",
            playEndpoint = null,
            shuffleEndpoint = null,
            radioEndpoint = null,
        )

    @Test
    fun selectTrendingAndNewReleaseSongsAreSongOnlyAndDeduplicated() {
        val dupTrendingA = song("v1", "Laage Ura Dhura (Video)")
        val dupTrendingB = song("v2", "Laage Ura Dhura")
        val tuMilJaayeTrending = SongItem(
            id = "t1",
            title = "Tu Mil Jaaye",
            artists = listOf(Artist("Arijit Singh", "a1")),
            thumbnail = "",
        )
        val tuMilJaayeNewReleaseAltArtist = SongItem(
            id = "n_dup",
            title = "Tu Mil Jaaye (From \"King\")",
            artists = listOf(Artist("Sachin-Jigar", "a2")),
            thumbnail = "",
        )
        val otherTrending = song("v3", "Mayabini")

        val trending = HomePersonalization.selectTrendingSongs(
            hasExplicitLanguages = true,
            languageSongs = listOf(dupTrendingA, dupTrendingB, tuMilJaayeTrending, otherTrending),
            chartSongs = listOf(song("c1", "Global Hit")),
        )
        assertEquals(listOf("v1", "t1", "v3"), trending.map { it.id })

        val trendingIds = trending.mapTo(HashSet()) { it.id }
        val trendingKeys = trending.mapTo(HashSet()) {
            HomePersonalization.normalizedTrackKey(it.title, it.artists.firstOrNull()?.name)
        }
        val newReleases = HomePersonalization.selectNewReleaseSongs(
            primarySongs = listOf(
                dupTrendingB,
                tuMilJaayeNewReleaseAltArtist,
                song("n1", "Notun Gaan"),
                song("n2", "Notun Gaan (Remix)"),
            ),
            fallbackSongs = listOf(otherTrending, song("n3", "Shunno")),
            excludeSongIds = trendingIds,
            excludeTrackKeys = trendingKeys,
        )
        assertEquals(listOf("n1", "n3"), newReleases.map { it.id })
    }

    @Test
    fun separateChartsAndPlaylistsPreventsOverlapBetweenCollections() {
        val chart50 = playlist("ch1", "Top 50 India")
        val chartBengali = playlist("ch2", "Bengali Top 50")
        val dupChartByTitle = playlist("ch3", "top 50 india")
        val editorialMix = playlist("pl1", "Bengali Monsoon Mix")

        val (charts, playlists) = HomePersonalization.separateChartsAndPlaylists(
            chartCollections = listOf(chart50, chartBengali),
            playlistCollections = listOf(chart50, dupChartByTitle, editorialMix),
        )
        assertEquals(listOf("ch1", "ch2"), charts.map { it.id })
        assertEquals(listOf("pl1"), playlists.map { it.id })
    }

    @Test
    fun buildRadioStationsIncludesListeningArtistsRegionalAndGenres() {
        val stations = HomePersonalization.buildRadioStations(
            selectedLanguages = setOf("bn", "hi"),
            selectedGenres = setOf("romance", "chill"),
            favoriteArtistNames = listOf("Arijit Singh", "Shreya Ghoshal"),
        )
        assertTrue(stations.any { it.title == "Arijit Singh Radio" })
        assertTrue(stations.any { it.title == "Hindi Radio" })
        assertTrue(stations.any { it.title == "Bengali Radio" })
        val romanceIndex = stations.indexOfFirst { it.title == "Romance" }
        val chillIndex = stations.indexOfFirst { it.title == "Chill" }
        assertTrue(romanceIndex >= 0 && chillIndex >= 0)
    }

    @Test
    fun selectTopAlbumsDeduplicatesByIdAndTitleWhilePrioritizingPrimary() {
        val primaryA = AlbumItem(
            browseId = "alb1",
            playlistId = "pl1",
            title = "Aashiqui 2",
            artists = listOf(Artist("Arijit Singh", "ar1")),
            year = 2013,
            thumbnail = "",
        )
        val fallbackDupTitle = AlbumItem(
            browseId = "alb2",
            playlistId = "pl2",
            title = "aashiqui 2",
            artists = listOf(Artist("Arijit Singh", "ar1")),
            year = 2013,
            thumbnail = "",
        )
        val fallbackB = AlbumItem(
            browseId = "alb3",
            playlistId = "pl3",
            title = "Monihara",
            artists = listOf(Artist("Anupam Roy", "ar2")),
            year = 2024,
            thumbnail = "",
        )
        val albums = HomePersonalization.selectTopAlbums(
            primaryAlbums = listOf(primaryA),
            fallbackAlbums = listOf(primaryA, fallbackDupTitle, fallbackB),
            limit = 10,
        )
        assertEquals(listOf("alb1", "alb3"), albums.map { it.id })
    }

    @Test
    fun buildTopGenreMoodCardsPrioritizesIndianMultiLangDeduplicatesAndAttachesPlaylists() {
        val catalog = listOf(
            MoodAndGenres(
                title = "Moods & moments",
                items = listOf(
                    MoodAndGenres.Item("K-Pop", 0L, BrowseEndpoint("FEmusic_moods_and_genres_category", "kpop")),
                    MoodAndGenres.Item("Romance", 0L, BrowseEndpoint("FEmusic_moods_and_genres_category", "rom_param")),
                    MoodAndGenres.Item("Sad", 0L, BrowseEndpoint("FEmusic_moods_and_genres_category", "sad_param")),
                    MoodAndGenres.Item("Tamil", 0L, BrowseEndpoint("FEmusic_moods_and_genres_category", "ta_param")),
                    MoodAndGenres.Item("Bengali", 0L, BrowseEndpoint("FEmusic_moods_and_genres_category", "bn_param")),
                    MoodAndGenres.Item("Bollywood", 0L, BrowseEndpoint("FEmusic_moods_and_genres_category", "bolly_param")),
                ),
            ),
        )
        val romanticPl = PlaylistItem(
            id = "PL_ROM",
            title = "Bengali Love Hits",
            author = Artist("YTM", null),
            songCountText = "40 songs",
            thumbnail = "https://img.example/rom.jpg",
            playEndpoint = null,
            shuffleEndpoint = null,
            radioEndpoint = null,
        )
        val sadDupArt = PlaylistItem(
            id = "PL_SAD_DUP",
            title = "Duplicate Thumb",
            author = null,
            songCountText = null,
            thumbnail = "https://img.example/rom.jpg",
            playEndpoint = null,
            shuffleEndpoint = null,
            radioEndpoint = null,
        )
        val sadDistinct = PlaylistItem(
            id = "PL_SAD",
            title = "Hindi Sad Mix",
            author = null,
            songCountText = null,
            thumbnail = "https://img.example/sad.jpg",
            playEndpoint = null,
            shuffleEndpoint = null,
            radioEndpoint = null,
        )
        val cards = HomePersonalization.buildTopGenreMoodCards(
            catalogCategories = catalog,
            exploreItems = listOf(
                MoodAndGenres.Item("Spanish", 0L, BrowseEndpoint("FEmusic_moods_and_genres_category", "es")),
                MoodAndGenres.Item("Malayalam", 0L, BrowseEndpoint("FEmusic_moods_and_genres_category", "ml")),
            ),
            selectedLanguages = setOf("bn", "hi"),
            defaultLanguages = setOf("hi", "en"),
            selectedGenres = setOf("devotional"),
            playlistsByCardId = mapOf(
                "gm_romance" to listOf(romanticPl),
                "gm_sad" to listOf(sadDupArt, sadDistinct),
            ),
            limit = 16,
        )

        val titles = cards.map { it.title }
        // Preferred genre floats first, selected Indian languages included simultaneously, essential moods present, foreign/unselected dropped
        assertEquals("Devotional", cards.first().title)
        assertTrue("Hindi Hits" in titles)
        assertTrue("Bengali Hits" in titles)
        assertTrue("Romantic" in titles || "Romance" in titles)
        assertTrue("Party" in titles)
        assertTrue("Workout" in titles)
        assertTrue("Dance" in titles)
        assertFalse(titles.any { it.contains("K-Pop", ignoreCase = true) || it.contains("Spanish", ignoreCase = true) || it == "Tamil" || it == "Malayalam" })
        // Duplicate category keys prevented
        assertEquals(cards.size, cards.map { it.id }.toSet().size)
        // Attached YouTube Music BrowseEndpoint & distinct thumbnails
        val romCard = cards.first { it.id == "gm_romance" }
        assertEquals("rom_param", romCard.browseEndpoint?.params)
        assertEquals("https://img.example/rom.jpg", romCard.thumbnailUrl)
        val sadCard = cards.first { it.id == "gm_sad" }
        assertEquals("https://img.example/sad.jpg", sadCard.thumbnailUrl)
    }

    @Test
    fun buildYouTubeBrowseRouteSafelyEncodesParameters() {
        val route = HomePersonalization.buildYouTubeBrowseRoute(
            browseId = "FEmusic_moods_and_genres_category",
            params = "abc+def",
            title = "Happy & Feel Good",
            query = "Feel Good",
        )
        assertTrue(route.startsWith("youtube_browse/FEmusic_moods_and_genres_category?"))
        assertTrue(route.contains("title=Happy%20%26%20Feel%20Good"))
        assertTrue(route.contains("query=Feel%20Good"))
    }

    @Test
    fun interleaveSongsAndExtractTrendingChartSongsAreSongOnlyAndBalanced() {
        val hindiSongs = listOf(song("hi1", "Kesariya"), song("hi2", "Apna Bana Le"))
        val bengaliSongs = listOf(song("bn1", "Tui Chunli Jakhan"), song("bn2", "Mon Majhi Re"))
        val interleaved = HomePersonalization.interleaveSongs(listOf(hindiSongs, bengaliSongs))
        assertEquals(listOf("hi1", "bn1", "hi2", "bn2"), interleaved.map { it.id })

        val topSong = song("top1", "India Top 1")
        val trendingSong = song("tr1", "India Trending 1")
        val chartPlaylist = playlist("pl1", "India Top 50 Chart")
        val chartsPage = ChartsPage(
            sections = listOf(
                ChartsPage.ChartSection(
                    title = "Top Charts",
                    items = listOf(chartPlaylist, topSong),
                    chartType = ChartsPage.ChartType.TOP,
                ),
                ChartsPage.ChartSection(
                    title = "Trending",
                    items = listOf(trendingSong),
                    chartType = ChartsPage.ChartType.TRENDING,
                ),
            ),
            continuation = null,
        )

        val extracted = HomePersonalization.extractTrendingChartSongs(
            page = chartsPage,
            hideExplicit = false,
            hideVideoSongs = false,
            hideYoutubeShorts = false,
        )
        // Trending section songs prioritized ahead of Top songs, playlist excluded
        assertEquals(listOf("tr1", "top1"), extracted.map { it.id })

        val blended = HomePersonalization.selectTrendingSongs(
            hasExplicitLanguages = true,
            languageSongs = interleaved,
            chartSongs = extracted,
            limit = 6,
            includeIndiaChartsFallback = true,
        )
        assertEquals(listOf("hi1", "bn1", "hi2", "bn2", "tr1", "top1"), blended.map { it.id })
    }

    @Test
    fun parseTrackReleaseDatePrioritizesArtTrackReleasedOnAndFormatsRecency() {
        val refDate = LocalDate.of(2026, 12, 27)

        // Distributor "Released on:" inside description must beat recent channel re-upload dateText
        val reuploadOldSong = HomePersonalization.parseTrackReleaseDate(
            dateText = "Dec 27, 2026",
            descriptionText = "Provided to YouTube by Label\n\nClassic Track\n\nReleased on: 2018-04-01\n\nAuto-generated",
            referenceDate = refDate,
        )
        assertNotNull(reuploadOldSong)
        assertEquals(LocalDate.of(2018, 4, 1).toEpochDay(), reuploadOldSong?.epochDay)
        assertEquals("Apr 1, 2018", reuploadOldSong?.formattedDate)

        // Relative and explicit premiere dateText values parse relative to referenceDate
        val hoursAgo = HomePersonalization.parseTrackReleaseDate(
            dateText = "3 hours ago",
            descriptionText = null,
            referenceDate = refDate,
        )
        assertEquals(refDate.toEpochDay(), hoursAgo?.epochDay)
        assertEquals("Today", hoursAgo?.formattedDate)

        val yesterday = HomePersonalization.parseTrackReleaseDate(
            dateText = "Yesterday",
            descriptionText = null,
            referenceDate = refDate,
        )
        assertEquals(refDate.minusDays(1).toEpochDay(), yesterday?.epochDay)
        assertEquals("Yesterday", yesterday?.formattedDate)

        val twoDaysAgo = HomePersonalization.parseTrackReleaseDate(
            dateText = "2 days ago",
            descriptionText = null,
            referenceDate = refDate,
        )
        assertEquals(refDate.minusDays(2).toEpochDay(), twoDaysAgo?.epochDay)
        assertEquals("2 days ago", twoDaysAgo?.formattedDate)

        val premiered = HomePersonalization.parseTrackReleaseDate(
            dateText = "Premiered Dec 24, 2026",
            descriptionText = null,
            referenceDate = refDate,
        )
        assertEquals(LocalDate.of(2026, 12, 24).toEpochDay(), premiered?.epochDay)
        assertEquals("3 days ago", premiered?.formattedDate)

        val olderSameYear = HomePersonalization.parseTrackReleaseDate(
            dateText = "12 Nov 2026",
            descriptionText = null,
            referenceDate = refDate,
        )
        assertEquals(LocalDate.of(2026, 11, 12).toEpochDay(), olderSameYear?.epochDay)
        assertEquals("Nov 12", olderSameYear?.formattedDate)

        assertNull(HomePersonalization.parseTrackReleaseDate("Not a date", null, refDate))
    }

    @Test
    fun selectVerifiedNewReleaseSongsSortsNewestFirstAndFiltersCompilationsAndOldCatalogue() {
        val refDate = LocalDate.of(2026, 12, 27)
        fun datedSong(
            id: String,
            title: String,
            date: LocalDate?,
            artist: String = "Singer $id",
            duration: Int? = 210,
            isVideo: Boolean = false,
        ) = SongItem(
            id = id,
            title = title,
            artists = listOf(Artist(name = artist, id = "a_$id")),
            musicVideoType = if (isVideo) "MUSIC_VIDEO_TYPE_OMV" else null,
            duration = duration,
            thumbnail = "",
            releaseEpochDay = date?.toEpochDay(),
            releaseDateText = date?.let { HomePersonalization.formatReleaseDate(it, refDate) },
        )

        val candidates = listOf(
            datedSong("old_cat", "Legacy Track", LocalDate.of(2019, 5, 10)),
            datedSong("jukebox", "New Nonstop Jukebox 2026", refDate, duration = 1320),
            datedSong("multi_pipe", "All-Time Chartbusters | Track 1 | Track 2 | Track 3", refDate),
            datedSong("old_year_title", "Memory Lane 2021", refDate),
            datedSong("dec_20", "December Tune", LocalDate.of(2026, 12, 20)),
            datedSong("trending_dup", "Trending Already", refDate),
            datedSong("today_plain", "Fresh Morning", refDate, artist = "Same Artist"),
            datedSong("today_romantic", "Romantic Rain", refDate, artist = "Priya"),
            datedSong("today_dup", "Fresh Morning (Video)", refDate, artist = "Same Artist", isVideo = true),
            datedSong("yesterday", "Moner Gaan", LocalDate.of(2026, 12, 26)),
        )

        val selected = HomePersonalization.selectVerifiedNewReleaseSongs(
            candidates = candidates,
            excludeSongIds = setOf("trending_dup"),
            excludeTrackKeys = emptySet(),
            preferredGenres = setOf("romance"),
            referenceDate = refDate,
            limit = 10,
        )

        assertEquals(
            listOf("today_romantic", "today_plain", "yesterday", "dec_20"),
            selected.map { it.id },
        )
    }

    @Test
    fun radioStationsCarryLanguageCodesAndCategoriesWithoutDuplicates() {
        val stations = HomePersonalization.buildRadioStations(
            selectedLanguages = setOf("bn", "hi"),
            selectedGenres = setOf("romance", "devotional"),
            favoriteArtistNames = listOf("Arijit Singh", "arijit singh", "Shreya Ghoshal"),
        )
        assertTrue(stations.any { it.category == RadioCategory.ARTIST && it.title == "Arijit Singh Radio" })
        assertEquals(2, stations.count { it.category == RadioCategory.ARTIST })
        val regional = stations.filter { it.category == RadioCategory.LANGUAGE }
        assertEquals(listOf("hi", "bn"), regional.map { it.languageCode })
        assertTrue(stations.any { it.category == RadioCategory.GENRE && it.languageCode == "hi" })
        assertEquals(stations.size, stations.distinctBy { it.id }.size)
    }
}
