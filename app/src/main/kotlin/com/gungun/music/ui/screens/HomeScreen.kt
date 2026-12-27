/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Surface
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gungun.music.LocalNavController
import androidx.navigation.compose.currentBackStackEntryAsState
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.gungun.innertube.YouTube
import com.gungun.innertube.models.AlbumItem
import com.gungun.innertube.models.ArtistItem
import com.gungun.innertube.models.EpisodeItem
import com.gungun.innertube.models.PlaylistItem
import com.gungun.innertube.models.PodcastItem
import com.gungun.innertube.models.SongItem
import com.gungun.innertube.models.WatchEndpoint
import com.gungun.innertube.models.YTItem
import com.gungun.innertube.utils.completed
import com.gungun.innertube.utils.parseCookieString
import com.gungun.music.LocalDatabase
import com.gungun.music.LocalArtistNameAliases
import com.gungun.music.LocalPlayerAwareWindowInsets
import com.gungun.music.LocalPlayerConnection
import com.gungun.music.R
import com.gungun.music.constants.AutoRadioQueueKey
import com.gungun.music.constants.GridItemSize
import com.gungun.music.constants.GridItemsSizeKey
import com.gungun.music.constants.GridThumbnailHeight
import com.gungun.music.constants.InnerTubeCookieKey
import com.gungun.music.constants.ListItemHeight
import com.gungun.music.constants.LocalProfileNameKey
import com.gungun.music.constants.ListThumbnailSize
import com.gungun.music.constants.RandomizeHomeOrderKey
import com.gungun.music.constants.SmallGridThumbnailHeight
import com.gungun.music.constants.ThumbnailCornerRadius
import com.gungun.music.db.entities.Album
import com.gungun.music.db.entities.Artist
import com.gungun.music.db.entities.LocalItem
import com.gungun.music.db.entities.Playlist
import com.gungun.music.db.entities.PlaylistEntity
import com.gungun.music.db.entities.PlaylistSongMap
import com.gungun.music.db.entities.Song
import com.gungun.music.extensions.toMediaItem
import com.gungun.music.models.toMediaMetadata
import com.gungun.music.models.HomeGenreMoodCard
import com.gungun.music.models.HomePersonalization
import com.gungun.music.models.MusicGenres
import com.gungun.music.models.MusicLanguages
import com.gungun.music.playback.queues.ListQueue
import com.gungun.music.playback.queues.LocalAlbumRadio
import com.gungun.music.playback.queues.YouTubeAlbumRadio
import com.gungun.music.playback.queues.YouTubeQueue
import com.gungun.music.ui.component.AlbumGridItem
import com.gungun.music.ui.component.ArtistGridItem
import com.gungun.music.ui.component.ChipsRow
import com.gungun.music.ui.component.GenreMoodArtworkCard
import com.gungun.music.ui.component.GridItem
import com.gungun.music.ui.component.HideOnScrollFAB
import com.gungun.music.ui.component.HomeGreetingBanner
import com.gungun.music.ui.component.LocalBottomSheetPageState
import com.gungun.music.ui.component.LocalMenuState
import com.gungun.music.ui.component.NavigationTitle
import com.gungun.music.ui.component.RadioStationCard
import com.gungun.music.ui.component.SongGridItem
import com.gungun.music.ui.component.SongListItem
import com.gungun.music.ui.component.SpeedDialGridItem
import com.gungun.music.ui.component.YouTubeGridItem
import com.gungun.music.ui.component.YouTubeListItem
import com.gungun.music.ui.component.shimmer.GridItemPlaceHolder
import com.gungun.music.ui.component.shimmer.ShimmerHost
import com.gungun.music.ui.component.shimmer.TextPlaceholder
import com.gungun.music.ui.menu.AlbumMenu
import com.gungun.music.ui.menu.ArtistMenu
import com.gungun.music.ui.menu.SongMenu
import com.gungun.music.ui.menu.YouTubeAlbumMenu
import com.gungun.music.ui.menu.YouTubeArtistMenu
import com.gungun.music.ui.menu.YouTubePlaylistMenu
import com.gungun.music.ui.menu.YouTubeSongMenu
import com.gungun.music.ui.theme.BrandAccentCrimson
import com.gungun.music.ui.theme.BrandAccentPlum
import com.gungun.music.ui.theme.BrandAccentRose
import com.gungun.music.ui.theme.LocalGungunGlass
import com.gungun.music.ui.theme.LocalIsDarkTheme
import com.gungun.music.ui.theme.TimeOfDayPeriod
import com.gungun.music.ui.utils.SnapLayoutInfoProvider
import com.gungun.music.ui.utils.resize
import com.gungun.music.utils.SearchRoutes
import com.gungun.music.utils.joinByBullet
import com.gungun.music.utils.joinToArtistString
import com.gungun.music.utils.ArtistNameAliases
import com.gungun.music.utils.makeTimeString
import com.gungun.music.utils.rememberEnumPreference
import com.gungun.music.utils.rememberPreference
import com.gungun.music.viewmodels.CommunityPlaylistItem
import com.gungun.music.viewmodels.HomeViewModel
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.min
import kotlin.random.Random

private data class HomeCollectionSectionConfig(
    val items: List<YTItem>,
    val titleRes: Int,
    val keyPrefix: String,
    val viewAllRoute: String,
)

sealed class HomeSection(
    val id: String,
    val baseWeight: Int,
) {
    data object Trending : HomeSection("trending", 120)

    data object NewReleases : HomeSection("new_releases", 118)

    data object TopCharts : HomeSection("top_charts", 116)

    data object TopPlaylists : HomeSection("top_playlists", 114)

    data object Podcasts : HomeSection("podcasts", 112)

    data object TopArtists : HomeSection("top_artists", 110)

    data object Radio : HomeSection("radio", 108)

    data object TopAlbums : HomeSection("top_albums", 106)

    data object RecentlyPlayed : HomeSection("recently_played", 104)

    data object TopGenresAndMoods : HomeSection("top_genres_and_moods", 102)
}

