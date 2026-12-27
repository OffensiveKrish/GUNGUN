/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.models

import android.content.Context
import com.gungun.innertube.YouTube
import com.gungun.innertube.models.AlbumItem
import com.gungun.innertube.models.BrowseEndpoint
import com.gungun.innertube.models.PlaylistItem
import com.gungun.innertube.models.SongItem
import com.gungun.innertube.models.YTItem
import com.gungun.innertube.models.filterExplicit
import com.gungun.innertube.models.filterVideoSongs
import com.gungun.innertube.models.filterYoutubeShorts
import com.gungun.innertube.pages.ChartsPage
import com.gungun.innertube.pages.HomePage
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit
import java.util.Locale
import com.gungun.innertube.pages.MoodAndGenres
import com.gungun.music.constants.HideExplicitKey
import com.gungun.music.constants.HideVideoSongsKey
import com.gungun.music.constants.HideYoutubeShortsKey
import com.gungun.music.utils.dataStore
import com.gungun.music.utils.get
import kotlinx.coroutines.withTimeoutOrNull
import java.net.URLEncoder

data class HomeGenreMoodCard(
    val id: String,
    val title: String,
    val subtitle: String,
    val queryKeyword: String,
    val browseEndpoint: BrowseEndpoint? = null,
    val thumbnailUrl: String? = null,
    val playlist: PlaylistItem? = null,
    val targetLanguageCode: String? = null,
    val accentStart: Long = 0xFF7C3AEDL,
    val accentEnd: Long = 0xFF4C1D95L,
)

enum class RadioCategory {
    ARTIST,
    LANGUAGE,
    GENRE,
}

data class RadioStationSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val query: String,
    val accentStart: Long,
    val accentEnd: Long,
    val languageCode: String? = null,
    val category: RadioCategory = RadioCategory.GENRE,
    val thumbnailUrl: String? = null,
    val seedVideoId: String? = null,
)

object HomePersonalization {
    /**
     * Floats sections whose title matches any selected genre/mood ahead of
     * other sections while preserving relative order inside each group.
     */
    fun prioritizeSections(
        sections: List<HomePage.Section>,
        selectedGenres: Set<String>,
    ): List<HomePage.Section> {
        val cleanGenres = MusicGenres.sanitize(selectedGenres)
        if (sections.isEmpty() || cleanGenres.isEmpty()) return sections
        val (matching, others) = sections.partition { section ->
            MusicGenres.matchesChipTitle(section.title, cleanGenres)
        }
        return matching + others
    }

    /**
     * Deduplicates items across an ordered list of sections so the same track,
     * album, or playlist does not appear repeatedly down the Home feed.
     */
    fun deduplicateSections(
        sections: List<HomePage.Section>,
        excludeIds: Set<String> = emptySet(),
    ): List<HomePage.Section> {
        val seen = HashSet<String>(excludeIds)
        return sections.mapNotNull { section ->
            val unique = section.items.filter { item -> seen.add(item.id) }
            if (unique.isEmpty()) null else section.copy(items = unique)
        }
    }

    /**
     * Removes unpinned recently-played IDs from Speed dial so Speed dial stays
     * focused on pinned favorites, top albums/artists, and discovery.
     */
    fun excludeUnpinnedRecent(
        speedDialItems: List<YTItem>,
        pinnedIds: Set<String>,
        recentIds: Set<String>,
    ): List<YTItem> {
        if (speedDialItems.isEmpty() || recentIds.isEmpty()) return speedDialItems
        val filtered = speedDialItems.filter { it.id in pinnedIds || it.id !in recentIds }
        // Never leave Speed dial completely empty if every item happened to be recently played.
        return filtered.ifEmpty { speedDialItems }
    }

    /**
     * Removes items whose IDs are already displayed in higher-priority sections,
     * falling back to the original list if every item would be filtered out.
     */
    fun <T> excludeIdsOrFallback(
        items: List<T>,
        excludeIds: Set<String>,
        idOf: (T) -> String,
    ): List<T> {
        if (items.isEmpty() || excludeIds.isEmpty()) return items
        val remaining = items.filter { idOf(it) !in excludeIds }
        return remaining.ifEmpty { items }
    }

    /**
     * Combines language-specific trending items with global charts items.
     * When explicit languages are selected and language-specific trending
     * items exist, keeps Trending strictly in the user's selected languages.
     */
    fun selectTrendingItems(
        hasExplicitLanguages: Boolean,
        languageTrending: List<YTItem>,
        globalCharts: List<YTItem>,
        limit: Int = 24,
    ): List<YTItem> {
        val source =
            if (hasExplicitLanguages && languageTrending.isNotEmpty()) {
                languageTrending
            } else {
                languageTrending + globalCharts
            }
        return source.distinctBy { it.id }.take(limit)
    }

    /**
     * Normalizes (title, artist) into a canonical key so near-identical uploads
     * (e.g., studio audio vs music video upload of the same song) are deduplicated.
     */
    fun cleanSongTitleKey(title: String): String =
        title.lowercase()
            .replace(Regex("\\([^)]*\\)|\\[[^\\]]*\\]"), " ")
            .replace(Regex("\\s+-\\s+(from|feat\\.|ft\\.|video|audio|lyrical).*$"), " ")
            .replace(Regex("[^\\p{L}\\p{Nd}]+"), " ")
            .trim()

    fun normalizedTrackKey(
        title: String,
        primaryArtist: String?,
    ): String {
        val cleanTitle = cleanSongTitleKey(title)
        val cleanArtist = primaryArtist.orEmpty().lowercase()
            .replace(Regex("[^\\p{L}\\p{Nd}]+"), " ")
            .trim()
        return "$cleanTitle|$cleanArtist"
    }

