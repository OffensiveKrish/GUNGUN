/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.models

import com.gungun.innertube.YouTube
import com.gungun.innertube.models.AlbumItem
import com.gungun.innertube.models.PlaylistItem
import com.gungun.innertube.models.SongItem
import com.gungun.innertube.models.filterExplicit
import com.gungun.innertube.models.filterVideoSongs
import com.gungun.innertube.models.filterYoutubeShorts
import com.gungun.innertube.pages.SearchResult
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull

/**
 * In-memory session cache and verification pipeline for genuine individual
 * New Releases from YouTube Music. Combines official language new-music
 * playlists, Music Videos/Songs shelves, and `FEmusic_new_releases` singles,
 * verifies track release dates via `YouTube.getTrackReleaseMetadata`, and
 * shares verified newest-first snapshots between Home and View All.
 */
@Singleton
class NewReleasesRepository @Inject constructor() {

    companion object {
        const val FRESH_TTL_MS = 10 * 60 * 1000L
        const val METADATA_VALID_TTL_MS = 12 * 60 * 60 * 1000L
        const val METADATA_MISS_TTL_MS = 2 * 60 * 1000L
        private const val FETCH_CONCURRENCY = 6
        private const val FETCH_TIMEOUT_MS = 6_000L
        private const val METADATA_CONCURRENCY = 10
        private const val METADATA_TIMEOUT_MS = 2_500L
        private const val ALBUM_UNPACK_CONCURRENCY = 4
        private const val ALBUM_UNPACK_TIMEOUT_MS = 3_000L
    }

    sealed class ContinuationToken {
        data class Playlist(val token: String) : ContinuationToken()
        data class Search(val token: String) : ContinuationToken()
    }

    data class FetchResult(
        val enrichedCandidates: List<SongItem>,
        val continuations: List<ContinuationToken>,
    )

    private data class CachedTrackDate(
        val parsed: HomePersonalization.ParsedReleaseDate?,
        val fetchedAtMs: Long,
    )

    data class Snapshot(
        val key: String,
        val songs: List<SongItem>,
        val continuations: List<ContinuationToken>,
        val fetchedAtMs: Long,
    )

    private val trackDateCache = ConcurrentHashMap<String, CachedTrackDate>()
    private val languageSnapshots = ConcurrentHashMap<String, Snapshot>()

    @Volatile
    private var personalizedSnapshot: Snapshot? = null

    fun updatePersonalized(
        key: String,
        songs: List<SongItem>,
        continuations: List<ContinuationToken> = emptyList(),
    ) {
        val clean = songs.filter { !it.isEpisode }.distinctBy { it.id }
        if (clean.isEmpty()) return
        personalizedSnapshot = Snapshot(
            key = key,
            songs = clean,
            continuations = continuations.distinct(),
            fetchedAtMs = System.currentTimeMillis(),
        )
    }

    fun getFreshPersonalized(
        key: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Snapshot? {
        val snap = personalizedSnapshot ?: return null
        if (snap.key != key || (nowMs - snap.fetchedAtMs) >= FRESH_TTL_MS) return null
        return snap
    }

    fun updateLanguageSnapshot(
        langCode: String,
        key: String,
        songs: List<SongItem>,
        continuations: List<ContinuationToken> = emptyList(),
    ) {
        val clean = songs.filter { !it.isEpisode }.distinctBy { it.id }
        if (clean.isEmpty()) return
        languageSnapshots[langCode] = Snapshot(
            key = key,
            songs = clean,
            continuations = continuations.distinct(),
            fetchedAtMs = System.currentTimeMillis(),
        )
    }

    fun getFreshLanguageSnapshot(
        langCode: String,
        key: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Snapshot? {
        val snap = languageSnapshots[langCode] ?: return null
        if (snap.key != key || (nowMs - snap.fetchedAtMs) >= FRESH_TTL_MS) return null
        return snap
    }

    fun clear() {
        personalizedSnapshot = null
        languageSnapshots.clear()
    }

    /**
     * Fetches verified new-release song candidates across [targetLanguages], [activeGenres],
     * and (when [includeOfficialHub] is true) YouTube Music's global/regional `FEmusic_new_releases`
     * hub, prioritizing official new-music playlists and singles before restrained search fallback.
     */
    suspend fun fetchNewReleases(
        targetLanguages: List<MusicLanguage>,
        activeGenres: List<MusicGenre>,
        includeOfficialHub: Boolean,
        hideExplicit: Boolean,
        hideVideoSongs: Boolean,
        hideYoutubeShorts: Boolean,
        referenceDate: LocalDate = LocalDate.now(),
        maxToInspect: Int = 40,
    ): FetchResult {
        val monthYear = referenceDate.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))
        val currentYear = referenceDate.year
        val semaphore = Semaphore(FETCH_CONCURRENCY)

        val browseResults = mutableListOf<Pair<MusicLanguage, com.gungun.innertube.pages.BrowseResult>>()
        val hubDirectSongs = mutableListOf<SongItem>()
        val hubAlbums = mutableListOf<AlbumItem>()
        val categoryMusicVideos = mutableListOf<SongItem>()
        val categorySongs = mutableListOf<SongItem>()
        val categoryAlbums = mutableListOf<AlbumItem>()
        val matchedPlaylists = mutableListOf<PlaylistItem>()
        val fallbackSearchLanguages = mutableListOf<MusicLanguage>()

        coroutineScope {
            val categoryJobs = targetLanguages.take(3).mapNotNull { lang ->
                val params = MusicLanguages.BROWSE_PARAMS[lang.code]
                if (params == null) {
                    fallbackSearchLanguages.add(lang)
                    return@mapNotNull null
                }
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        val res = withTimeoutOrNull(FETCH_TIMEOUT_MS) {
                            YouTube.browse("FEmusic_moods_and_genres_category", params).getOrNull()
                        }
                        res?.let { lang to it }
                    }
                }
            }

