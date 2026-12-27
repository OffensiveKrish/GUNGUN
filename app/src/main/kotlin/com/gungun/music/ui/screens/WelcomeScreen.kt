/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gungun.music.R
import com.gungun.music.models.MusicGenres
import com.gungun.music.models.MusicLanguages
import com.gungun.music.ui.component.GenreVisualGrid
import com.gungun.music.ui.component.LanguageVisualGrid
import com.gungun.music.ui.theme.GungunAtmosphericBackdrop
import com.gungun.music.ui.theme.LocalGungunGlass
import com.gungun.music.ui.theme.complementaryThemeColor
import com.gungun.music.ui.theme.gungunGlassSurface
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun WelcomeScreen(
    initialLanguages: Set<String>,
    initialGenres: Set<String> = emptySet(),
    onFinish: (selectedLanguages: Set<String>, selectedGenres: Set<String>) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val glass = LocalGungunGlass.current
    val isDark = glass.isDark || colorScheme.surface.luminance() < 0.5f
    val accentPrimary = colorScheme.primary
    val accentSecondary = remember(accentPrimary) { complementaryThemeColor(accentPrimary) }
    val ctaContentColor = if (accentPrimary.luminance() > 0.58f) Color.Black else Color.White

    val pageCount = 4
    val lastPageIndex = pageCount - 1
    val pagerState = rememberPagerState(pageCount = { pageCount })
    val scope = rememberCoroutineScope()
    var selectedLanguages by remember(initialLanguages) {
        mutableStateOf(MusicLanguages.sanitize(initialLanguages))
    }
    var selectedGenres by remember(initialGenres) {
        mutableStateOf(MusicGenres.sanitize(initialGenres))
    }
    val primaryCtaFocus = remember { FocusRequester() }
    var skipFocused by remember { mutableStateOf(false) }
    var ctaFocused by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        runCatching { primaryCtaFocus.requestFocus() }
    }

    BackHandler {
        if (pagerState.currentPage > 0) {
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
        } else {
            onFinish(selectedLanguages, selectedGenres)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "welcomeAmbient")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glowDrift",
    )
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wavePhase",
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Follows the centralized system/selected Gungun theme automatically.
        GungunAtmosphericBackdrop(
            pureBlack = glass.pureBlack,
            modifier = Modifier.matchParentSize(),
        )

        if (!glass.pureBlack) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val primaryCenter = Offset(
                    x = size.width * (0.28f + 0.36f * drift),
                    y = size.height * (0.22f + 0.08f * drift),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentPrimary.copy(alpha = if (isDark) 0.22f else 0.14f), Color.Transparent),
                        center = primaryCenter,
                        radius = size.width * 0.78f,
                    ),
                    center = primaryCenter,
                    radius = size.width * 0.78f,
                )

                val companionCenter = Offset(
                    x = size.width * (0.82f - 0.26f * drift),
                    y = size.height * (0.58f - 0.10f * drift),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentSecondary.copy(alpha = if (isDark) 0.16f else 0.11f), Color.Transparent),
                        center = companionCenter,
                        radius = size.width * 0.68f,
                    ),
                    center = companionCenter,
                    radius = size.width * 0.68f,
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && pagerState.currentPage !in 1..2) {
                        when (event.key) {
                            Key.DirectionRight -> {
                                if (pagerState.currentPage < lastPageIndex) {
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                    true
                                } else {
                                    false
                                }
                            }
                            Key.DirectionLeft -> {
                                if (pagerState.currentPage > 0) {
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                    true
                                } else {
                                    false
                                }
                            }
                            else -> false
                        }
                    } else {
                        false
                    }
                }
                .windowInsetsPadding(
                    WindowInsets.systemBars.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Top + WindowInsetsSides.Bottom,
                    ),
                ),
        ) {
            // Top bar: page progress pills + Skip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(pageCount) { index ->
                        val active = pagerState.currentPage == index
                        val width by animateDpAsState(
                            targetValue = if (active) 28.dp else 8.dp,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "indicatorWidth",
                        )
                        val color by animateColorAsState(
                            targetValue = if (active) accentPrimary else colorScheme.onSurfaceVariant.copy(alpha = 0.28f),
                            animationSpec = tween(250),
                            label = "indicatorColor",
                        )
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(width)
                                .clip(CircleShape)
                                .background(color),
                        )
                    }
                }

                if (pagerState.currentPage < lastPageIndex) {
                    TextButton(
                        onClick = { onFinish(selectedLanguages, selectedGenres) },
                        modifier = Modifier
                            .height(48.dp)
                            .onFocusChanged { skipFocused = it.isFocused }
                            .then(
                                if (skipFocused) {
                                    Modifier.border(1.5.dp, accentPrimary, CircleShape)
                                } else {
                                    Modifier
                                },
                            ),
                    ) {
                        Text(
                            text = stringResource(R.string.welcome_skip),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (skipFocused) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(48.dp))
                }
            }

            // Swipeable pages
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { page ->
                val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).coerceIn(-1f, 1f)
                val alphaFactor = (1f - abs(pageOffset) * 0.45f).coerceIn(0.55f, 1f)
                val scaleFactor = (1f - abs(pageOffset) * 0.05f).coerceIn(0.95f, 1f)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = alphaFactor
                            scaleX = scaleFactor
                            scaleY = scaleFactor
                        },
                ) {
                    when (page) {
                        0 -> WelcomeHeroPage(
                            wavePhase = wavePhase,
                            accentPrimary = accentPrimary,
                            accentSecondary = accentSecondary,
                        )
                        1 -> WelcomeLanguagesPage(
                            selectedLanguages = selectedLanguages,
                            accentPrimary = accentPrimary,
                            onToggleLanguage = { code ->
                                selectedLanguages =
                                    if (code in selectedLanguages) selectedLanguages - code else selectedLanguages + code
                            },
                        )
                        2 -> WelcomeGenresPage(
                            selectedGenres = selectedGenres,
                            accentPrimary = accentPrimary,
                            onToggleGenre = { id ->
                                selectedGenres =
                                    if (id in selectedGenres) selectedGenres - id else selectedGenres + id
                            },
                        )
                        else -> WelcomeHighlightsPage(
                            accentPrimary = accentPrimary,
                            accentSecondary = accentSecondary,
                        )
                    }
                }
            }

            // Bottom navigation row: optional Previous + primary Next / Get Started CTA
            val isLastPage = pagerState.currentPage == lastPageIndex
            val showPrevious = pagerState.currentPage > 0
            val interactionSource = remember { MutableInteractionSource() }
            val pressed by interactionSource.collectIsPressedAsState()
            val ctaScale by animateFloatAsState(
                targetValue = if (pressed) 0.96f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "welcomeCtaScale",
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 8.dp, bottom = 28.dp),
            ) {
                if (showPrevious) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(54.dp)
                            .clip(CircleShape)
                            .background(glass.pillSurfaceColor)
                            .border(1.dp, glass.glassBorderBrush, CircleShape)
                            .clickable(role = Role.Button) {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            }
                            .padding(horizontal = 22.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.welcome_previous),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colorScheme.onSurface,
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .scale(ctaScale * (if (ctaFocused) 1.03f else 1f))
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(listOf(accentPrimary, accentSecondary)),
                        )
                        .then(
                            if (ctaFocused) {
                                Modifier.border(2.dp, colorScheme.onSurface, CircleShape)
                            } else {
                                Modifier
                            },
                        )
                        .focusRequester(primaryCtaFocus)
                        .onFocusChanged { ctaFocused = it.isFocused }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Button,
                        ) {
                            if (isLastPage) {
                                onFinish(selectedLanguages, selectedGenres)
                            } else {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            }
                        },
                ) {
                    AnimatedContent(
                        targetState = isLastPage,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(180)) },
                        label = "welcomeCtaLabel",
                    ) { last ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(
                                    if (last) R.string.welcome_get_started else R.string.welcome_continue,
                                ),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.2.sp,
                                ),
                                color = ctaContentColor,
                            )
                            Icon(
                                painter = painterResource(if (last) R.drawable.play else R.drawable.arrow_forward),
                                contentDescription = null,
                                tint = ctaContentColor,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WelcomeHeroPage(
    wavePhase: Float,
    accentPrimary: Color,
    accentSecondary: Color,
) {
    val colorScheme = MaterialTheme.colorScheme
    val glass = LocalGungunGlass.current

    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 12.dp),
        ) {
            // Original Gungun brand emblem framed by softly pulsing theme-colored soundwave bars
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(196.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val count = 17
                    val barW = 4.dp.toPx()
                    val gap = 6.dp.toPx()
                    val totalW = count * barW + (count - 1) * gap
                    val startX = (size.width - totalW) / 2f
                    val maxH = size.height * 0.56f
                    val cy = size.height / 2f
                    for (i in 0 until count) {
                        val dist = abs(i - count / 2f) / (count / 2f)
                        val env = (1f - dist * dist * 0.72f).coerceIn(0.24f, 1f)
                        val pulse = 0.35f + 0.65f * (0.5f + 0.5f * sin((wavePhase + i * 0.52f).toDouble()).toFloat())
                        val h = (maxH * env * pulse).coerceAtLeast(barW)
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(
                                    accentPrimary.copy(alpha = 0.32f),
                                    accentSecondary.copy(alpha = 0.24f),
                                ),
                            ),
                            topLeft = Offset(startX + i * (barW + gap), cy - h / 2f),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                        )
                    }
                }

                val badgeShape = RoundedCornerShape(36.dp)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(124.dp)
                        .clip(badgeShape)
                        .background(
                            // Preserves the dark brand badge behind Gungun's original ribbon emblem.
                            Brush.radialGradient(
                                colors = listOf(Color(0xFF2B131D), Color(0xFF130F17), Color(0xFF0E0B12)),
                            ),
                        )
                        .border(
                            width = 1.2.dp,
                            brush = glass.glassBorderBrush,
                            shape = badgeShape,
                        ),
                ) {
                    Image(
                        painter = painterResource(R.drawable.gungun_music_symbol),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(84.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = stringResource(R.string.welcome_eyebrow),
                style = MaterialTheme.typography.labelLarge.copy(
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = accentPrimary,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.welcome_brand_title),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 36.sp,
                    lineHeight = 42.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.8).sp,
                    brush = Brush.horizontalGradient(
                        listOf(colorScheme.onBackground, accentPrimary),
                    ),
                ),
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.welcome_tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp),
            )

            Spacer(modifier = Modifier.height(28.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                listOf(
                    R.string.welcome_chip_ad_free,
                    R.string.welcome_chip_lyrics,
                    R.string.welcome_chip_offline,
                    R.string.welcome_chip_languages,
                ).forEach { labelRes ->
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = colorScheme.onSurface,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(glass.pillSurfaceColor)
                            .border(1.dp, glass.glassBorderSubtleBrush, CircleShape)
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeLanguagesPage(
    selectedLanguages: Set<String>,
    accentPrimary: Color,
    onToggleLanguage: (String) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.Start,
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
        ) {
            Text(
                text = stringResource(R.string.welcome_languages_title),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    lineHeight = 30.sp,
                ),
                color = colorScheme.onBackground,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.welcome_languages_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                )
                if (selectedLanguages.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.personalization_selected_count, selectedLanguages.size),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = accentPrimary,
                        maxLines = 1,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LanguageVisualGrid(
                selectedLanguages = selectedLanguages,
                onToggleLanguage = onToggleLanguage,
                columns = 3,
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun WelcomeGenresPage(
    selectedGenres: Set<String>,
    accentPrimary: Color,
    onToggleGenre: (String) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.Start,
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
        ) {
            Text(
                text = stringResource(R.string.welcome_genres_title),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    lineHeight = 30.sp,
                ),
                color = colorScheme.onBackground,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.welcome_genres_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                )
                if (selectedGenres.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.personalization_selected_count, selectedGenres.size),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = accentPrimary,
                        maxLines = 1,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            GenreVisualGrid(
                selectedGenres = selectedGenres,
                onToggleGenre = onToggleGenre,
                columns = 2,
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun WelcomeHighlightsPage(
    accentPrimary: Color,
    accentSecondary: Color,
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.gungun_music_symbol),
                contentDescription = stringResource(R.string.app_name),
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(64.dp),
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = stringResource(R.string.welcome_features_title),
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    lineHeight = 32.sp,
                ),
                color = colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.welcome_features_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(24.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                WelcomeFeatureCard(
                    icon = R.drawable.graphic_eq,
                    accent = accentPrimary,
                    title = stringResource(R.string.welcome_feature_beats_title),
                    subtitle = stringResource(R.string.welcome_feature_beats_desc),
                )
                WelcomeFeatureCard(
                    icon = R.drawable.queue_music,
                    accent = accentSecondary,
                    title = stringResource(R.string.welcome_feature_offline_title),
                    subtitle = stringResource(R.string.welcome_feature_offline_desc),
                )
                WelcomeFeatureCard(
                    icon = R.drawable.trending_up,
                    accent = colorScheme.tertiary,
                    title = stringResource(R.string.welcome_feature_recap_title),
                    subtitle = stringResource(R.string.welcome_feature_recap_desc),
                )
            }
        }
    }
}

@Composable
private fun WelcomeFeatureCard(
    icon: Int,
    accent: Color,
    title: String,
    subtitle: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .gungunGlassSurface(shape = RoundedCornerShape(20.dp))
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = 0.16f)),
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(24.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
            )
        }
    }
}