    private fun SongItem.dedupTrackKey(): String =
        normalizedTrackKey(title, artists.firstOrNull()?.name)

    private fun isDuplicateSong(
        candidate: SongItem,
        seenIds: HashSet<String>,
        seenFullKeys: HashSet<String>,
        seenTitles: HashSet<String>,
    ): Boolean {
        if (!seenIds.add(candidate.id)) return true
        val fullKey = candidate.dedupTrackKey()
        if (fullKey.isNotBlank() && fullKey != "|" && !seenFullKeys.add(fullKey)) return true
        val titleKey = cleanSongTitleKey(candidate.title)
        if (titleKey.length >= 4 && !seenTitles.add(titleKey)) return true
        return false
    }

    /**
     * Round-robin interleaves song lists across selected Indian languages / genre queries
     * while stripping episode items so Trending Now stays song-only and balanced.
     */
    fun interleaveSongs(lists: List<List<SongItem>>): List<SongItem> {
        if (lists.isEmpty()) return emptyList()
        val maxSize = lists.maxOfOrNull { it.size } ?: 0
        if (maxSize == 0) return emptyList()
        val result = ArrayList<SongItem>(lists.sumOf { it.size })
        for (i in 0 until maxSize) {
            for (list in lists) {
                val item = list.getOrNull(i) ?: continue
                if (!item.isEpisode) {
                    result.add(item)
                }
            }
        }
        return result
    }

    /**
     * Extracts strictly individual playable songs from a YouTube Music [ChartsPage],
     * placing `ChartType.TRENDING` songs first and excluding albums, playlists, and episodes.
     */
    fun extractTrendingChartSongs(
        page: ChartsPage?,
        hideExplicit: Boolean,
        hideVideoSongs: Boolean,
        hideYoutubeShorts: Boolean,
    ): List<SongItem> {
        if (page == null) return emptyList()
        val trendingFirst = mutableListOf<SongItem>()
        val otherChartSongs = mutableListOf<SongItem>()
        for (section in page.sections) {
            val sectionSongs = section.items
                .filterIsInstance<SongItem>()
                .filter { !it.isEpisode }
                .filterExplicit(hideExplicit)
                .filterVideoSongs(hideVideoSongs)
                .filterYoutubeShorts(hideYoutubeShorts)
            if (sectionSongs.isEmpty()) continue
            if (section.chartType == ChartsPage.ChartType.TRENDING) {
                trendingFirst.addAll(sectionSongs)
            } else {
                otherChartSongs.addAll(sectionSongs)
            }
        }
        return (trendingFirst + otherChartSongs).distinctBy { it.id }
    }

    /**
     * Selects strictly song-only Trending Now tracks, keeping language-matched
     * trending tracks first and deduplicating duplicate uploads of the same track.
     */
    fun selectTrendingSongs(
        hasExplicitLanguages: Boolean,
        languageSongs: List<SongItem>,
        chartSongs: List<SongItem>,
        limit: Int = 20,
        includeIndiaChartsFallback: Boolean = false,
    ): List<SongItem> {
        val localizedPool =
            if (includeIndiaChartsFallback && hasExplicitLanguages && languageSongs.isNotEmpty() && chartSongs.isNotEmpty()) {
                // Lead strongly with user's selected languages & genres, then blend current India trending songs.
                languageSongs.take((limit * 0.7f).toInt().coerceAtLeast(10)) + chartSongs
            } else if (hasExplicitLanguages && languageSongs.isNotEmpty()) {
                languageSongs
            } else {
                languageSongs + chartSongs
            }
        val seenIds = HashSet<String>()
        val seenFullKeys = HashSet<String>()
        val seenTitles = HashSet<String>()
        val result = ArrayList<SongItem>(limit)
        for (song in localizedPool) {
            if (song.isEpisode) continue
            if (isDuplicateSong(song, seenIds, seenFullKeys, seenTitles)) continue
            result.add(song)
            if (result.size >= limit) break
        }
        return result
    }

    /**
     * Selects strictly song-only New Releases while excluding tracks already shown
     * in Trending Now and deduplicating same-track uploads across varying credits.
     */
    fun selectNewReleaseSongs(
        primarySongs: List<SongItem>,
        fallbackSongs: List<SongItem>,
        excludeSongIds: Set<String> = emptySet(),
        excludeTrackKeys: Set<String> = emptySet(),
        limit: Int = 20,
    ): List<SongItem> {
        val seenIds = HashSet<String>(excludeSongIds)
        val seenFullKeys = HashSet<String>(excludeTrackKeys)
        val seenTitles = excludeTrackKeys
            .map { it.substringBefore('|') }
            .filter { it.length >= 4 }
            .toHashSet()
        val result = ArrayList<SongItem>(limit)
        for (song in primarySongs + fallbackSongs) {
            if (isDuplicateSong(song, seenIds, seenFullKeys, seenTitles)) continue
            result.add(song)
            if (result.size >= limit) break
        }
        return result
    }

    data class ParsedReleaseDate(
        val epochDay: Long,
        val formattedDate: String,
    )