@Composable
fun CommunityPlaylistCard(
    item: CommunityPlaylistItem,
    onClick: () -> Unit,
    onSongClick: (SongItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current
    val scope = rememberCoroutineScope()
    val glass = LocalGungunGlass.current
    val artistNameAliases = LocalArtistNameAliases.current

    val containerColor =
        if (glass.pureBlack) {
            Color(0xFF121216)
        } else {
            glass.cardElevatedColor
        }

    val dbPlaylist by database.playlistByBrowseId(item.playlist.id).collectAsStateWithLifecycle(initialValue = null)
    val isBookmarked = dbPlaylist?.playlist?.bookmarkedAt != null

    Card(
        modifier =
            modifier
                .width(320.dp)
                .height(420.dp),
        colors =
            CardDefaults.cardColors(
                containerColor = containerColor,
            ),
        border = BorderStroke(1.dp, glass.glassBorderBrush),
        shape = RoundedCornerShape(28.dp),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // 2x2 Grid of thumbnails
                Box(
                    modifier =
                        Modifier
                            .size(100.dp)
                            .clip(RoundedCornerShape(12.dp)),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(modifier = Modifier.weight(1f)) {
                            AsyncImage(
                                model =
                                    item.songs
                                        .getOrNull(0)
                                        ?.thumbnail
                                        ?.resize(200, 200),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .fillMaxSize(),
                            )
                            AsyncImage(
                                model =
                                    item.songs
                                        .getOrNull(1)
                                        ?.thumbnail
                                        ?.resize(200, 200),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .fillMaxSize(),
                            )
                        }
                        Row(modifier = Modifier.weight(1f)) {
                            AsyncImage(
                                model =
                                    item.songs
                                        .getOrNull(2)
                                        ?.thumbnail
                                        ?.resize(200, 200),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .fillMaxSize(),
                            )
                            AsyncImage(
                                model =
                                    item.songs
                                        .getOrNull(3)
                                        ?.thumbnail
                                        ?.resize(200, 200),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .fillMaxSize(),
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = item.playlist.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text =
                            item.playlist.author?.let {
                                ArtistNameAliases.resolve(artistNameAliases, it.id, it.name)
                            }.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 1,
                    )
                }
            }

            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp),
            ) {
                item.songs.take(3).forEach { song ->
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .combinedClickable(onClick = { onSongClick(song) }),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AsyncImage(
                            model = song.thumbnail.resize(200, 200),
                            contentDescription = null,
                            modifier =
                                Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                            Text(
                                text = song.artists.joinToArtistString(" ${stringResource(R.string.and)} ") {
                                    ArtistNameAliases.resolve(artistNameAliases, it.id, it.name)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            ) {
                IconButton(
                    onClick = {
                        item.playlist.playEndpoint?.let {
                            playerConnection?.playQueue(YouTubeQueue(it))
                        }
                    },
                    modifier =
                        Modifier
                            .size(48.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_widget_play),
                        contentDescription = stringResource(R.string.play_all),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                }

                IconButton(
                    onClick = {
                        item.playlist.radioEndpoint?.let {
                            playerConnection?.playQueue(YouTubeQueue(it))
                        }
                    },
                    modifier =
                        Modifier
                            .size(48.dp)
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f), CircleShape),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.radio),
                        contentDescription = stringResource(R.string.start_radio),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                }

                IconButton(
                    onClick = {
                        scope.launch(Dispatchers.IO) {
                            if (dbPlaylist?.playlist == null) {
                                val playlistEntity =
                                    PlaylistEntity(
                                        name = item.playlist.title,
                                        browseId = item.playlist.id,
                                        thumbnailUrl = item.playlist.thumbnail,
                                        remoteSongCount =
                                            item.playlist.songCountText
                                                ?.split(" ")
                                                ?.firstOrNull()
                                                ?.toIntOrNull(),
                                        playEndpointParams = item.playlist.playEndpoint?.params,
                                        shuffleEndpointParams = item.playlist.shuffleEndpoint?.params,
                                        radioEndpointParams = item.playlist.radioEndpoint?.params,
                                    ).toggleLike()
                                val songMetadata =
                                    item.songs
                                        .ifEmpty {
                                            YouTube
                                                .playlist(item.playlist.id)
                                                .completed()
                                                .getOrNull()
                                                ?.songs
                                                .orEmpty()
                                        }.map { it.toMediaMetadata() }
                                if (songMetadata.isNotEmpty()) {
                                    database.withTransaction {
                                        insert(playlistEntity)
                                        songMetadata.onEach { insert(it) }
                                        val songIds = songMetadata.map { it.id to it.setVideoId }
                                        val createdPlaylist = database.playlistBlocking(playlistEntity.id)
                                        if (createdPlaylist != null) {
                                            addSongsToPlaylist(createdPlaylist, songIds)
                                        }
                                    }
                                }
                            } else {
                                database.transaction {
                                    val currentPlaylist = dbPlaylist!!.playlist
                                    update(currentPlaylist.toggleLike())
                                }
                            }
                        }
                    },
                    modifier =
                        Modifier
                            .size(48.dp)
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f), CircleShape),
                ) {
                    Icon(
                        painter = painterResource(if (isBookmarked) R.drawable.library_add_check else R.drawable.library_add),
                        contentDescription = stringResource(if (isBookmarked) R.string.remove_from_library else R.string.add_to_library),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DailyDiscoverCard(
    dailyDiscover: com.gungun.music.viewmodels.DailyDiscoverItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = LocalNavController.current
    val database = LocalDatabase.current
    val playCount by database.getLifetimePlayCount(dailyDiscover.recommendation.id).collectAsStateWithLifecycle(initialValue = 0)
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val artistNameAliases = LocalArtistNameAliases.current

    val song = dailyDiscover.recommendation as? SongItem
    val playsString = stringResource(R.string.plays)

    Card(
        modifier =
            modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(28.dp))
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (song != null) {
                            menuState.show {
                                YouTubeSongMenu(
                                    song = song,
                                    onDismiss = { menuState.dismiss() },
                                )
                            }
                        }
                    },
                ),
        colors =
            CardDefaults.cardColors(
                containerColor = LocalGungunGlass.current.cardElevatedColor,
            ),
        border = BorderStroke(1.dp, LocalGungunGlass.current.glassBorderBrush),
        shape = RoundedCornerShape(28.dp),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model =
                    ImageRequest
                        .Builder(LocalContext.current)
                        .data(dailyDiscover.recommendation.thumbnail?.resize(1080, 1080))
                        .crossfade(true)
                        .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .fillMaxSize(),
            )

            if (maxWidth > 200.dp) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(
                                brush =
                                    Brush.verticalGradient(
                                        colors =
                                            listOf(
                                                Color.Black.copy(alpha = 0.3f),
                                                Color.Transparent,
                                                Color.Black.copy(alpha = 0.6f),
                                                Color.Black.copy(alpha = 0.9f),
                                            ),
                                    ),
                            ),
                )

                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = dailyDiscover.recommendation.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                        Text(
                            text =
                                buildString {
                                    append(
                                        (dailyDiscover.recommendation as? SongItem)
                                            ?.artists
                                            ?.joinToArtistString(" ${stringResource(R.string.and)} ") {
                                                ArtistNameAliases.resolve(artistNameAliases, it.id, it.name)
                                            }.orEmpty(),
                                    )
                                    if (playCount > 0) {
                                        append(" | $playCount $playsString")
                                    }
                                },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.7f),
                        )
                    }

                    val messages =
                        listOf(
                            R.string.daily_discover_sounds_like,
                            R.string.daily_discover_because_you_listen_to,
                            R.string.daily_discover_similar_to,
                            R.string.daily_discover_based_on,
                            R.string.daily_discover_for_fans_of,
                        )
                    val messageRes =
                        remember(dailyDiscover.seed.id) {
                            messages[kotlin.math.abs(dailyDiscover.seed.id.hashCode()) % messages.size]
                        }

                    Text(
                        text =
                            stringResource(
                                messageRes,
                                "${dailyDiscover.seed.title} • ${dailyDiscover.seed.artists.joinToArtistString(" ${stringResource(R.string.and)} ") {
                                    ArtistNameAliases.resolve(artistNameAliases, it.id, it.name)
                                }}",
                            ),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    snackbarHostState: SnackbarHostState,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    val menuState = LocalMenuState.current
    val bottomSheetPageState = LocalBottomSheetPageState.current
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val haptic = LocalHapticFeedback.current

    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsStateWithLifecycle()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsStateWithLifecycle()

    val homePage by viewModel.homePage.collectAsStateWithLifecycle()

    val selectedChip by viewModel.selectedChip.collectAsStateWithLifecycle()
    val chipLanguageSections by viewModel.chipLanguageSections.collectAsStateWithLifecycle()
    val selectedMusicLanguages by viewModel.selectedMusicLanguages.collectAsStateWithLifecycle()
    val selectedMusicGenres by viewModel.selectedMusicGenres.collectAsStateWithLifecycle()
    val trendingSongs by viewModel.trendingSongs.collectAsStateWithLifecycle()
    val newReleaseSongs by viewModel.newReleaseSongs.collectAsStateWithLifecycle()
    val topChartCollections by viewModel.topChartCollections.collectAsStateWithLifecycle()
    val topPlaylists by viewModel.topPlaylists.collectAsStateWithLifecycle()
    val homePodcastShows by viewModel.homePodcastShows.collectAsStateWithLifecycle()
    val homeTopArtists by viewModel.homeTopArtists.collectAsStateWithLifecycle()
    val homeRadioStations by viewModel.homeRadioStations.collectAsStateWithLifecycle()
    val homeTopAlbums by viewModel.homeTopAlbums.collectAsStateWithLifecycle()
    val homeGenreMoodCards by viewModel.homeGenreMoodCards.collectAsStateWithLifecycle()
    var startingRadioStationId by remember { mutableStateOf<String?>(null) }
    val isLanguageFeedLoading by viewModel.isLanguageFeedLoading.collectAsStateWithLifecycle()
    val languageFeedFailed by viewModel.languageFeedFailed.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val isChipLoading by viewModel.isChipLoading.collectAsStateWithLifecycle()
    val homeLoadFailed by viewModel.homeLoadFailed.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

    // Official podcast API data
    val savedPodcastShows by viewModel.savedPodcastShows.collectAsStateWithLifecycle()
    val episodesForLater by viewModel.episodesForLater.collectAsStateWithLifecycle()
    val trendingPodcasts by viewModel.trendingPodcasts.collectAsStateWithLifecycle()

    val isLoading: Boolean by viewModel.isLoading.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val pullRefreshState = rememberPullToRefreshState()

    val accountName by viewModel.accountName.collectAsStateWithLifecycle()
    val (localProfileName) = rememberPreference(LocalProfileNameKey, "")
    val innerTubeCookie by rememberPreference(InnerTubeCookieKey, "")
    val autoRadioQueue by rememberPreference(AutoRadioQueueKey, defaultValue = true)

    LaunchedEffect(Unit) {
        viewModel.loadHomeData()
        viewModel.refreshTrendingIfStale()
    }

    val isLoggedIn =
        remember(innerTubeCookie) {
            "SAPISID" in parseCookieString(innerTubeCookie)
        }

    // Extract unique podcasts from episodes for "Podcast Channels" row
    // Cache the podcasts to prevent them from disappearing during refresh
    var cachedPodcasts by remember { mutableStateOf<List<PodcastItem>>(emptyList()) }

    val featuredPodcasts =
        remember(homePage, selectedChip) {
            if (selectedChip == null) {
                cachedPodcasts = emptyList()
                emptyList()
            } else {
                val newPodcasts =
                    homePage
                        ?.sections
                        ?.flatMap { it.items }
                        ?.filterIsInstance<EpisodeItem>()
                        ?.mapNotNull { episode ->
                            episode.podcast?.let { podcast ->
                                PodcastItem(
                                    id = podcast.id,
                                    title = podcast.name,
                                    author = episode.author,
                                    episodeCountText = null,
                                    thumbnail = episode.thumbnail,
                                    playEndpoint = null,
                                    shuffleEndpoint = null,
                                )
                            }
                        }?.distinctBy { it.id }
                        ?.shuffled()
                        ?.take(10)
                        ?: emptyList()

                // Only update cache if we got valid data; keep old data during refresh
                if (newPodcasts.isNotEmpty()) {
                    cachedPodcasts = newPodcasts
                }
                cachedPodcasts
            }
        }

    val scope = rememberCoroutineScope()

    val lazylistState = rememberLazyListState()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val scrollToTop =
        backStackEntry?.savedStateHandle?.getStateFlow("scrollToTop", false)?.collectAsStateWithLifecycle()

    LaunchedEffect(scrollToTop?.value) {
        if (scrollToTop?.value == true) {
            lazylistState.animateScrollToItem(0)
            backStackEntry?.savedStateHandle?.set("scrollToTop", false)
        }
    }

    if (selectedChip != null) {
        BackHandler {
            // if a chip is selected, go back to the normal homepage first
            viewModel.toggleChip(selectedChip)
        }
    }

    val localGridItem: @Composable (LocalItem) -> Unit = {
        when (it) {
            is Song -> {
                SongGridItem(
                    song = it,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = {
                                    if (it.id == mediaMetadata?.id) {
                                        playerConnection.togglePlayPause()
                                    } else {
                                        playerConnection.playQueue(
                                            if (autoRadioQueue) {
                                                YouTubeQueue.radio(it.toMediaMetadata())
                                            } else {
                                                ListQueue(
                                                    title = it.title,
                                                    items = listOf(it.toMediaItem())
                                                )
                                            }
                                        )
                                    }
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(
                                        HapticFeedbackType.LongPress,
                                    )
                                    menuState.show {
                                        SongMenu(
                                            originalSong = it,
                                            onDismiss = menuState::dismiss,
                                        )
                                    }
                                },
                            ),
                    isActive = it.id == mediaMetadata?.id,
                    isPlaying = isPlaying,
                )
            }

            is Album -> {
                AlbumGridItem(
                    album = it,
                    isActive = it.id == mediaMetadata?.album?.id,
                    isPlaying = isPlaying,
                    coroutineScope = scope,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = {
                                    navController.navigate("album/${it.id}")
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    menuState.show {
                                        AlbumMenu(
                                            originalAlbum = it,
                                            onDismiss = menuState::dismiss,
                                        )
                                    }
                                },
                            ),
                )
            }

            is Artist -> {
                ArtistGridItem(
                    artist = it,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = {
                                    navController.navigate("artist/${it.id}")
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(
                                        HapticFeedbackType.LongPress,
                                    )
                                    menuState.show {
                                        ArtistMenu(
                                            originalArtist = it,
                                            coroutineScope = scope,
                                            onDismiss = menuState::dismiss,
                                        )
                                    }
                                },
                            ),
                )
            }

            is Playlist -> {}
        }
    }

    val ytGridItem: @Composable (YTItem) -> Unit = { item ->
        YouTubeGridItem(
            item = item,
            isActive = item.id in listOf(mediaMetadata?.album?.id, mediaMetadata?.id),
            isPlaying = isPlaying,
            coroutineScope = scope,
            thumbnailRatio = 1f,
            modifier =
                Modifier
                    .combinedClickable(
                        onClick = {
                            when (item) {
                                is SongItem -> {
                                    playerConnection.playQueue(
                                        if (autoRadioQueue) {
                                            YouTubeQueue(
                                                item.endpoint ?: WatchEndpoint(
                                                    videoId = item.id,
                                                ),
                                                item.toMediaMetadata(),
                                            )
                                        } else {
                                            ListQueue(
                                                title = item.title,
                                                items = listOf(item.toMediaItem())
                                            )
                                        }
                                    )
                                }

                                is AlbumItem -> {
                                    navController.navigate("album/${item.id}")
                                }

                                is ArtistItem -> {
                                    navController.navigate("artist/${item.id}")
                                }

                                is PlaylistItem -> {
                                    navController.navigate("online_playlist/${item.id}")
                                }

                                is PodcastItem -> {
                                    navController.navigate("online_podcast/${item.id}")
                                }

                                is EpisodeItem -> {
                                    playerConnection.playQueue(
                                        ListQueue(
                                            title = item.title,
                                            items = listOf(item.toMediaMetadata().toMediaItem()),
                                        ),
                                    )
                                }
                            }
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuState.show {
                                when (item) {
                                    is SongItem -> {
                                        YouTubeSongMenu(
                                            song = item,
                                            onDismiss = menuState::dismiss,
                                        )
                                    }

                                    is AlbumItem -> {
                                        YouTubeAlbumMenu(
                                            albumItem = item,
                                            onDismiss = menuState::dismiss,
                                        )
                                    }

                                    is ArtistItem -> {
                                        YouTubeArtistMenu(
                                            artist = item,
                                            onDismiss = menuState::dismiss,
                                        )
                                    }

                                    is PlaylistItem -> {
                                        YouTubePlaylistMenu(
                                            playlist = item,
                                            coroutineScope = scope,
                                            onDismiss = menuState::dismiss,
                                        )
                                    }

                                    is PodcastItem -> {
                                        YouTubePlaylistMenu(
                                            playlist = item.asPlaylistItem(),
                                            coroutineScope = scope,
                                            onDismiss = menuState::dismiss,
                                        )
                                    }

                                    is EpisodeItem -> {
                                        YouTubeSongMenu(
                                            song = item.asSongItem(),
                                            onDismiss = menuState::dismiss,
                                        )
                                    }
                                }
                            }
                        },
                    ),
        )
    }

    val homeSections =
        remember(
            selectedChip,
            trendingSongs,
            newReleaseSongs,
            topChartCollections,
            topPlaylists,
            homePodcastShows,
            homeTopArtists,
            homeRadioStations,
            homeTopAlbums,
            recentlyPlayed,
            homeGenreMoodCards,
        ) {
            val list = mutableListOf<HomeSection>()
            if (selectedChip == null) {
                if (trendingSongs.isNotEmpty()) list.add(HomeSection.Trending)
                if (newReleaseSongs.isNotEmpty()) list.add(HomeSection.NewReleases)
                if (topChartCollections.isNotEmpty()) list.add(HomeSection.TopCharts)
                if (topPlaylists.isNotEmpty()) list.add(HomeSection.TopPlaylists)
                if (homePodcastShows.isNotEmpty()) list.add(HomeSection.Podcasts)
                if (homeTopArtists.isNotEmpty()) list.add(HomeSection.TopArtists)
                if (homeRadioStations.isNotEmpty()) list.add(HomeSection.Radio)
                if (homeTopAlbums.isNotEmpty()) list.add(HomeSection.TopAlbums)
                if (recentlyPlayed.isNotEmpty()) list.add(HomeSection.RecentlyPlayed)
                if (homeGenreMoodCards.isNotEmpty()) list.add(HomeSection.TopGenresAndMoods)
            }
            list.sortedByDescending { it.baseWeight }
        }

    PullToRefreshBox(
        state = pullRefreshState,
        isRefreshing = isRefreshing,
        onRefresh = viewModel::refresh,
        indicator = {
            Indicator(
                isRefreshing = isRefreshing,
                state = pullRefreshState,
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(LocalPlayerAwareWindowInsets.current.asPaddingValues()),
            )
        },
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopStart,
        ) {
            LazyColumn(
                state = lazylistState,
                contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
            ) {
                // Personalized greeting hero & quick access hub
                item(key = "greeting_hero") {
                    val glass = LocalGungunGlass.current
                    val greetingRes = when (glass.timePeriod) {
                        TimeOfDayPeriod.MORNING -> R.string.greeting_morning
                        TimeOfDayPeriod.AFTERNOON -> R.string.greeting_afternoon
                        TimeOfDayPeriod.EVENING -> R.string.greeting_evening
                        TimeOfDayPeriod.NIGHT -> R.string.greeting_night
                    }
                    val firstName = remember(localProfileName, isLoggedIn, accountName) {
                        val effectiveName =
                            localProfileName.trim().ifBlank {
                                if (isLoggedIn && !accountName.equals("Guest", ignoreCase = true)) {
                                    accountName.trim()
                                } else {
                                    ""
                                }
                            }
                        effectiveName.takeIf { it.isNotBlank() }?.substringBefore(" ")
                    }
                    val greetingText = if (firstName != null) {
                        stringResource(R.string.greeting_with_name, stringResource(greetingRes), firstName)
                    } else {
                        stringResource(greetingRes)
                    }

                    HomeGreetingBanner(
                        greetingText = greetingText,
                        modifier = Modifier
                            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
                            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 6.dp),
                    )
                }

                // Always-visible YouTube Music mood/activity filter chips with an "All" reset chip
                val availableChips = homePage?.chips.orEmpty()
                if (availableChips.isNotEmpty()) {
                    item(key = "mood_chips_row") {
                        val glass = LocalGungunGlass.current
                        val allLabel = stringResource(R.string.mood_all)
                        val chipItems = remember(availableChips, allLabel) {
                            listOf(null to allLabel) + availableChips.map { it to it.title }
                        }
                        Column(modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)) {
                            ChipsRow(
                                chips = chipItems,
                                currentValue = selectedChip,
                                onValueUpdate = { chip ->
                                    if (chip == null) {
                                        selectedChip?.let { viewModel.toggleChip(it) }
                                    } else {
                                        viewModel.toggleChip(chip)
                                    }
                                },
                                containerColor = glass.pillSurfaceColor,
                            )
                            AnimatedVisibility(visible = isChipLoading) {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp)
                                        .clip(CircleShape),
                                )
                            }
                        }
                    }
                }

                if (isLoading && homePage?.chips.isNullOrEmpty()) {
                    item(key = "chips_shimmer") {
                        ShimmerHost(showGradient = false) {
                            LazyRow(
                                contentPadding =
                                    WindowInsets.systemBars
                                        .only(WindowInsetsSides.Horizontal)
                                        .asPaddingValues(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            ) {
                                items(5) {
                                    TextPlaceholder(
                                        height = 32.dp,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.width(76.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Feedback while language-specific music feeds load or if they fail completely
                if (selectedChip == null && selectedMusicLanguages.isNotEmpty() &&
                    trendingSongs.isEmpty() && newReleaseSongs.isEmpty()
                ) {
                    val selectedNames =
                        selectedMusicLanguages
                            .mapNotNull { code -> com.gungun.music.models.MusicLanguages.getByCode(code)?.name }
                            .joinToString(", ")
                    if (isLanguageFeedLoading) {
                        item(key = "language_feed_loading") {
                            val glass = LocalGungunGlass.current
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = glass.cardElevatedColor,
                                border = BorderStroke(1.dp, glass.glassBorderBrush),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.language_feed_loading_fmt, selectedNames),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    LinearProgressIndicator(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(CircleShape),
                                    )
                                }
                            }
                        }
                    } else if (languageFeedFailed) {
                        item(key = "language_feed_error") {
                            val glass = LocalGungunGlass.current
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = glass.cardElevatedColor,
                                border = BorderStroke(1.dp, glass.glassBorderBrush),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.language_feed_failed_fmt, selectedNames),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Button(onClick = { viewModel.refresh() }) {
                                        Text(stringResource(R.string.retry))
                                    }
                                }
                            }
                        }
                    }
                }

                // Honest offline / load failure state when home feed failed to load
                if (homeLoadFailed && !isLoading && homePage?.sections.isNullOrEmpty()) {
                    item(key = "home_error_banner") {
                        val glass = LocalGungunGlass.current
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = glass.cardElevatedColor,
                            border = BorderStroke(1.dp, glass.glassBorderBrush),
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        painter = painterResource(if (!isOnline) R.drawable.offline else R.drawable.info),
                                        contentDescription = null,
                                        tint = BrandAccentRose,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Text(
                                        text = stringResource(if (!isOnline) R.string.home_offline_title else R.string.failed_to_load),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.home_offline_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Button(
                                        onClick = { viewModel.refresh() },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                        ),
                                    ) {
                                        Text(stringResource(R.string.retry))
                                    }
                                    OutlinedButton(
                                        onClick = { navController.navigate(Screens.Library.route) },
                                    ) {
                                        Text(stringResource(R.string.open_library))
                                    }
                                }
                            }
                        }
                    }
                }

                // Show language-matched shelves FIRST when a non-Podcast mood chip is selected
                if (selectedChip != null && selectedChip?.title?.contains("Podcast", ignoreCase = true) != true) {
                    chipLanguageSections.forEachIndexed { idx, sectionData ->
                        item(key = "chip_lang_section_${idx}_${sectionData.label}_${sectionData.title}") {
                            val sectionSongs = remember(sectionData.items) {
                                sectionData.items.filterIsInstance<SongItem>().distinctBy { it.id }
                            }
                            NavigationTitle(
                                title = sectionData.title,
                                label = sectionData.label,
                                onPlayAllClick = {
                                    if (sectionSongs.isNotEmpty()) {
                                        playerConnection.playQueue(
                                            ListQueue(
                                                title = "${sectionData.label.orEmpty()} ${sectionData.title}".trim(),
                                                items = sectionSongs.map { it.toMediaItem() },
                                            ),
                                        )
                                    }
                                },
                                onViewAllClick = {
                                    val query = "${sectionData.label.orEmpty()} ${sectionData.title} Songs".trim()
                                    navController.navigate(SearchRoutes.resultRoute(query))
                                },
                            )
                            LazyRow(
                                contentPadding =
                                    WindowInsets.systemBars
                                        .only(WindowInsetsSides.Horizontal)
                                        .asPaddingValues(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                items(sectionData.items.distinctBy { it.id }, key = { "chip_lang_${idx}_${it.id}" }) { item ->
                                    if (item is SongItem && sectionSongs.size > 1) {
                                        YouTubeGridItem(
                                            item = item,
                                            isActive = item.id == mediaMetadata?.id,
                                            isPlaying = isPlaying,
                                            coroutineScope = scope,
                                            thumbnailRatio = 1f,
                                            modifier =
                                                Modifier.combinedClickable(
                                                    onClick = {
                                                        if (item.id == mediaMetadata?.id) {
                                                            playerConnection.togglePlayPause()
                                                        } else {
                                                            val startIndex =
                                                                sectionSongs
                                                                    .indexOfFirst { it.id == item.id }
                                                                    .coerceAtLeast(0)
                                                            playerConnection.playQueue(
                                                                ListQueue(
                                                                    title = "${sectionData.label.orEmpty()} ${sectionData.title}".trim(),
                                                                    items = sectionSongs.map { it.toMediaItem() },
                                                                    startIndex = startIndex,
                                                                ),
                                                            )
                                                        }
                                                    },
                                                    onLongClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        menuState.show {
                                                            YouTubeSongMenu(
                                                                song = item,
                                                                onDismiss = menuState::dismiss,
                                                            )
                                                        }
                                                    },
                                                ),
                                        )
                                    } else {
                                        ytGridItem(item)
                                    }
                                }
                            }
                        }
                    }
                }

                // Show podcast sections FIRST when podcast chip is selected (fixed at top)
                if (selectedChip?.title?.contains("Podcast", ignoreCase = true) == true) {
                    // Show "Your Shows" section from official API
                    if (savedPodcastShows.isNotEmpty()) {
                        item(key = "00_your_shows_title") {
                            NavigationTitle(
                                title = stringResource(R.string.your_shows),
                                onClick = {
                                    navController.navigate("youtube_browse/FEmusic_library_non_music_audio_list")
                                },
                            )
                        }

                        item(key = "00_your_shows_list") {
                            LazyRow(
                                contentPadding =
                                    WindowInsets.systemBars
                                        .only(WindowInsetsSides.Horizontal)
                                        .asPaddingValues(),
                            ) {
                                items(savedPodcastShows.distinctBy { it.id }, key = { "home_saved_podcast_${it.id}" }) { podcast ->
                                    ytGridItem(podcast)
                                }
                            }
                        }
                    }

                    // Show "Episodes for Later" section from official API
                    if (episodesForLater.isNotEmpty()) {
                        item(key = "00_episodes_for_later_title") {
                            NavigationTitle(
                                title = stringResource(R.string.episodes_for_later),
                                onClick = {
                                    navController.navigate("online_playlist/SE")
                                },
                            )
                        }

                        item(key = "00_episodes_for_later_list") {
                            LazyRow(
                                contentPadding =
                                    WindowInsets.systemBars
                                        .only(WindowInsetsSides.Horizontal)
                                        .asPaddingValues(),
                            ) {
                                items(episodesForLater.distinctBy { it.id }, key = { "home_episode_later_${it.id}" }) { episode ->
                                    ytGridItem(episode)
                                }
                            }
                        }
                    }

                    // Show public Trending Podcasts when signed-out / no saved shows exist
                    if (trendingPodcasts.isNotEmpty() && savedPodcastShows.isEmpty()) {
                        item(key = "00_trending_podcasts_title") {
                            NavigationTitle(
                                title = stringResource(R.string.trending_podcasts),
                                onViewAllClick = { navController.navigate("discover/podcasts") },
                            )
                        }

                        item(key = "00_trending_podcasts_list") {
                            LazyRow(
                                contentPadding =
                                    WindowInsets.systemBars
                                        .only(WindowInsetsSides.Horizontal)
                                        .asPaddingValues(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                items(trendingPodcasts.distinctBy { it.id }, key = { "home_trending_podcast_${it.id}" }) { podcast ->
                                    ytGridItem(podcast)
                                }
                            }
                        }
                    }

                    // Show Podcast Channels row if we have any (extracted from episodes)
                    // Only show if "Your Shows" from official API is empty (to avoid duplicates)
                    if (featuredPodcasts.isNotEmpty() && savedPodcastShows.isEmpty()) {
                        item(key = "0_podcast_channels_title") {
                            NavigationTitle(
                                title = stringResource(R.string.podcast_channels),
                            )
                        }

                        item(key = "0_podcast_channels_list") {
                            LazyRow(
                                contentPadding =
                                    WindowInsets.systemBars
                                        .only(WindowInsetsSides.Horizontal)
                                        .asPaddingValues(),
                            ) {
                                items(featuredPodcasts.distinctBy { it.id }, key = { "home_featured_podcast_${it.id}" }) { podcast ->
                                    ytGridItem(podcast)
                                }
                            }
                        }
                    }

                    // Render the regular sections from the chip (episodes grouped by category)
                    // Use key prefix "1_" to ensure episodes sort after channels "0_"
                    // Skip sections that duplicate official API sections (Your Shows, Episodes for Later)
                    homePage?.sections.orEmpty().forEachIndexed { index, sectionData ->
                        // Skip if this section duplicates an official API section
                        val skipTitles = listOf("your shows", "episodes for later", "podcast channels", "new episodes")
                        if (sectionData.title.lowercase().let { title -> skipTitles.any { title.contains(it) } }) {
                            return@forEachIndexed
                        }
                        if (sectionData.items.isNotEmpty()) {
                            item(key = "1_chip_section_title_$index") {
                                NavigationTitle(
                                    title = sectionData.title,
                                    label = sectionData.label,
                                    thumbnail =
                                        sectionData.thumbnail?.let { thumbnailUrl ->
                                            {
                                                val shape =
                                                    if (sectionData.endpoint?.isArtistEndpoint == true) {
                                                        CircleShape
                                                    } else {
                                                        RoundedCornerShape(
                                                            ThumbnailCornerRadius,
                                                        )
                                                    }
                                                AsyncImage(
                                                    model = thumbnailUrl,
                                                    contentDescription = null,
                                                    modifier =
                                                        Modifier
                                                            .size(ListThumbnailSize)
                                                            .clip(shape),
                                                )
                                            }
                                        },
                                    onClick =
                                        sectionData.endpoint?.let { endpoint ->
                                            {
                                                when {
                                                    endpoint.browseId == "FEmusic_moods_and_genres" -> {
                                                        navController.navigate("mood_and_genres")
                                                    }

                                                    endpoint.params != null -> {
                                                        navController.navigate(
                                                            "youtube_browse/${endpoint.browseId}?params=${endpoint.params}",
                                                        )
                                                    }

                                                    else -> {
                                                        navController.navigate("browse/${endpoint.browseId}")
                                                    }
                                                }
                                            }
                                        },
                                )
                            }

                            item(key = "1_chip_section_list_$index") {
                                LazyRow(
                                    contentPadding =
                                        WindowInsets.systemBars
                                            .only(WindowInsetsSides.Horizontal)
                                            .asPaddingValues(),
                                ) {
                                    items(sectionData.items.distinctBy { it.id }, key = { "home_chip_section_${it.id}" }) { item ->
                                        ytGridItem(item)
                                    }
                                }
                            }
                        }
                    }
                }

                homeSections.forEach { section ->
                    when (section) {

                        HomeSection.Trending,
                        HomeSection.NewReleases,
                        -> {
                            val isTrending = section == HomeSection.Trending
                            val songs = (if (isTrending) trendingSongs else newReleaseSongs).distinctBy { it.id }
                            if (songs.isNotEmpty()) {
                                val titleRes = if (isTrending) R.string.trending_now else R.string.new_releases
                                val keyPrefix = if (isTrending) "home_trending" else "home_new_release"
                                val viewAllRoute = if (isTrending) "trending_now" else "new_release"
                                item(key = "${keyPrefix}_title") {
                                    val sectionTitle = stringResource(titleRes)
                                    NavigationTitle(
                                        title = sectionTitle,
                                        onPlayAllClick = {
                                            playerConnection.playQueue(
                                                ListQueue(
                                                    title = sectionTitle,
                                                    items = songs.map { it.toMediaItem() },
                                                ),
                                            )
                                        },
                                        onViewAllClick = { navController.navigate(viewAllRoute) },
                                    )
                                }
                                item(key = "${keyPrefix}_list") {
                                    val sectionTitle = stringResource(titleRes)
                                    LazyRow(
                                        contentPadding =
                                            WindowInsets.systemBars
                                                .only(WindowInsetsSides.Horizontal)
                                                .asPaddingValues(),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        items(songs, key = { "${keyPrefix}_${it.id}" }) { song ->
                                            YouTubeGridItem(
                                                item = song,
                                                isActive = song.id == mediaMetadata?.id,
                                                isPlaying = isPlaying,
                                                coroutineScope = scope,
                                                thumbnailRatio = 1f,
                                                modifier =
                                                    Modifier.combinedClickable(
                                                        onClick = {
                                                            if (song.id == mediaMetadata?.id) {
                                                                playerConnection.togglePlayPause()
                                                            } else {
                                                                val startIndex =
                                                                    songs
                                                                        .indexOfFirst { it.id == song.id }
                                                                        .coerceAtLeast(0)
                                                                playerConnection.playQueue(
                                                                    ListQueue(
                                                                        title = sectionTitle,
                                                                        items = songs.map { it.toMediaItem() },
                                                                        startIndex = startIndex,
                                                                    ),
                                                                )
                                                            }
                                                        },
                                                        onLongClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            menuState.show {
                                                                YouTubeSongMenu(
                                                                    song = song,
                                                                    onDismiss = menuState::dismiss,
                                                                )
                                                            }
                                                        },
                                                    ),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HomeSection.TopCharts,
                        HomeSection.TopPlaylists,
                        HomeSection.Podcasts,
                        HomeSection.TopArtists,
                        HomeSection.TopAlbums,
                        -> {
                            val config =
                                when (section) {
                                    HomeSection.TopCharts ->
                                        HomeCollectionSectionConfig(topChartCollections, R.string.top_charts, "home_top_chart", "charts_screen")
                                    HomeSection.TopPlaylists ->
                                        HomeCollectionSectionConfig(topPlaylists, R.string.top_playlists, "home_top_playlist", "discover/top_playlists")
                                    HomeSection.Podcasts ->
                                        HomeCollectionSectionConfig(homePodcastShows, R.string.trending_podcasts, "home_podcast", "discover/podcasts")
                                    HomeSection.TopArtists ->
                                        HomeCollectionSectionConfig(homeTopArtists, R.string.top_artists, "home_top_artist", "discover/top_artists")
                                    else ->
                                        HomeCollectionSectionConfig(homeTopAlbums, R.string.top_albums, "home_top_album", "discover/top_albums")
                                }
                            val distinctItems = config.items.distinctBy { it.id }
                            if (distinctItems.isNotEmpty()) {
                                item(key = "${config.keyPrefix}_title") {
                                    NavigationTitle(
                                        title = stringResource(config.titleRes),
                                        onViewAllClick = { navController.navigate(config.viewAllRoute) },
                                    )
                                }
                                item(key = "${config.keyPrefix}_list") {
                                    LazyRow(
                                        contentPadding =
                                            WindowInsets.systemBars
                                                .only(WindowInsetsSides.Horizontal)
                                                .asPaddingValues(),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        items(distinctItems, key = { "${config.keyPrefix}_${it.id}" }) { item ->
                                            ytGridItem(item)
                                        }
                                    }
                                }
                            }
                        }

                        HomeSection.Radio -> {
                            val stations = homeRadioStations.distinctBy { it.id }
                            if (stations.isNotEmpty()) {
                                item(key = "home_radio_title") {
                                    NavigationTitle(
                                        title = stringResource(R.string.radio_label),
                                        onViewAllClick = { navController.navigate("discover/radio_stations") },
                                    )
                                }
                                item(key = "home_radio_list") {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        items(stations, key = { "home_radio_${it.id}" }) { station ->
                                            RadioStationCard(
                                                station = station,
                                                isStarting = startingRadioStationId == station.id,
                                                onClick = {
                                                    if (startingRadioStationId != null) return@RadioStationCard
                                                    startingRadioStationId = station.id
                                                    Toast.makeText(
                                                        context,
                                                        context.getString(R.string.radio_starting, station.title),
                                                        Toast.LENGTH_SHORT,
                                                    ).show()
                                                    scope.launch {
                                                        val queue = viewModel.loadRadioQueue(station)
                                                        startingRadioStationId = null
                                                        if (queue != null) {
                                                            playerConnection.playQueue(queue)
                                                        } else {
                                                            Toast.makeText(
                                                                context,
                                                                context.getString(R.string.failed_to_load),
                                                                Toast.LENGTH_SHORT,
                                                            ).show()
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.width(124.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HomeSection.RecentlyPlayed -> {
                            recentlyPlayed.takeIf { it.isNotEmpty() }?.let { recentSongs ->
                                item(key = "recently_played_title") {
                                    val recentTitle = stringResource(R.string.recently_played)
                                    NavigationTitle(
                                        title = recentTitle,
                                        onClick = { navController.navigate("history") },
                                        onViewAllClick = { navController.navigate("history") },
                                        onPlayAllClick = {
                                            playerConnection.playQueue(
                                                ListQueue(
                                                    title = recentTitle,
                                                    items = recentSongs.map { it.toMediaItem() },
                                                ),
                                            )
                                        },
                                    )
                                }

                                item(key = "recently_played_list") {
                                    LazyRow(
                                        contentPadding =
                                            WindowInsets.systemBars
                                                .only(WindowInsetsSides.Horizontal)
                                                .asPaddingValues(),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        items(
                                            items = recentSongs.distinctBy { it.id },
                                            key = { "home_recent_${it.id}" },
                                        ) { song ->
                                            localGridItem(song)
                                        }
                                    }
                                }
                            }
                        }

                        HomeSection.TopGenresAndMoods -> {
                            val cards = homeGenreMoodCards.distinctBy { it.id }
                            if (cards.isNotEmpty()) {
                                item(key = "top_genres_moods_title") {
                                    NavigationTitle(
                                        title = stringResource(R.string.top_genres_and_moods),
                                        onViewAllClick = { navController.navigate("mood_and_genres") },
                                    )
                                }

                                item(key = "top_genres_moods_list") {
                                    LazyRow(
                                        contentPadding =
                                            WindowInsets.systemBars
                                                .only(WindowInsetsSides.Horizontal)
                                                .asPaddingValues(),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        items(
                                            items = cards,
                                            key = { it.id },
                                        ) { card ->
                                            GenreMoodArtworkCard(
                                                card = card,
                                                onClick = {
                                                    navController.navigate(
                                                        HomePersonalization.buildYouTubeBrowseRoute(
                                                            browseId = card.browseEndpoint?.browseId,
                                                            params = card.browseEndpoint?.params,
                                                            title = card.title,
                                                            query = card.queryKeyword,
                                                        ),
                                                    )
                                                },
                                                onLongClick = card.playlist?.let { playlistItem ->
                                                    {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        menuState.show {
                                                            YouTubePlaylistMenu(
                                                                playlist = playlistItem,
                                                                coroutineScope = scope,
                                                                onDismiss = menuState::dismiss,
                                                            )
                                                        }
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Only show shimmer during initial loading, not for pagination
                if (isLoading && homeSections.isEmpty()) {
                    item(key = "loading_shimmer") {
                        ShimmerHost(
                        ) {
                            repeat(2) {
                                TextPlaceholder(
                                    height = 36.dp,
                                    modifier =
                                        Modifier
                                            .padding(12.dp)
                                            .width(250.dp),
                                )
                                LazyRow(
                                    contentPadding =
                                        WindowInsets.systemBars
                                            .only(WindowInsetsSides.Horizontal)
                                            .asPaddingValues(),
                                ) {
                                    items(4) {
                                        GridItemPlaceHolder()
                                    }
                                }
                            }

                            TextPlaceholder(
                                height = 36.dp,
                                modifier =
                                    Modifier
                                        .padding(vertical = 12.dp, horizontal = 12.dp)
                                        .width(250.dp),
                            )
                            LazyRow(
                                contentPadding =
                                    WindowInsets.systemBars
                                        .only(WindowInsetsSides.Horizontal)
                                        .asPaddingValues(),
                            ) {
                                items(4) {
                                    GridItemPlaceHolder()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
