/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class TimeOfDayPeriod {
    MORNING,
    AFTERNOON,
    EVENING,
    NIGHT,
    ;

    companion object {
        fun fromHour(hour: Int): TimeOfDayPeriod =
            when (hour.coerceIn(0, 23)) {
                in 5..11 -> MORNING
                in 12..16 -> AFTERNOON
                in 17..20 -> EVENING
                else -> NIGHT
            }
    }
}

@Immutable
data class TimeThemePalette(
    val period: TimeOfDayPeriod,
    val skyStart: Color,
    val skyMid: Color,
    val skyHorizon: Color,
    val orbitalGlow: Color,
    val orbitalCore: Color,
    val ribbonStart: Color,
    val ribbonEnd: Color,
    val silhouetteFar: Color,
    val silhouetteNear: Color,
    val purpleTint: Color,
)

@Immutable
data class GungunGlassTokens(
    val timePeriod: TimeOfDayPeriod,
    val isDark: Boolean,
    val pureBlack: Boolean,
    val cardSurfaceColor: Color,
    val cardElevatedColor: Color,
    val pillSurfaceColor: Color,
    val pillSelectedColor: Color,
    val barSurfaceColor: Color,
    val dialogSurfaceColor: Color,
    val menuSurfaceColor: Color,
    val glassBorderColor: Color,
    val glassBorderSubtleColor: Color,
    val glassHighlightColor: Color,
    val glassBorderBrush: Brush,
    val glassBorderSubtleBrush: Brush,
    val glassCardBrush: Brush,
    val glassElevatedBrush: Brush,
    val topBarBrush: Brush,
    val timePalette: TimeThemePalette,
)

private val GungunBrandPurple = Color(0xFF8B5CF6)
private val GungunDeepPurple = Color(0xFF3B136B)

fun resolveTimeThemePalette(
    period: TimeOfDayPeriod,
    primaryColor: Color,
    isDark: Boolean,
): TimeThemePalette {
    val gungunTint = lerp(GungunBrandPurple, primaryColor, 0.80f)
    val deepTint = lerp(GungunDeepPurple, primaryColor, 0.62f)
    val accentCompanion = complementaryThemeColor(gungunTint)

    return when (period) {
        TimeOfDayPeriod.MORNING ->
            TimeThemePalette(
                period = period,
                skyStart = lerp(Color(0xFF3B1D56), deepTint, 0.58f),
                skyMid = lerp(Color(0xFFB4536E), gungunTint, 0.58f),
                skyHorizon = lerp(Color(0xFFF59E0B), accentCompanion, 0.42f),
                orbitalGlow = lerp(Color(0xFFFBBF24), accentCompanion, 0.32f),
                orbitalCore = Color(0xFFFFF3C4),
                ribbonStart = lerp(Color(0xFFC084FC), gungunTint, 0.72f),
                ribbonEnd = lerp(Color(0xFFFDE68A), accentCompanion, 0.38f),
                silhouetteFar = lerp(Color(0xFF51245C), deepTint, 0.52f),
                silhouetteNear = lerp(Color(0xFF28123B), deepTint, 0.45f),
                purpleTint = gungunTint,
            )

        TimeOfDayPeriod.AFTERNOON ->
            TimeThemePalette(
                period = period,
                skyStart = lerp(Color(0xFF0A4EB8), deepTint, 0.38f),
                skyMid = lerp(Color(0xFF1D8CE0), gungunTint, 0.28f),
                skyHorizon = lerp(Color(0xFF67C9F8), accentCompanion, 0.28f),
                orbitalGlow = lerp(Color(0xFFBAE6FD), accentCompanion, 0.22f),
                orbitalCore = Color(0xFFF8FAFC),
                ribbonStart = lerp(Color(0xFF93C5FD), gungunTint, 0.58f),
                ribbonEnd = lerp(Color(0xFFD8B4FE), accentCompanion, 0.32f),
                silhouetteFar = lerp(Color(0xFF166534), deepTint, 0.24f),
                silhouetteNear = lerp(Color(0xFF14532D), deepTint, 0.22f),
                purpleTint = gungunTint,
            )

        TimeOfDayPeriod.EVENING ->
            TimeThemePalette(
                period = period,
                skyStart = lerp(Color(0xFF2F124C), deepTint, 0.58f),
                skyMid = lerp(Color(0xFF9D266B), gungunTint, 0.58f),
                skyHorizon = lerp(Color(0xFFFB923C), accentCompanion, 0.42f),
                orbitalGlow = lerp(Color(0xFFF97316), accentCompanion, 0.32f),
                orbitalCore = Color(0xFFFDE68A),
                ribbonStart = lerp(Color(0xFFE879F9), gungunTint, 0.72f),
                ribbonEnd = lerp(Color(0xFFFDBA74), accentCompanion, 0.38f),
                silhouetteFar = lerp(Color(0xFF441645), deepTint, 0.50f),
                silhouetteNear = lerp(Color(0xFF230A2E), deepTint, 0.42f),
                purpleTint = gungunTint,
            )

        TimeOfDayPeriod.NIGHT ->
            TimeThemePalette(
                period = period,
                skyStart = lerp(Color(0xFF090D24), deepTint, 0.36f),
                skyMid = lerp(Color(0xFF181B4A), deepTint, 0.48f),
                skyHorizon = lerp(Color(0xFF432889), gungunTint, 0.48f),
                orbitalGlow = lerp(Color(0xFFC4B5FD), gungunTint, 0.55f),
                orbitalCore = Color(0xFFFEF9C3),
                ribbonStart = lerp(Color(0xFF7C3AED), gungunTint, 0.65f),
                ribbonEnd = lerp(Color(0xFFA78BFA), accentCompanion, 0.42f),
                silhouetteFar = lerp(Color(0xFF111433), deepTint, 0.30f),
                silhouetteNear = lerp(Color(0xFF060818), deepTint, 0.20f),
                purpleTint = gungunTint,
            )
    }
}