    private val ART_TRACK_RELEASED_ON_REGEX = Regex(
        """released\s+on\s*:\s*(\d{4}-\d{2}-\d{2})""",
        RegexOption.IGNORE_CASE,
    )
    private val RELATIVE_DAYS_REGEX = Regex("""(\d+)\s+days?\s+ago""", RegexOption.IGNORE_CASE)
    private val RELATIVE_WEEKS_REGEX = Regex("""(\d+)\s+weeks?\s+ago""", RegexOption.IGNORE_CASE)
    private val RELATIVE_MONTHS_REGEX = Regex("""(\d+)\s+months?\s+ago""", RegexOption.IGNORE_CASE)
    private val RELATIVE_YEARS_REGEX = Regex("""(\d+)\s+years?\s+ago""", RegexOption.IGNORE_CASE)
    private val DATE_PREFIX_REGEX = Regex(
        """^(?:premiered(?:\s+on)?|streamed\s+live(?:\s+on)?|published(?:\s+on)?|scheduled\s+for)\s+""",
        RegexOption.IGNORE_CASE,
    )
    private val COMPILATION_TITLE_REGEX = Regex(
        """\b(jukebox|non[\s-]*stop|full\s+album|full\s+songs|back\s+to\s+back|mashup|megamix|top\s+\d+|best\s+of|best\s+songs|evergreen|golden\s+hits|top\s+hits|superhits?|all[\s-]*time|chartbusters?|all\s+songs|hits\s+of|playlist|yule\s+log|organ\s+finale|slowed|reverb|8d\s+audio|audio\s+jukebox|video\s+jukebox|instrumental\s+collection)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val TITLE_YEAR_REGEX = Regex("""\b(19\d{2}|20\d{2})\b""")
    private val DISPLAY_SHORT_DATE_FORMATTER = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
    private val DISPLAY_FULL_DATE_FORMATTER = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH)
    private val PARSE_DATE_FORMATTERS = listOf(
        DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH),
        DateTimeFormatter.ISO_LOCAL_DATE,
    )

    /**
     * Parses the actual track release date from YouTube track metadata.
     *
     * Prefers the distributor-supplied `"Released on: YYYY-MM-DD"` line found in Art Track
     * descriptions because it captures the true track release date even when a channel
     * re-uploads an older catalogue song later; falls back to YouTube's upload/premiere
     * `dateText` for brand-new official singles and music videos.
     */
    fun parseTrackReleaseDate(
        dateText: String?,
        descriptionText: String?,
        referenceDate: LocalDate = LocalDate.now(),
    ): ParsedReleaseDate? {
        val releasedOnMatch = descriptionText
            ?.let { ART_TRACK_RELEASED_ON_REGEX.find(it)?.groupValues?.getOrNull(1) }
        if (!releasedOnMatch.isNullOrBlank()) {
            try {
                val releaseDate = LocalDate.parse(releasedOnMatch, DateTimeFormatter.ISO_LOCAL_DATE)
                if (!releaseDate.isAfter(referenceDate.plusDays(3))) {
                    return ParsedReleaseDate(
                        epochDay = releaseDate.toEpochDay(),
                        formattedDate = formatReleaseDate(releaseDate, referenceDate),
                    )
                }
            } catch (_: DateTimeParseException) {
                // Fall through to dateText parsing
            }
        }

        val rawDateText = dateText
            ?.trim()
            ?.replace(Regex("""\s+"""), " ")
            ?.takeIf { it.isNotEmpty() }
            ?: return null

        val lower = rawDateText.lowercase(Locale.ENGLISH)
        val parsedLocalDate: LocalDate? = when {
            lower.contains("just now") ||
                lower.contains("today") ||
                lower.contains("live now") ||
                lower.contains("second") ||
                lower.contains("minute") ||
                lower.contains("hour") -> referenceDate

            lower.contains("yesterday") -> referenceDate.minusDays(1)

            RELATIVE_DAYS_REGEX.containsMatchIn(lower) -> {
                val days = RELATIVE_DAYS_REGEX.find(lower)?.groupValues?.getOrNull(1)?.toLongOrNull()
                days?.let { referenceDate.minusDays(it) }
            }

            RELATIVE_WEEKS_REGEX.containsMatchIn(lower) -> {
                val weeks = RELATIVE_WEEKS_REGEX.find(lower)?.groupValues?.getOrNull(1)?.toLongOrNull()
                weeks?.let { referenceDate.minusWeeks(it) }
            }

            RELATIVE_MONTHS_REGEX.containsMatchIn(lower) -> {
                val months = RELATIVE_MONTHS_REGEX.find(lower)?.groupValues?.getOrNull(1)?.toLongOrNull()
                months?.let { referenceDate.minusMonths(it) }
            }

            RELATIVE_YEARS_REGEX.containsMatchIn(lower) -> {
                val years = RELATIVE_YEARS_REGEX.find(lower)?.groupValues?.getOrNull(1)?.toLongOrNull()
                years?.let { referenceDate.minusYears(it) }
            }

            else -> {
                val cleaned = rawDateText.replace(DATE_PREFIX_REGEX, "").trim()
                PARSE_DATE_FORMATTERS.firstNotNullOfOrNull { formatter ->
                    try {
                        LocalDate.parse(cleaned, formatter)
                    } catch (_: DateTimeParseException) {
                        null
                    }
                }
            }
        }

        return parsedLocalDate
            ?.takeIf { !it.isAfter(referenceDate.plusDays(3)) }
            ?.let { date ->
                ParsedReleaseDate(
                    epochDay = date.toEpochDay(),
                    formattedDate = formatReleaseDate(date, referenceDate),
                )
            }
    }

    fun formatReleaseDate(
        date: LocalDate,
        referenceDate: LocalDate = LocalDate.now(),
    ): String {
        val daysBetween = ChronoUnit.DAYS.between(date, referenceDate)
        return when {
            daysBetween in -2L..0L -> "Today"
            daysBetween == 1L -> "Yesterday"
            daysBetween in 2L..6L -> "$daysBetween days ago"
            date.year == referenceDate.year -> date.format(DISPLAY_SHORT_DATE_FORMATTER)
            else -> date.format(DISPLAY_FULL_DATE_FORMATTER)
        }
    }

    /**
     * Checks whether a track is eligible to represent an individual newly released song.
     * Filters out multi-song jukeboxes/compilations (>10 min or compilation keywords),
     * short teasers (<45s), titles referencing older years, and tracks outside [maxAgeDays].
     */
    fun isEligibleNewReleaseCandidate(
        song: SongItem,
        parsedDate: ParsedReleaseDate? = song.releaseEpochDay?.let { epochDay ->
            ParsedReleaseDate(
                epochDay = epochDay,
                formattedDate = song.releaseDateText.orEmpty(),
            )
        },
        referenceDate: LocalDate = LocalDate.now(),
        maxAgeDays: Long = 180L,
        requireVerifiedDate: Boolean = false,
    ): Boolean {
        val title = song.title.trim()
        if (title.isEmpty()) return false
        if (title.count { it == '|' } >= 3) return false
        if (COMPILATION_TITLE_REGEX.containsMatchIn(title)) return false
        val duration = song.duration
        if (duration != null && (duration > 600 || duration in 1..44)) return false
        val titleYears = TITLE_YEAR_REGEX.findAll(title)
            .mapNotNull { it.groupValues.getOrNull(1)?.toIntOrNull() }
            .toList()
        if (titleYears.any { it < referenceDate.year - 1 }) return false

        if (parsedDate == null) return !requireVerifiedDate
        val ageDays = referenceDate.toEpochDay() - parsedDate.epochDay
        return ageDays in -3L..maxAgeDays
    }

    /**
     * Selects individual newly released songs sorted strictly descending by verified
     * release date (`newest first`), excluding old catalogue items, compilations,
     * and tracks already appearing in Trending Now or as duplicates across feeds.
     */
    fun selectVerifiedNewReleaseSongs(
        candidates: List<SongItem>,
        excludeSongIds: Set<String> = emptySet(),
        excludeTrackKeys: Set<String> = emptySet(),
        preferredGenres: Set<String> = emptySet(),
        referenceDate: LocalDate = LocalDate.now(),
        limit: Int = 20,
    ): List<SongItem> {
        val genreTokens = preferredGenres
            .mapNotNull { id -> MusicGenres.getById(id)?.queryKeyword?.lowercase(Locale.ENGLISH) }
            .toSet()

        fun sameDayGenreMatch(song: SongItem): Boolean {
            if (genreTokens.isEmpty()) return false
            val text = buildString {
                append(song.title.lowercase(Locale.ENGLISH))
                append(' ')
                song.album?.name?.let { append(it.lowercase(Locale.ENGLISH)) }
            }
            return genreTokens.any { text.contains(it) }
        }

        val comparator = Comparator<SongItem> { a, b ->
            val epochCompare = (b.releaseEpochDay ?: Long.MIN_VALUE)
                .compareTo(a.releaseEpochDay ?: Long.MIN_VALUE)
            if (epochCompare != 0) return@Comparator epochCompare
            val genreCompare = sameDayGenreMatch(b).compareTo(sameDayGenreMatch(a))
            if (genreCompare != 0) return@Comparator genreCompare
            val atvCompare = (!b.isVideoSong).compareTo(!a.isVideoSong)
            if (atvCompare != 0) return@Comparator atvCompare
            0
        }

        val primaryVerified = candidates
            .filter { song ->
                song.releaseEpochDay != null &&
                    isEligibleNewReleaseCandidate(
                        song = song,
                        referenceDate = referenceDate,
                        maxAgeDays = 180L,
                        requireVerifiedDate = true,
                    )
            }
            .sortedWith(comparator)

        val extendedVerified = candidates
            .filter { song ->
                val ageDays = song.releaseEpochDay?.let { referenceDate.toEpochDay() - it } ?: return@filter false
                ageDays in 181L..365L &&
                    isEligibleNewReleaseCandidate(
                        song = song,
                        referenceDate = referenceDate,
                        maxAgeDays = 365L,
                        requireVerifiedDate = true,
                    )
            }
            .sortedWith(comparator)

        val unverifiedFallback = candidates
            .filter { song ->
                song.releaseEpochDay == null &&
                    isEligibleNewReleaseCandidate(
                        song = song,
                        parsedDate = null,
                        referenceDate = referenceDate,
                        requireVerifiedDate = false,
                    )
            }

        val seenIds = HashSet<String>(excludeSongIds)
        val seenFullKeys = HashSet<String>(excludeTrackKeys)
        val seenTitles = excludeTrackKeys
            .map { it.substringBefore('|') }
            .filter { it.length >= 4 }
            .toHashSet()

        val result = ArrayList<SongItem>(limit)
        for (song in primaryVerified + extendedVerified) {
            if (isDuplicateSong(song, seenIds, seenFullKeys, seenTitles)) continue
            result.add(song)
            if (result.size >= limit) return result
        }

        // Only use unverified non-compilation candidates if verified songs are scarce
        if (result.size < (limit / 2).coerceAtLeast(6)) {
            for (song in unverifiedFallback) {
                if (isDuplicateSong(song, seenIds, seenFullKeys, seenTitles)) continue
                result.add(song)
                if (result.size >= limit) break
            }
        }
        return result
    }

    /**
     * Keeps Top Charts collections and Top Playlists collections cleanly separated
     * so the exact same collection never appears in both Home sections.
     */
    fun separateChartsAndPlaylists(
        chartCollections: List<PlaylistItem>,
        playlistCollections: List<PlaylistItem>,
        limit: Int = 18,
    ): Pair<List<PlaylistItem>, List<PlaylistItem>> {
        val seenChartIds = HashSet<String>()
        val seenChartTitles = HashSet<String>()
        val cleanCharts = ArrayList<PlaylistItem>(limit)
        for (chart in chartCollections) {
            val titleKey = chart.title.trim().lowercase()
            if (!seenChartIds.add(chart.id)) continue
            if (titleKey.isNotEmpty() && !seenChartTitles.add(titleKey)) continue
            cleanCharts.add(chart)
            if (cleanCharts.size >= limit) break
        }

        val seenPlaylistIds = HashSet<String>(seenChartIds)
        val seenPlaylistTitles = HashSet<String>(seenChartTitles)
        val cleanPlaylists = ArrayList<PlaylistItem>(limit)
        for (playlist in playlistCollections) {
            val titleKey = playlist.title.trim().lowercase()
            if (!seenPlaylistIds.add(playlist.id)) continue
            if (titleKey.isNotEmpty() && !seenPlaylistTitles.add(titleKey)) continue
            cleanPlaylists.add(playlist)
            if (cleanPlaylists.size >= limit) break
        }

        return cleanCharts to cleanPlaylists
    }

    /**
     * Selects distinct Top Albums prioritizing language-specific albums first
     * and falling back cleanly when sparse.
     */
    fun selectTopAlbums(
        primaryAlbums: List<AlbumItem>,
        fallbackAlbums: List<AlbumItem>,
        limit: Int = 18,
    ): List<AlbumItem> {
        val seenIds = HashSet<String>()
        val seenTitles = HashSet<String>()
        val result = ArrayList<AlbumItem>(limit)
        for (album in primaryAlbums + fallbackAlbums) {
            val titleKey = album.title.trim().lowercase()
            if (!seenIds.add(album.id)) continue
            if (titleKey.isNotEmpty() && !seenTitles.add(titleKey)) continue
            result.add(album)
            if (result.size >= limit) break
        }
        return result
    }

    /**
     * Builds personalized & regional radio stations ordered by:
     * 1. Top artists from the user's listening history (if any)
     * 2. Selected Indian regional languages
     * 3. Preferred music genres mixed with the lead language
     */
    fun buildRadioStations(
        selectedLanguages: Set<String>,
        selectedGenres: Set<String>,
        favoriteArtistNames: List<String> = emptyList(),
    ): List<RadioStationSpec> {
        val cleanLangs = MusicLanguages.sanitize(selectedLanguages)
        val cleanGenres = MusicGenres.sanitize(selectedGenres)
        val activeLangs =
            MusicLanguages.SUPPORTED.filter { it.code in cleanLangs }
                .ifEmpty { MusicLanguages.SUPPORTED.take(2) }
                .take(3)

        val orderedGenres = run {
            val (preferred, rest) = MusicGenres.SUPPORTED.partition { it.id in cleanGenres }
            (preferred + rest).take(8)
        }

        val stations = mutableListOf<RadioStationSpec>()
        val artistGradients = listOf(
            0xFFE11D48L to 0xFF881337L,
            0xFF7C3AEDL to 0xFF4C1D95L,
            0xFF0EA5E9L to 0xFF0369A1L,
        )
            favoriteArtistNames
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .take(3)
            .forEachIndexed { idx, artist ->
                val (c1, c2) = artistGradients[idx % artistGradients.size]
                val slug = artist.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
                stations.add(
                    RadioStationSpec(
                        id = "artist_$slug",
                        title = "$artist Radio",
                        subtitle = "Inspired by your listening",
                        query = "$artist Hit Songs Mix",
                        accentStart = c1,
                        accentEnd = c2,
                        category = RadioCategory.ARTIST,
                    ),
                )
            }

        val langColors = listOf(
            0xFFD81B60L to 0xFF880E4FL,
            0xFF059669L to 0xFF0F766EL,
            0xFF2563EBL to 0xFF1E3A8AL,
        )
        activeLangs.forEachIndexed { idx, lang ->
            val (c1, c2) = langColors[idx % langColors.size]
            stations.add(
                RadioStationSpec(
                    id = "lang_${lang.code}",
                    title = "${lang.name} Radio",
                    subtitle = "Non-stop ${lang.name} hits",
                    query = "${lang.name} Hit Songs",
                    accentStart = c1,
                    accentEnd = c2,
                    languageCode = lang.code,
                    category = RadioCategory.LANGUAGE,
                ),
            )
        }

        val leadLang = activeLangs.firstOrNull()
        val leadLangName = leadLang?.name ?: "Hindi"
        orderedGenres.forEach { genre ->
            stations.add(
                RadioStationSpec(
                    id = "genre_${leadLangName.lowercase()}_${genre.id}",
                    title = genre.label,
                    subtitle = "$leadLangName ${genre.label} mix",
                    query = "$leadLangName ${genre.queryKeyword} Songs",
                    accentStart = genre.accentStart,
                    accentEnd = genre.accentEnd,
                    languageCode = leadLang?.code,
                    category = RadioCategory.GENRE,
                ),
            )
        }

        return stations.distinctBy { it.id }
    }

    /**
     * Fetches playable songs for a personalized or regional radio station while
     * honoring explicit, video-song, and YouTube Shorts content preferences.
     */
    suspend fun fetchRadioStationTracks(
        context: Context,
        query: String,
    ): List<SongItem> {
        val hideExplicit = context.dataStore.get(HideExplicitKey, false)
        val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
        val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)

        val filteredSearch = withTimeoutOrNull(8_000L) {
            YouTube.search(query, YouTube.SearchFilter.FILTER_SONG).getOrNull()
        }
        val directSongs = filteredSearch?.items
            .orEmpty()
            .filterIsInstance<SongItem>()
            .filterExplicit(hideExplicit)
            .filterVideoSongs(hideVideoSongs)
            .filterYoutubeShorts(hideYoutubeShorts)
            .distinctBy { it.id }
        if (directSongs.size >= 8) {
            return directSongs.take(20)
        }

        val summary = withTimeoutOrNull(8_000L) {
            YouTube.searchSummary(query).getOrNull()
        }
        val summarySongs = summary?.summaries
            .orEmpty()
            .flatMap { it.items }
            .filterIsInstance<SongItem>()
            .filterExplicit(hideExplicit)
            .filterVideoSongs(hideVideoSongs)
            .filterYoutubeShorts(hideYoutubeShorts)

        return (directSongs + summarySongs)
            .distinctBy { it.id }
            .take(20)
    }

    /**
     * Returns true when a HomePage section should be hidden from an explicitly
     * personalized Home feed to prevent unrelated/universal noise.
     */
    fun shouldHideUniversalSection(
        hasPersonalizedFeeds: Boolean,
        hasExplicitLanguagePrefs: Boolean,
        hasExplicitGenrePrefs: Boolean,
        isChipActive: Boolean,
    ): Boolean =
        !isChipActive && hasPersonalizedFeeds && (hasExplicitLanguagePrefs || hasExplicitGenrePrefs)

    private val excludedForeignCategories: Set<String> = setOf(
        "african", "afrobeat", "afropop", "americana", "arabic", "c-pop", "cantonese",
        "cantopop", "chinese", "christian", "country", "cumbia", "dutch", "filipino",
        "flamenco", "french", "german", "gospel", "greek", "hebrew", "indonesian",
        "italian", "j-pop", "j-rap", "j-rock", "japanese", "k-indie", "k-pop", "korean",
        "latin", "malay", "mandarin", "mandopop", "musica mexicana", "persian", "polish",
        "portuguese", "regional mexican", "reggaeton", "russian", "salsa", "sertanejo",
        "spanish", "swedish", "thai", "turkish", "uk drill", "ukrainian", "vietnamese",
    )

    private val indianPriorityKeywords: Set<String> = setOf(
        "indian", "bollywood", "desi", "sufi", "ghazal", "bhajan", "bhakti", "devotion",
        "hindi", "bengali", "tamil", "telugu", "punjabi", "malayalam", "kannada",
        "marathi", "gujarati", "bhojpuri", "assamese", "odia", "urdu", "sanskrit",
        "rajasthani", "haryanvi", "carnatic", "hindustani", "folk", "indie",
    )

    private val categoryGradients: List<Pair<Long, Long>> = listOf(
        0xFFD81B60L to 0xFF880E4FL,
        0xFF7C3AEDL to 0xFF4C1D95L,
        0xFF0D9488L to 0xFF155E75L,
        0xFFD97706L to 0xFFC2410CL,
        0xFF2563EBL to 0xFF1E3A8AL,
        0xFFDC2626L to 0xFF9A3412L,
        0xFF15803DL to 0xFF115E59L,
    )

    private val approvedLanguageNamesLower: Set<String> by lazy {
        MusicLanguages.SUPPORTED.map { it.name.lowercase() }.toSet()
    }

    private fun isExcludedCategoryTitle(title: String): Boolean {
        val lower = title.trim().lowercase()
        if (lower.isEmpty()) return true
        if (lower in approvedLanguageNamesLower) return false
        val tokens = lower.split(Regex("[^a-z0-9-]+")).filter { it.isNotEmpty() }.toSet()
        return excludedForeignCategories.any { foreign ->
            lower == foreign ||
                foreign in tokens ||
                (foreign.contains(' ') && lower.contains(foreign))
        }
    }

    private fun isIndianOrRegionalCategoryTitle(title: String): Boolean {
        val lower = title.trim().lowercase()
        return indianPriorityKeywords.any { keyword -> lower.contains(keyword) }
    }

    /**
     * Personalizes the Moods & Genres browse catalog:
     * - Restricts language entries strictly to the 17 approved languages.
     * - Removes unrelated foreign regional/language buckets.
     * - Floats selected languages, Indian categories, and preferred genres/moods to the top.
     */
    fun personalizeMoodAndGenres(
        categories: List<MoodAndGenres>,
        selectedLanguages: Set<String>,
        selectedGenres: Set<String>,
    ): List<MoodAndGenres> {
        if (categories.isEmpty()) return emptyList()
        val cleanLanguages = MusicLanguages.sanitize(selectedLanguages)
        val cleanGenres = MusicGenres.sanitize(selectedGenres)
        val approvedLangNames = MusicLanguages.SUPPORTED.map { it.name.lowercase() }.toSet()
        val selectedLangNames =
            MusicLanguages.SUPPORTED
                .filter { it.code in cleanLanguages }
                .map { it.name.lowercase() }
                .toSet()

        return categories.mapNotNull { category ->
            val titleLower = category.title.trim().lowercase()
            val isLanguageCategory = titleLower.contains("language") || titleLower.contains("region")

            val filteredItems =
                if (isLanguageCategory) {
                    val approvedOnly = category.items.filter { item ->
                        item.title.trim().lowercase() in approvedLangNames
                    }
                    if (selectedLangNames.isNotEmpty()) {
                        val (preferred, others) = approvedOnly.partition { it.title.trim().lowercase() in selectedLangNames }
                        preferred + others
                    } else {
                        approvedOnly
                    }
                } else {
                    val withoutForeign = category.items.filterNot { isExcludedCategoryTitle(it.title) }
                    val orderedByIndianAndPrefs = withoutForeign.sortedWith(
                        compareByDescending<MoodAndGenres.Item> {
                            if (cleanGenres.isNotEmpty() && MusicGenres.matchesChipTitle(it.title, cleanGenres)) 2 else 0
                        }.thenByDescending {
                            if (isIndianOrRegionalCategoryTitle(it.title)) 1 else 0
                        },
                    )
                    orderedByIndianAndPrefs
                }

            if (filteredItems.isEmpty()) null else category.copy(items = filteredItems)
        }.let { list ->
            val (priority, rest) = list.partition { category ->
                val titleLower = category.title.trim().lowercase()
                (cleanLanguages.isNotEmpty() && titleLower.contains("language")) ||
                    isIndianOrRegionalCategoryTitle(category.title) ||
                    (cleanGenres.isNotEmpty() && category.items.any { MusicGenres.matchesChipTitle(it.title, cleanGenres) })
            }
            priority + rest
        }
    }

    /**
     * Filters and orders flat Explore Moods & Genres items so selected
     * languages/genres float first and non-approved foreign language buckets
     * are dropped.
     */
    fun personalizeMoodItems(
        items: List<MoodAndGenres.Item>,
        selectedLanguages: Set<String>,
        selectedGenres: Set<String>,
    ): List<MoodAndGenres.Item> {
        if (items.isEmpty()) return emptyList()
        val cleanLanguages = MusicLanguages.sanitize(selectedLanguages)
        val cleanGenres = MusicGenres.sanitize(selectedGenres)
        val approvedLangNames = MusicLanguages.SUPPORTED.map { it.name.lowercase() }.toSet()
        val selectedLangNames =
            MusicLanguages.SUPPORTED
                .filter { it.code in cleanLanguages }
                .map { it.name.lowercase() }
                .toSet()

        val cleaned = items.filter { item ->
            val lower = item.title.trim().lowercase()
            if (isExcludedCategoryTitle(lower)) return@filter false
            // If user picked explicit languages and this item IS an approved language name, keep only selected ones.
            if (selectedLangNames.isNotEmpty() && lower in approvedLangNames && lower !in selectedLangNames) {
                return@filter false
            }
            true
        }

        if (cleanGenres.isEmpty() && selectedLangNames.isEmpty()) return cleaned
        val (priority, rest) = cleaned.partition { item ->
            val lower = item.title.trim().lowercase()
            lower in selectedLangNames ||
                MusicGenres.matchesChipTitle(item.title, cleanGenres) ||
                isIndianOrRegionalCategoryTitle(item.title)
        }
        return priority + rest
    }

    /**
     * Builds the ordered, deduplicated list of Top Genres & Moods cards for Home:
     * - Prioritizes user's preferred genres and selected Indian languages.
     * - Guarantees inclusion of essential Indian & universal moods
     *   (Romantic, Devotional, Sad, Happy, Relax, Party, Workout, Dance).
     * - Merges matching YouTube Music Moods & Genres BrowseEndpoints when present.
     * - Attaches distinct playlist artwork across active selected languages.
     */
    fun buildTopGenreMoodCards(
        catalogCategories: List<MoodAndGenres>,
        exploreItems: List<MoodAndGenres.Item>,
        selectedLanguages: Set<String>,
        defaultLanguages: Set<String>,
        selectedGenres: Set<String>,
        playlistsByCardId: Map<String, List<PlaylistItem>> = emptyMap(),
        limit: Int = 16,
    ): List<HomeGenreMoodCard> {
        val cleanLangs = MusicLanguages.sanitize(selectedLanguages)
        val effectiveLangCodes = cleanLangs.ifEmpty { MusicLanguages.sanitize(defaultLanguages) }.ifEmpty { setOf("hi", "en") }
        val activeLangs = MusicLanguages.SUPPORTED.filter { it.code in effectiveLangCodes }.take(3)
        val langLabel = activeLangs.joinToString(", ") { it.name }.ifBlank { "Hindi" }

        val cleanGenres = MusicGenres.sanitize(selectedGenres)
        val approvedLangNames = MusicLanguages.SUPPORTED.map { it.name.lowercase() }.toSet()
        val selectedLangNames = activeLangs.map { it.name.lowercase() }.toSet()

        val rawYtItems = (catalogCategories.flatMap { it.items } + exploreItems)
            .filter { item ->
                val lower = item.title.trim().lowercase()
                !isExcludedCategoryTitle(lower) &&
                    (lower !in approvedLangNames || lower in selectedLangNames)
            }

        val ytByCanonical = LinkedHashMap<String, MoodAndGenres.Item>()
        for (item in rawYtItems) {
            val key = MusicGenres.canonicalMoodKey(item.title)
            if (key.isNotEmpty() && !ytByCanonical.containsKey(key)) {
                ytByCanonical[key] = item
            }
        }

        val seenKeys = HashSet<String>()
        val rawSeeds = mutableListOf<HomeGenreMoodCard>()

        fun addGenreSeed(
            genre: MusicGenre,
            overrideTitle: String = genre.label,
            targetLangCode: String? = null,
        ) {
            val key = genre.id
            if (!seenKeys.add(key)) return
            val matchedYt = ytByCanonical[key]
            val subtitleLang = targetLangCode?.let { MusicLanguages.getByCode(it)?.name } ?: langLabel
            rawSeeds.add(
                HomeGenreMoodCard(
                    id = "gm_$key",
                    title = overrideTitle,
                    subtitle = "$subtitleLang • Playlists",
                    queryKeyword = genre.queryKeyword,
                    browseEndpoint = matchedYt?.endpoint,
                    targetLanguageCode = targetLangCode,
                    accentStart = genre.accentStart,
                    accentEnd = genre.accentEnd,
                ),
            )
        }

        // 1. Explicitly preferred genres/moods first
        val essentialById = MusicGenres.ESSENTIAL_MOODS.associateBy { it.id }
        for (genreId in cleanGenres) {
            val genre = essentialById[genreId] ?: MusicGenres.getById(genreId) ?: continue
            addGenreSeed(genre)
        }

        // 2. Selected Indian regional languages (support multi-language discovery directly)
        for (lang in activeLangs) {
            if (lang.code == "en") continue
            val langKey = "lang_${lang.code}"
            val lowerLangName = lang.name.lowercase()
            if (!seenKeys.add(langKey) || !seenKeys.add(lowerLangName)) continue
            val matchedYt = ytByCanonical[lowerLangName]
            val nativeBrowse = matchedYt?.endpoint ?: MusicLanguages.BROWSE_PARAMS[lang.code]?.let { param ->
                BrowseEndpoint("FEmusic_moods_and_genres_category", param)
            }
            val (c1, c2) = categoryGradients[rawSeeds.size % categoryGradients.size]
            rawSeeds.add(
                HomeGenreMoodCard(
                    id = "gm_$langKey",
                    title = "${lang.name} Hits",
                    subtitle = "${lang.nativeName} • Moods & Mixes",
                    queryKeyword = "${lang.name} Top Hits",
                    browseEndpoint = nativeBrowse,
                    targetLanguageCode = lang.code,
                    accentStart = c1,
                    accentEnd = c2,
                ),
            )
        }

        // 3. Essential moods: Romantic, Devotional, Sad, Happy, Relax, Party, Workout, Dance
        for (mood in MusicGenres.ESSENTIAL_MOODS) {
            addGenreSeed(mood)
        }

        // 4. Remaining curated Indian/music categories from YouTube Music Moods & Genres catalog
        val indianCatalogFirst = rawYtItems.sortedByDescending { item ->
            if (isIndianOrRegionalCategoryTitle(item.title)) 1 else 0
        }
        for (ytItem in indianCatalogFirst) {
            if (rawSeeds.size >= limit) break
            val key = MusicGenres.canonicalMoodKey(ytItem.title)
            if (key.isEmpty() || !seenKeys.add(key)) continue
            val (c1, c2) = categoryGradients[rawSeeds.size % categoryGradients.size]
            rawSeeds.add(
                HomeGenreMoodCard(
                    id = "gm_$key",
                    title = ytItem.title.trim(),
                    subtitle = "$langLabel • Moods & Genres",
                    queryKeyword = ytItem.title.trim(),
                    browseEndpoint = ytItem.endpoint,
                    accentStart = c1,
                    accentEnd = c2,
                ),
            )
        }

        // 5. Fallback supported genres if offline or YouTube catalog was minimal
        for (genre in MusicGenres.orderedForUser(cleanGenres)) {
            if (rawSeeds.size >= limit) break
            addGenreSeed(genre)
        }

        val cappedSeeds = rawSeeds.take(limit)
        val seenPlaylistIds = HashSet<String>()
        val seenThumbnailUrls = HashSet<String>()

        return cappedSeeds.map { seed ->
            val candidates = playlistsByCardId[seed.id].orEmpty()
            val uniquePlaylist = candidates.firstOrNull { candidate ->
                val thumb = candidate.thumbnail?.trim().orEmpty()
                thumb.isNotEmpty() &&
                    !seenPlaylistIds.contains(candidate.id) &&
                    !seenThumbnailUrls.contains(thumb)
            } ?: candidates.firstOrNull { candidate ->
                !candidate.thumbnail.isNullOrBlank() && !seenPlaylistIds.contains(candidate.id)
            }

            if (uniquePlaylist != null) {
                seenPlaylistIds.add(uniquePlaylist.id)
                uniquePlaylist.thumbnail?.trim()?.takeIf { it.isNotEmpty() }?.let(seenThumbnailUrls::add)
                val targetLangName = seed.targetLanguageCode?.let { MusicLanguages.getByCode(it)?.name } ?: langLabel
                seed.copy(
                    thumbnailUrl = uniquePlaylist.thumbnail,
                    playlist = uniquePlaylist,
                    subtitle = "$targetLangName • ${uniquePlaylist.title}",
                )
            } else {
                seed
            }
        }
    }

    fun buildYouTubeBrowseRoute(
        browseId: String?,
        params: String?,
        title: String? = null,
        query: String? = null,
    ): String {
        fun encodePart(value: String): String =
            URLEncoder.encode(value, "UTF-8").replace("+", "%20")

        val safeBrowseId = encodePart(browseId?.takeIf { it.isNotBlank() } ?: "custom_mood_genre")
        val queryParams = buildList {
            if (!params.isNullOrBlank()) add("params=${encodePart(params)}")
            if (!title.isNullOrBlank()) add("title=${encodePart(title)}")
            if (!query.isNullOrBlank()) add("query=${encodePart(query)}")
        }
        return if (queryParams.isEmpty()) {
            "youtube_browse/$safeBrowseId"
        } else {
            "youtube_browse/$safeBrowseId?${queryParams.joinToString("&")}"
        }
    }
}
