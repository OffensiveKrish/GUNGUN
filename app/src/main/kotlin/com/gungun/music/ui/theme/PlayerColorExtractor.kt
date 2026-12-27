/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.theme

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.palette.graphics.Palette

object PlayerColorExtractor {
    private const val MAX_CACHE_ENTRIES = 64
    private val seedColorCache = LruCache<String, Int>(MAX_CACHE_ENTRIES)

    fun getCachedSeedColor(key: String): Color? =
        synchronized(seedColorCache) {
            seedColorCache.get(key)?.let(::Color)
        }

    fun cacheSeedColor(key: String, color: Color) {
        if (key.isBlank()) return
        synchronized(seedColorCache) {
            seedColorCache.put(key, color.toArgb())
        }
    }

    fun extractSeedColor(
        bitmap: Bitmap,
        fallbackColor: Color = DefaultThemeColor,
    ): Color {
        val fallbackArgb = fallbackColor.toArgb()
        val palette =
            Palette
                .from(bitmap)
                .maximumColorCount(10)
                .resizeBitmapArea(96 * 96)
                .generate()
        return extractSeedColor(palette = palette, fallbackColor = fallbackArgb)
    }

    fun extractSeedColor(
        palette: Palette,
        fallbackColor: Int = DefaultThemeColor.toArgb(),
    ): Color {
        val scored = palette.rankedColors(1, fallbackColor).firstOrNull()
        val candidate =
            palette.vibrantSwatch?.rgb
                ?: scored
                ?: palette.dominantSwatch?.rgb
                ?: fallbackColor
        return normalizeSeedColor(Color(candidate), Color(fallbackColor))
    }

    fun normalizeSeedColor(
        candidate: Color,
        fallback: Color = DefaultThemeColor,
    ): Color {
        val hsv = rgbToHsv(candidate)
        // Avoid dull grey/white/black artwork washing out the entire app palette.
        if (hsv[1] < 0.16f || hsv[2] < 0.18f) {
            return fallback
        }
        hsv[1] = hsv[1].coerceIn(0.38f, 0.86f)
        hsv[2] = hsv[2].coerceIn(0.55f, 0.92f)
        return hsvToColor(hsv[0], hsv[1], hsv[2])
    }

    internal fun rgbToHsv(color: Color): FloatArray {
        val r = color.red
        val g = color.green
        val b = color.blue
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val delta = max - min
        val h =
            when {
                delta == 0f -> 0f
                max == r -> 60f * (((g - b) / delta) % 6f)
                max == g -> 60f * (((b - r) / delta) + 2f)
                else -> 60f * (((r - g) / delta) + 4f)
            }.let { if (it < 0f) it + 360f else it }
        val s = if (max == 0f) 0f else delta / max
        return floatArrayOf(h, s, max)
    }

    internal fun hsvToColor(hue: Float, sat: Float, value: Float): Color {
        val h = ((hue % 360f) + 360f) % 360f
        val c = value * sat
        val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
        val m = value - c
        val (r1, g1, b1) =
            when {
                h < 60f -> Triple(c, x, 0f)
                h < 120f -> Triple(x, c, 0f)
                h < 180f -> Triple(0f, c, x)
                h < 240f -> Triple(0f, x, c)
                h < 300f -> Triple(x, 0f, c)
                else -> Triple(c, 0f, x)
            }
        return Color(
            red = (r1 + m).coerceIn(0f, 1f),
            green = (g1 + m).coerceIn(0f, 1f),
            blue = (b1 + m).coerceIn(0f, 1f),
            alpha = 1f,
        )
    }

    fun extractGradientColors(
        palette: Palette,
        fallbackColor: Int,
    ): List<Color> {
        val primaryColor = extractSeedColor(palette = palette, fallbackColor = fallbackColor)
        return listOf(
            primaryColor,
            primaryColor.copy(
                red = primaryColor.red * 0.6f,
                green = primaryColor.green * 0.6f,
                blue = primaryColor.blue * 0.6f,
            ),
            Color.Black,
        )
    }
}