fun resolveGungunGlassTokens(
    colorScheme: ColorScheme,
    timePeriod: TimeOfDayPeriod,
    isDark: Boolean,
    pureBlack: Boolean,
): GungunGlassTokens {
    val timePalette = resolveTimeThemePalette(timePeriod, colorScheme.primary, isDark)
    val purpleTint = lerp(GungunBrandPurple, colorScheme.primary, 0.55f)

    val cardBase =
        when {
            pureBlack -> Color(0xFF101014).copy(alpha = 0.90f)
            isDark -> lerp(colorScheme.surfaceContainerHigh, timePalette.skyStart, 0.14f).copy(alpha = 0.58f)
            else -> lerp(colorScheme.surfaceContainerLowest, timePalette.skyHorizon, 0.06f).copy(alpha = 0.78f)
        }
    val cardElevated =
        when {
            pureBlack -> Color(0xFF14141A).copy(alpha = 0.94f)
            isDark -> lerp(colorScheme.surfaceContainerHighest, purpleTint, 0.10f).copy(alpha = 0.72f)
            else -> colorScheme.surfaceContainerLowest.copy(alpha = 0.88f)
        }
    val pillBase =
        when {
            pureBlack -> Color(0xFF16161D).copy(alpha = 0.88f)
            isDark -> lerp(colorScheme.surfaceContainerHigh, purpleTint, 0.08f).copy(alpha = 0.64f)
            else -> colorScheme.surfaceContainerHigh.copy(alpha = 0.80f)
        }
    val pillSelected =
        colorScheme.primaryContainer.copy(alpha = if (pureBlack) 0.90f else if (isDark) 0.82f else 0.90f)

    val barBase =
        when {
            pureBlack -> Color.Black.copy(alpha = 0.96f)
            isDark -> lerp(colorScheme.surfaceContainer, timePalette.skyStart, 0.16f).copy(alpha = 0.93f)
            else -> colorScheme.surfaceContainerLowest.copy(alpha = 0.94f)
        }

    val dialogSurface =
        when {
            pureBlack -> Color(0xFF111116)
            isDark -> lerp(colorScheme.surfaceContainerHigh, timePalette.skyStart, 0.10f).copy(alpha = 0.96f)
            else -> colorScheme.surfaceContainerHigh.copy(alpha = 0.97f)
        }

    val menuSurface =
        when {
            pureBlack -> Color(0xFF0E0E12)
            isDark -> lerp(colorScheme.surfaceContainer, timePalette.skyStart, 0.10f).copy(alpha = 0.97f)
            else -> colorScheme.surface.copy(alpha = 0.98f)
        }

    val highlight =
        if (isDark) Color.White.copy(alpha = if (pureBlack) 0.16f else 0.24f)
        else Color.White.copy(alpha = 0.75f)
    val borderColor =
        lerp(
            colorScheme.outlineVariant,
            purpleTint,
            0.38f,
        ).copy(alpha = if (isDark) 0.34f else 0.42f)
    val borderSubtleColor =
        lerp(
            colorScheme.outlineVariant,
            purpleTint,
            0.25f,
        ).copy(alpha = if (isDark) 0.22f else 0.30f)

    val glassBorderBrush =
        Brush.linearGradient(
            colors = listOf(
                highlight,
                purpleTint.copy(alpha = if (isDark) 0.38f else 0.28f),
                colorScheme.outlineVariant.copy(alpha = if (isDark) 0.18f else 0.26f),
                timePalette.ribbonStart.copy(alpha = if (isDark) 0.28f else 0.22f),
            ),
        )
    val glassBorderSubtleBrush =
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isDark) 0.18f else 0.56f),
                purpleTint.copy(alpha = if (isDark) 0.22f else 0.18f),
                colorScheme.outlineVariant.copy(alpha = if (isDark) 0.14f else 0.20f),
            ),
        )

    val glassCardBrush =
        Brush.verticalGradient(
            colors = listOf(
                cardElevated.copy(alpha = cardBase.alpha + 0.06f),
                cardBase,
            ),
        )
    val glassElevatedBrush =
        Brush.verticalGradient(
            colors = listOf(
                cardElevated,
                cardBase,
            ),
        )
    val topBarStart =
        when {
            pureBlack -> Color.Black
            isDark -> lerp(colorScheme.surfaceContainer, timePalette.skyStart, 0.30f).copy(alpha = 0.95f)
            else -> lerp(colorScheme.surfaceContainerLowest, timePalette.skyHorizon, 0.16f).copy(alpha = 0.96f)
        }
    val topBarEnd =
        when {
            pureBlack -> Color.Black
            isDark -> lerp(colorScheme.surface, timePalette.purpleTint, 0.18f).copy(alpha = 0.91f)
            else -> lerp(colorScheme.surface, timePalette.purpleTint, 0.09f).copy(alpha = 0.92f)
        }
    val topBarBrush =
        Brush.verticalGradient(
            colors = listOf(topBarStart, topBarEnd),
        )

    return GungunGlassTokens(
        timePeriod = timePeriod,
        isDark = isDark,
        pureBlack = pureBlack,
        cardSurfaceColor = cardBase,
        cardElevatedColor = cardElevated,
        pillSurfaceColor = pillBase,
        pillSelectedColor = pillSelected,
        barSurfaceColor = barBase,
        dialogSurfaceColor = dialogSurface,
        menuSurfaceColor = menuSurface,
        glassBorderColor = borderColor,
        glassBorderSubtleColor = borderSubtleColor,
        glassHighlightColor = highlight,
        glassBorderBrush = glassBorderBrush,
        glassBorderSubtleBrush = glassBorderSubtleBrush,
        glassCardBrush = glassCardBrush,
        glassElevatedBrush = glassElevatedBrush,
        topBarBrush = topBarBrush,
        timePalette = timePalette,
    )
}

