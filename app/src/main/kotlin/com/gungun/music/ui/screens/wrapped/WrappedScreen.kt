/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.screens.wrapped

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gungun.music.LocalNavController
import com.gungun.music.R
import com.gungun.music.ui.screens.wrapped.components.RecapAccent
import com.gungun.music.ui.screens.wrapped.components.RecapBackdrop
import com.gungun.music.ui.screens.wrapped.components.RecapEmptyStatePage
import com.gungun.music.ui.screens.wrapped.components.RecapLoadingState
import com.gungun.music.ui.screens.wrapped.components.RecapPalette
import com.gungun.music.ui.screens.wrapped.pages.ConclusionPage
import com.gungun.music.ui.screens.wrapped.pages.PlaylistPage
import com.gungun.music.ui.screens.wrapped.pages.WrappedIntro
import com.gungun.music.ui.screens.wrapped.pages.WrappedMinutesScreen
import com.gungun.music.ui.screens.wrapped.pages.WrappedMinutesTease
import com.gungun.music.ui.screens.wrapped.pages.WrappedTop5AlbumsScreen
import com.gungun.music.ui.screens.wrapped.pages.WrappedTop5ArtistsScreen
import com.gungun.music.ui.screens.wrapped.pages.WrappedTop5SongsScreen
import com.gungun.music.ui.screens.wrapped.pages.WrappedTopAlbumScreen
import com.gungun.music.ui.screens.wrapped.pages.WrappedTopArtistScreen
import com.gungun.music.ui.screens.wrapped.pages.WrappedTopSongScreen
import com.gungun.music.ui.screens.wrapped.pages.WrappedTotalAlbumsScreen
import com.gungun.music.ui.screens.wrapped.pages.WrappedTotalArtistsScreen
import com.gungun.music.ui.screens.wrapped.pages.WrappedTotalSongsScreen
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

sealed class WrappedScreenType {
    object Welcome : WrappedScreenType()

    object MinutesTease : WrappedScreenType()

    object MinutesReveal : WrappedScreenType()

    object TotalSongs : WrappedScreenType()

    object TopSongReveal : WrappedScreenType()

    object Top5Songs : WrappedScreenType()

    object TotalAlbums : WrappedScreenType()

    object TopAlbumReveal : WrappedScreenType()

    object Top5Albums : WrappedScreenType()

    object TotalArtists : WrappedScreenType()

    object TopArtistReveal : WrappedScreenType()

    object Top5Artists : WrappedScreenType()

    object Playlist : WrappedScreenType()

    object Conclusion : WrappedScreenType()
}

private fun accentForScreen(screen: WrappedScreenType?): RecapAccent =
    when (screen) {
        WrappedScreenType.Welcome,
        WrappedScreenType.MinutesTease,
        WrappedScreenType.MinutesReveal,
        WrappedScreenType.Playlist,
        WrappedScreenType.Conclusion,
        -> RecapAccent.RoseCoral

        WrappedScreenType.TotalSongs,
        WrappedScreenType.TopSongReveal,
        WrappedScreenType.Top5Songs,
        -> RecapAccent.VioletRose

        WrappedScreenType.TotalAlbums,
        WrappedScreenType.TopAlbumReveal,
        WrappedScreenType.Top5Albums,
        -> RecapAccent.CoralAmber

        WrappedScreenType.TotalArtists,
        WrappedScreenType.TopArtistReveal,
        WrappedScreenType.Top5Artists,
        -> RecapAccent.IndigoViolet

        null -> RecapAccent.RoseCoral
    }

