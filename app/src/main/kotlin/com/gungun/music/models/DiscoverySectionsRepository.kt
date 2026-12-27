/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.models

import android.content.Context
import com.gungun.innertube.YouTube
import com.gungun.innertube.models.AlbumItem
import com.gungun.innertube.models.ArtistItem
import com.gungun.innertube.models.EpisodeItem
import com.gungun.innertube.models.PlaylistItem
import com.gungun.innertube.models.PodcastItem
import com.gungun.innertube.models.SongItem
import com.gungun.innertube.models.WatchEndpoint
import com.gungun.innertube.models.YTItem
import com.gungun.innertube.models.filterExplicit
import com.gungun.innertube.models.filterVideoSongs
import com.gungun.innertube.models.filterYoutubeShorts
import com.gungun.innertube.pages.ChartsPage
import com.gungun.innertube.pages.MoodAndGenres
import com.gungun.innertube.pages.SearchResult
import com.gungun.music.extensions.toMediaItem
import com.gungun.music.playback.queues.ListQueue
import com.gungun.music.playback.queues.Queue
import com.gungun.music.playback.queues.YouTubeQueue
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
 * Single authoritative session repository coordinating YouTube Music discovery data
 * across Home and dedicated View All screens:
 * - Top Charts (India & language ranked songs + chart collections)
 * - Top Playlists (personalized language & genre playlists, excluding Top Charts)
 * - Trending Podcasts (`FEmusic_podcasts` + language podcast shows & episodes only)
 * - Top Artists (`FEmusic_charts` India top artists + regional browse artists)
 * - Top Genres & Moods (curated artwork cards + catalog categories)
 * - Radio (personalized mixes enriched with live YouTube Music seed tracks & artwork)
 */
@Singleton
class DiscoverySectionsRepository @Inject constructor() {

    companion object {
        const val FRESH_TTL_MS = 10 * 60 * 1000L
        private const val NETWORK_CONCURRENCY = 5
        private const val TIMEOUT_MS = 7_000L
        private const val ARTIST_FETCH_TIMEOUT_MS = 2_800L
    }

    sealed class PageContinuation {
        data class Playlist(val title: String, val playlistId: String, val token: String) : PageContinuation()
        data class Search(val token: String) : PageContinuation()
    }

    data class PagedResult<T : YTItem>(
        val items: List<T>,
        val continuations: List<PageContinuation> = emptyList(),
        val fetchedAtMs: Long = System.currentTimeMillis(),
    )

    data class IndiaChartsHub(
        val chartPlaylists: List<PlaylistItem>,
        val topArtists: List<ArtistItem>,
        val fetchedAtMs: Long = System.currentTimeMillis(),
    )

    data class RankedChartsResult(
        val chartCollections: List<PlaylistItem>,
        val sections: List<ChartsPage.ChartSection>,
        val continuations: List<PageContinuation> = emptyList(),
        val fetchedAtMs: Long = System.currentTimeMillis(),
    )

    private data class CachedObject<T>(
        val value: T,
        val fetchedAtMs: Long = System.currentTimeMillis(),
    )

    @Volatile
    private var indiaChartsHub: IndiaChartsHub? = null

    @Volatile
    private var podcastDestinationSnapshot: CachedObject<List<Pair<String, List<YTItem>>>>? = null

    private val playlistSnapshots = ConcurrentHashMap<String, PagedResult<PlaylistItem>>()
    private val podcastSnapshots = ConcurrentHashMap<String, PagedResult<YTItem>>()
    private val artistSnapshots = ConcurrentHashMap<String, PagedResult<ArtistItem>>()
    private val albumSnapshots = ConcurrentHashMap<String, PagedResult<AlbumItem>>()
    private val chartsSnapshots = ConcurrentHashMap<String, RankedChartsResult>()
    private val radioSnapshots = ConcurrentHashMap<String, CachedObject<List<RadioStationSpec>>>()
    private val moodCardSnapshots = ConcurrentHashMap<String, CachedObject<List<HomeGenreMoodCard>>>()
    private val homeChartCollectionIds = ConcurrentHashMap.newKeySet<String>()

    fun recordHomeChartIds(charts: List<PlaylistItem>) {
        homeChartCollectionIds.addAll(charts.map { it.id })
    }

    fun getRecordedChartIds(): Set<String> = homeChartCollectionIds.toSet()

    fun updatePlaylistsSnapshot(key: String, page: PagedResult<PlaylistItem>) {
        if (page.items.isNotEmpty()) playlistSnapshots[key] = page
    }

    fun getFreshPlaylistsSnapshot(key: String): PagedResult<PlaylistItem>? =
        playlistSnapshots[key]?.takeIf { isFresh(it.fetchedAtMs) }

    fun updatePodcastsSnapshot(key: String, page: PagedResult<YTItem>) {
        if (page.items.isNotEmpty()) podcastSnapshots[key] = page
    }

    fun getFreshPodcastsSnapshot(key: String): PagedResult<YTItem>? =
        podcastSnapshots[key]?.takeIf { isFresh(it.fetchedAtMs) }

