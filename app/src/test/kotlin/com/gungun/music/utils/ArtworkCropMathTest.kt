/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.utils

import org.junit.Assert.assertEquals
import org.junit.Test

class ArtworkCropMathTest {
    @Test
    fun computeSquareCropRect_centersWideThumbnail() {
        val rect = ArtworkCropMath.computeSquareCropRect(width = 1280, height = 720)
        assertEquals(ArtworkCropMath.CropRect(left = 280, top = 0, size = 720), rect)
    }

    @Test
    fun computeSquareCropRect_stripsLetterboxBarsBeforeSquaring() {
        val rect = ArtworkCropMath.computeSquareCropRect(
            width = 480,
            height = 360,
            topBarPx = 45,
            bottomBarPx = 45,
        )
        assertEquals(ArtworkCropMath.CropRect(left = 105, top = 45, size = 270), rect)
    }

    @Test
    fun detectVerticalLetterboxBars_stripsSymmetricBlackBarsOnly() {
        val width = 160
        val height = 120
        val barHeight = 15
        val (top, bottom) = ArtworkCropMath.detectVerticalLetterboxBars(width, height) { _, y ->
            if (y < barHeight || y >= height - barHeight) {
                0xFF050505.toInt()
            } else {
                0xFF4080C0.toInt()
            }
        }
        assertEquals(barHeight, top)
        assertEquals(barHeight, bottom)
    }

    @Test
    fun detectVerticalLetterboxBars_ignoresAsymmetricDarkTop() {
        val width = 160
        val height = 120
        val (top, bottom) = ArtworkCropMath.detectVerticalLetterboxBars(width, height) { _, y ->
            if (y < 20) 0xFF000000.toInt() else 0xFF5599CC.toInt()
        }
        assertEquals(0, top)
        assertEquals(0, bottom)
    }

    @Test
    fun targetOutputSize_capsAt720Px() {
        assertEquals(720, ArtworkCropMath.targetOutputSize(1200))
        assertEquals(544, ArtworkCropMath.targetOutputSize(544))
    }
}