@Composable
fun WrappedScreen() {
    val context = LocalContext.current
    val manager = remember { provideWrappedManager(context) }

    CompositionLocalProvider(LocalWrappedManager provides manager) {
        WrappedScreenContent()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WrappedScreenContent() {
    val navController = LocalNavController.current
    val onClose: () -> Unit = {
        navController.previousBackStackEntry?.savedStateHandle?.set("wrapped_seen", true)
        navController.popBackStack()
    }
    BackHandler(onBack = onClose)

    val messagePairSaver =
        Saver<MessagePair, List<Any>>(
            save = { listOf(it.range.first, it.range.last, it.tease, it.reveal) },
            restore = {
                MessagePair(
                    range = (it[0] as Long)..(it[1] as Long),
                    tease = it[2] as String,
                    reveal = it[3] as String,
                )
            },
        )
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val manager = LocalWrappedManager.current
    val audioService = remember { WrappedAudioService(view.context) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(manager) {
        val window = (view.context as android.app.Activity).window
        val insetsController = WindowCompat.getInsetsController(window, view)
        val prevLightStatusBars = insetsController.isAppearanceLightStatusBars
        insetsController.isAppearanceLightStatusBars = false

        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_PAUSE -> audioService.pause()
                    Lifecycle.Event.ON_RESUME -> audioService.resume()
                    else -> {}
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            insetsController.isAppearanceLightStatusBars = prevLightStatusBars
            lifecycleOwner.lifecycle.removeObserver(observer)
            audioService.release()
            manager.dispose()
        }
    }

    val state by manager.state.collectAsStateWithLifecycle()
    val isMuted by audioService.isMuted.collectAsStateWithLifecycle()
    val year = remember { WrappedConstants.YEAR }
    val hasHistory =
        state.totalMinutes > 0L ||
            state.uniqueSongCount > 0 ||
            state.topSongs.isNotEmpty() ||
            state.topArtists.isNotEmpty() ||
            state.top5Albums.isNotEmpty()

    val screens = remember(state.isDataReady, state.totalMinutes, state.uniqueSongCount, state.topSongs.size, state.totalAlbums, state.topAlbum, state.top5Albums.size, state.uniqueArtistCount, state.topArtists.size) {
        buildList {
            add(WrappedScreenType.Welcome)
            if (state.totalMinutes > 0L) {
                add(WrappedScreenType.MinutesTease)
                add(WrappedScreenType.MinutesReveal)
            }
            if (state.uniqueSongCount > 0 || state.topSongs.isNotEmpty()) {
                add(WrappedScreenType.TotalSongs)
            }
            if (state.topSongs.isNotEmpty()) {
                add(WrappedScreenType.TopSongReveal)
                if (state.topSongs.size >= 2) {
                    add(WrappedScreenType.Top5Songs)
                }
            }
            if (state.totalAlbums > 0) {
                add(WrappedScreenType.TotalAlbums)
            }
            if (state.topAlbum != null) {
                add(WrappedScreenType.TopAlbumReveal)
            }
            if (state.top5Albums.size >= 2) {
                add(WrappedScreenType.Top5Albums)
            }
            if (state.uniqueArtistCount > 0 || state.topArtists.isNotEmpty()) {
                add(WrappedScreenType.TotalArtists)
            }
            if (state.topArtists.isNotEmpty()) {
                add(WrappedScreenType.TopArtistReveal)
                if (state.topArtists.size >= 2) {
                    add(WrappedScreenType.Top5Artists)
                }
            }
            if (state.topSongs.isNotEmpty()) {
                add(WrappedScreenType.Playlist)
            }
            add(WrappedScreenType.Conclusion)
        }
    }

    val pagerState = rememberPagerState(pageCount = { screens.size })
    val activeScreen = if (state.isDataReady && hasHistory) screens.getOrNull(pagerState.currentPage) else WrappedScreenType.Welcome
    val activeAccent = accentForScreen(activeScreen)
    val animatedBarColor by animateColorAsState(
        targetValue = activeAccent.primary,
        animationSpec = tween(420),
        label = "progressAccent",
    )

    val messagePair =
        rememberSaveable(state.totalMinutes, saver = messagePairSaver) {
            WrappedRepository.getMessage(state.totalMinutes)
        }

    LaunchedEffect(Unit) {
        manager.prepare()
    }

    LaunchedEffect(pagerState, state.trackMap, hasHistory) {
        if (!hasHistory || state.trackMap.isEmpty()) return@LaunchedEffect

        snapshotFlow { pagerState.currentPage }.distinctUntilChanged().collect { page ->
            val screen = screens.getOrNull(page)
            audioService.playTrack(state.trackMap[screen])
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        RecapBackdrop(accent = activeAccent)

        when {
            !state.isDataReady -> {
                RecapLoadingState()
            }

            !hasHistory -> {
                RecapEmptyStatePage(year = year, onClose = onClose)
            }

            else -> {
                VerticalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    val screen = screens[page]
                    val isCurrent = pagerState.currentPage == page
                    when (screen) {
                        is WrappedScreenType.Welcome -> {
                            WrappedIntro {
                                val nextPage = (page + 1).coerceAtMost(screens.lastIndex)
                                scope.launch { pagerState.animateScrollToPage(page = nextPage) }
                            }
                        }

                        is WrappedScreenType.MinutesTease -> {
                            WrappedMinutesTease(
                                messagePair = messagePair,
                                onNavigateForward = {
                                    val nextPage = (page + 1).coerceAtMost(screens.lastIndex)
                                    if (pagerState.currentPage == page) {
                                        scope.launch { pagerState.animateScrollToPage(page = nextPage) }
                                    }
                                },
                                isDataReady = state.isDataReady,
                                isVisible = isCurrent,
                            )
                        }

                        is WrappedScreenType.MinutesReveal -> {
                            WrappedMinutesScreen(
                                messagePair = messagePair,
                                totalMinutes = state.totalMinutes,
                                isVisible = isCurrent,
                            )
                        }

                        is WrappedScreenType.TotalSongs -> {
                            WrappedTotalSongsScreen(
                                uniqueSongCount = state.uniqueSongCount,
                                isVisible = isCurrent,
                            )
                        }

                        is WrappedScreenType.TopSongReveal -> {
                            WrappedTopSongScreen(
                                topSong = state.topSongs.firstOrNull(),
                                isVisible = isCurrent,
                            )
                        }

                        is WrappedScreenType.Top5Songs -> {
                            WrappedTop5SongsScreen(
                                topSongs = state.topSongs.take(5),
                                isVisible = isCurrent,
                            )
                        }

                        is WrappedScreenType.TotalAlbums -> {
                            WrappedTotalAlbumsScreen(
                                uniqueAlbumCount = state.totalAlbums,
                                isVisible = isCurrent,
                            )
                        }

                        is WrappedScreenType.TopAlbumReveal -> {
                            WrappedTopAlbumScreen(
                                topAlbum = state.topAlbum,
                                isVisible = isCurrent,
                            )
                        }

                        is WrappedScreenType.Top5Albums -> {
                            WrappedTop5AlbumsScreen(
                                topAlbums = state.top5Albums.take(5),
                                isVisible = isCurrent,
                            )
                        }

                        is WrappedScreenType.TotalArtists -> {
                            WrappedTotalArtistsScreen(
                                uniqueArtistCount = state.uniqueArtistCount,
                                isVisible = isCurrent,
                            )
                        }

                        is WrappedScreenType.TopArtistReveal -> {
                            WrappedTopArtistScreen(
                                topArtist = state.topArtists.firstOrNull(),
                                isVisible = isCurrent,
                            )
                        }

                        is WrappedScreenType.Top5Artists -> {
                            WrappedTop5ArtistsScreen(
                                topArtists = state.topArtists.take(5),
                                isVisible = isCurrent,
                            )
                        }

                        is WrappedScreenType.Playlist -> {
                            PlaylistPage(isVisible = isCurrent)
                        }

                        is WrappedScreenType.Conclusion -> {
                            ConclusionPage(state = state, onClose = onClose)
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .displayCutoutPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            if (state.isDataReady && hasHistory && screens.size > 1) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                ) {
                    repeat(screens.size) { index ->
                        val isPassed = index < pagerState.currentPage
                        val isActive = index == pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isActive -> Brush.horizontalGradient(
                                            listOf(animatedBarColor, activeAccent.secondary),
                                        )
                                        isPassed -> Brush.horizontalGradient(
                                            listOf(Color.White.copy(alpha = 0.72f), Color.White.copy(alpha = 0.72f)),
                                        )
                                        else -> Brush.horizontalGradient(
                                            listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.18f)),
                                        )
                                    },
                                ),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.arrow_back),
                        contentDescription = stringResource(R.string.back_button_desc),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }

                if (state.isDataReady && hasHistory) {
                    IconButton(
                        onClick = { audioService.toggleMute() },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape),
                    ) {
                        val icon = if (isMuted) R.drawable.volume_off else R.drawable.volume_up
                        Icon(
                            painter = painterResource(icon),
                            contentDescription = if (isMuted) "Unmute" else "Mute",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}
