/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.screens.wrapped.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.gungun.music.R
import java.text.NumberFormat
import kotlin.math.sin

object RecapPalette {
    val BgTop = Color(0xFF1A0E21)
    val BgMid = Color(0xFF0A0912)
    val BgBottom = Color(0xFF05050A)
    val Rose = Color(0xFFFF2D65)
    val Coral = Color(0xFFFF6E4E)
    val Peach = Color(0xFFFFA585)
    val Violet = Color(0xFF8B5CF6)
    val Indigo = Color(0xFF6366F1)
    val Cyan = Color(0xFF38BDF8)
    val Amber = Color(0xFFF59E0B)
    val Muted = Color(0xFFB9B5C7)
    val Subtle = Color(0xFF8E8A9E)
    val CardSurface = Color(0xFF151221)
    val CardBorder = Color.White.copy(alpha = 0.11f)
    val PrimaryGradient = Brush.horizontalGradient(listOf(Rose, Coral))
}

enum class RecapAccent(
    val primary: Color,
    val secondary: Color,
    val topWash: Color,
    val numberBrush: Brush,
) {
    RoseCoral(
        primary = RecapPalette.Rose,
        secondary = RecapPalette.Coral,
        topWash = Color(0xFF1D0E1F),
        numberBrush = Brush.horizontalGradient(listOf(Color.White, Color(0xFFFFC2D1), RecapPalette.Peach)),
    ),
    VioletRose(
        primary = RecapPalette.Violet,
        secondary = RecapPalette.Rose,
        topWash = Color(0xFF160E27),
        numberBrush = Brush.horizontalGradient(listOf(Color.White, Color(0xFFD8C4FF), Color(0xFFFFB4CB))),
    ),
    CoralAmber(
        primary = RecapPalette.Coral,
        secondary = RecapPalette.Amber,
        topWash = Color(0xFF1E1117),
        numberBrush = Brush.horizontalGradient(listOf(Color.White, Color(0xFFFFD0BA), Color(0xFFFFE09E))),
    ),
    IndigoViolet(
        primary = RecapPalette.Indigo,
        secondary = RecapPalette.Cyan,
        topWash = Color(0xFF0E1228),
        numberBrush = Brush.horizontalGradient(listOf(Color.White, Color(0xFFC6D4FF), Color(0xFFA5E8FF))),
    ),
}

fun formatRecapNumber(value: Long): String = NumberFormat.getIntegerInstance().format(value)

fun formatRecapMinutes(ms: Long?): String {
    val safeMs = ms ?: 0L
    if (safeMs <= 0L) return "0 min"
    val minutes = safeMs / 60_000L
    return if (minutes < 1L) "< 1 min" else "${formatRecapNumber(minutes)} min"
}

fun formatBoldMarkup(text: String, highlightColor: Color = Color.White): AnnotatedString =
    buildAnnotatedString {
        val parts = text.split("(?=\\*\\*)|(?<=\\*\\*)".toRegex())
        var isBold = false
        for (part in parts) {
            if (part == "**") {
                isBold = !isBold
            } else {
                withStyle(
                    SpanStyle(
                        fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
                        color = if (isBold) highlightColor else RecapPalette.Muted,
                    ),
                ) {
                    append(part)
                }
            }
        }
    }

