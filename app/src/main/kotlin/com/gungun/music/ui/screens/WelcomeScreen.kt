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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gungun.music.R
import com.gungun.music.models.MusicLanguages
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin

private val WelcomeCoral = Color(0xFFFF2D65)
private val WelcomeSunset = Color(0xFFFF6E4E)
private val WelcomePlum = Color(0xFF8B5CF6)
private val WelcomeObsidian = Color(0xFF0A090F)
private val WelcomeTextSecondary = Color(0xFFB9B5C7)

private val FeaturedWelcomeLanguageCodes = listOf(
    "hi", "bn", "en", "pa", "ta", "te", "ml", "kn", "mr", "gu", "bho", "as", "or", "raj", "bgc", "ur",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WelcomeScreen(
    initialLanguages: Set<String>,
    onFinish: (selectedLanguages: Set<String>) -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    var selectedLanguages by remember(initialLanguages) { mutableStateOf(initialLanguages) }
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
            onFinish(selectedLanguages)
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF140D18),
                        WelcomeObsidian,
                        Color(0xFF060509),
                    ),
                ),
            ),
    ) {
        // Subtle drifting ambient aurora glows matching Gungun Music's coral + violet identity.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val coralCenter = Offset(
                x = size.width * (0.28f + 0.36f * drift),
                y = size.height * (0.22f + 0.08f * drift),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(WelcomeCoral.copy(alpha = 0.24f), Color.Transparent),
                    center = coralCenter,
                    radius = size.width * 0.78f,
                ),
                center = coralCenter,
                radius = size.width * 0.78f,
            )

            val orangeCenter = Offset(
                x = size.width * (0.82f - 0.26f * drift),
                y = size.height * (0.58f - 0.10f * drift),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(WelcomeSunset.copy(alpha = 0.15f), Color.Transparent),
                    center = orangeCenter,
                    radius = size.width * 0.68f,
                ),
                center = orangeCenter,
                radius = size.width * 0.68f,
            )

            val plumCenter = Offset(
                x = size.width * 0.5f,
                y = size.height * 0.92f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(WelcomePlum.copy(alpha = 0.16f), Color.Transparent),
                    center = plumCenter,
                    radius = size.width * 0.85f,
                ),
                center = plumCenter,
                radius = size.width * 0.85f,
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && pagerState.currentPage != 1) {
                        when (event.key) {
                            Key.DirectionRight -> {
                                if (pagerState.currentPage < 2) {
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
            // Top bar: page progress pills + Skip (centered max-width for TV & tablet)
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
                    repeat(3) { index ->
                        val active = pagerState.currentPage == index
                        val width by animateDpAsState(
                            targetValue = if (active) 28.dp else 8.dp,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "indicatorWidth",
                        )
                        val color by animateColorAsState(
                            targetValue = if (active) WelcomeCoral else Color.White.copy(alpha = 0.24f),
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

                if (pagerState.currentPage < 2) {
                    TextButton(
                        onClick = { onFinish(selectedLanguages) },
                        modifier = Modifier
                            .height(48.dp)
                            .onFocusChanged { skipFocused = it.isFocused }
                            .then(
                                if (skipFocused) {
                                    Modifier.border(1.5.dp, Color.White, CircleShape)
                                } else {
                                    Modifier
                                },
                            ),
                    ) {
                        Text(
                            text = stringResource(R.string.welcome_skip),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (skipFocused) Color.White else WelcomeTextSecondary,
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
                        0 -> WelcomeHeroPage(wavePhase = wavePhase)
                        1 -> WelcomeLanguagesPage(
                            selectedLanguages = selectedLanguages,
                            onToggleLanguage = { code ->
                                selectedLanguages =
                                    if (code in selectedLanguages) selectedLanguages - code else selectedLanguages + code
                            },
                            onApplyPreset = { codes ->
                                selectedLanguages = codes
                            },
                        )
                        else -> WelcomeHighlightsPage()
                    }
                }
            }

            // Bottom primary CTA
            val isLastPage = pagerState.currentPage == 2
            val interactionSource = remember { MutableInteractionSource() }
            val pressed by interactionSource.collectIsPressedAsState()
            val ctaScale by animateFloatAsState(
                targetValue = if (pressed) 0.96f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "welcomeCtaScale",
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 8.dp, bottom = 28.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .scale(ctaScale * (if (ctaFocused) 1.03f else 1f))
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(listOf(WelcomeCoral, WelcomeSunset)),
                        )
                        .then(
                            if (ctaFocused) {
                                Modifier.border(2.dp, Color.White, CircleShape)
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
                                onFinish(selectedLanguages)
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
                                color = Color.White,
                            )
                            Icon(
                                painter = painterResource(if (last) R.drawable.play else R.drawable.arrow_forward),
                                contentDescription = null,
                                tint = Color.White,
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
private fun WelcomeHeroPage(wavePhase: Float) {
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
        // Brand emblem framed by softly pulsing soundwave bars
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
                                WelcomeCoral.copy(alpha = 0.28f),
                                WelcomeSunset.copy(alpha = 0.20f),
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
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF2B131D), Color(0xFF130F17), Color(0xFF0E0B12)),
                        ),
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                WelcomeCoral.copy(alpha = 0.55f),
                                Color.White.copy(alpha = 0.14f),
                                WelcomeSunset.copy(alpha = 0.45f),
                            ),
                        ),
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
            color = WelcomeSunset,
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
                brush = Brush.horizontalGradient(listOf(Color.White, Color(0xFFFFD6E0), Color(0xFFFFC1B0))),
            ),
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(R.string.welcome_tagline),
            style = MaterialTheme.typography.bodyLarge,
            color = WelcomeTextSecondary,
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
                    color = Color.White.copy(alpha = 0.88f),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
        }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WelcomeLanguagesPage(
    selectedLanguages: Set<String>,
    onToggleLanguage: (String) -> Unit,
    onApplyPreset: (Set<String>) -> Unit,
) {
    val languages = remember {
        FeaturedWelcomeLanguageCodes.mapNotNull { MusicLanguages.getByCode(it) }
    }
    var selectedStateCode by remember { mutableStateOf<String?>(null) }

    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
        Spacer(modifier = Modifier.height(24.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(WelcomeCoral.copy(alpha = 0.16f))
                .border(1.dp, WelcomeCoral.copy(alpha = 0.35f), RoundedCornerShape(20.dp)),
        ) {
            Icon(
                painter = painterResource(R.drawable.music_note),
                contentDescription = null,
                tint = WelcomeCoral,
                modifier = Modifier.size(30.dp),
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = stringResource(R.string.welcome_languages_title),
            style = MaterialTheme.typography.headlineLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                lineHeight = 32.sp,
            ),
            color = Color.White,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.welcome_languages_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = WelcomeTextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = stringResource(R.string.music_languages_state_picker_label),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = WelcomeTextSecondary,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
        ) {
            MusicLanguages.INDIAN_STATE_PRESETS.forEach { preset ->
                val isStateSelected = selectedStateCode == preset.code
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(38.dp)
                        .clip(CircleShape)
                        .background(
                            if (isStateSelected) WelcomeCoral.copy(alpha = 0.28f)
                            else Color.White.copy(alpha = 0.06f),
                        )
                        .border(
                            1.dp,
                            if (isStateSelected) WelcomeCoral.copy(alpha = 0.9f)
                            else Color.White.copy(alpha = 0.14f),
                            CircleShape,
                        )
                        .clickable {
                            selectedStateCode = preset.code
                            onApplyPreset(preset.languageCodes)
                        }
                        .padding(horizontal = 14.dp),
                ) {
                    Text(
                        text = preset.name,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isStateSelected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (isStateSelected) Color.White else WelcomeTextSecondary,
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            languages.forEach { lang ->
                val isSelected = lang.code in selectedLanguages
                var pillFocused by remember { mutableStateOf(false) }
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) WelcomeCoral.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f),
                    animationSpec = tween(180),
                    label = "langBg",
                )
                val borderColor by animateColorAsState(
                    targetValue = when {
                        pillFocused -> Color.White
                        isSelected -> WelcomeCoral.copy(alpha = 0.85f)
                        else -> Color.White.copy(alpha = 0.12f)
                    },
                    animationSpec = tween(180),
                    label = "langBorder",
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .scale(if (pillFocused) 1.05f else 1f)
                        .clip(CircleShape)
                        .background(bgColor)
                        .border(if (pillFocused) 2.dp else 1.dp, borderColor, CircleShape)
                        .onFocusChanged { pillFocused = it.isFocused }
                        .clickable { onToggleLanguage(lang.code) }
                        .padding(horizontal = 16.dp),
                ) {
                    if (isSelected) {
                        Icon(
                            painter = painterResource(R.drawable.check),
                            contentDescription = null,
                            tint = WelcomeSunset,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(
                        text = lang.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        maxLines = 1,
                    )
                    if (lang.nativeName != lang.name) {
                        Text(
                            text = lang.nativeName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) Color.White.copy(alpha = 0.86f) else WelcomeTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun WelcomeHighlightsPage() {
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
                color = Color.White,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.welcome_features_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = WelcomeTextSecondary,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(24.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                WelcomeFeatureCard(
                    icon = R.drawable.graphic_eq,
                    accent = WelcomeCoral,
                    title = stringResource(R.string.welcome_feature_beats_title),
                    subtitle = stringResource(R.string.welcome_feature_beats_desc),
                )
                WelcomeFeatureCard(
                    icon = R.drawable.queue_music,
                    accent = WelcomeSunset,
                    title = stringResource(R.string.welcome_feature_offline_title),
                    subtitle = stringResource(R.string.welcome_feature_offline_desc),
                )
                WelcomeFeatureCard(
                    icon = R.drawable.trending_up,
                    accent = WelcomePlum,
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
    val shape = RoundedCornerShape(20.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = 0.18f)),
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
                color = Color.White,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = WelcomeTextSecondary,
            )
        }
    }
}
