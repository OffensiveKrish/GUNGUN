/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.gungun.music.constants.GridItemSize
import com.gungun.music.constants.GridItemsSizeKey
import com.gungun.music.constants.GridThumbnailHeight
import com.gungun.music.models.toMediaMetadata
import com.gungun.music.playback.queues.YouTubeQueue
import com.gungun.music.ui.component.IconButton
import com.gungun.music.ui.component.LocalMenuState
import com.gungun.music.ui.component.NavigationTitle
import com.gungun.music.ui.component.YouTubeGridItem
import com.gungun.music.ui.menu.YouTubeAlbumMenu
import com.gungun.music.ui.menu.YouTubeArtistMenu
import com.gungun.music.ui.menu.YouTubePlaylistMenu
import com.gungun.music.ui.menu.YouTubeSongMenu
import com.gungun.music.ui.utils.backToMain
import com.gungun.music.utils.rememberEnumPreference
import com.gungun.music.viewmodels.YouTubeBrowseViewModel
import com.gungun.music.ui.theme.gungunAdaptiveTopBar
import com.gungun.music.ui.theme.gungunTopAppBarColors
import androidx.compose.ui.graphics.Color

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun YouTubeBrowseScreen(
    navController: NavController,
    viewModel: YouTubeBrowseViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsStateWithLifecycle()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsStateWithLifecycle()

    val browseResult by viewModel.result.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()

    val coroutineScope = rememberCoroutineScope()
    val gridItemSize by rememberEnumPreference(GridItemsSizeKey, GridItemSize.BIG)
    val sections = browseResult?.items.orEmpty()
    val hasAnyItems = sections.any { it.items.isNotEmpty() }
    val displayTitle = browseResult?.title?.takeIf { it.isNotBlank() } ?: viewModel.initialTitle.orEmpty()

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = displayTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain,
                    ) {
                        Icon(
                            painterResource(R.drawable.arrow_back),
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                modifier = Modifier.gungunAdaptiveTopBar(),
                colors = gungunTopAppBarColors(),
            )
        },
    ) { paddingValues ->
        if (isLoading && !hasAnyItems) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator(modifier = Modifier.size(40.dp))
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.loading_playlists),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else if (!isLoading && !hasAnyItems) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    painter = painterResource(R.drawable.discover_tune),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(56.dp),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.failed_to_load),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(14.dp))
                Button(onClick = viewModel::load) {
                    Text(stringResource(R.string.retry))
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = GridThumbnailHeight + if (gridItemSize == GridItemSize.BIG) 24.dp else (-24).dp),
                contentPadding = LocalPlayerAwareWindowInsets.current
                    .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                    .asPaddingValues(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
            ) {
                val seenIds = HashSet<String>()
                sections.forEachIndexed { sectionIndex, section ->
                    val sectionItems = section.items.filter { seenIds.add(it.id) }
                    if (sectionItems.isNotEmpty()) {
                        if (!section.title.isNullOrBlank()) {
                            item(
                                key = "yt_browse_header_${sectionIndex}_${section.title}",
                                span = { GridItemSpan(maxLineSpan) },
                            ) {
                                NavigationTitle(
                                    title = section.title!!,
                                    showViewAll = false,
                                )
                            }
                        }

                        items(
                            items = sectionItems,
                            key = { "yt_browse_${sectionIndex}_${it.id}" },
                        ) { item ->
                            YouTubeGridItem(
                                item = item,
                                isActive =
                                    when (item) {
                                        is SongItem -> mediaMetadata?.id == item.id
                                        is AlbumItem -> mediaMetadata?.album?.id == item.id
                                        else -> false
                                    },
                                isPlaying = isPlaying,
                                thumbnailRatio = 1f,
                                fillMaxWidth = true,
                                coroutineScope = coroutineScope,
                                modifier =
                                    Modifier
                                        .combinedClickable(
                                            onClick = {
                                                when (item) {
                                                    is SongItem -> {
                                                        if (item.id == mediaMetadata?.id) {
                                                            playerConnection.togglePlayPause()
                                                        } else {
                                                            playerConnection.playQueue(
                                                                YouTubeQueue.radio(item.toMediaMetadata()),
                                                            )
                                                        }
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
                                                        if (item.id == mediaMetadata?.id) {
                                                            playerConnection.togglePlayPause()
                                                        } else {
                                                            playerConnection.playQueue(
                                                                YouTubeQueue.radio(item.toMediaMetadata()),
                                                            )
                                                        }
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
                                                                coroutineScope = coroutineScope,
                                                                onDismiss = menuState::dismiss,
                                                            )
                                                        }

                                                        is PodcastItem -> {
                                                            YouTubePlaylistMenu(
                                                                playlist = item.asPlaylistItem(),
                                                                coroutineScope = coroutineScope,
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
                                        ).animateItem(),
                            )
                        }
                    }
                }
            }
        }
    }
}