@Composable
fun RecapBackdrop(
    accent: RecapAccent = RecapAccent.RoseCoral,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "recapBackdrop")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "orbDrift",
    )

    val dustSeeds = remember {
        listOf(
            Triple(0.14f, 0.22f, 2.2f),
            Triple(0.84f, 0.19f, 1.8f),
            Triple(0.24f, 0.56f, 1.5f),
            Triple(0.78f, 0.48f, 2.4f),
            Triple(0.12f, 0.78f, 1.6f),
            Triple(0.89f, 0.74f, 2.0f),
            Triple(0.47f, 0.14f, 1.4f),
            Triple(0.58f, 0.86f, 1.8f),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(accent.topWash, RecapPalette.BgMid, RecapPalette.BgBottom),
                ),
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val topOrbCenter = Offset(
                x = size.width * (0.24f + 0.36f * drift),
                y = size.height * (0.20f + 0.08f * drift),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.primary.copy(alpha = 0.28f), Color.Transparent),
                    center = topOrbCenter,
                    radius = size.width * 0.82f,
                ),
                center = topOrbCenter,
                radius = size.width * 0.82f,
            )

            val bottomOrbCenter = Offset(
                x = size.width * (0.80f - 0.32f * drift),
                y = size.height * (0.76f - 0.06f * drift),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.secondary.copy(alpha = 0.22f), Color.Transparent),
                    center = bottomOrbCenter,
                    radius = size.width * 0.78f,
                ),
                center = bottomOrbCenter,
                radius = size.width * 0.78f,
            )

            dustSeeds.forEachIndexed { idx, (fx, fy, radiusDp) ->
                val wave = sin((drift * Math.PI * 2 + idx * 0.9)).toFloat()
                val alpha = 0.10f + 0.08f * (wave * 0.5f + 0.5f)
                drawCircle(
                    color = Color.White.copy(alpha = alpha),
                    radius = radiusDp.dp.toPx(),
                    center = Offset(
                        x = size.width * fx,
                        y = size.height * fy + wave * 10.dp.toPx(),
                    ),
                )
            }
        }
    }
}

@Composable
fun RecapEyebrowPill(
    text: String,
    accentColor: Color = RecapPalette.Coral,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.14f))
            .border(1.dp, accentColor.copy(alpha = 0.36f), CircleShape)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(accentColor),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
            ),
            color = Color.White.copy(alpha = 0.92f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun RecapEqualizerPulse(
    accent: RecapAccent = RecapAccent.RoseCoral,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "recapEq")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "eqPhase",
    )

    Row(
        modifier = modifier.height(36.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val barWeights = listOf(0.45f, 0.78f, 1.0f, 0.65f, 0.88f, 0.55f, 0.72f)
        barWeights.forEachIndexed { idx, weight ->
            val h = 10f + 24f * weight * (0.35f + 0.65f * ((sin(phase + idx * 0.85f) + 1f) * 0.5f))
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(h.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(accent.primary, accent.secondary),
                        ),
                    ),
            )
        }
    }
}