    fun updateArtistsSnapshot(key: String, page: PagedResult<ArtistItem>) {
        if (page.items.isNotEmpty()) artistSnapshots[key] = page
    }

    fun getFreshArtistsSnapshot(key: String): PagedResult<ArtistItem>? =
        artistSnapshots[key]?.takeIf { isFresh(it.fetchedAtMs) }

    fun updateAlbumsSnapshot(key: String, page: PagedResult<AlbumItem>) {
        if (page.items.isNotEmpty()) albumSnapshots[key] = page
    }

    fun getFreshAlbumsSnapshot(key: String): PagedResult<AlbumItem>? =
        albumSnapshots[key]?.takeIf { isFresh(it.fetchedAtMs) }

    fun updateChartsSnapshot(key: String, data: RankedChartsResult) {
        if (data.sections.isNotEmpty() || data.chartCollections.isNotEmpty()) {
            chartsSnapshots[key] = data
        }
    }

    fun getFreshChartsSnapshot(key: String): RankedChartsResult? =
        chartsSnapshots[key]?.takeIf { isFresh(it.fetchedAtMs) }

    fun updateRadioSnapshot(key: String, stations: List<RadioStationSpec>) {
        if (stations.any { !it.thumbnailUrl.isNullOrBlank() }) {
            radioSnapshots[key] = CachedObject(stations)
        }
    }

    fun getFreshRadioSnapshot(key: String): List<RadioStationSpec>? =
        radioSnapshots[key]
            ?.takeIf { isFresh(it.fetchedAtMs) && it.value.any { st -> !st.thumbnailUrl.isNullOrBlank() } }
            ?.value

    fun updateGenreMoodCardsSnapshot(key: String, cards: List<HomeGenreMoodCard>) {
        if (cards.isNotEmpty()) moodCardSnapshots[key] = CachedObject(cards)
    }

    fun getFreshGenreMoodCardsSnapshot(key: String): List<HomeGenreMoodCard>? =
        moodCardSnapshots[key]?.takeIf { isFresh(it.fetchedAtMs) }?.value

    fun clear() {
        indiaChartsHub = null
        podcastDestinationSnapshot = null
        playlistSnapshots.clear()
        podcastSnapshots.clear()
        artistSnapshots.clear()
        albumSnapshots.clear()
        chartsSnapshots.clear()
        radioSnapshots.clear()
        moodCardSnapshots.clear()
        homeChartCollectionIds.clear()
    }

    private fun isFresh(fetchedAtMs: Long): Boolean =
        (System.currentTimeMillis() - fetchedAtMs) < FRESH_TTL_MS

    /**
     * Fetches official YouTube Music India chart playlists (`Trending 20 India`,
     * `Daily Top Music Videos - India`, `Top 100 Music Videos India`, weekly regional charts)
     * and India's `Top artists` shelf from `FEmusic_charts`.
     */
    suspend fun fetchIndiaChartsHub(force: Boolean = false): IndiaChartsHub {
        if (!force) {
            indiaChartsHub?.takeIf { isFresh(it.fetchedAtMs) }?.let { return it }
        }
        val page = withTimeoutOrNull(TIMEOUT_MS) {
            YouTube.browse("FEmusic_charts", null).getOrNull()
        }
        val playlists = page?.items
            .orEmpty()
            .flatMap { it.items }
            .filterIsInstance<PlaylistItem>()
            .distinctBy { it.id }
        val artists = page?.items
            .orEmpty()
            .flatMap { it.items }
            .filterIsInstance<ArtistItem>()
            .distinctBy { it.id }
        val result = IndiaChartsHub(
            chartPlaylists = playlists,
            topArtists = artists,
        )
        if (playlists.isNotEmpty() || artists.isNotEmpty()) {
            indiaChartsHub = result
        }
        return result
    }

