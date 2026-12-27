/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.gungun.innertube.models.SongItem
import com.gungun.music.LocalPlayerAwareWindowInsets
import com.gungun.music.LocalPlayerConnection
import com.gungun.music.R
import com.gungun.music.constants.ListItemHeight
import com.gungun.music.extensions.toMediaItem
import com.gungun.music.models.MusicLanguages
import com.gungun.music.playback.queues.ListQueue
import com.gungun.music.ui.component.ChipsRow
import com.gungun.music.ui.component.IconButton
import com.gungun.music.ui.component.LocalMenuState
import com.gungun.music.ui.component.NavigationTitle
import com.gungun.music.ui.component.YouTubeGridItem
import com.gungun.music.ui.component.YouTubeListItem
import com.gungun.music.ui.component.shimmer.GridItemPlaceHolder
import com.gungun.music.ui.component.shimmer.ListItemPlaceHolder
import com.gungun.music.ui.component.shimmer.ShimmerHost
import com.gungun.music.ui.component.shimmer.TextPlaceholder
import com.gungun.music.ui.menu.YouTubePlaylistMenu
import com.gungun.music.ui.menu.YouTubeSongMenu
import com.gungun.music.ui.utils.SnapLayoutInfoProvider
import com.gungun.music.ui.utils.backToMain
import com.gungun.music.viewmodels.ChartsViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import com.gungun.music.ui.theme.gungunAdaptiveTopBar
import com.gungun.music.ui.theme.gungunTopAppBarColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChartsScreen(
    navController: NavController,
    viewModel: ChartsViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsStateWithLifecycle()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsStateWithLifecycle()

    val chartsPage by viewModel.chartsPage.collectAsStateWithLifecycle()
    val chartCollections by viewModel.chartCollections.collectAsStateWithLifecycle()
    val selectedLanguageCode by viewModel.selectedLanguageCode.collectAsStateWithLifecycle()
    val userLanguages by viewModel.userLanguages.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val isLoadingMore by viewModel.isLoadingMore.collectAsStateWithLifecycle()
    val canLoadMore by viewModel.canLoadMore.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    val forYouLabel = stringResource(R.string.for_you)
    val languageChips = remember(userLanguages, forYouLabel) {
        listOf(null to forYouLabel) + MusicLanguages.orderedForUser(userLanguages).map { it.code to it.name }
    }

    val lazyListState = rememberLazyListState()
    val pullRefreshState = rememberPullToRefreshState()
    val coroutineScope = rememberCoroutineScope()

    val songSections = remember(chartsPage) {
        chartsPage?.sections.orEmpty().mapNotNull { section ->
            val sectionSongs = section.items
                .filterIsInstance<SongItem>()
                .filter { !it.isEpisode }
                .distinctBy { it.id }
            if (sectionSongs.isEmpty()) null else section to sectionSongs
        }
    }

    LaunchedEffect(selectedLanguageCode) {
        lazyListState.scrollToItem(0)
    }

    LaunchedEffect(lazyListState, canLoadMore, isLoadingMore, songSections.size) {
        snapshotFlow {
            val layoutInfo = lazyListState.layoutInfo
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible >= (layoutInfo.totalItemsCount - 3).coerceAtLeast(0)
        }
            .distinctUntilChanged()
            .filter { nearEnd -> nearEnd && canLoadMore && !isLoadingMore && songSections.isNotEmpty() }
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
                title = { Text(stringResource(R.string.top_charts)) },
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
                        onClick = { viewModel.loadCharts(force = true, isRefresh = true) },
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

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { viewModel.loadCharts(force = true, isRefresh = true) },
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
                when {
                    isLoading && songSections.isEmpty() && chartCollections.isEmpty() -> {
                        ShimmerHost(
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                TextPlaceholder(
                                    height = 28.dp,
                                    modifier = Modifier
                                        .padding(bottom = 12.dp)
                                        .width(180.dp),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    repeat(2) {
                                        GridItemPlaceHolder()
                                    }
                                }
                                Spacer(Modifier.height(16.dp))
                                TextPlaceholder(
                                    height = 28.dp,
                                    modifier = Modifier
                                        .padding(bottom = 8.dp)
                                        .width(200.dp),
                                )
                                repeat(6) {
                                    ListItemPlaceHolder()
                                }
                            }
                        }
                    }

                    songSections.isEmpty() && chartCollections.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.trending_up),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(56.dp),
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = stringResource(if (error != null) R.string.failed_to_load else R.string.account_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(16.dp))
                            Button(onClick = { viewModel.loadCharts(force = true) }) {
                                Text(stringResource(R.string.retry))
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            state = lazyListState,
                            contentPadding = LocalPlayerAwareWindowInsets.current
                                .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                                .asPaddingValues(),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            if (chartCollections.isNotEmpty()) {
                                item(key = "charts_collections_title") {
                                    NavigationTitle(
                                        title = stringResource(R.string.chart_collections),
                                        showViewAll = false,
                                        modifier = Modifier.animateItem(),
                                    )
                                }
                                item(key = "charts_collections_list") {
                                    LazyRow(
                                        contentPadding = WindowInsets.systemBars
                                            .only(WindowInsetsSides.Horizontal)
                                            .asPaddingValues(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .animateItem(),
                                    ) {
                                        items(
                                            items = chartCollections.distinctBy { it.id },
                                            key = { "chart_collection_${it.id}" },
                                        ) { playlist ->
                                            YouTubeGridItem(
                                                item = playlist,
                                                isActive = playlist.id == mediaMetadata?.album?.id,
                                                isPlaying = isPlaying,
                                                coroutineScope = coroutineScope,
                                                modifier = Modifier.combinedClickable(
                                                    onClick = { navController.navigate("online_playlist/${playlist.id}") },
                                                    onLongClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        menuState.show {
                                                            YouTubePlaylistMenu(
                                                                playlist = playlist,
                                                                coroutineScope = coroutineScope,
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

                            songSections.forEach { (section, sectionSongs) ->
                                item(key = "chart_section_title_${section.title}") {
                                    val sectionTitleText = when (section.title) {
                                        "Trending" -> stringResource(R.string.trending)
                                        else -> section.title.ifEmpty { stringResource(R.string.top_charts) }
                                    }
                                    NavigationTitle(
                                        title = sectionTitleText,
                                        showViewAll = false,
                                        onPlayAllClick = {
                                            playerConnection.playQueue(
                                                ListQueue(
                                                    title = sectionTitleText,
                                                    items = sectionSongs.map { it.toMediaItem() },
                                                ),
                                            )
                                        },
                                        modifier = Modifier.animateItem(),
                                    )
                                }

                                item(key = "chart_section_grid_${section.title}") {
                                    val sectionTitleText = when (section.title) {
                                        "Trending" -> stringResource(R.string.trending)
                                        else -> section.title.ifEmpty { stringResource(R.string.top_charts) }
                                    }
                                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                        val horizontalLazyGridItemWidthFactor =
                                            if (maxWidth * 0.475f >= 320.dp) 0.475f else 0.9f
                                        val horizontalLazyGridItemWidth = maxWidth * horizontalLazyGridItemWidthFactor

                                        val lazyGridState = rememberLazyGridState()
                                        val snapLayoutInfoProvider = remember(lazyGridState) {
                                            SnapLayoutInfoProvider(
                                                lazyGridState = lazyGridState,
                                                positionInLayout = { layoutSize, itemSize ->
                                                    (layoutSize * horizontalLazyGridItemWidthFactor / 2f - itemSize / 2f)
                                                },
                                            )
                                        }

                                        LazyHorizontalGrid(
                                            state = lazyGridState,
                                            rows = GridCells.Fixed(4),
                                            flingBehavior = rememberSnapFlingBehavior(snapLayoutInfoProvider),
                                            contentPadding = WindowInsets.systemBars
                                                .only(WindowInsetsSides.Horizontal)
                                                .asPaddingValues(),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(ListItemHeight * 4)
                                                .animateItem(),
                                        ) {
                                            itemsIndexed(
                                                items = sectionSongs,
                                                key = { _, song -> "chart_song_${section.title}_${song.id}" },
                                            ) { index, song ->
                                                val rank = song.chartPosition ?: (index + 1)
                                                YouTubeListItem(
                                                    item = song,
                                                    isActive = song.id == mediaMetadata?.id,
                                                    isPlaying = isPlaying,
                                                    isSwipeable = false,
                                                    trailingContent = {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Box(
                                                                contentAlignment = Alignment.Center,
                                                                modifier = Modifier
                                                                    .clip(RoundedCornerShape(8.dp))
                                                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                                            ) {
                                                                Text(
                                                                    text = "#$rank",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    color = MaterialTheme.colorScheme.primary,
                                                                )
                                                            }
                                                            MaterialIconButton(
                                                                onClick = {
                                                                    menuState.show {
                                                                        YouTubeSongMenu(
                                                                            song = song,
                                                                            onDismiss = menuState::dismiss,
                                                                        )
                                                                    }
                                                                },
                                                            ) {
                                                                Icon(
                                                                    painter = painterResource(R.drawable.more_vert),
                                                                    contentDescription = stringResource(R.string.more_options),
                                                                )
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .width(horizontalLazyGridItemWidth)
                                                        .combinedClickable(
                                                            onClick = {
                                                                if (song.id == mediaMetadata?.id) {
                                                                    playerConnection.togglePlayPause()
                                                                } else {
                                                                    playerConnection.playQueue(
                                                                        ListQueue(
                                                                            title = sectionTitleText,
                                                                            items = sectionSongs.map { it.toMediaItem() },
                                                                            startIndex = index,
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

                            if (isLoadingMore || canLoadMore) {
                                item(key = "charts_load_more") {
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