@Composable
fun RecapStatHeroPage(
    eyebrow: String,
    title: String,
    targetValue: Long,
    subtitle: String,
    accent: RecapAccent,
    isVisible: Boolean,
    unitLabel: String? = null,
    useBoldMarkup: Boolean = false,
) {
    val animatedValue = remember { Animatable(0f) }
    var shown by remember { mutableStateOf(false) }

    LaunchedEffect(isVisible, targetValue) {
        if (isVisible) {
            shown = true
            animatedValue.snapTo(0f)
            if (targetValue > 0L) {
                animatedValue.animateTo(
                    targetValue = targetValue.toFloat(),
                    animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                )
            }
        }
    }

    val displayValue = formatRecapNumber(animatedValue.value.toLong())
    val fontSize = when {
        displayValue.length <= 3 -> 76.sp
        displayValue.length <= 5 -> 64.sp
        displayValue.length <= 7 -> 52.sp
        else -> 42.sp
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 96.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AnimatedVisibility(
                visible = shown,
                enter = fadeIn(tween(450)) + slideInVertically(tween(450)) { -18 },
            ) {
                RecapEyebrowPill(text = eyebrow, accentColor = accent.primary)
            }

            Spacer(modifier = Modifier.height(22.dp))

            AnimatedVisibility(
                visible = shown,
                enter = fadeIn(tween(520, delayMillis = 90)) + slideInVertically(tween(520, delayMillis = 90)) { 20 },
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 32.sp,
                    ),
                    color = Color.White.copy(alpha = 0.94f),
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            AnimatedVisibility(
                visible = shown,
                enter = fadeIn(tween(560, delayMillis = 170)) + scaleIn(initialScale = 0.88f, animationSpec = tween(560, delayMillis = 170)),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    accent.primary.copy(alpha = 0.14f),
                                    RecapPalette.CardSurface.copy(alpha = 0.86f),
                                ),
                            ),
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.horizontalGradient(
                                listOf(
                                    accent.primary.copy(alpha = 0.45f),
                                    accent.secondary.copy(alpha = 0.35f),
                                    Color.White.copy(alpha = 0.10f),
                                ),
                            ),
                            shape = RoundedCornerShape(28.dp),
                        )
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                ) {
                    Text(
                        text = displayValue,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = fontSize,
                            lineHeight = fontSize * 1.08f,
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum",
                            brush = accent.numberBrush,
                        ),
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                    )
                    if (!unitLabel.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = unitLabel,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.4.sp,
                            ),
                            color = RecapPalette.Muted,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            AnimatedVisibility(
                visible = shown,
                enter = fadeIn(tween(520, delayMillis = 320)) + slideInVertically(tween(520, delayMillis = 320)) { 14 },
            ) {
                if (useBoldMarkup) {
                    Text(
                        text = formatBoldMarkup(subtitle, Color.White),
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                        textAlign = TextAlign.Center,
                    )
                } else {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                        color = RecapPalette.Muted,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
fun RecapArtworkFrame(
    imageUrl: String?,
    contentDescription: String,
    size: Dp,
    shape: Shape,
    accent: RecapAccent,
    fallbackIconRes: Int = R.drawable.music_note,
) {
    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(size + 34.dp)
                .clip(shape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accent.primary.copy(alpha = 0.34f),
                            accent.secondary.copy(alpha = 0.14f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(Color(0xFF1A1626))
                .border(1.dp, Color.White.copy(alpha = 0.16f), shape),
        ) {
            if (!imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(imageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    painter = painterResource(fallbackIconRes),
                    contentDescription = contentDescription,
                    tint = accent.secondary.copy(alpha = 0.85f),
                    modifier = Modifier.size(size * 0.38f),
                )
            }
        }
    }
}

@Composable
fun RecapSpotlightPage(
    eyebrow: String,
    headline: String,
    title: String,
    subtitle: String?,
    imageUrl: String?,
    imageContentDescription: String,
    statPillText: String,
    accent: RecapAccent,
    isVisible: Boolean,
    isCircular: Boolean = false,
    fallbackIconRes: Int = R.drawable.music_note,
) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(isVisible) {
        if (isVisible) shown = true
    }

    val shape = if (isCircular) CircleShape else RoundedCornerShape(26.dp)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 92.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AnimatedVisibility(
                visible = shown,
                enter = fadeIn(tween(420)) + slideInVertically(tween(420)) { -16 },
            ) {
                RecapEyebrowPill(text = eyebrow, accentColor = accent.primary)
            }

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedVisibility(
                visible = shown,
                enter = fadeIn(tween(480, delayMillis = 90)) + slideInVertically(tween(480, delayMillis = 90)) { 16 },
            ) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 32.sp,
                    ),
                    color = Color.White.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            AnimatedVisibility(
                visible = shown,
                enter = fadeIn(tween(600, delayMillis = 170)) + scaleIn(initialScale = 0.90f, animationSpec = tween(600, delayMillis = 170)),
            ) {
                RecapArtworkFrame(
                    imageUrl = imageUrl,
                    contentDescription = imageContentDescription,
                    size = 216.dp,
                    shape = shape,
                    accent = accent,
                    fallbackIconRes = fallbackIconRes,
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            AnimatedVisibility(
                visible = shown,
                enter = fadeIn(tween(500, delayMillis = 280)) + slideInVertically(tween(500, delayMillis = 280)) { 16 },
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 34.sp,
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Medium,
                            ),
                            color = RecapPalette.Muted,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(RecapPalette.CardSurface.copy(alpha = 0.85f))
                            .border(1.dp, accent.primary.copy(alpha = 0.42f), CircleShape)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.history),
                            contentDescription = null,
                            tint = accent.secondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = statPillText,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RecapLeaderboardRow(
    rank: Int,
    title: String,
    subtitle: String,
    imageUrl: String?,
    imageContentDescription: String,
    accent: RecapAccent,
    isCircular: Boolean = false,
    trailingPill: String? = null,
    fallbackIconRes: Int = R.drawable.music_note,
) {
    val isFirst = rank == 1
    val shape = RoundedCornerShape(18.dp)
    val artShape = if (isCircular) CircleShape else RoundedCornerShape(12.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (isFirst) {
                    Brush.horizontalGradient(
                        listOf(
                            accent.primary.copy(alpha = 0.22f),
                            RecapPalette.CardSurface.copy(alpha = 0.88f),
                        ),
                    )
                } else {
                    Brush.horizontalGradient(
                        listOf(
                            RecapPalette.CardSurface.copy(alpha = 0.82f),
                            RecapPalette.CardSurface.copy(alpha = 0.68f),
                        ),
                    )
                },
            )
            .border(
                width = 1.dp,
                color = if (isFirst) accent.primary.copy(alpha = 0.46f) else RecapPalette.CardBorder,
                shape = shape,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(
                    if (isFirst) accent.primary else Color.White.copy(alpha = 0.08f),
                ),
        ) {
            Text(
                text = "$rank",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum",
                ),
                color = Color.White,
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(50.dp)
                .clip(artShape)
                .background(Color(0xFF1F1B2E))
                .border(1.dp, Color.White.copy(alpha = 0.10f), artShape),
        ) {
            if (!imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(imageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = imageContentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    painter = painterResource(fallbackIconRes),
                    contentDescription = imageContentDescription,
                    tint = RecapPalette.Muted,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    lineHeight = 20.sp,
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = RecapPalette.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (!trailingPill.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = trailingPill,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                ),
                color = if (isFirst) RecapPalette.Peach else RecapPalette.Muted,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.07f))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                maxLines = 1,
            )
        }
    }
}