    /**
     * Fetches personalized Top Charts (India & language-wise ranked `SongItem` shelves +
     * `PlaylistItem` chart collections), excluding artists and albums so Top Charts
     * presents clean ranked charts without type mixing.
     */
    suspend fun fetchTopChartsForUser(
        activeLangs: List<MusicLanguage>,
        hideExplicit: Boolean,
        hideVideoSongs: Boolean,
        hideYoutubeShorts: Boolean,
    ): RankedChartsResult {
        val semaphore = Semaphore(NETWORK_CONCURRENCY)
        val hubDeferred: IndiaChartsHub
        val explorePage: com.gungun.innertube.pages.BrowseResult?
        coroutineScope {
            val h = async(Dispatchers.IO) { fetchIndiaChartsHub() }
            val e = async(Dispatchers.IO) {
                semaphore.withPermit {
                    withTimeoutOrNull(TIMEOUT_MS) { YouTube.browse("FEmusic_explore", null).getOrNull() }
                }
            }
            hubDeferred = h.await()
            explorePage = e.await()
        }

        val allChartPlaylists = hubDeferred.chartPlaylists
        val activeLangNamesLower = activeLangs.map { it.name.lowercase(Locale.ENGLISH) }
        val prioritizedPlaylists = allChartPlaylists.sortedByDescending { playlist ->
            val lower = playlist.title.lowercase(Locale.ENGLISH)
            when {
                activeLangNamesLower.any { lower.contains(it) } -> 3
                lower.contains("india") -> 2
                else -> 1
            }
        }

        // Prefer full Top 100 / Daily Top chart so Trending India stays distinct rather than duplicating Trending 20
        val indiaLeadPlaylist =
            prioritizedPlaylists.firstOrNull { it.title.contains("top 100", ignoreCase = true) }
                ?: prioritizedPlaylists.firstOrNull { it.title.contains("daily top", ignoreCase = true) }
                ?: prioritizedPlaylists.firstOrNull { it.title.contains("trending 20", ignoreCase = true) }
                ?: prioritizedPlaylists.firstOrNull()

        val languageChartPlaylists = activeLangs.take(2).mapNotNull { lang ->
            val langLower = lang.name.lowercase(Locale.ENGLISH)
            allChartPlaylists.firstOrNull { pl ->
                pl.title.lowercase(Locale.ENGLISH).contains(langLower)
            }?.let { lang to it }
        }

        val sections = mutableListOf<ChartsPage.ChartSection>()
        val continuations = mutableListOf<PageContinuation>()

        coroutineScope {
            val leadJob = indiaLeadPlaylist?.let { pl ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        withTimeoutOrNull(TIMEOUT_MS) { YouTube.playlist(pl.id).getOrNull() }
                    }?.let { pl to it }
                }
            }
            val langPlaylistJobs = languageChartPlaylists
                .filter { (_, pl) -> pl.id != indiaLeadPlaylist?.id }
                .map { (lang, pl) ->
                    async(Dispatchers.IO) {
                        semaphore.withPermit {
                            withTimeoutOrNull(TIMEOUT_MS) { YouTube.playlist(pl.id).getOrNull() }
                        }?.let { lang to (pl to it) }
                    }
                }
            val extraLangBrowseJobs = activeLangs
                .filter { lang -> languageChartPlaylists.none { it.first.code == lang.code } }
                .take(2)
                .mapNotNull { lang ->
                    val bp = MusicLanguages.BROWSE_PARAMS[lang.code] ?: return@mapNotNull null
                    async(Dispatchers.IO) {
                        semaphore.withPermit {
                            withTimeoutOrNull(TIMEOUT_MS) {
                                YouTube.browse("FEmusic_moods_and_genres_category", bp).getOrNull()
                            }
                        }?.let { lang to it }
                    }
                }

            var leadSongIds: Set<String> = emptySet()
            leadJob?.await()?.let { (pl, page) ->
                val ranked = cleanRankedSongs(page.songs, hideExplicit, hideVideoSongs, hideYoutubeShorts)
                if (ranked.isNotEmpty()) {
                    leadSongIds = ranked.mapTo(HashSet()) { it.id }
                    sections.add(
                        ChartsPage.ChartSection(
                            title = pl.title,
                            items = ranked,
                            chartType = ChartsPage.ChartType.TOP,
                        ),
                    )
                    page.continuation?.takeIf { it.isNotBlank() }?.let { token ->
                        continuations.add(PageContinuation.Playlist(pl.title, pl.id, token))
                    }
                }
            }

            // Explore Trending India songs (skip if almost identical to lead section)
            val exploreTrending = explorePage?.items
                .orEmpty()
                .filter { sec ->
                    val t = sec.title?.lowercase(Locale.ENGLISH).orEmpty()
                    t.contains("trending") || t.contains("top")
                }
                .flatMap { it.items.filterIsInstance<SongItem>() }
            val cleanTrending = cleanRankedSongs(exploreTrending, hideExplicit, hideVideoSongs, hideYoutubeShorts)
            val overlapCount = cleanTrending.count { it.id in leadSongIds }
            if (cleanTrending.isNotEmpty() && overlapCount * 2 <= cleanTrending.size) {
                sections.add(
                    ChartsPage.ChartSection(
                        title = "Trending India",
                        items = cleanTrending,
                        chartType = ChartsPage.ChartType.TRENDING,
                    ),
                )
            }

            langPlaylistJobs.forEach { job ->
                job.await()?.let { (lang, pair) ->
                    val (pl, page) = pair
                    val ranked = cleanRankedSongs(page.songs, hideExplicit, hideVideoSongs, hideYoutubeShorts)
                    if (ranked.isNotEmpty()) {
                        sections.add(
                            ChartsPage.ChartSection(
                                title = "${lang.name} Top Chart",
                                items = ranked,
                                chartType = ChartsPage.ChartType.TOP,
                            ),
                        )
                        page.continuation?.takeIf { it.isNotBlank() }?.let { token ->
                            continuations.add(PageContinuation.Playlist("${lang.name} Top Chart", pl.id, token))
                        }
                    }
                }
            }

