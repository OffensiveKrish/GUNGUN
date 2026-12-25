/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.player

import androidx.activity.compose.BackHandler
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.Configuration
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Player.STATE_ENDED
import androidx.navigation.NavController
import androidx.palette.graphics.Palette
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.gungun.music.LocalDatabase
import com.gungun.music.LocalPlayerConnection
import com.gungun.music.R
import com.gungun.music.constants.DarkModeKey
import com.gungun.music.constants.HidePlayerThumbnailKey
import com.gungun.music.constants.HideStatusBarOnFullscreenKey
import com.gungun.music.constants.KeepScreenOn
import com.gungun.music.constants.PlayerBackgroundStyle
import com.gungun.music.constants.PlayerBackgroundStyleKey
import com.gungun.music.constants.SleepTimerDefaultKey
import com.gungun.music.constants.SleepTimerFadeOutKey
import com.gungun.music.constants.SleepTimerStopAfterCurrentSongKey
import com.gungun.music.constants.SliderStyle
import com.gungun.music.constants.SliderStyleKey
import com.gungun.music.constants.SquigglySliderKey
import com.gungun.music.constants.ThumbnailCornerRadius
import com.gungun.music.db.entities.LyricsEntity
import com.gungun.music.extensions.metadata
import com.gungun.music.extensions.togglePlayPause
import com.gungun.music.extensions.toggleRepeatMode
import com.gungun.music.models.MediaMetadata
import com.gungun.music.playback.audio.AudioBeatAnalyzer
import com.gungun.music.ui.component.BottomSheet
import com.gungun.music.ui.component.BottomSheetState
import com.gungun.music.ui.component.LocalBottomSheetPageState
import com.gungun.music.ui.component.LocalMenuState
import com.gungun.music.ui.component.Lyrics
import com.gungun.music.ui.component.PlayerSliderTrack
import com.gungun.music.ui.component.SquigglySlider
import com.gungun.music.ui.component.WavySlider
import com.gungun.music.ui.component.rememberBottomSheetState
import com.gungun.music.ui.menu.LyricsMenu
import com.gungun.music.ui.menu.PlayerMenu
import com.gungun.music.ui.screens.settings.DarkMode
import com.gungun.music.ui.theme.PlayerColorExtractor
import com.gungun.music.ui.theme.PlayerSliderColors
import com.gungun.music.ui.utils.ShowMediaInfo
import com.gungun.music.ui.utils.ShowOffsetDialog
import com.gungun.music.utils.makeTimeString
import com.gungun.music.utils.rememberEnumPreference
import com.gungun.music.utils.rememberPreference
import com.gungun.music.utils.safeDataStoreEdit
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt
import com.gungun.music.ui.component.Icon as MIcon


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomSheetPlayer(
    state: BottomSheetState,
    navController: NavController,
    modifier: Modifier = Modifier,
    pureBlack: Boolean,
) {
    val context = LocalContext.current
    val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val menuState = LocalMenuState.current
    val sleepTimerDefaultSetTemplate = stringResource(R.string.sleep_timer_default_set)
    val copiedTitleStr = stringResource(R.string.copied_title)
    val copiedArtistStr = stringResource(R.string.copied_artist)
    val bottomSheetPageState = LocalBottomSheetPageState.current
    val playerConnection = LocalPlayerConnection.current ?: return

    val (hidePlayerThumbnail) = rememberPreference(HidePlayerThumbnailKey, false)
    val (hideStatusBarOnFullscreen) = rememberPreference(HideStatusBarOnFullscreenKey, false)

    var showInlineLyrics by rememberSaveable {
        mutableStateOf(false)
    }

    var isFullScreen by rememberSaveable {
        mutableStateOf(false)
    }

    val playerBackground by rememberEnumPreference(
        key = PlayerBackgroundStyleKey,
        defaultValue = PlayerBackgroundStyle.DEFAULT,
    )

    val isSystemInDarkTheme = isSystemInDarkTheme()
    val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
    val useDarkTheme =
        remember(darkTheme, isSystemInDarkTheme) {
            if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
        }

    val isPlaying by playerConnection.isPlaying.collectAsState()
    val isKeepScreenOn by rememberPreference(KeepScreenOn, false)
    val keepScreenOn = isPlaying && isKeepScreenOn

    DisposableEffect(playerBackground, state.isExpanded, useDarkTheme, keepScreenOn, isFullScreen, hideStatusBarOnFullscreen) {
        val window = (context as? android.app.Activity)?.window
        if (window != null) {
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)

            if (state.isExpanded) {
                insetsController.isAppearanceLightStatusBars = false

                if (isFullScreen && hideStatusBarOnFullscreen) {
                    insetsController.hide(WindowInsetsCompat.Type.statusBars())
                    insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                } else {
                    insetsController.show(WindowInsetsCompat.Type.statusBars())
                }

                if (keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            } else {
                insetsController.isAppearanceLightStatusBars = !useDarkTheme
                insetsController.show(WindowInsetsCompat.Type.statusBars())
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }

        onDispose {
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.isAppearanceLightStatusBars = !useDarkTheme
                insetsController.show(WindowInsetsCompat.Type.statusBars())
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    BackHandler(enabled = state.isExpanded) {
        state.collapseSoft()
    }

    val useBlackBackground =
        remember(isSystemInDarkTheme, darkTheme, pureBlack) {
            val useDarkTheme =
                if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
            useDarkTheme && pureBlack
        }

    val playbackState by playerConnection.playbackState.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val currentSong by playerConnection.currentSong.collectAsStateWithLifecycle(initialValue = null)
    val currentLyrics by playerConnection.currentLyrics.collectAsStateWithLifecycle(initialValue = null)
    val automix by playerConnection.service.automixItems.collectAsStateWithLifecycle()
    val repeatMode by playerConnection.repeatMode.collectAsStateWithLifecycle()
    val shuffleModeEnabled by playerConnection.shuffleModeEnabled.collectAsStateWithLifecycle()
    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsStateWithLifecycle()
    val canSkipNext by playerConnection.canSkipNext.collectAsStateWithLifecycle()

    val sliderStyle by rememberEnumPreference(SliderStyleKey, SliderStyle.DEFAULT)
    val squigglySlider by rememberPreference(SquigglySliderKey, defaultValue = false)

    // Cast state - safely access castConnectionHandler to prevent crashes during service lifecycle changes
    val castHandler =
        remember(playerConnection) {
            try {
                playerConnection.service.castConnectionHandler
            } catch (e: Exception) {
                null
            }
        }
    val isCasting by castHandler?.isCasting?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) }
    val castPosition by castHandler?.castPosition?.collectAsStateWithLifecycle() ?: remember { mutableLongStateOf(0L) }
    val castDuration by castHandler?.castDuration?.collectAsStateWithLifecycle() ?: remember { mutableLongStateOf(0L) }
    val castIsPlaying by castHandler?.castIsPlaying?.collectAsState() ?: remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(state.isExpanded) {
        if (state.isExpanded) {
            delay(100)
            try {
                focusRequester.requestFocus()
            } catch (e: Exception) {
                // Ignore if focus request fails
            }
        }
    }

    // Use Cast state when casting, otherwise local player
    val effectiveIsPlaying = if (isCasting) castIsPlaying else isPlaying

    // Use State objects for position/duration to pass to MiniPlayer without causing recomposition
    // These states persist across playback state changes to ensure continuous progress updates.
    // Seed from the player's current values so re-entering composition on resume shows the real
    // time immediately instead of flashing 0:00 until the first poll fires. runCatching guards the
    // player-not-ready race; the poll loop corrects duration if it isn't known yet.
    val positionState = remember { mutableLongStateOf(runCatching { playerConnection.player.currentPosition }.getOrDefault(0L)) }
    val durationState = remember {
        mutableLongStateOf(
            (mediaMetadata?.duration?.takeIf { it > 0 }?.toLong()?.times(1000L))
                ?: runCatching { playerConnection.player.duration }.getOrDefault(0L).coerceAtLeast(0L),
        )
    }

    // Convenience accessors for local use
    var position by positionState
    var duration by durationState

    val effectivePosition by remember {
        derivedStateOf {
            if (isCasting) {
                castPosition
            } else {
                position
            }
        }
    }

    var sliderPosition by remember {
        mutableStateOf<Long?>(null)
    }
    // Track when we last manually set position to avoid Cast overwriting it
    var lastManualSeekTime by remember { mutableLongStateOf(0L) }

    var gradientColors by remember {
        mutableStateOf<List<Color>>(emptyList())
    }
    val gradientColorsCache = remember { mutableMapOf<String, List<Color>>() }

    if (!canSkipNext && automix.isNotEmpty()) {
        playerConnection.service.addToQueueAutomix(automix[0], 0)
    }

    val fallbackSeedColor = Color(0xFF8B5CF6)
    val fallbackColor = fallbackSeedColor.toArgb()

    LaunchedEffect(mediaMetadata?.id, mediaMetadata?.thumbnailUrl) {
        val currentMetadata = mediaMetadata
        val thumbUrl = currentMetadata?.thumbnailUrl
        if (currentMetadata != null && !thumbUrl.isNullOrBlank()) {
            val cacheKey = "${currentMetadata.id}|$thumbUrl"
            val cachedColors = gradientColorsCache[cacheKey]
            if (cachedColors != null) {
                gradientColors = cachedColors
                return@LaunchedEffect
            }
            withContext(Dispatchers.IO) {
                val request =
                    ImageRequest
                        .Builder(context)
                        .data(thumbUrl)
                        .size(100, 100)
                        .allowHardware(false)
                        .memoryCacheKey("gradient_${currentMetadata.id}")
                        .build()

                val result = runCatching { context.imageLoader.execute(request) }.getOrNull()
                val bitmap = result?.image?.toBitmap()
                if (bitmap != null) {
                    val palette =
                        withContext(Dispatchers.Default) {
                            Palette
                                .from(bitmap)
                                .maximumColorCount(8)
                                .resizeBitmapArea(100 * 100)
                                .generate()
                        }
                    val extractedColors =
                        PlayerColorExtractor.extractGradientColors(
                            palette = palette,
                            fallbackColor = fallbackColor,
                        )
                    val vibrantSwatch =
                        palette.vibrantSwatch
                            ?: palette.lightVibrantSwatch
                            ?: palette.darkVibrantSwatch
                            ?: palette.dominantSwatch
                    val accentSeed = vibrantSwatch?.rgb?.let(::Color) ?: fallbackSeedColor
                    val enrichedColors =
                        if (extractedColors.isNotEmpty()) {
                            extractedColors + accentSeed
                        } else {
                            listOf(accentSeed)
                        }
                    gradientColorsCache[cacheKey] = enrichedColors
                    withContext(Dispatchers.Main) { gradientColors = enrichedColors }
                } else {
                    withContext(Dispatchers.Main) { gradientColors = emptyList() }
                }
            }
        } else {
            gradientColors = emptyList()
        }
    }

    val rawAccentPrimary =
        remember(gradientColors) {
            val candidate = gradientColors.lastOrNull() ?: fallbackSeedColor
            val hsv = FloatArray(3)
            android.graphics.Color.colorToHSV(candidate.toArgb(), hsv)
            if (hsv[1] < 0.22f) {
                fallbackSeedColor
            } else {
                hsv[1] = hsv[1].coerceIn(0.48f, 0.88f)
                hsv[2] = hsv[2].coerceIn(0.72f, 0.96f)
                Color(android.graphics.Color.HSVToColor(hsv))
            }
        }
    val rawAccentSecondary =
        remember(rawAccentPrimary) {
            val hsv = FloatArray(3)
            android.graphics.Color.colorToHSV(rawAccentPrimary.toArgb(), hsv)
            hsv[0] = (hsv[0] + 32f) % 360f
            hsv[1] = hsv[1].coerceIn(0.50f, 0.90f)
            hsv[2] = hsv[2].coerceIn(0.72f, 0.98f)
            Color(android.graphics.Color.HSVToColor(hsv))
        }
    val rawAccentDeep =
        remember(rawAccentPrimary) {
            val hsv = FloatArray(3)
            android.graphics.Color.colorToHSV(rawAccentPrimary.toArgb(), hsv)
            hsv[1] = (hsv[1] * 1.12f).coerceIn(0.45f, 0.92f)
            hsv[2] = (hsv[2] * 0.72f).coerceIn(0.38f, 0.78f)
            Color(android.graphics.Color.HSVToColor(hsv))
        }
    val accentPrimary by animateColorAsState(
        targetValue = rawAccentPrimary,
        animationSpec = tween(durationMillis = 550),
        label = "accentPrimary",
    )
    val accentSecondary by animateColorAsState(
        targetValue = rawAccentSecondary,
        animationSpec = tween(durationMillis = 550),
        label = "accentSecondary",
    )
    val accentDeep by animateColorAsState(
        targetValue = rawAccentDeep,
        animationSpec = tween(durationMillis = 550),
        label = "accentDeep",
    )
    val textPrimary = Color.White
    val textSecondary = Color(0xFFB8BDD6)

    val sleepTimerEnabled =
        remember(
            playerConnection.service.sleepTimer?.triggerTime,
            playerConnection.service.sleepTimer?.pauseWhenSongEnd,
        ) {
            playerConnection.service.sleepTimer?.isActive ?: false
        }

    var sleepTimerTimeLeft by remember {
        mutableLongStateOf(0L)
    }

    LaunchedEffect(sleepTimerEnabled) {
        if (sleepTimerEnabled) {
            while (isActive) {
                sleepTimerTimeLeft =
                    if (playerConnection.service.sleepTimer?.pauseWhenSongEnd == true) {
                        playerConnection.player.duration - playerConnection.player.currentPosition
                    } else {
                        (playerConnection.service.sleepTimer?.triggerTime ?: 0L) - System.currentTimeMillis()
                    }
                delay(1000L)
            }
        }
    }

    val scope = rememberCoroutineScope()
    var showSleepTimerDialog by remember {
        mutableStateOf(false)
    }

    val sleepTimerDefault by rememberPreference(SleepTimerDefaultKey, 30f)
    var sleepTimerValue by remember { mutableFloatStateOf(sleepTimerDefault) }
    val isAtDefault by remember {
        derivedStateOf { sleepTimerValue.roundToInt() == sleepTimerDefault.roundToInt() }
    }
    LaunchedEffect(sleepTimerDefault) { sleepTimerValue = sleepTimerDefault }
    val sleepTimerStopAfterCurrentSong by rememberPreference(SleepTimerStopAfterCurrentSongKey, false)
    val sleepTimerFadeOut by rememberPreference(SleepTimerFadeOutKey, false)


    if (showSleepTimerDialog) {
        AlertDialog(
            properties = DialogProperties(usePlatformDefaultWidth = false),
            onDismissRequest = { showSleepTimerDialog = false },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.bedtime),
                    contentDescription = null,
                )
            },
            title = { Text(stringResource(R.string.sleep_timer)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSleepTimerDialog = false
                        playerConnection.service.sleepTimer?.start(
                            minute = sleepTimerValue.roundToInt(),
                            stopAfterCurrentSong = sleepTimerStopAfterCurrentSong,
                            fadeOut = sleepTimerFadeOut,
                        )
                    },
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSleepTimerDialog = false },
                ) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text =
                            pluralStringResource(
                                R.plurals.minute,
                                sleepTimerValue.roundToInt(),
                                sleepTimerValue.roundToInt(),
                            ),
                        style = MaterialTheme.typography.bodyLarge,
                    )

                    Slider(
                        value = sleepTimerValue,
                        onValueChange = { sleepTimerValue = it },
                        valueRange = 5f..120f,
                        steps = (120 - 5) / 5 - 1,
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (isAtDefault) {
                            FilledIconButton(
                                onClick = {
                                    scope.launch {
                                        context.safeDataStoreEdit { settings ->
                                            settings[SleepTimerDefaultKey] = sleepTimerValue
                                        }
                                    }
                                    Toast.makeText(
                                        context,
                                        String.format(sleepTimerDefaultSetTemplate, sleepTimerValue.roundToInt()),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                },
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                            ) {
                                Text(stringResource(R.string.set_as_default))
                            }
                        } else {
                            OutlinedIconButton(
                                onClick = {
                                    scope.launch {
                                        context.safeDataStoreEdit { settings ->
                                            settings[SleepTimerDefaultKey] = sleepTimerValue
                                        }
                                    }
                                    Toast.makeText(
                                        context,
                                        String.format(sleepTimerDefaultSetTemplate, sleepTimerValue.roundToInt()),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                },
                            ) {
                                Text(stringResource(R.string.set_as_default))
                            }
                        }

                        OutlinedIconButton(
                            onClick = {
                                showSleepTimerDialog = false
                                playerConnection.service.sleepTimer?.start(minute = -1)
                            },
                        ) {
                            Text(stringResource(R.string.end_of_song))
                        }
                    }
                }
            },
        )
    }

    var showChoosePlaylistDialog by rememberSaveable {
        mutableStateOf(false)
    }

    // Position update - only for local playback
    // When casting, we use castPosition directly to avoid sync issues
    // Use isPlaying instead of playbackState to ensure continuous updates during playback
    LaunchedEffect(isPlaying, isCasting) {
        if (!isCasting && isPlaying) {
            while (isActive) {
                delay(100) // Update more frequently for smoother progress bar
                if (sliderPosition == null) { // Only update if user isn't dragging
                    position = playerConnection.player.currentPosition
                    // Don't clobber a valid (metadata-derived) duration with 0/UNSET mid-resolve.
                    playerConnection.player.duration.takeIf { it > 0 }?.let { duration = it }
                }
            }
        }
    }

    // Also update position when playback state changes (e.g., song change, seek)
    LaunchedEffect(playbackState, mediaMetadata?.id) {
        if (!isCasting) {
            position = playerConnection.player.currentPosition
            // Prefer the song's known duration (from metadata, available instantly from the restored
            // queue) so the slider range is right even when restored paused / before the stream
            // resolves; fall back to the player's duration once it is known.
            duration = (mediaMetadata?.duration?.takeIf { it > 0 }?.toLong()?.times(1000L))
                ?: playerConnection.player.duration
        }
    }

    // Track repeat mode normally without overriding REPEAT_MODE_ONE.

    // When casting, use Cast position/duration directly
    // But wait a bit after manual seeks to let Cast catch up
    LaunchedEffect(isCasting, castPosition, castDuration) {
        if (isCasting && sliderPosition == null) {
            val timeSinceManualSeek = System.currentTimeMillis() - lastManualSeekTime
            if (timeSinceManualSeek > 1500) {
                // Only update from Cast if we haven't manually seeked recently
                position = castPosition
                if (castDuration > 0) duration = castDuration
            }
        }
    }

    val queueSheetState =
        rememberBottomSheetState(
            dismissedBound = 0.dp,
            expandedBound = state.expandedBound,
            collapsedBound = 0.dp,
            initialAnchor = 0,
        )

    val bottomSheetBackgroundColor =
        if (useBlackBackground) Color.Black else Color(0xFF060814)

    val openPlayerMenu: () -> Unit = {
        val currentMeta = mediaMetadata
        if (currentMeta != null) {
            menuState.show {
                PlayerMenu(
                    mediaMetadata = currentMeta,
                    playerBottomSheetState = state,
                    onShowDetailsDialog = {
                        bottomSheetPageState.show {
                            ShowMediaInfo(currentMeta.id)
                        }
                    },
                    onDismiss = menuState::dismiss,
                    onShowSleepTimer = {
                        if (sleepTimerEnabled) {
                            playerConnection.service.sleepTimer?.clear()
                        } else {
                            showSleepTimerDialog = true
                        }
                    },
                    sleepTimerLabel = if (sleepTimerEnabled) makeTimeString(sleepTimerTimeLeft) else null,
                    showInlineLyrics = showInlineLyrics,
                    onToggleLyrics = { showInlineLyrics = !showInlineLyrics },
                )
            }
        }
    }

    val backgroundAlpha = state.progress.coerceIn(0f, 1f)

    BottomSheet(
        state = state,
        modifier = modifier,
        background = {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(bottomSheetBackgroundColor),
            ) {
                if (!useBlackBackground) {
                    AnimatedContent(
                        targetState = mediaMetadata?.thumbnailUrl,
                        transitionSpec = {
                            fadeIn(tween(700)).togetherWith(fadeOut(tween(700)))
                        },
                        label = "cinematicBackdrop",
                    ) { thumbnailUrl ->
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .alpha(backgroundAlpha),
                        ) {
                            if (thumbnailUrl != null) {
                                AsyncImage(
                                    model =
                                        ImageRequest
                                            .Builder(context)
                                            .data(thumbnailUrl)
                                            .size(120, 120)
                                            .allowHardware(false)
                                            .build(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier =
                                        Modifier
                                            .fillMaxSize()
                                            .alpha(0.28f)
                                            .blur(80.dp),
                                )
                            }
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    accentDeep.copy(alpha = 0.42f),
                                                    Color(0xFF070A17).copy(alpha = 0.78f),
                                                    Color(0xFF020308).copy(alpha = 0.96f),
                                                ),
                                            ),
                                        ),
                            )
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    accentPrimary.copy(alpha = 0.34f),
                                                    Color.Transparent,
                                                ),
                                            ),
                                        ),
                            )
                        }
                    }
                }
            }
        },
        onDismiss = {
            playerConnection.service.clearAutomix()
            playerConnection.player.stop()
            playerConnection.player.clearMediaItems()
        },
        collapsedContent = {
            MiniPlayer(
                positionState = positionState,
                durationState = durationState,
                onClick = { state.expandSoft() },
            )
        },
    ) {
        val controlsContent: @Composable ColumnScope.(MediaMetadata) -> Unit = { mediaMetadata ->
            val isEpisode = currentSong?.song?.isEpisode == true
            val isFavorite =
                if (isEpisode) currentSong?.song?.inLibrary != null else currentSong?.song?.liked == true
            val favoriteTint by animateColorAsState(
                targetValue = if (isFavorite) accentSecondary else textPrimary.copy(alpha = 0.90f),
                animationSpec = tween(durationMillis = 200),
                label = "favoriteTint",
            )
            val favoriteScale by animateFloatAsState(
                targetValue = if (isFavorite) 1.08f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                label = "favoriteScale",
            )

            if (!showInlineLyrics && !isFullScreen) {
                PlayerWaveformVisualizer(
                    isPlaying = effectiveIsPlaying,
                    accentPrimary = accentPrimary,
                    accentSecondary = accentSecondary,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 12.dp),
                )
            }

            // Song Information Row: Title & Artist on the left; Queue, Favourite, and More on the right.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    AnimatedVisibility(visible = showInlineLyrics) {
                        val showThumbnailOverlay =
                            isFullScreen && (!effectiveIsPlaying || playbackState == STATE_ENDED)
                        val thumbnailActionLabel =
                            if (effectiveIsPlaying) {
                                stringResource(R.string.pause)
                            } else {
                                stringResource(R.string.play)
                            }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(ThumbnailCornerRadius))
                                        .then(
                                            if (isFullScreen) {
                                                Modifier.semantics { contentDescription = thumbnailActionLabel }
                                            } else {
                                                Modifier.clearAndSetSemantics {}
                                            },
                                        )
                                        .clickable(
                                            enabled = isFullScreen,
                                            role = Role.Button,
                                            onClickLabel = thumbnailActionLabel,
                                        ) {
                                            if (isCasting) {
                                                if (castIsPlaying) castHandler?.pause() else castHandler?.play()
                                            } else if (playbackState == STATE_ENDED) {
                                                playerConnection.player.seekTo(0, 0)
                                                playerConnection.player.playWhenReady = true
                                            } else {
                                                playerConnection.togglePlayPause()
                                            }
                                        },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (hidePlayerThumbnail) {
                                    Box(
                                        modifier =
                                            Modifier
                                                .fillMaxSize()
                                                .background(Color(0xFF141017)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Image(
                                            painter = painterResource(R.drawable.gungun_music_symbol),
                                            contentDescription = stringResource(R.string.app_name),
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(30.dp),
                                        )
                                    }
                                } else {
                                    AsyncImage(
                                        model = mediaMetadata.thumbnailUrl,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                if (showThumbnailOverlay) {
                                    Box(
                                        modifier =
                                            Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.42f)),
                                    )
                                    Icon(
                                        painter =
                                            painterResource(
                                                if (playbackState == STATE_ENDED) R.drawable.replay else R.drawable.play,
                                            ),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                    ) {
                        AnimatedContent(
                            targetState = mediaMetadata.title,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "songTitle",
                        ) { title ->
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 20.sp,
                                    lineHeight = 25.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                color = textPrimary,
                                modifier =
                                    Modifier.combinedClickable(
                                        enabled = true,
                                        indication = null,
                                        interactionSource = remember { MutableInteractionSource() },
                                        onClick = {
                                            val albumId =
                                                mediaMetadata.album?.id
                                                    ?: currentSong?.album?.id
                                                    ?: currentSong?.song?.albumId
                                            if (albumId != null) {
                                                navController.navigate("album/$albumId")
                                                state.collapseSoft()
                                            }
                                        },
                                        onLongClick = {
                                            val clip = ClipData.newPlainText(copiedTitleStr, title)
                                            clipboardManager.setPrimaryClip(clip)
                                            Toast
                                                .makeText(context, copiedTitleStr, Toast.LENGTH_SHORT)
                                                .show()
                                        },
                                    ),
                            )
                        }

                        Spacer(modifier = Modifier.height(3.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (mediaMetadata.explicit) {
                                MIcon.Explicit()
                                Spacer(modifier = Modifier.width(4.dp))
                            }

                            if (mediaMetadata.artists.any { it.name.isNotBlank() }) {
                                val annotatedString =
                                    buildAnnotatedString {
                                        mediaMetadata.artists.forEachIndexed { index, artist ->
                                            val tag = "artist_${artist.id.orEmpty()}"
                                            pushStringAnnotation(tag = tag, annotation = artist.id.orEmpty())
                                            withStyle(SpanStyle(color = textSecondary, fontSize = 14.sp)) {
                                                append(artist.name)
                                            }
                                            pop()
                                            if (index != mediaMetadata.artists.lastIndex) append(", ")
                                        }
                                    }

                                var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
                                var clickOffset by remember { mutableStateOf<Offset?>(null) }
                                Text(
                                    text = annotatedString,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 14.sp,
                                        lineHeight = 19.sp,
                                        color = textSecondary,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    onTextLayout = { layoutResult = it },
                                    modifier =
                                        Modifier
                                            .pointerInput(Unit) {
                                                awaitPointerEventScope {
                                                    while (true) {
                                                        val event = awaitPointerEvent()
                                                        val tapPosition = event.changes.firstOrNull()?.position
                                                        if (tapPosition != null) {
                                                            clickOffset = tapPosition
                                                        }
                                                    }
                                                }
                                            }.combinedClickable(
                                                enabled = true,
                                                indication = null,
                                                interactionSource = remember { MutableInteractionSource() },
                                                onClick = {
                                                    val tapPosition = clickOffset
                                                    val layout = layoutResult
                                                    if (tapPosition != null && layout != null) {
                                                        val offset = layout.getOffsetForPosition(tapPosition)
                                                        annotatedString
                                                            .getStringAnnotations(offset, offset)
                                                            .firstOrNull()
                                                            ?.let { ann ->
                                                                val artistId = ann.item
                                                                if (artistId.isNotBlank()) {
                                                                    navController.navigate("artist/$artistId")
                                                                    state.collapseSoft()
                                                                }
                                                            }
                                                    }
                                                },
                                                onLongClick = {
                                                    val clip =
                                                        ClipData.newPlainText(
                                                            copiedArtistStr,
                                                            annotatedString,
                                                        )
                                                    clipboardManager.setPrimaryClip(clip)
                                                    Toast
                                                        .makeText(
                                                            context,
                                                            copiedArtistStr,
                                                            Toast.LENGTH_SHORT,
                                                        ).show()
                                                },
                                            ),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { queueSheetState.expandSoft() },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.queue_music),
                            contentDescription = stringResource(R.string.toggle_queue_desc),
                            tint = textPrimary.copy(alpha = 0.90f),
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    IconButton(
                        onClick = playerConnection::toggleLike,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            painter =
                                painterResource(
                                    if (isFavorite) R.drawable.favorite else R.drawable.favorite_border,
                                ),
                            contentDescription = stringResource(R.string.toggle_like_desc),
                            tint = favoriteTint,
                            modifier =
                                Modifier
                                    .size(22.dp)
                                    .scale(favoriteScale),
                        )
                    }

                    IconButton(
                        onClick = openPlayerMenu,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.more_vert),
                            contentDescription = stringResource(R.string.more),
                            tint = textPrimary.copy(alpha = 0.90f),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            val safeSliderRange = 0f..(if (duration == C.TIME_UNSET || duration <= 0L) 0f else duration.toFloat())
            val safeSliderValue = (sliderPosition ?: effectivePosition).toFloat().coerceIn(safeSliderRange)

            when (sliderStyle) {
                SliderStyle.DEFAULT -> {
                    val sliderState =
                        remember(safeSliderRange) {
                            SliderState(value = safeSliderValue, trackRange = safeSliderRange)
                        }
                    LaunchedEffect(safeSliderValue) {
                        if (sliderPosition == null) {
                            sliderState.value = safeSliderValue
                        }
                    }
                    Slider(
                        state = sliderState,
                        onValueChange = {
                            sliderPosition = it.toLong()
                        },
                        onValueChangeFinished = {
                            sliderPosition?.let {
                                if (isCasting) {
                                    castHandler?.seekTo(it)
                                    lastManualSeekTime = System.currentTimeMillis()
                                } else {
                                    playerConnection.player.seekTo(it)
                                }
                                position = it
                            }
                            sliderPosition = null
                        },
                        thumb = {
                            Box(
                                modifier =
                                    Modifier
                                        .size(14.dp)
                                        .shadow(
                                            elevation = 6.dp,
                                            shape = CircleShape,
                                            ambientColor = accentPrimary,
                                            spotColor = accentPrimary,
                                        )
                                        .background(Color.White, CircleShape),
                            )
                        },
                        track = { trackState ->
                            val fraction =
                                if (trackState.trackRange.endInclusive > trackState.trackRange.start) {
                                    ((trackState.value - trackState.trackRange.start) /
                                        (trackState.trackRange.endInclusive - trackState.trackRange.start))
                                        .coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.16f)),
                            ) {
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth(fraction)
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(Brush.horizontalGradient(listOf(accentDeep, accentSecondary))),
                                )
                            }
                        },
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }

                SliderStyle.WAVY -> {
                    if (squigglySlider) {
                        SquigglySlider(
                            value = safeSliderValue,
                            valueRange = safeSliderRange,
                            onValueChange = {
                                sliderPosition = it.toLong()
                            },
                            onValueChangeFinished = {
                                sliderPosition?.let {
                                    if (isCasting) {
                                        castHandler?.seekTo(it)
                                        lastManualSeekTime = System.currentTimeMillis()
                                    } else {
                                        playerConnection.player.seekTo(it)
                                    }
                                    position = it
                                }
                                sliderPosition = null
                            },
                            modifier = Modifier.padding(horizontal = 20.dp),
                            colors = PlayerSliderColors.getSliderColors(accentSecondary, playerBackground, useDarkTheme),
                            isPlaying = effectiveIsPlaying,
                        )
                    } else {
                        WavySlider(
                            value = safeSliderValue,
                            valueRange = safeSliderRange,
                            onValueChange = {
                                sliderPosition = it.toLong()
                            },
                            onValueChangeFinished = {
                                sliderPosition?.let {
                                    if (isCasting) {
                                        castHandler?.seekTo(it)
                                        lastManualSeekTime = System.currentTimeMillis()
                                    } else {
                                        playerConnection.player.seekTo(it)
                                    }
                                    position = it
                                }
                                sliderPosition = null
                            },
                            colors = PlayerSliderColors.getSliderColors(accentSecondary, playerBackground, useDarkTheme),
                            modifier = Modifier.padding(horizontal = 20.dp),
                            isPlaying = effectiveIsPlaying,
                        )
                    }
                }

                SliderStyle.SLIM -> {
                    val sliderState = remember(safeSliderRange) {
                        SliderState(value = safeSliderValue, trackRange = safeSliderRange)
                    }
                    LaunchedEffect(safeSliderValue) {
                        if (sliderPosition == null) {
                            sliderState.value = safeSliderValue
                        }
                    }
                    Slider(
                        state = sliderState,
                        onValueChange = {
                            sliderPosition = it.toLong()
                        },
                        onValueChangeFinished = {
                            sliderPosition?.let {
                                if (isCasting) {
                                    castHandler?.seekTo(it)
                                    lastManualSeekTime = System.currentTimeMillis()
                                } else {
                                    playerConnection.player.seekTo(it)
                                }
                                position = it
                            }
                            sliderPosition = null
                        },
                        thumb = { Spacer(modifier = Modifier.size(0.dp)) },
                        track = { trackState ->
                            PlayerSliderTrack(
                                sliderState = trackState,
                                colors = PlayerSliderColors.getSliderColors(accentSecondary, playerBackground, useDarkTheme),
                            )
                        },
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }

            Spacer(Modifier.height(2.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
            ) {
                Text(
                    text = makeTimeString(sliderPosition ?: effectivePosition),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = textSecondary,
                    maxLines = 1,
                )

                Text(
                    text = if (duration != C.TIME_UNSET && duration > 0L) makeTimeString(duration) else "",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = textSecondary,
                    maxLines = 1,
                )
            }

            Spacer(Modifier.height(14.dp))

            AnimatedVisibility(
                visible = !isFullScreen,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = shrinkVertically(shrinkTowards = Alignment.Top) + slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            ) {
                val playInteractionSource = remember { MutableInteractionSource() }
                val isPlayPressed by playInteractionSource.collectIsPressedAsState()
                val beatPulse by AudioBeatAnalyzer.beatPulse.collectAsStateWithLifecycle()
                val pressScale by animateFloatAsState(
                    targetValue = if (isPlayPressed) 0.93f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                    label = "playButtonScale",
                )
                val playScale = pressScale * (if (effectiveIsPlaying) 1f + beatPulse * 0.055f else 1f)
                val playActionLabel =
                    if (effectiveIsPlaying) stringResource(R.string.player_pause) else stringResource(R.string.play)

                // Playback Controls: Shuffle, Previous, prominent Play/Pause, Next, Repeat.
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(48.dp),
                    ) {
                        IconButton(
                            onClick = {
                                playerConnection.player.shuffleModeEnabled = !shuffleModeEnabled
                            },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.shuffle),
                                contentDescription = stringResource(R.string.toggle_shuffle_desc),
                                tint = if (shuffleModeEnabled) accentSecondary else textPrimary.copy(alpha = 0.72f),
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        if (shuffleModeEnabled) {
                            Box(
                                modifier =
                                    Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 3.dp)
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(accentSecondary),
                            )
                        }
                    }

                    IconButton(
                        onClick = playerConnection::seekToPrevious,
                        enabled = canSkipPrevious,
                        modifier = Modifier.size(52.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.skip_previous),
                            contentDescription = stringResource(R.string.previous),
                            tint = if (canSkipPrevious) textPrimary else textPrimary.copy(alpha = 0.35f),
                            modifier = Modifier.size(32.dp),
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .size(72.dp)
                                .scale(playScale)
                                .shadow(
                                    elevation = 20.dp,
                                    shape = CircleShape,
                                    ambientColor = accentDeep,
                                    spotColor = accentSecondary,
                                )
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(accentDeep, accentSecondary)),
                                )
                                .clickable(
                                    interactionSource = playInteractionSource,
                                    indication = null,
                                    role = Role.Button,
                                    onClickLabel = playActionLabel,
                                ) {
                                    if (isCasting) {
                                        if (castIsPlaying) {
                                            castHandler?.pause()
                                        } else {
                                            castHandler?.play()
                                        }
                                    } else if (playbackState == STATE_ENDED) {
                                        playerConnection.player.seekTo(0, 0)
                                        playerConnection.player.playWhenReady = true
                                    } else {
                                        playerConnection.togglePlayPause()
                                    }
                                }
                                .focusRequester(focusRequester),
                    ) {
                        Icon(
                            painter =
                                painterResource(
                                    when {
                                        playbackState == STATE_ENDED -> R.drawable.replay
                                        effectiveIsPlaying -> R.drawable.pause
                                        else -> R.drawable.play
                                    },
                                ),
                            contentDescription = playActionLabel,
                            tint = Color.White,
                            modifier = Modifier.size(34.dp),
                        )
                    }

                    IconButton(
                        onClick = playerConnection::seekToNext,
                        enabled = canSkipNext,
                        modifier = Modifier.size(52.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.skip_next),
                            contentDescription = stringResource(R.string.next),
                            tint = if (canSkipNext) textPrimary else textPrimary.copy(alpha = 0.35f),
                            modifier = Modifier.size(32.dp),
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(48.dp),
                    ) {
                        IconButton(
                            onClick = {
                                playerConnection.player.toggleRepeatMode()
                            },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                painter =
                                    painterResource(
                                        when (repeatMode) {
                                            Player.REPEAT_MODE_ONE -> R.drawable.repeat_one
                                            else -> R.drawable.repeat
                                        },
                                    ),
                                contentDescription = stringResource(R.string.toggle_repeat_desc),
                                tint = if (repeatMode != Player.REPEAT_MODE_OFF) accentSecondary else textPrimary.copy(alpha = 0.72f),
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        if (repeatMode != Player.REPEAT_MODE_OFF) {
                            Box(
                                modifier =
                                    Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 3.dp)
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(accentSecondary),
                            )
                        }
                    }
                }
            }
        }

        val currentSliderPosition by rememberUpdatedState(sliderPosition)
        val sliderPositionProvider = remember { { currentSliderPosition } }
        val isExpandedProvider = remember(state) { { state.isExpanded } }

        val lyricsPane: @Composable () -> Unit = {
            Box(modifier = Modifier.fillMaxSize()) {
                InlineLyricsView(
                    mediaMetadata = mediaMetadata,
                    showLyrics = true,
                    positionProvider = { effectivePosition },
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    IconButton(
                        onClick = { isFullScreen = !isFullScreen },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.fullscreen),
                            contentDescription = stringResource(R.string.toggle_fullscreen_lyrics),
                            tint = textPrimary.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = {
                            val currentMeta = mediaMetadata ?: return@IconButton
                            menuState.show {
                                LyricsMenu(
                                    lyricsProvider = { currentLyrics },
                                    songProvider = { currentSong?.song },
                                    mediaMetadataProvider = { currentMeta },
                                    onDismiss = menuState::dismiss,
                                    onShowOffsetDialog = {
                                        bottomSheetPageState.show {
                                            ShowOffsetDialog(
                                                songProvider = { currentSong?.song },
                                            )
                                        }
                                    },
                                )
                            }
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.tune),
                            contentDescription = stringResource(R.string.lyrics_options),
                            tint = textPrimary.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        when (LocalConfiguration.current.orientation) {
            Configuration.ORIENTATION_LANDSCAPE -> {
                val density = LocalDensity.current
                val verticalPadding =
                    max(
                        WindowInsets.systemBars.getTop(density),
                        WindowInsets.systemBars.getBottom(density),
                    )
                val verticalPaddingDp = with(density) { verticalPadding.toDp() }
                val verticalWindowInsets = WindowInsets(left = 0.dp, top = verticalPaddingDp, right = 0.dp, bottom = verticalPaddingDp)

                Row(
                    modifier =
                        Modifier
                            .windowInsetsPadding(
                                WindowInsets.systemBars.only(WindowInsetsSides.Horizontal).add(verticalWindowInsets),
                            )
                            .padding(bottom = 16.dp)
                            .fillMaxSize(),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .weight(1f)
                                .nestedScroll(state.preUpPostDownNestedScrollConnection),
                    ) {
                        AnimatedContent(
                            targetState = showInlineLyrics,
                            label = "Lyrics",
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                        ) { showLyrics ->
                            if (showLyrics) {
                                lyricsPane()
                            } else {
                                Thumbnail(
                                    sliderPositionProvider = sliderPositionProvider,
                                    modifier = Modifier.animateContentSize(),
                                    isPlayerExpanded = isExpandedProvider,
                                    isLandscape = true,
                                    accentColor = accentPrimary,
                                    accentSecondaryColor = accentSecondary,
                                    textColorOverride = Color.White,
                                )
                            }
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier =
                            Modifier
                                .weight(if (showInlineLyrics) 0.72f else 1f, false)
                                .animateContentSize(),
                    ) {
                        if (!isFullScreen) {
                            PlayerTopHeader(
                                textColor = Color.White,
                                onCollapse = { state.collapseSoft() },
                            )
                        }

                        Spacer(Modifier.weight(1f))

                        mediaMetadata?.let {
                            controlsContent(it)
                        }

                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            else -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(
                                WindowInsets.systemBars.only(
                                    WindowInsetsSides.Horizontal + WindowInsetsSides.Top + WindowInsetsSides.Bottom,
                                ),
                            ),
                ) {
                    if (!isFullScreen) {
                        PlayerTopHeader(
                            textColor = Color.White,
                            onCollapse = { state.collapseSoft() },
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                    ) {
                        AnimatedContent(
                            targetState = showInlineLyrics,
                            label = "Lyrics",
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                        ) { showLyrics ->
                            if (showLyrics) {
                                lyricsPane()
                            } else {
                                Thumbnail(
                                    sliderPositionProvider = sliderPositionProvider,
                                    modifier = Modifier.nestedScroll(state.preUpPostDownNestedScrollConnection),
                                    isPlayerExpanded = isExpandedProvider,
                                    accentColor = accentPrimary,
                                    accentSecondaryColor = accentSecondary,
                                    textColorOverride = Color.White,
                                )
                            }
                        }
                    }

                    mediaMetadata?.let {
                        controlsContent(it)
                    }

                    // Comfortable thumb-zone bottom clearance above the system gesture bar.
                    Spacer(Modifier.height(52.dp))
                }
            }
        }

        Queue(
            state = queueSheetState,
            playerBottomSheetState = state,
            background = if (useBlackBackground) Color.Black else Color(0xFF060814),
            pureBlack = useBlackBackground,
            accentColor = accentSecondary,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun InlineLyricsView(
    mediaMetadata: MediaMetadata?,
    showLyrics: Boolean,
    positionProvider: () -> Long,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val currentLyrics by playerConnection.currentLyrics.collectAsStateWithLifecycle(initialValue = null)
    val queueWindows by playerConnection.queueWindows.collectAsStateWithLifecycle(initialValue = emptyList())
    val currentWindowIndex by playerConnection.currentWindowIndex.collectAsStateWithLifecycle(initialValue = -1)
    val lyrics = remember(currentLyrics) { currentLyrics?.lyrics?.trim() }
    val context = LocalContext.current
    val database = LocalDatabase.current
    val coroutineScope = rememberCoroutineScope()

    var appInForeground by remember {
        mutableStateOf(
            ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED),
        )
    }
    DisposableEffect(Unit) {
        val lifecycle = ProcessLifecycleOwner.get().lifecycle
        val observer =
            LifecycleEventObserver { _, _ ->
                appInForeground = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
            }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    val nextMetadata =
        remember(queueWindows, currentWindowIndex) {
            if (currentWindowIndex >= 0 && currentWindowIndex + 1 < queueWindows.size) {
                queueWindows[currentWindowIndex + 1].mediaItem.metadata
            } else {
                null
            }
        }

    LaunchedEffect(mediaMetadata?.id, currentLyrics) {
        if (mediaMetadata != null && currentLyrics == null) {
            delay(500)
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    val entryPoint =
                        EntryPointAccessors.fromApplication(
                            context.applicationContext,
                            com.gungun.music.di.LyricsHelperEntryPoint::class.java,
                        )
                    val lyricsHelper = entryPoint.lyricsHelper()
                    val fetchedLyricsWithProvider = lyricsHelper.getLyrics(mediaMetadata)
                    database.query {
                        upsert(LyricsEntity(mediaMetadata.id, fetchedLyricsWithProvider.lyrics, fetchedLyricsWithProvider.provider))
                    }
                } catch (e: Exception) {
                    // Handle error
                }
            }
        }
    }

    // Prefetch lyrics for the next queue item only while the lyrics pane is visible, the app is in the
    // foreground, and the current track's lyrics row has finished loading (avoids competing with the
    // active fetch).
    LaunchedEffect(
        nextMetadata?.id,
        showLyrics,
        appInForeground,
        mediaMetadata?.id,
        currentLyrics,
    ) {
        if (!showLyrics || !appInForeground || nextMetadata == null) return@LaunchedEffect
        val loadedForCurrent =
            currentLyrics?.let { lyrics ->
                mediaMetadata == null || lyrics.id == mediaMetadata.id
            } == true
        if (mediaMetadata != null && !loadedForCurrent) return@LaunchedEffect
        val nextId = nextMetadata.id
        delay(400)
        if (!showLyrics || !appInForeground || !isActive) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            try {
                val existing = database.lyrics(nextId).first()
                if (existing != null) return@withContext
                val entryPoint =
                    EntryPointAccessors.fromApplication(
                        context.applicationContext,
                        com.gungun.music.di.LyricsHelperEntryPoint::class.java,
                    )
                val lyricsHelper = entryPoint.lyricsHelper()
                val fetched = lyricsHelper.getLyrics(nextMetadata)
                database.query {
                    upsert(LyricsEntity(nextId, fetched.lyrics, fetched.provider))
                }
            } catch (_: Exception) {
            }
        }
    }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        when {
            lyrics == null -> {
                ContainedLoadingIndicator()
            }

            lyrics == LyricsEntity.LYRICS_NOT_FOUND -> {
                Text(
                    text = stringResource(R.string.lyrics_not_found),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                )
            }

            else -> {
                val lyricsContent: @Composable () -> Unit = {
                    Lyrics(
                        sliderPositionProvider = positionProvider,
                        modifier = Modifier.padding(horizontal = 24.dp),
                        showLyrics = showLyrics,
                    )
                }
                ProvideTextStyle(
                    value =
                        MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                        ),
                ) {
                    lyricsContent()
                }
            }
        }
    }
}

@Composable
private fun PlayerWaveformVisualizer(
    isPlaying: Boolean,
    accentPrimary: Color,
    accentSecondary: Color,
    modifier: Modifier = Modifier,
) {
    val barCount = AudioBeatAnalyzer.BAR_COUNT
    val displayLevels = remember { FloatArray(barCount) }
    var frameTick by remember { mutableLongStateOf(0L) }

    DisposableEffect(Unit) {
        AudioBeatAnalyzer.registerObserver()
        onDispose { AudioBeatAnalyzer.unregisterObserver() }
    }

    // Smooth 60-120Hz exponential interpolation driven purely by real decoded PCM FFT energy,
    // reading StateFlow.value directly inside withFrameNanos for zero recompositions.
    LaunchedEffect(isPlaying) {
        var lastNanos = 0L
        while (isActive) {
            androidx.compose.runtime.withFrameNanos { nowNanos ->
                val dtSec =
                    if (lastNanos == 0L) 0.016f
                    else ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
                lastNanos = nowNanos

                val attackAlpha = (1f - kotlin.math.exp(-dtSec * 30f)).coerceIn(0f, 1f)
                val releaseAlpha = (1f - kotlin.math.exp(-dtSec * 12f)).coerceIn(0f, 1f)
                val currentTargets = AudioBeatAnalyzer.levels.value

                for (i in 0 until barCount) {
                    val goal = if (isPlaying && i < currentTargets.size) currentTargets[i] else 0f
                    val cur = displayLevels[i]
                    val k = if (goal > cur) attackAlpha else releaseAlpha
                    val next = cur + (goal - cur) * k
                    displayLevels[i] = if (next < 0.003f) 0f else next
                }
                frameTick = nowNanos
            }
        }
    }

    Canvas(
        modifier =
            modifier
                .height(36.dp),
    ) {
        // Read frameTick inside draw scope so only the Canvas redraws each frame (zero recompositions).
        if (frameTick < 0L) return@Canvas

        val totalWidth = size.width * 0.68f
        val startX = (size.width - totalWidth) / 2f
        val slot = totalWidth / barCount
        val barWidth = (slot * 0.50f).coerceAtLeast(2.5.dp.toPx())
        val centerIdx = (barCount - 1) / 2f
        val maxBarHeight = size.height * 0.94f
        val baseHeight = maxOf(barWidth, size.height * 0.14f)
        val brush =
            Brush.horizontalGradient(
                listOf(
                    accentPrimary.copy(alpha = 0.34f),
                    accentPrimary,
                    accentSecondary,
                    accentPrimary.copy(alpha = 0.34f),
                ),
            )

        for (i in 0 until barCount) {
            val dist = kotlin.math.abs(i - centerIdx) / centerIdx
            // Mild natural arch envelope while letting real bass/mid/treble FFT energy lead each bar.
            val envelope = (1f - dist * dist * 0.38f).coerceIn(0.62f, 1f)
            val energy = displayLevels[i].coerceIn(0f, 1f)
            val heightPx = (baseHeight + (maxBarHeight - baseHeight) * energy * envelope).coerceIn(barWidth, maxBarHeight)
            val left = startX + i * slot + (slot - barWidth) / 2f
            val top = (size.height - heightPx) / 2f
            drawRoundRect(
                brush = brush,
                topLeft = Offset(left, top),
                size = Size(barWidth, heightPx),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
            // Crisp bright crest glint when a bar surges on a drum/vocal hit.
            if (energy > 0.62f) {
                val glowAlpha = ((energy - 0.62f) / 0.38f) * 0.42f
                drawRoundRect(
                    color = Color.White.copy(alpha = glowAlpha),
                    topLeft = Offset(left, top),
                    size = Size(barWidth, heightPx),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                )
            }
        }
    }
}
