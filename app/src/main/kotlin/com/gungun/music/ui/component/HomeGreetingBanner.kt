/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gungun.music.R
import com.gungun.music.ui.theme.LocalGungunGlass
import com.gungun.music.ui.theme.TimeOfDayPeriod
import com.gungun.music.ui.theme.TimeThemePalette

/**
 * Dynamic time-aware Home greeting hero card with frosted glass frame, Gungun purple
 * integration, and custom atmospheric scenes for Morning, Afternoon, Evening, and Night.
 */
@Composable
fun HomeGreetingBanner(
    greetingText: String,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGungunGlass.current
    val period = glass.timePeriod
    val palette = glass.timePalette

    val subtitleRes = remember(period) {
        when (period) {
            TimeOfDayPeriod.MORNING -> R.string.home_hero_subtitle_morning
            TimeOfDayPeriod.AFTERNOON -> R.string.home_hero_subtitle_afternoon
            TimeOfDayPeriod.EVENING -> R.string.home_hero_subtitle_evening
            TimeOfDayPeriod.NIGHT -> R.string.home_hero_subtitle_night
        }
    }

    val shape = RoundedCornerShape(22.dp)
    val textShadow = Shadow(
        color = Color.Black.copy(alpha = 0.45f),
        offset = Offset(0f, 1.5f),
        blurRadius = 6f,
    )

    AnimatedContent(
        targetState = period,
        transitionSpec = {
            fadeIn(animationSpec = tween(durationMillis = 700)) togetherWith
                fadeOut(animationSpec = tween(durationMillis = 700))
        },
        label = "homeGreetingScene",
        modifier = modifier.fillMaxWidth(),
    ) { activePeriod ->
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(palette.skyStart)
                .drawWithCache {
                    val cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx())
                    val strokePx = 1.2.dp.toPx()
                    val rimBrush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.56f),
                            palette.ribbonStart.copy(alpha = 0.65f),
                            Color.White.copy(alpha = 0.24f),
                            palette.ribbonEnd.copy(alpha = 0.58f),
                        ),
                    )
                    onDrawWithContent {
                        drawContent()
                        drawRoundRect(
                            brush = rimBrush,
                            cornerRadius = cornerRadius,
                            style = Stroke(width = strokePx),
                        )
                    }
                },
        ) {
            // Custom time-of-day atmospheric landscape backdrop
            Canvas(
                modifier = Modifier
                    .matchParentSize(),
            ) {
                drawTimeOfDayScene(period = activePeriod, palette = palette)
            }

            // Frosted left legibility scrim only over text zone (keeps right-side sky & moon radiant)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to palette.skyStart.copy(alpha = 0.56f),
                            0.42f to palette.purpleTint.copy(alpha = 0.14f),
                            0.64f to Color.Transparent,
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.White.copy(alpha = 0.10f),
                            0.45f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.10f),
                        ),
                    ),
            )

            // Foreground greeting typography & bottom-right music note emblem
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                ) {
                    Text(
                        text = greetingText,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp,
                            shadow = textShadow,
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(subtitleRes),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            shadow = textShadow,
                        ),
                        color = Color.White.copy(alpha = 0.90f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.32f), CircleShape),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.music_note),
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawTimeOfDayScene(
    period: TimeOfDayPeriod,
    palette: TimeThemePalette,
) {
    val w = size.width
    val h = size.height

    // Sky gradient base
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                palette.skyStart,
                palette.skyMid,
                palette.skyHorizon,
            ),
            start = Offset(0f, 0f),
            end = Offset(w, h * 0.85f),
        ),
    )

    when (period) {
        TimeOfDayPeriod.MORNING -> {
            // Golden sunrise glow on right horizon
            val sunCenter = Offset(w * 0.74f, h * 0.56f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.orbitalCore,
                        palette.orbitalGlow.copy(alpha = 0.75f),
                        palette.skyHorizon.copy(alpha = 0.35f),
                        Color.Transparent,
                    ),
                    center = sunCenter,
                    radius = w * 0.36f,
                ),
                center = sunCenter,
                radius = w * 0.36f,
            )
            drawCircle(
                color = palette.orbitalCore.copy(alpha = 0.95f),
                radius = h * 0.12f,
                center = sunCenter,
            )
            // Misty layered sunrise mountains
            val farRidge = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.72f)
                cubicTo(w * 0.25f, h * 0.58f, w * 0.48f, h * 0.66f, w * 0.68f, h * 0.52f)
                cubicTo(w * 0.82f, h * 0.42f, w * 0.92f, h * 0.58f, w, h * 0.50f)
                lineTo(w, h)
                close()
            }
            drawPath(farRidge, color = palette.silhouetteFar.copy(alpha = 0.52f))

            val nearRidge = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.82f)
                cubicTo(w * 0.32f, h * 0.74f, w * 0.58f, h * 0.86f, w, h * 0.68f)
                lineTo(w, h)
                close()
            }
            drawPath(nearRidge, color = palette.silhouetteNear.copy(alpha = 0.68f))

            // Birds in sunrise sky
            drawSilhouetteBird(Offset(w * 0.79f, h * 0.28f), size = h * 0.09f)
            drawSilhouetteBird(Offset(w * 0.86f, h * 0.34f), size = h * 0.07f)
        }

        TimeOfDayPeriod.AFTERNOON -> {
            // Soft sunlit clouds
            val sunGlowCenter = Offset(w * 0.68f, h * 0.26f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                    center = sunGlowCenter,
                    radius = w * 0.34f,
                ),
                center = sunGlowCenter,
                radius = w * 0.34f,
            )
            // Soft cloud clusters
            drawCircle(Color.White.copy(alpha = 0.36f), radius = h * 0.28f, center = Offset(w * 0.78f, h * 0.42f))
            drawCircle(Color.White.copy(alpha = 0.30f), radius = h * 0.22f, center = Offset(w * 0.66f, h * 0.48f))
            drawCircle(Color.White.copy(alpha = 0.24f), radius = h * 0.20f, center = Offset(w * 0.90f, h * 0.46f))
            drawCircle(Color.White.copy(alpha = 0.16f), radius = h * 0.16f, center = Offset(w * 0.18f, h * 0.86f))

            // Fresh foliage silhouette at top-right edge
            drawCircle(palette.silhouetteFar.copy(alpha = 0.62f), radius = h * 0.22f, center = Offset(w * 0.96f, h * 0.06f))
            drawCircle(Color(0xFF4ADE80).copy(alpha = 0.42f), radius = h * 0.15f, center = Offset(w * 0.89f, h * 0.12f))
            drawCircle(Color(0xFF86EFAC).copy(alpha = 0.34f), radius = h * 0.10f, center = Offset(w * 0.84f, h * 0.22f))

            // Soft green meadow mist along bottom
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, palette.silhouetteNear.copy(alpha = 0.42f)),
                    startY = h * 0.72f,
                    endY = h,
                ),
            )
        }

        TimeOfDayPeriod.EVENING -> {
            // Cinematic sunset orb & glow
            val sunsetCenter = Offset(w * 0.70f, h * 0.52f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.orbitalCore.copy(alpha = 0.92f),
                        palette.orbitalGlow.copy(alpha = 0.72f),
                        palette.skyMid.copy(alpha = 0.36f),
                        Color.Transparent,
                    ),
                    center = sunsetCenter,
                    radius = w * 0.38f,
                ),
                center = sunsetCenter,
                radius = w * 0.38f,
            )
            drawCircle(
                color = palette.orbitalCore.copy(alpha = 0.92f),
                radius = h * 0.10f,
                center = sunsetCenter,
            )
            // Skyline silhouette across horizon
            val towers = floatArrayOf(0.50f, 0.55f, 0.60f, 0.65f, 0.71f, 0.76f, 0.82f, 0.88f, 0.94f)
            val heights = floatArrayOf(0.24f, 0.38f, 0.22f, 0.44f, 0.30f, 0.48f, 0.34f, 0.42f, 0.26f)
            val horizonY = h * 0.72f
            for (i in towers.indices) {
                val tx = w * towers[i]
                val bh = h * heights[i] * 0.72f
                val bw = w * 0.036f
                drawRect(
                    color = palette.silhouetteNear.copy(alpha = 0.75f),
                    topLeft = Offset(tx, horizonY - bh),
                    size = Size(bw, bh),
                )
            }
            // Water reflection strip below horizon
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        palette.silhouetteNear.copy(alpha = 0.52f),
                        palette.skyMid.copy(alpha = 0.58f),
                    ),
                    startY = horizonY,
                    endY = h,
                ),
            )
            // Sunset reflection shimmer on water
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(palette.orbitalCore.copy(alpha = 0.50f), Color.Transparent),
                    center = Offset(sunsetCenter.x, h * 0.84f),
                    radius = w * 0.16f,
                ),
                topLeft = Offset(sunsetCenter.x - w * 0.14f, horizonY),
                size = Size(w * 0.28f, h - horizonY),
            )
            drawSilhouetteBird(Offset(w * 0.59f, h * 0.24f), size = h * 0.08f)
            drawSilhouetteBird(Offset(w * 0.66f, h * 0.20f), size = h * 0.06f)
        }

        TimeOfDayPeriod.NIGHT -> {
            // Twinkling stars across twilight sky
            val starCoords = listOf(
                0.46f to 0.20f, 0.54f to 0.15f, 0.62f to 0.24f,
                0.69f to 0.16f, 0.87f to 0.16f, 0.93f to 0.26f,
                0.57f to 0.36f, 0.85f to 0.34f, 0.91f to 0.12f,
            )
            for ((idx, pt) in starCoords.withIndex()) {
                val (sx, sy) = pt
                drawCircle(
                    color = Color.White.copy(alpha = if (idx % 2 == 0) 0.78f else 0.45f),
                    radius = if (idx % 3 == 0) 1.5.dp.toPx() else 1.0.dp.toPx(),
                    center = Offset(w * sx, h * sy),
                )
            }

            // Luminous ivory full moon with warm twilight halo
            val moonCenter = Offset(w * 0.76f, h * 0.36f)
            val moonRadius = (h * 0.19f).coerceIn(14.dp.toPx(), 23.dp.toPx())
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFF7D6).copy(alpha = 0.62f),
                        palette.orbitalGlow.copy(alpha = 0.32f),
                        Color.Transparent,
                    ),
                    center = moonCenter,
                    radius = moonRadius * 3.4f,
                ),
                center = moonCenter,
                radius = moonRadius * 3.4f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFFDF4),
                        Color(0xFFFEF0B8),
                        Color(0xFFFDE68A),
                    ),
                    center = Offset(moonCenter.x - moonRadius * 0.24f, moonCenter.y - moonRadius * 0.24f),
                    radius = moonRadius * 1.45f,
                ),
                radius = moonRadius,
                center = moonCenter,
            )

            // Calm midnight water horizon + moonlight shimmer
            val shoreY = h * 0.73f
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        palette.silhouetteFar.copy(alpha = 0.68f),
                        palette.silhouetteNear.copy(alpha = 0.90f),
                    ),
                    startY = shoreY,
                    endY = h,
                ),
            )
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFEF0B8).copy(alpha = 0.45f),
                        palette.purpleTint.copy(alpha = 0.18f),
                        Color.Transparent,
                    ),
                    center = Offset(moonCenter.x, shoreY + (h - shoreY) * 0.45f),
                    radius = moonRadius * 2.8f,
                ),
                topLeft = Offset(moonCenter.x - moonRadius * 2.4f, shoreY),
                size = Size(moonRadius * 4.8f, h - shoreY),
            )

            // Far-right shoreline hillside & organic silhouette canopy (keeps moon unobstructed)
            val shoreRidge = Path().apply {
                moveTo(w * 0.80f, shoreY)
                cubicTo(w * 0.88f, h * 0.64f, w * 0.94f, h * 0.56f, w, h * 0.52f)
                lineTo(w, shoreY)
                close()
            }
            drawPath(shoreRidge, color = palette.silhouetteNear.copy(alpha = 0.88f))
            drawCircle(palette.silhouetteNear.copy(alpha = 0.85f), radius = h * 0.18f, center = Offset(w * 0.96f, h * 0.48f))
            drawCircle(palette.silhouetteNear.copy(alpha = 0.78f), radius = h * 0.12f, center = Offset(w * 0.91f, h * 0.56f))
        }
    }

    // Sweeping luminous glass ribbon light wave across lower-right corner (signature curve)
    val ribbonPath = Path().apply {
        moveTo(w * 0.34f, h * 1.01f)
        cubicTo(w * 0.58f, h * 0.92f, w * 0.76f, h * 0.66f, w * 1.03f, h * 0.56f)
    }
    drawPath(
        path = ribbonPath,
        brush = Brush.horizontalGradient(
            listOf(
                Color.Transparent,
                palette.ribbonStart.copy(alpha = 0.68f),
                palette.ribbonEnd.copy(alpha = 0.90f),
            ),
        ),
        style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
    )
    drawPath(
        path = ribbonPath,
        brush = Brush.horizontalGradient(
            listOf(
                Color.Transparent,
                Color.White.copy(alpha = 0.45f),
                Color.White.copy(alpha = 0.78f),
            ),
        ),
        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawSilhouetteBird(
    center: Offset,
    size: Float,
) {
    val path = Path().apply {
        moveTo(center.x - size, center.y + size * 0.18f)
        cubicTo(
            center.x - size * 0.45f,
            center.y - size * 0.35f,
            center.x - size * 0.15f,
            center.y - size * 0.15f,
            center.x,
            center.y + size * 0.08f,
        )
        cubicTo(
            center.x + size * 0.18f,
            center.y - size * 0.25f,
            center.x + size * 0.55f,
            center.y - size * 0.35f,
            center.x + size,
            center.y + size * 0.15f,
        )
    }
    drawPath(
        path = path,
        color = Color.Black.copy(alpha = 0.42f),
        style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
    )
}