@Composable
fun RecapSwipeHint(
    text: String,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "swipeHint")
    val offsetY by infiniteTransition.animateFloat(
        initialValue = 2f,
        targetValue = -5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "hintBounce",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.graphicsLayer { translationY = offsetY.dp.toPx() },
    ) {
        Icon(
            painter = painterResource(R.drawable.expand_less),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.65f),
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
            color = Color.White.copy(alpha = 0.56f),
        )
    }
}

@Composable
fun RecapLoadingState() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF111015))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp)),
            ) {
                Image(
                    painter = painterResource(R.drawable.gungun_music_symbol),
                    contentDescription = stringResource(R.string.wrapped_logo_content_description),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(54.dp),
                )
            }
            Spacer(modifier = Modifier.height(22.dp))
            CircularProgressIndicator(
                color = RecapPalette.Rose,
                trackColor = Color.White.copy(alpha = 0.12f),
                strokeWidth = 3.dp,
                modifier = Modifier.size(30.dp),
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.recap_loading_label),
                style = MaterialTheme.typography.bodyMedium,
                color = RecapPalette.Muted,
            )
        }
    }
}

@Composable
fun RecapEmptyStatePage(
    year: Int,
    onClose: () -> Unit,
) {
    val chips = listOf(
        stringResource(R.string.recap_empty_chip_songs),
        stringResource(R.string.recap_empty_chip_artists),
        stringResource(R.string.recap_empty_chip_minutes),
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 92.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(104.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFF111015))
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(RecapPalette.Rose.copy(alpha = 0.6f), RecapPalette.Coral.copy(alpha = 0.36f)),
                        ),
                        shape = RoundedCornerShape(28.dp),
                    ),
            ) {
                Image(
                    painter = painterResource(R.drawable.gungun_music_symbol),
                    contentDescription = stringResource(R.string.wrapped_logo_content_description),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(68.dp),
                )
            }

            Spacer(modifier = Modifier.height(22.dp))
            RecapEyebrowPill(
                text = stringResource(R.string.recap_badge_label),
                accentColor = RecapPalette.Coral,
            )

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.recap_empty_title_fmt, year),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 34.sp,
                ),
                color = Color.White,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.recap_empty_subtitle),
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                color = RecapPalette.Muted,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(22.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                chips.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(RecapPalette.CardSurface.copy(alpha = 0.85f))
                            .border(1.dp, RecapPalette.CardBorder, CircleShape)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(34.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(CircleShape)
                    .background(RecapPalette.PrimaryGradient)
                    .clickable(onClick = onClose),
            ) {
                Text(
                    text = stringResource(R.string.recap_empty_action),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }
        }
    }
}