val LocalGungunGlass = compositionLocalOf {
    resolveGungunGlassTokens(
        colorScheme = androidx.compose.material3.darkColorScheme(primary = GungunBrandPurple),
        timePeriod = TimeOfDayPeriod.EVENING,
        isDark = true,
        pureBlack = false,
    )
}

/**
 * Applies Gungun's consistent translucent glass surface + crisp specular rim border.
 * Safe and fast inside scrolling LazyLists/LazyRows without heavy RenderNode blur overhead.
 */
@Composable
fun Modifier.gungunGlassSurface(
    shape: Shape = RoundedCornerShape(16.dp),
    elevated: Boolean = false,
    subtleBorder: Boolean = false,
    borderWidth: Dp = 1.dp,
): Modifier {
    val glass = LocalGungunGlass.current
    val fillBrush = if (elevated) glass.glassElevatedBrush else glass.glassCardBrush
    val borderBrush = if (subtleBorder) glass.glassBorderSubtleBrush else glass.glassBorderBrush
    return this
        .clip(shape)
        .background(fillBrush, shape)
        .border(borderWidth, borderBrush, shape)
}

@Composable
fun rememberGlassBorderStroke(
    subtle: Boolean = false,
    width: Dp = 1.dp,
): BorderStroke {
    val glass = LocalGungunGlass.current
    val brush = if (subtle) glass.glassBorderSubtleBrush else glass.glassBorderBrush
    return remember(brush, width) { BorderStroke(width, brush) }
}