            extraLangBrowseJobs.forEach { job ->
                job.await()?.let { (lang, browsePage) ->
                    val songs = browsePage.items
                        .flatMap { it.items }
                        .filterIsInstance<SongItem>()
                    val ranked = cleanRankedSongs(songs, hideExplicit, hideVideoSongs, hideYoutubeShorts, limit = 30)
                    if (ranked.isNotEmpty()) {
                        sections.add(
                            ChartsPage.ChartSection(
                                title = "${lang.name} Top Songs",
                                items = ranked,
                                chartType = ChartsPage.ChartType.TOP,
                            ),
                        )
                    }
                }
            }
        }

        // Also enrich Chart Collections with language chart playlists searched cleanly if sparse
        val collections = prioritizedPlaylists.distinctBy { it.id }
        recordHomeChartIds(collections)

        return RankedChartsResult(
            chartCollections = collections,
            sections = sections,
            continuations = continuations,
        )
    }

    /**
     * Fetches language-specific ranked charts and chart playlists for a selected Indian language.
     */
    suspend fun fetchLanguageCharts(
        lang: MusicLanguage,
        hideExplicit: Boolean,
        hideVideoSongs: Boolean,
        hideYoutubeShorts: Boolean,
    ): RankedChartsResult {
        val semaphore = Semaphore(NETWORK_CONCURRENCY)
        val hub = fetchIndiaChartsHub()
        val langLower = lang.name.lowercase(Locale.ENGLISH)
        val matchingHubCharts = hub.chartPlaylists.filter {
            it.title.lowercase(Locale.ENGLISH).contains(langLower)
        }

        val collections = mutableListOf<PlaylistItem>()
        collections.addAll(matchingHubCharts)
        val sections = mutableListOf<ChartsPage.ChartSection>()
        val continuations = mutableListOf<PageContinuation>()

        coroutineScope {
            val hubPlJob = matchingHubCharts.firstOrNull()?.let { pl ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        withTimeoutOrNull(TIMEOUT_MS) { YouTube.playlist(pl.id).getOrNull() }
                    }?.let { pl to it }
                }
            }
            val browseJob = MusicLanguages.BROWSE_PARAMS[lang.code]?.let { bp ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        withTimeoutOrNull(TIMEOUT_MS) {
                            YouTube.browse("FEmusic_moods_and_genres_category", bp).getOrNull()
                        }
                    }
                }
            }
            val chartSearchJob = if (matchingHubCharts.isEmpty() || MusicLanguages.BROWSE_PARAMS[lang.code] == null) {
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        withTimeoutOrNull(TIMEOUT_MS) {
                            YouTube.search("${lang.name} Top Trending Songs", YouTube.SearchFilter.FILTER_SONG).getOrNull()
                        }
                    }
                }
            } else null

            val chartPlaylistSearchJob = async(Dispatchers.IO) {
                semaphore.withPermit {
                    withTimeoutOrNull(TIMEOUT_MS) {
                        YouTube.search("${lang.name} Top 50 Chart", YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST).getOrNull()
                    }
                }
            }

            hubPlJob?.await()?.let { (pl, page) ->
                val ranked = cleanRankedSongs(page.songs, hideExplicit, hideVideoSongs, hideYoutubeShorts)
                if (ranked.isNotEmpty()) {
                    sections.add(
                        ChartsPage.ChartSection(
                            title = pl.title,
                            items = ranked,
                            chartType = ChartsPage.ChartType.TOP,
                        ),
                    )
                    page.continuation?.takeIf { it.isNotBlank() }?.let { token ->
                        continuations.add(PageContinuation.Playlist(pl.title, pl.id, token))
                    }
                }
            }

            browseJob?.await()?.let { browsePage ->
                for (shelf in browsePage.items) {
                    val shelfLower = shelf.title?.lowercase(Locale.ENGLISH).orEmpty()
                    val shelfSongs = shelf.items.filterIsInstance<SongItem>()
                    val shelfPlaylists = shelf.items.filterIsInstance<PlaylistItem>()
                    if (shelfPlaylists.isNotEmpty()) {
                        collections.addAll(
                            shelfPlaylists.filter { pl ->
                                val t = pl.title.lowercase(Locale.ENGLISH)
                                t.contains("top") || t.contains("chart") || t.contains("hit") || t.contains("trending")
                            },
                        )
                    }
                    if (shelfSongs.isNotEmpty() && (shelfLower.contains("song") || shelfLower.contains("video") || shelfLower.contains("trending"))) {
                        val ranked = cleanRankedSongs(shelfSongs, hideExplicit, hideVideoSongs, hideYoutubeShorts, limit = 40)
                        if (ranked.isNotEmpty()) {
                            val secTitle = if (shelfLower.contains("video")) {
                                "${lang.name} Top Music Videos"
                            } else {
                                "${lang.name} Top Songs"
                            }
                            sections.add(
                                ChartsPage.ChartSection(
                                    title = secTitle,
                                    items = ranked,
                                    chartType = ChartsPage.ChartType.TOP,
                                ),
                            )
                        }
                    }
                }
            }

            chartSearchJob?.await()?.let { res ->
                val songs = res.items.filterIsInstance<SongItem>()
                val ranked = cleanRankedSongs(songs, hideExplicit, hideVideoSongs, hideYoutubeShorts, limit = 30)
                if (ranked.isNotEmpty()) {
                    sections.add(
                        ChartsPage.ChartSection(
                            title = "${lang.name} Trending Chart",
                            items = ranked,
                            chartType = ChartsPage.ChartType.TRENDING,
                        ),
                    )
                    res.continuation?.takeIf { it.isNotBlank() }?.let { token ->
                        continuations.add(PageContinuation.Search(token))
                    }
                }
            }

            chartPlaylistSearchJob.await()?.items?.filterIsInstance<PlaylistItem>()?.let { pls ->
                collections.addAll(pls.filterExplicit(hideExplicit).filterYoutubeShorts(hideYoutubeShorts))
            }
        }

        val cleanCollections = collections.distinctBy { it.id }.take(16)
        recordHomeChartIds(cleanCollections)
        return RankedChartsResult(
            chartCollections = cleanCollections,
            sections = sections,
            continuations = continuations,
        )
    }

    /**
     * Fetches strictly [PlaylistItem] Top Playlists tailored to [langs] and [genres],
     * excluding chart collections in [excludeChartIds] so Top Charts and Top Playlists stay distinct.
     */
    suspend fun fetchTopPlaylists(
        langs: List<MusicLanguage>,
        genres: Set<String>,
        excludeChartIds: Set<String>,
        hideExplicit: Boolean,
        hideYoutubeShorts: Boolean,
        limit: Int = 36,
    ): PagedResult<PlaylistItem> {
        val semaphore = Semaphore(NETWORK_CONCURRENCY)
        val browsePlaylists = mutableListOf<PlaylistItem>()
        val searchPlaylists = mutableListOf<PlaylistItem>()
        val continuations = mutableListOf<PageContinuation>()
        val activeGenres = MusicGenres.SUPPORTED.filter { it.id in genres }.take(2)
        val leadLang = langs.firstOrNull()

        coroutineScope {
            val categoryJobs = langs.take(3).mapNotNull { lang ->
                val bp = MusicLanguages.BROWSE_PARAMS[lang.code] ?: return@mapNotNull null
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        withTimeoutOrNull(TIMEOUT_MS) {
                            YouTube.browse("FEmusic_moods_and_genres_category", bp).getOrNull()
                        }
                    }
                }
            }
            val homeJob = async(Dispatchers.IO) {
                semaphore.withPermit {
                    withTimeoutOrNull(TIMEOUT_MS) { YouTube.browse("FEmusic_home", null).getOrNull() }
                }
            }
            val genreSearchJobs = if (leadLang != null) {
                activeGenres.map { genre ->
                    async(Dispatchers.IO) {
                        semaphore.withPermit {
                            withTimeoutOrNull(TIMEOUT_MS) {
                                YouTube.search(
                                    "${leadLang.name} ${genre.queryKeyword} Playlist",
                                    YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST,
                                ).getOrNull()
                            }
                        }
                    }
                }
            } else emptyList()

            val fallbackLangSearchJobs = langs.filter { it.code !in MusicLanguages.BROWSE_PARAMS }.take(2).map { lang ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        withTimeoutOrNull(TIMEOUT_MS) {
                            YouTube.search("${lang.name} Top Hits Playlists", YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST).getOrNull()
                        }
                    }
                }
            }

            categoryJobs.forEach { job ->
                job.await()?.items.orEmpty().forEach { section ->
                    browsePlaylists.addAll(section.items.filterIsInstance<PlaylistItem>())
                }
            }
            homeJob.await()?.items.orEmpty().forEach { section ->
                browsePlaylists.addAll(section.items.filterIsInstance<PlaylistItem>())
            }
            genreSearchJobs.forEach { job ->
                job.await()?.let { res ->
                    searchPlaylists.addAll(res.items.filterIsInstance<PlaylistItem>())
                    res.continuation?.takeIf { it.isNotBlank() }?.let { token ->
                        continuations.add(PageContinuation.Search(token))
                    }
                }
            }
            fallbackLangSearchJobs.forEach { job ->
                job.await()?.let { res ->
                    searchPlaylists.addAll(res.items.filterIsInstance<PlaylistItem>())
                    res.continuation?.takeIf { it.isNotBlank() }?.let { token ->
                        continuations.add(PageContinuation.Search(token))
                    }
                }
            }
        }

        val combined = (searchPlaylists + browsePlaylists)
            .filterExplicit(hideExplicit)
            .filterYoutubeShorts(hideYoutubeShorts)
            .filter { it.id !in excludeChartIds }
            .distinctBy { it.id }

        val genreTokens = activeGenres.map { it.queryKeyword.lowercase(Locale.ENGLISH) }
        val sorted = if (genreTokens.isNotEmpty()) {
            combined.sortedByDescending { pl ->
                val lower = pl.title.lowercase(Locale.ENGLISH)
                if (genreTokens.any { lower.contains(it) }) 1 else 0
            }
        } else {
            combined
        }

        val (_, uniquePlaylists) = HomePersonalization.separateChartsAndPlaylists(
            chartCollections = emptyList(),
            playlistCollections = sorted,
            limit = limit,
        )

        return PagedResult(
            items = uniquePlaylists,
            continuations = continuations.distinct(),
        )
    }

    /**
     * Fetches strictly Podcasts ([PodcastItem] shows and [EpisodeItem] episodes) from YouTube Music's
     * `FEmusic_podcasts` hub and regional podcast searches. Never mixes songs, albums, or music playlists.
     */
    suspend fun fetchTrendingPodcasts(
        langs: List<MusicLanguage>,
        hideExplicit: Boolean,
        hideVideoSongs: Boolean,
        hideYoutubeShorts: Boolean,
        includeCategoryEpisodes: Boolean = true,
    ): PagedResult<YTItem> {
        val semaphore = Semaphore(NETWORK_CONCURRENCY)
        val continuations = mutableListOf<PageContinuation>()
        val searchedShows = mutableListOf<YTItem>()

        val cachedHub = podcastDestinationSnapshot?.takeIf { isFresh(it.fetchedAtMs) }?.value
        val hubSections: List<Pair<String, List<YTItem>>>
        val exploreEpisodes: List<EpisodeItem>

        coroutineScope {
            val podHubJob = if (cachedHub == null) {
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        withTimeoutOrNull(TIMEOUT_MS) { YouTube.browse("FEmusic_podcasts", null).getOrNull() }
                    }
                }
            } else null

            val exploreJob = async(Dispatchers.IO) {
                semaphore.withPermit {
                    withTimeoutOrNull(TIMEOUT_MS) { YouTube.browse("FEmusic_explore", null).getOrNull() }
                }
            }

            val langQueries = langs.take(2).map { lang ->
                val query = if (lang.code.equals("en", ignoreCase = true)) {
                    "India Popular Podcasts"
                } else {
                    "${lang.name} Podcasts"
                }
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        withTimeoutOrNull(TIMEOUT_MS) {
                            YouTube.search(query, YouTube.SearchFilter.FILTER_PODCAST).getOrNull()
                        }
                    }
                }
            }

            hubSections = cachedHub ?: podHubJob?.await()?.items.orEmpty().map { sec ->
                sec.title.orEmpty() to sec.items
            }.also { sections ->
                if (sections.isNotEmpty()) {
                    podcastDestinationSnapshot = CachedObject(sections)
                }
            }

            exploreEpisodes = exploreJob.await()?.items
                .orEmpty()
                .flatMap { it.items }
                .filterIsInstance<EpisodeItem>()

            langQueries.forEach { job ->
                job.await()?.let { res ->
                    searchedShows.addAll(res.items.filter { it is PodcastItem || it is EpisodeItem })
                    res.continuation?.takeIf { it.isNotBlank() }?.let { token ->
                        continuations.add(PageContinuation.Search(token))
                    }
                }
            }
        }

        val showsFromHub = hubSections
            .filter { (title, items) ->
                title.contains("show", ignoreCase = true) || items.any { it is PodcastItem }
            }
            .flatMap { it.second }
            .filterIsInstance<PodcastItem>()

        val episodesFromHub = if (includeCategoryEpisodes) {
            hubSections
                .flatMap { it.second }
                .filterIsInstance<EpisodeItem>()
        } else {
            emptyList()
        }

        val combined = (searchedShows + showsFromHub + episodesFromHub + exploreEpisodes)
            .filter { it is PodcastItem || it is EpisodeItem }
            .filterExplicit(hideExplicit)
            .filterVideoSongs(hideVideoSongs)
            .filterYoutubeShorts(hideYoutubeShorts)
            .distinctBy { it.id }

        // Keep shows (PodcastItem) ahead of individual episodes while preserving strict content typing
        val shows = combined.filterIsInstance<PodcastItem>()
        val episodes = combined.filterIsInstance<EpisodeItem>()
        val ordered = (shows + episodes).distinctBy { it.id }

        return PagedResult(
            items = ordered,
            continuations = continuations.distinct(),
        )
    }

    /**
     * Fetches strictly [ArtistItem] Top Artists matching user's preferred Indian languages
     * and India charts. Uses `FEmusic_charts` + artist search + `YouTube.artist(id)` extraction
     * from language browse shelves so all 17 Indian languages resolve genuine artists cleanly.
     */
    suspend fun fetchTopArtists(
        langs: List<MusicLanguage>,
        preferredArtists: List<ArtistItem>,
        includeIndiaChartArtists: Boolean,
        hideExplicit: Boolean,
        limit: Int = 36,
    ): PagedResult<ArtistItem> {
        val semaphore = Semaphore(NETWORK_CONCURRENCY)
        val searchArtists = mutableListOf<ArtistItem>()
        val continuations = mutableListOf<PageContinuation>()
        val browseCandidateIds = mutableListOf<String>()

        coroutineScope {
            val hubJob = if (includeIndiaChartArtists) {
                async(Dispatchers.IO) { fetchIndiaChartsHub().topArtists }
            } else null

            val artistSearchJobs = langs.take(3).map { lang ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        withTimeoutOrNull(TIMEOUT_MS) {
                            YouTube.search("${lang.name} Popular Singers Artists", YouTube.SearchFilter.FILTER_ARTIST).getOrNull()
                        }
                    }
                }
            }

            val browseCategoryJobs = langs.take(2).mapNotNull { lang ->
                val bp = MusicLanguages.BROWSE_PARAMS[lang.code] ?: return@mapNotNull null
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        withTimeoutOrNull(TIMEOUT_MS) {
                            YouTube.browse("FEmusic_moods_and_genres_category", bp).getOrNull()
                        }
                    }
                }
            }

            artistSearchJobs.forEach { job ->
                job.await()?.let { res ->
                    searchArtists.addAll(res.items.filterIsInstance<ArtistItem>())
                    res.continuation?.takeIf { it.isNotBlank() }?.let { token ->
                        continuations.add(PageContinuation.Search(token))
                    }
                }
            }

            browseCategoryJobs.forEach { job ->
                val sections = job.await()?.items.orEmpty()
                searchArtists.addAll(sections.flatMap { it.items }.filterIsInstance<ArtistItem>())
                // Collect most frequent regional artist IDs from language Songs shelves as resilient source
                val idCounts = LinkedHashMap<String, Int>()
                sections.flatMap { it.items }.filterIsInstance<SongItem>().forEach { song ->
                    song.artists.forEach { artist ->
                        val aid = artist.id ?: return@forEach
                        if (aid.startsWith("UC")) {
                            idCounts[aid] = (idCounts[aid] ?: 0) + 1
                        }
                    }
                }
                browseCandidateIds.addAll(
                    idCounts.entries
                        .sortedByDescending { it.value }
                        .take(8)
                        .map { it.key },
                )
            }

            hubJob?.await()?.let { chartArtists ->
                searchArtists.addAll(chartArtists)
            }
        }

        // If artist count for selected regional languages is still small, resolve verified ArtistItems via YouTube.artist()
        val existingIds = (preferredArtists + searchArtists).mapTo(HashSet()) { it.id }
        val resolvedFromIds = if (searchArtists.size < 12 && browseCandidateIds.isNotEmpty()) {
            coroutineScope {
                browseCandidateIds
                    .distinct()
                    .filter { it !in existingIds }
                    .take(10)
                    .map { artistId ->
                        async(Dispatchers.IO) {
                            semaphore.withPermit {
                                withTimeoutOrNull(ARTIST_FETCH_TIMEOUT_MS) {
                                    YouTube.artist(artistId).getOrNull()?.artist
                                }
                            }
                        }
                    }.awaitAll().filterNotNull()
            }
        } else {
            emptyList()
        }

        val seenIds = HashSet<String>()
        val seenNames = HashSet<String>()
        val cleanArtists = (preferredArtists + searchArtists + resolvedFromIds)
            .filterExplicit(hideExplicit)
            .filter { artist ->
                val nameKey = artist.title.trim().lowercase(Locale.ENGLISH)
                seenIds.add(artist.id) &&
                    (nameKey.isEmpty() || seenNames.add(nameKey)) &&
                    !artist.thumbnail.isNullOrBlank()
            }
            .take(limit)

        return PagedResult(
            items = cleanArtists,
            continuations = continuations.distinct(),
        )
    }

    /**
     * Enriches [stations] with live YouTube Music seed track IDs and thumbnails sourced
     * from language browse `Songs` shelves and `FEmusic_home` `'Song mixes'` so Radio
     * cards display real artwork and start live mixes immediately when clicked.
     */
    suspend fun enrichRadioStationsWithArtwork(
        stations: List<RadioStationSpec>,
        activeLangs: List<MusicLanguage>,
    ): List<RadioStationSpec> {
        if (stations.isEmpty()) return emptyList()
        val semaphore = Semaphore(NETWORK_CONCURRENCY)
        val songsByLangCode = ConcurrentHashMap<String, List<SongItem>>()
        val homeMixSongs = mutableListOf<SongItem>()

        coroutineScope {
            val langJobs = activeLangs.take(3).mapNotNull { lang ->
                val bp = MusicLanguages.BROWSE_PARAMS[lang.code] ?: return@mapNotNull null
                async(Dispatchers.IO) {
                    val page = semaphore.withPermit {
                        withTimeoutOrNull(10_000L) {
                            YouTube.browse("FEmusic_moods_and_genres_category", bp).getOrNull()
                        }
                    }
                    val songs = page?.items
                        .orEmpty()
                        .flatMap { it.items }
                        .filterIsInstance<SongItem>()
                        .filter { !it.isEpisode && !it.thumbnail.isNullOrBlank() }
                        .distinctBy { it.id }
                    if (songs.isNotEmpty()) {
                        songsByLangCode[lang.code] = songs
                    }
                }
            }
            val homeJob = async(Dispatchers.IO) {
                semaphore.withPermit {
                    withTimeoutOrNull(10_000L) { YouTube.browse("FEmusic_home", null).getOrNull() }
                }?.items
                    .orEmpty()
                    .flatMap { it.items }
                    .filterIsInstance<SongItem>()
                    .filter { !it.isEpisode && !it.thumbnail.isNullOrBlank() }
            }
            langJobs.forEach { it.join() }
            homeMixSongs.addAll(homeJob.await())
        }

        if (songsByLangCode.isEmpty() && homeMixSongs.isEmpty()) {
            val leadLang = activeLangs.firstOrNull()
            if (leadLang != null) {
                val fallback = withTimeoutOrNull(TIMEOUT_MS) {
                    YouTube.search("${leadLang.name} Hit Songs", YouTube.SearchFilter.FILTER_SONG).getOrNull()
                }?.items
                    .orEmpty()
                    .filterIsInstance<SongItem>()
                    .filter { !it.isEpisode && !it.thumbnail.isNullOrBlank() }
                if (fallback.isNotEmpty()) {
                    songsByLangCode[leadLang.code] = fallback
                }
            }
        }

        val artistSeedSongs = ConcurrentHashMap<String, SongItem>()
        val artistStations = stations.filter { it.category == RadioCategory.ARTIST }
        if (artistStations.isNotEmpty()) {
            val existingSongs = (homeMixSongs + songsByLangCode.values.flatten()).distinctBy { it.id }
            coroutineScope {
                artistStations.map { station ->
                    val artistName = station.title.removeSuffix(" Radio").trim()
                    val matched = existingSongs.firstOrNull { song ->
                        song.thumbnail.isNotBlank() &&
                            song.artists.any { it.name.contains(artistName, ignoreCase = true) }
                    }
                    if (matched != null) {
                        artistSeedSongs[station.id] = matched
                        null
                    } else {
                        async(Dispatchers.IO) {
                            val searched = semaphore.withPermit {
                                withTimeoutOrNull(5_000L) {
                                    YouTube.search(station.query, YouTube.SearchFilter.FILTER_SONG).getOrNull()
                                }
                            }?.items
                                .orEmpty()
                                .filterIsInstance<SongItem>()
                                .firstOrNull { !it.isEpisode && it.thumbnail.isNotBlank() }
                            if (searched != null) {
                                artistSeedSongs[station.id] = searched
                            }
                        }
                    }
                }.filterNotNull().forEach { it.join() }
            }
        }

        val usedSeedIds = HashSet<String>()
        val usedThumbs = HashSet<String>()

        return stations.mapIndexed { index, station ->
            val pool = station.languageCode?.let { songsByLangCode[it] }.orEmpty()
                .ifEmpty { homeMixSongs }
                .ifEmpty { songsByLangCode.values.flatten() }
            val seed = artistSeedSongs[station.id]
                ?: pool.firstOrNull { song ->
                    val thumb = song.thumbnail.trim()
                    thumb.isNotEmpty() && !usedSeedIds.contains(song.id) && !usedThumbs.contains(thumb)
                }
                ?: pool.getOrNull(index % pool.size.coerceAtLeast(1))

            if (seed != null) {
                usedSeedIds.add(seed.id)
                seed.thumbnail.trim().takeIf { it.isNotEmpty() }?.let(usedThumbs::add)
                station.copy(
                    thumbnailUrl = seed.thumbnail,
                    seedVideoId = seed.id,
                )
            } else {
                station
            }
        }
    }

    /**
     * Resolves a continuous YouTube Music Radio [Queue] (`YouTubeQueue` anchored on `RDAMVM<seedId>`
     * for endless related tracks), falling back cleanly to a verified [ListQueue] when needed.
     */
    suspend fun buildRadioQueue(
        context: Context,
        station: RadioStationSpec,
    ): Queue? {
        val tracks = HomePersonalization.fetchRadioStationTracks(context, station.query)
        val seedSong = tracks.firstOrNull()
        val seedId = seedSong?.id ?: station.seedVideoId

        if (seedId != null) {
            val endpoint = WatchEndpoint(videoId = seedId, playlistId = "RDAMVM$seedId")
            val preload = seedSong?.toMediaMetadata()
            return YouTubeQueue(
                endpoint = endpoint,
                preloadItem = preload,
            )
        }
        if (tracks.isEmpty()) return null
        return ListQueue(
            title = station.title,
            items = tracks.map { it.toMediaItem() },
        )
    }

    private fun cleanRankedSongs(
        songs: List<SongItem>,
        hideExplicit: Boolean,
        hideVideoSongs: Boolean,
        hideYoutubeShorts: Boolean,
        limit: Int = 50,
    ): List<SongItem> =
        songs
            .filter { !it.isEpisode }
            .filterExplicit(hideExplicit)
            .filterVideoSongs(hideVideoSongs)
            .filterYoutubeShorts(hideYoutubeShorts)
            .distinctBy { it.id }
            .take(limit)
            .mapIndexed { idx, song ->
                song.copy(chartPosition = song.chartPosition ?: (idx + 1))
            }
}
