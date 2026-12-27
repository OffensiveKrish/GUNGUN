/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.screens

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton as MaterialIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.ui.graphics.Color
import com.gungun.music.ui.theme.LocalGungunGlass
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.gungun.innertube.models.AlbumItem
import com.gungun.innertube.models.ArtistItem
import com.gungun.innertube.models.EpisodeItem
import com.gungun.innertube.models.PlaylistItem
import com.gungun.innertube.models.PodcastItem
import com.gungun.innertube.models.SongItem
import com.gungun.music.LocalPlayerAwareWindowInsets
import com.gungun.music.LocalPlayerConnection
import com.gungun.music.R
import com.gungun.music.extensions.toMediaItem
import com.gungun.music.models.MusicGenres
import com.gungun.music.models.MusicLanguages
import com.gungun.music.models.toMediaMetadata
import com.gungun.music.playback.queues.ListQueue
import com.gungun.music.ui.component.ChipsRow
import com.gungun.music.ui.component.IconButton
import com.gungun.music.ui.component.LocalMenuState
import com.gungun.music.ui.component.RadioStationCard
import com.gungun.music.ui.component.YouTubeGridItem
import com.gungun.music.ui.component.shimmer.GridItemPlaceHolder
import com.gungun.music.ui.component.shimmer.ShimmerHost
import com.gungun.music.ui.menu.YouTubeAlbumMenu
import com.gungun.music.ui.menu.YouTubeArtistMenu
import com.gungun.music.ui.menu.YouTubePlaylistMenu
import com.gungun.music.ui.menu.YouTubeSongMenu
import com.gungun.music.ui.utils.backToMain
import com.gungun.music.viewmodels.DiscoverCategoryViewModel
import com.gungun.music.viewmodels.DiscoverCategoryViewModel.PodcastFilter
import com.gungun.music.viewmodels.DiscoverCategoryViewModel.RadioFilter
import com.gungun.music.viewmodels.DiscoverCategoryViewModel.SortMode
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import com.gungun.music.ui.theme.gungunAdaptiveTopBar
import com.gungun.music.ui.theme.gungunTopAppBarColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DiscoverCategoryScreen(
    navController: NavController,
    viewModel: DiscoverCategoryViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val playerConnection = LocalPlayerConnection.current

    val items by viewModel.items.collectAsStateWithLifecycle()
    val radioStations by viewModel.radioStations.collectAsStateWithLifecycle()
    val selectedLanguageCode by viewModel.selectedLanguageCode.collectAsStateWithLifecycle()
    val userLanguages by viewModel.userLanguages.collectAsStateWithLifecycle()
    val userGenres by viewModel.userGenres.collectAsStateWithLifecycle()
    val sortMode by viewModel.sortMode.collectAsStateWithLifecycle()
    val podcastFilter by viewModel.podcastFilter.collectAsStateWithLifecycle()
    val radioFilter by viewModel.radioFilter.collectAsStateWithLifecycle()
    val selectedGenreId by viewModel.selectedGenreId.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val isLoadingMore by viewModel.isLoadingMore.collectAsStateWithLifecycle()
    val canLoadMore by viewModel.canLoadMore.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    val isPlaying by playerConnection?.isEffectivelyPlaying?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(false) }
    val mediaMetadata by playerConnection?.mediaMetadata?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(null) }

    var startingStationId by remember { mutableStateOf<String?>(null) }

    val gridState = rememberLazyGridState()
    val pullRefreshState = rememberPullToRefreshState()

    val titleRes = when (viewModel.category) {
        "top_playlists" -> R.string.top_playlists
        "top_artists" -> R.string.top_artists
        "top_albums" -> R.string.top_albums
        "radio_stations" -> R.string.radio_stations
        "podcasts" -> R.string.trending_podcasts
        else -> R.string.discover
    }

    val forYouLabel = stringResource(R.string.for_you)
    val languageChips = remember(userLanguages, forYouLabel) {
        listOf(null to forYouLabel) + MusicLanguages.orderedForUser(userLanguages).map { it.code to it.name }
    }

    val allLabel = stringResource(R.string.all_filter)
    val showsLabel = stringResource(R.string.podcast_shows)
    val episodesLabel = stringResource(R.string.podcast_episodes)
    val recommendedLabel = stringResource(R.string.sort_recommended)
    val azLabel = stringResource(R.string.sort_az)
    val artistRadioLabel = stringResource(R.string.radio_category_artist)
    val regionalRadioLabel = stringResource(R.string.radio_category_regional)
    val moodRadioLabel = stringResource(R.string.radio_category_mood)

    LaunchedEffect(selectedLanguageCode, sortMode, podcastFilter, radioFilter, selectedGenreId) {
        gridState.scrollToItem(0)
    }

    LaunchedEffect(gridState, canLoadMore, isLoadingMore, items.size) {
        if (viewModel.category == "radio_stations") return@LaunchedEffect
        snapshotFlow {
            val info = gridState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible >= (info.totalItemsCount - 4).coerceAtLeast(0)
        }
            .distinctUntilChanged()
            .filter { nearEnd -> nearEnd && canLoadMore && !isLoadingMore && items.isNotEmpty() }
            .collect {
                viewModel.loadMore()
            }
    }

    val glass = LocalGungunGlass.current
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = gungunTopAppBarColors(),
                title = { Text(stringResource(titleRes)) },
                navigationIcon = {
                    IconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.arrow_back),
                            contentDescription = stringResource(R.string.dismiss),
                        )
                    }
                },
                actions = {
                    MaterialIconButton(
                        onClick = { viewModel.load(force = true, isRefresh = true) },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.refresh),
                            contentDescription = stringResource(R.string.refresh),
                        )
                    }
                },
                modifier = Modifier.gungunAdaptiveTopBar(),
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            ChipsRow(
                chips = languageChips,
                currentValue = selectedLanguageCode,
                onValueUpdate = { viewModel.selectLanguage(it) },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )

            // Secondary filter / sorting strip tailored to each section's domain
            when (viewModel.category) {
                "podcasts" -> {
                    ChipsRow(
                        chips = listOf(
                            PodcastFilter.ALL to allLabel,
                            PodcastFilter.SHOWS to showsLabel,
                            PodcastFilter.EPISODES to episodesLabel,
                        ),
                        currentValue = podcastFilter,
                        onValueUpdate = { viewModel.setPodcastFilter(it) },
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    )
                }

                "radio_stations" -> {
                    ChipsRow(
                        chips = listOf(
                            RadioFilter.ALL to allLabel,
                            RadioFilter.REGIONAL to regionalRadioLabel,
                            RadioFilter.GENRE to moodRadioLabel,
                            RadioFilter.ARTIST to artistRadioLabel,
                        ),
                        currentValue = radioFilter,
                        onValueUpdate = { viewModel.setRadioFilter(it) },
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    )
                }

                "top_playlists" -> {
                    val genreChips = remember(userGenres, allLabel, recommendedLabel, azLabel) {
                        val preferred = MusicGenres.orderedForUser(userGenres).take(6)
                        listOf<Pair<String, String>>(
                            "sort_rec" to recommendedLabel,
                            "sort_az" to azLabel,
                        ) + preferred.map { it.id to it.label }
                    }
                    val activeKey = selectedGenreId ?: if (sortMode == SortMode.AZ) "sort_az" else "sort_rec"
                    ChipsRow(
                        chips = genreChips,
                        currentValue = activeKey,
                        onValueUpdate = { key ->
                            when (key) {
                                "sort_rec" -> {
                                    viewModel.setSortMode(SortMode.RECOMMENDED)
                                    viewModel.selectGenreFilter(null)
                                }
                                "sort_az" -> {
                                    viewModel.setSortMode(SortMode.AZ)
                                }
                                else -> viewModel.selectGenreFilter(key)
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    )
                }

                "top_artists", "top_albums" -> {
                    ChipsRow(
                        chips = listOf(
                            SortMode.RECOMMENDED to recommendedLabel,
                            SortMode.AZ to azLabel,
                        ),
                        currentValue = sortMode,
                        onValueUpdate = { viewModel.setSortMode(it) },
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    )
                }
            }

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { viewModel.load(force = true, isRefresh = true) },
                state = pullRefreshState,
                indicator = {
                    Indicator(
                        modifier = Modifier.align(Alignment.TopCenter),
                        isRefreshing = isRefreshing,
                        state = pullRefreshState,
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (viewModel.category == "radio_stations") {
                    if (radioStations.isEmpty() && !isLoading) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.radio),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(56.dp),
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.discover_empty),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 12.dp,
                                bottom = LocalPlayerAwareWindowInsets.current
                                    .only(WindowInsetsSides.Bottom)
                                    .asPaddingValues()
                                    .calculateBottomPadding() + 16.dp,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(radioStations, key = { it.id }) { station ->
                                RadioStationCard(
                                    station = station,
                                    isStarting = startingStationId == station.id,
                                    onClick = {
                                        val pc = playerConnection ?: return@RadioStationCard
                                        if (startingStationId != null) return@RadioStationCard
                                        startingStationId = station.id
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.radio_starting, station.title),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                        scope.launch {
                                            val queue = viewModel.loadStationQueue(station)
                                            startingStationId = null
                                            if (queue != null) {
                                                pc.playQueue(queue)
                                            } else {
                                                Toast.makeText(
                                                    context,
                                                    context.getString(R.string.failed_to_load),
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                } else if (!isLoading && items.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            painter = painterResource(
                                when (viewModel.category) {
                                    "top_artists" -> R.drawable.artist
                                    "podcasts" -> R.drawable.mic
                                    else -> R.drawable.queue_music
                                },
                            ),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(56.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = stringResource(if (error != null) R.string.failed_to_load else R.string.discover_empty),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = { viewModel.load(force = true) }) {
                            Text(stringResource(R.string.retry))
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 12.dp,
                            top = 8.dp,
                            bottom = LocalPlayerAwareWindowInsets.current
                                .only(WindowInsetsSides.Bottom)
                                .asPaddingValues()
                                .calculateBottomPadding() + 16.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (isLoading && items.isEmpty()) {
                            items(8) {
                                ShimmerHost {
                                    GridItemPlaceHolder(fillMaxWidth = true)
                                }
                            }
                        } else {
                            items(
                                items = items.distinctBy { it.id },
                                key = { "discover_${viewModel.category}_${it.id}" },
                            ) { item ->
                                YouTubeGridItem(
                                    item = item,
                                    isActive = item.id == mediaMetadata?.id || item.id == mediaMetadata?.album?.id,
                                    isPlaying = isPlaying,
                                    fillMaxWidth = true,
                                    thumbnailRatio = 1f,
                                    coroutineScope = scope,
                                    modifier = Modifier.combinedClickable(
                                        onClick = {
                                            when (item) {
                                                is PlaylistItem -> navController.navigate("online_playlist/${item.id}")
                                                is ArtistItem -> navController.navigate("artist/${item.id}")
                                                is AlbumItem -> navController.navigate("album/${item.id}")
                                                is PodcastItem -> navController.navigate("online_podcast/${item.id}")
                                                is EpisodeItem -> playerConnection?.playQueue(
                                                    ListQueue(
                                                        title = item.title,
                                                        items = listOf(item.toMediaMetadata().toMediaItem()),
                                                    ),
                                                )
                                                is SongItem -> playerConnection?.playQueue(
                                                    ListQueue(
                                                        title = item.title,
                                                        items = listOf(item.toMediaItem()),
                                                    ),
                                                )
                                            }
                                        },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            menuState.show {
                                                when (item) {
                                                    is PlaylistItem -> YouTubePlaylistMenu(playlist = item, coroutineScope = scope, onDismiss = menuState::dismiss)
                                                    is ArtistItem -> YouTubeArtistMenu(artist = item, onDismiss = menuState::dismiss)
                                                    is AlbumItem -> YouTubeAlbumMenu(albumItem = item, onDismiss = menuState::dismiss)
                                                    is PodcastItem -> YouTubePlaylistMenu(playlist = item.asPlaylistItem(), coroutineScope = scope, onDismiss = menuState::dismiss)
                                                    is EpisodeItem -> YouTubeSongMenu(song = item.asSongItem(), onDismiss = menuState::dismiss)
                                                    is SongItem -> YouTubeSongMenu(song = item, onDismiss = menuState::dismiss)
                                                }
                                            }
                                        },
                                    ),
                                )
                            }

                            if (isLoadingMore || canLoadMore) {
                                item(
                                    key = "discover_footer",
                                    span = { GridItemSpan(2) },
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 16.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (isLoadingMore) {
                                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                        } else {
                                            OutlinedButton(onClick = viewModel::loadMore) {
                                                Text(stringResource(R.string.load_more))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
