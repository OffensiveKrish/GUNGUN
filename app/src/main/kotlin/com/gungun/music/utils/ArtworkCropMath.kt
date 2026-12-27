/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.utils

/**
 * Pure geometry helpers for producing clean square album artwork for the Android
 * lock-screen media card so SystemUI renders edge-to-edge covers and extracts
 * accurate dynamic theme colors without black letterbox bars.
 */
object ArtworkCropMath {
    const val MAX_LOCK_SCREEN_ARTWORK_PX = 720
    private const val BLACK_BAR_THRESHOLD = 18
    private const val DARK_PIXEL_RATIO = 0.96f
    private const val MAX_TRIM_RATIO = 0.22f

    data class CropRect(
        val left: Int,
        val top: Int,
        val size: Int,
    )

    /**
     * Computes a centered square crop rectangle inside [width] x [height],
     * optionally trimmed symmetrically when uniform dark letterbox bars exist.
     */
    fun computeSquareCropRect(
        width: Int,
        height: Int,
        topBarPx: Int = 0,
        bottomBarPx: Int = 0,
        leftBarPx: Int = 0,
        rightBarPx: Int = 0,
    ): CropRect {
        if (width <= 0 || height <= 0) return CropRect(0, 0, 0)

        val safeLeft = leftBarPx.coerceIn(0, width / 3)
        val safeRight = rightBarPx.coerceIn(0, width / 3)
        val safeTop = topBarPx.coerceIn(0, height / 3)
        val safeBottom = bottomBarPx.coerceIn(0, height / 3)

        val contentWidth = (width - safeLeft - safeRight).coerceAtLeast(1)
        val contentHeight = (height - safeTop - safeBottom).coerceAtLeast(1)
        val squareSize = minOf(contentWidth, contentHeight)

        val cropLeft = safeLeft + (contentWidth - squareSize) / 2
        val cropTop = safeTop + (contentHeight - squareSize) / 2
        return CropRect(
            left = cropLeft.coerceIn(0, width - squareSize),
            top = cropTop.coerceIn(0, height - squareSize),
            size = squareSize,
        )
    }

    /**
     * Detects uniform near-black horizontal letterbox bars (common on 4:3 YouTube
     * music thumbnails such as hqdefault.jpg). Returns Pair(topBar, bottomBar).
     */
    fun detectVerticalLetterboxBars(
        width: Int,
        height: Int,
        pixelAt: (x: Int, y: Int) -> Int,
    ): Pair<Int, Int> {
        if (width < 16 || height < 16) return 0 to 0
        val maxTrim = (height * MAX_TRIM_RATIO).toInt()
        val sampleStepX = (width / 24).coerceAtLeast(1)

        var top = 0
        while (top < maxTrim && isDarkRow(width, top, sampleStepX, pixelAt)) {
            top++
        }
        var bottom = 0
        while (bottom < maxTrim && isDarkRow(width, height - 1 - bottom, sampleStepX, pixelAt)) {
            bottom++
        }
        // Only strip when bars are meaningful and reasonably symmetric so intentionally
        // dark artwork edges aren't skewed.
        if (top < 6 || bottom < 6) return 0 to 0
        val symmetric = minOf(top, bottom)
        return symmetric to symmetric
    }

    private fun isDarkRow(
        width: Int,
        y: Int,
        stepX: Int,
        pixelAt: (x: Int, y: Int) -> Int,
    ): Boolean {
        var total = 0
        var dark = 0
        var x = 0
        while (x < width) {
            val argb = pixelAt(x, y)
            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF
            total++
            if (r <= BLACK_BAR_THRESHOLD && g <= BLACK_BAR_THRESHOLD && b <= BLACK_BAR_THRESHOLD) {
                dark++
            }
            x += stepX
        }
        return total > 0 && dark.toFloat() / total.toFloat() >= DARK_PIXEL_RATIO
    }

    fun targetOutputSize(cropSize: Int): Int =
        cropSize.coerceIn(1, MAX_LOCK_SCREEN_ARTWORK_PX)
}