            val hubJob = if (includeOfficialHub) {
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        withTimeoutOrNull(FETCH_TIMEOUT_MS) {
                            YouTube.browse("FEmusic_new_releases", null).getOrNull()
                        }
                    }
                }
            } else null

            val newAlbumsJob = if (includeOfficialHub) {
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        withTimeoutOrNull(FETCH_TIMEOUT_MS) {
                            YouTube.newReleaseAlbums().getOrNull().orEmpty()
                        }.orEmpty()
                    }
                }
            } else null

            categoryJobs.forEach { job ->
                job.await()?.let { browseResults.add(it) }
            }
            hubJob?.await()?.items?.forEach { section ->
                hubDirectSongs.addAll(section.items.filterIsInstance<SongItem>())
                hubAlbums.addAll(section.items.filterIsInstance<AlbumItem>())
            }
            newAlbumsJob?.await()?.let(hubAlbums::addAll)
        }

        // Inspect each language's official browse sections
        val playlistsToFetch = mutableListOf<PlaylistItem>()
        for ((lang, browsePage) in browseResults) {
            val allPlaylists = browsePage.items.flatMap { it.items.filterIsInstance<PlaylistItem>() }
            val freshPlaylists = allPlaylists.filter { playlist ->
                isFreshNewReleasePlaylistTitle(playlist.title, lang)
            }
            if (freshPlaylists.isNotEmpty()) {
                val perLangTake = if (targetLanguages.size == 1) 2 else 1
                playlistsToFetch.addAll(freshPlaylists.take(perLangTake))
            } else {
                // Languages without an editorial "New Music <Lang>" playlist (e.g. Bengali)
                fallbackSearchLanguages.add(lang)
            }

            for (section in browsePage.items) {
                val sectionLower = section.title?.lowercase(Locale.ENGLISH).orEmpty()
                val songs = section.items.filterIsInstance<SongItem>()
                when {
                    sectionLower.contains("video") -> categoryMusicVideos.addAll(songs.take(18))
                    sectionLower.contains("song") -> categorySongs.addAll(songs.take(18))
                    sectionLower.contains("new") || sectionLower.contains("latest") || sectionLower.contains("fresh") ->
                        categorySongs.addAll(songs.take(18))
                }
                categoryAlbums.addAll(section.items.filterIsInstance<AlbumItem>().take(6))
            }
        }

        val playlistSongs = mutableListOf<SongItem>()
        val searchResults = mutableListOf<SearchResult>()
        val continuations = mutableListOf<ContinuationToken>()

        coroutineScope {
            val playlistJobs = playlistsToFetch
                .distinctBy { it.id }
                .take(3)
                .map { playlist ->
                    async(Dispatchers.IO) {
                        semaphore.withPermit {
                            withTimeoutOrNull(FETCH_TIMEOUT_MS) {
                                YouTube.playlist(playlist.id).getOrNull()
                            }
                        }
                    }
                }

            val unpackHubJob = async(Dispatchers.IO) {
                unpackSingleReleaseTracks(
                    albums = hubAlbums,
                    hideExplicit = hideExplicit,
                    hideVideoSongs = hideVideoSongs,
                    hideYoutubeShorts = hideYoutubeShorts,
                    maxAlbums = if (targetLanguages.size == 1) 8 else 6,
                    currentYear = currentYear,
                )
            }

            val unpackCategoryJob = async(Dispatchers.IO) {
                unpackSingleReleaseTracks(
                    albums = categoryAlbums,
                    hideExplicit = hideExplicit,
                    hideVideoSongs = hideVideoSongs,
                    hideYoutubeShorts = hideYoutubeShorts,
                    maxAlbums = 4,
                    currentYear = currentYear,
                )
            }

            // Keep YouTube search calls restrained so youtubei/v1/search avoids rate limits
            val searchQueries = buildList {
                fallbackSearchLanguages.distinctBy { it.code }.take(2).forEach { lang ->
                    add("${lang.name} New Songs $monthYear")
                    if (targetLanguages.size == 1 && lang.code !in MusicLanguages.BROWSE_PARAMS) {
                        add("Latest ${lang.name} Songs $currentYear")
                    }
                }
                val leadLang = targetLanguages.firstOrNull()
                if (leadLang != null && activeGenres.isNotEmpty()) {
                    val leadGenre = activeGenres.first()
                    if (leadLang.code.equals("en", ignoreCase = true)) {
                        add("New ${leadGenre.queryKeyword} Songs $currentYear")
                    } else {
                        add("${leadLang.name} ${leadGenre.queryKeyword} New Songs $currentYear")
                    }
                }
            }.distinct().take(3)

            val searchJobs = searchQueries.map { query ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        withTimeoutOrNull(FETCH_TIMEOUT_MS) {
                            YouTube.search(query, YouTube.SearchFilter.FILTER_SONG).getOrNull()
                        }
                    }
                }
            }

            // Fallback playlist lookup when a regional language lacks official new playlists
            val fallbackPlaylistJob = if (
                playlistsToFetch.isEmpty() &&
                fallbackSearchLanguages.isNotEmpty()
            ) {
                val leadName = fallbackSearchLanguages.first().name
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        val plSearch = withTimeoutOrNull(FETCH_TIMEOUT_MS) {
                            YouTube.search("$leadName New Songs", YouTube.SearchFilter.FILTER_FEATURED_PLAYLIST)
                                .getOrNull()
                        } ?: withTimeoutOrNull(FETCH_TIMEOUT_MS) {
                            YouTube.search("$leadName Latest Songs", YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST)
                                .getOrNull()
                        }
                        val firstPlaylist = plSearch?.items
                            ?.filterIsInstance<PlaylistItem>()
                            ?.firstOrNull { !it.title.contains("old", ignoreCase = true) && !it.title.contains("90s", ignoreCase = true) }
                            ?: return@withPermit null
                        withTimeoutOrNull(FETCH_TIMEOUT_MS) {
                            YouTube.playlist(firstPlaylist.id).getOrNull()
                        }
                    }
                }
            } else null

            playlistJobs.forEach { job ->
                job.await()?.let { page ->
                    playlistSongs.addAll(page.songs.take(35))
                    page.continuation?.takeIf { it.isNotBlank() }?.let { token ->
                        continuations.add(ContinuationToken.Playlist(token))
                    }
                }
            }
            fallbackPlaylistJob?.await()?.let { page ->
                playlistSongs.addAll(page.songs.take(25))
                page.continuation?.takeIf { it.isNotBlank() }?.let { token ->
                    continuations.add(ContinuationToken.Playlist(token))
                }
            }
            searchJobs.forEach { job ->
                job.await()?.let { res ->
                    searchResults.add(res)
                    res.continuation?.takeIf { it.isNotBlank() }?.let { token ->
                        continuations.add(ContinuationToken.Search(token))
                    }
                }
            }
            matchedPlaylists.clear()
            hubDirectSongs.addAll(0, unpackHubJob.await())
            categoryMusicVideos.addAll(0, unpackCategoryJob.await())
        }

        val searchTracks = searchResults.flatMap { it.items.filterIsInstance<SongItem>() }
        val categoryCombined = HomePersonalization.interleaveSongs(
            listOf(categoryMusicVideos, categorySongs),
        )
        // Official curated new-music playlists & unpacked singles first, restrained search last
        val orderedCandidates = (
            playlistSongs +
                hubDirectSongs +
                categoryCombined +
                searchTracks
            )
            .filter { !it.isEpisode }
            .filterExplicit(hideExplicit)
            .filterVideoSongs(hideVideoSongs)
            .filterYoutubeShorts(hideYoutubeShorts)
            .distinctBy { it.id }

        val enriched = enrichWithReleaseDates(
            candidates = orderedCandidates,
            referenceDate = referenceDate,
            maxToInspect = maxToInspect,
        )

        return FetchResult(
            enrichedCandidates = enriched,
            continuations = continuations.distinct(),
        )
    }

    private fun isFreshNewReleasePlaylistTitle(title: String, lang: MusicLanguage): Boolean {
        val lower = title.lowercase(Locale.ENGLISH)
        if (
            lower.contains("90s") ||
            lower.contains("80s") ||
            lower.contains("70s") ||
            lower.contains("retro") ||
            lower.contains("classic") ||
            lower.contains("old ") ||
            lower.contains("evergreen") ||
            lower.contains("workout")
        ) {
            return false
        }
        val hasFreshMarker =
            lower.contains("new music") ||
                lower.contains("new release") ||
                lower.contains("fresh") ||
                lower.contains("latest") ||
                (lower.contains("new ") && !lower.contains("new york"))
        if (!hasFreshMarker) return false
        return if (lang.code.equals("en", ignoreCase = true)) {
            !lower.contains("afro")
        } else {
            true
        }
    }

    /**
     * Verifies actual track release dates in parallel for up to [maxToInspect] eligible
     * candidates using YouTube `next` metadata (`"Released on: YYYY-MM-DD"` description
     * line first, upload/premiere `dateText` second), caching verified dates in memory.
     */
    suspend fun enrichWithReleaseDates(
        candidates: List<SongItem>,
        referenceDate: LocalDate = LocalDate.now(),
        maxToInspect: Int = 40,
    ): List<SongItem> {
        val eligible = candidates
            .asSequence()
            .filter { !it.isEpisode }
            .distinctBy { it.id }
            .filter { song ->
                HomePersonalization.isEligibleNewReleaseCandidate(
                    song = song,
                    parsedDate = null,
                    referenceDate = referenceDate,
                    requireVerifiedDate = false,
                )
            }
            .toList()
        if (eligible.isEmpty()) return emptyList()

        val nowMs = System.currentTimeMillis()
        val semaphore = Semaphore(METADATA_CONCURRENCY)
        val needLookup = eligible
            .filter { song ->
                if (song.releaseEpochDay != null) return@filter false
                val cached = trackDateCache[song.id] ?: return@filter true
                val ttl = if (cached.parsed != null) METADATA_VALID_TTL_MS else METADATA_MISS_TTL_MS
                (nowMs - cached.fetchedAtMs) >= ttl
            }
            .take(maxToInspect)

        if (needLookup.isNotEmpty()) {
            coroutineScope {
                needLookup.map { song ->
                    async {
                        semaphore.withPermit {
                            val metadata = withTimeoutOrNull(METADATA_TIMEOUT_MS) {
                                YouTube.getTrackReleaseMetadata(song.id).getOrNull()
                            }
                            val parsed = metadata?.let {
                                HomePersonalization.parseTrackReleaseDate(
                                    dateText = it.dateText,
                                    descriptionText = it.descriptionText,
                                    referenceDate = referenceDate,
                                )
                            }
                            trackDateCache[song.id] = CachedTrackDate(
                                parsed = parsed,
                                fetchedAtMs = System.currentTimeMillis(),
                            )
                        }
                    }
                }.awaitAll()
            }
        }

        return eligible.map { song ->
            if (song.releaseEpochDay != null) {
                song
            } else {
                val cached = trackDateCache[song.id]?.parsed
                if (cached != null) {
                    song.copy(
                        releaseDateText = cached.formattedDate,
                        releaseEpochDay = cached.epochDay,
                    )
                } else {
                    song
                }
            }
        }
    }

    /**
     * Unpacks recent single/release [AlbumItem] entries from YouTube Music new-release
     * shelves into individual [SongItem] tracks so albums never appear in New Releases.
     */
    suspend fun unpackSingleReleaseTracks(
        albums: List<AlbumItem>,
        hideExplicit: Boolean,
        hideVideoSongs: Boolean,
        hideYoutubeShorts: Boolean,
        maxAlbums: Int = 6,
        currentYear: Int = LocalDate.now().year,
    ): List<SongItem> {
        val recentAlbums = albums
            .asSequence()
            .filter { it.year == null || it.year!! >= currentYear - 1 }
            .sortedByDescending { it.year ?: currentYear }
            .distinctBy { it.browseId }
            .take(maxAlbums)
            .toList()
        if (recentAlbums.isEmpty()) return emptyList()

        val semaphore = Semaphore(ALBUM_UNPACK_CONCURRENCY)
        val collected = coroutineScope {
            recentAlbums.map { album ->
                async {
                    semaphore.withPermit {
                        val page = withTimeoutOrNull(ALBUM_UNPACK_TIMEOUT_MS) {
                            YouTube.album(album.browseId).getOrNull()
                        } ?: return@withPermit emptyList()
                        val albumYear = page.album.year ?: album.year
                        if (albumYear != null && albumYear < currentYear - 1) {
                            return@withPermit emptyList()
                        }
                        page.songs.take(2)
                    }
                }
            }.awaitAll().flatten()
        }

        return collected
            .filter { !it.isEpisode }
            .distinctBy { it.id }
            .filterExplicit(hideExplicit)
            .filterVideoSongs(hideVideoSongs)
            .filterYoutubeShorts(hideYoutubeShorts)
    }
}