/**
 * Standard TopAppBar colors for Gungun's adaptive translucent glass headers.
 * Pair with [Modifier.gungunAdaptiveTopBar] so the header wash and bottom hairline
 * react smoothly to time-of-day and dynamic song/system theme colors.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun gungunTopAppBarColors(): TopAppBarColors =
    TopAppBarDefaults.topAppBarColors(
        containerColor = Color.Transparent,
        scrolledContainerColor = Color.Transparent,
        navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )

/**
 * Applies Gungun's adaptive theme-tinted vertical glass gradient and a crisp bottom
 * hairline behind a TopAppBar (extending seamlessly under the status bar).
 */
@Composable
fun Modifier.gungunAdaptiveTopBar(): Modifier {
    val glass = LocalGungunGlass.current
    return this
        .background(glass.topBarBrush)
        .drawBehind {
            if (!glass.pureBlack) {
                val hairlineHeight = 0.75.dp.toPx()
                drawRect(
                    brush = glass.glassBorderSubtleBrush,
                    topLeft = Offset(0f, size.height - hairlineHeight),
                    size = Size(size.width, hairlineHeight),
                )
            }
        }
}

/**
 * Subtle, smooth time-of-day + Gungun purple atmospheric backdrop behind every main screen.
 * Transitions seamlessly when time of day or active song theme changes without layout rebuilds.
 */
@Composable
fun GungunAtmosphericBackdrop(
    pureBlack: Boolean,
    modifier: Modifier = Modifier,
) {
    if (pureBlack) {
        Box(modifier = modifier.fillMaxSize().background(Color.Black))
        return
    }

    val glass = LocalGungunGlass.current
    val colorScheme = MaterialTheme.colorScheme
    val isDark = glass.isDark || colorScheme.surface.luminance() < 0.5f
    val reducedMotion = LocalReducedMotion.current
    val glowAnimSpec = if (reducedMotion) snap<Color>() else tween(durationMillis = 450)

    // Keep base background synced immediately with Light/Dark switches so it never clashes
    // with cards, headers, MiniPlayer, or BottomNav during a mode toggle.
    val baseBg =
        if (isDark) {
            lerp(colorScheme.background, Color.Black, 0.28f)
        } else {
            lerp(colorScheme.background, Color.White, 0.20f)
        }
    val topSkyGlow by animateColorAsState(
        targetValue = glass.timePalette.skyHorizon.copy(alpha = if (isDark) 0.17f else 0.12f),
        animationSpec = glowAnimSpec,
        label = "backdropTopSky",
    )
    val topPurpleGlow by animateColorAsState(
        targetValue = glass.timePalette.purpleTint.copy(alpha = if (isDark) 0.20f else 0.11f),
        animationSpec = glowAnimSpec,
        label = "backdropPurple",
    )
    val lowerAmbientGlow by animateColorAsState(
        targetValue = colorScheme.primary.copy(alpha = if (isDark) 0.12f else 0.07f),
        animationSpec = glowAnimSpec,
        label = "backdropLower",
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = baseBg)

        // Top atmospheric sky wash tuned to Morning / Afternoon / Evening / Night
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(topSkyGlow, Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.06f),
                radius = size.maxDimension * 0.58f,
            ),
            center = Offset(size.width * 0.85f, size.height * 0.06f),
            radius = size.maxDimension * 0.58f,
        )

        // Gungun purple brand mist anchoring the top-left header area
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(topPurpleGlow, Color.Transparent),
                center = Offset(size.width * 0.18f, size.height * 0.12f),
                radius = size.maxDimension * 0.62f,
            ),
            center = Offset(size.width * 0.18f, size.height * 0.12f),
            radius = size.maxDimension * 0.62f,
        )

        // Soft lower ambient anchor behind MiniPlayer / Bottom Navigation
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(lowerAmbientGlow, Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.94f),
                radius = size.maxDimension * 0.50f,
            ),
            center = Offset(size.width * 0.5f, size.height * 0.94f),
            radius = size.maxDimension * 0.50f,
        )
    }
}
