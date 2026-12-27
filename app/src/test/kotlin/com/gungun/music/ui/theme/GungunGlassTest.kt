/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GungunGlassTest {

    @Test
    fun `fromHour maps every hour of the day to the expected period`() {
        val expected = mapOf(
            0 to TimeOfDayPeriod.NIGHT,
            1 to TimeOfDayPeriod.NIGHT,
            2 to TimeOfDayPeriod.NIGHT,
            3 to TimeOfDayPeriod.NIGHT,
            4 to TimeOfDayPeriod.NIGHT,
            5 to TimeOfDayPeriod.MORNING,
            6 to TimeOfDayPeriod.MORNING,
            7 to TimeOfDayPeriod.MORNING,
            8 to TimeOfDayPeriod.MORNING,
            9 to TimeOfDayPeriod.MORNING,
            10 to TimeOfDayPeriod.MORNING,
            11 to TimeOfDayPeriod.MORNING,
            12 to TimeOfDayPeriod.AFTERNOON,
            13 to TimeOfDayPeriod.AFTERNOON,
            14 to TimeOfDayPeriod.AFTERNOON,
            15 to TimeOfDayPeriod.AFTERNOON,
            16 to TimeOfDayPeriod.AFTERNOON,
            17 to TimeOfDayPeriod.EVENING,
            18 to TimeOfDayPeriod.EVENING,
            19 to TimeOfDayPeriod.EVENING,
            20 to TimeOfDayPeriod.EVENING,
            21 to TimeOfDayPeriod.NIGHT,
            22 to TimeOfDayPeriod.NIGHT,
            23 to TimeOfDayPeriod.NIGHT,
        )

        for (hour in 0..23) {
            assertEquals("Unexpected period for hour=$hour", expected[hour], TimeOfDayPeriod.fromHour(hour))
        }
    }

    @Test
    fun `fromHour coerces out-of-range inputs cleanly`() {
        assertEquals(TimeOfDayPeriod.NIGHT, TimeOfDayPeriod.fromHour(-5))
        assertEquals(TimeOfDayPeriod.NIGHT, TimeOfDayPeriod.fromHour(42))
    }

    @Test
    fun `resolveTimeThemePalette produces distinct palettes while preserving purple identity`() {
        val palettes = TimeOfDayPeriod.entries.map { period ->
            resolveTimeThemePalette(
                period = period,
                primaryColor = DefaultThemeColor,
                isDark = true,
            )
        }

        assertEquals(4, palettes.map { it.skyHorizon }.distinct().size)
        assertEquals(4, palettes.map { it.orbitalGlow }.distinct().size)
        assertEquals(4, palettes.map { it.ribbonStart }.distinct().size)
        palettes.forEach { palette ->
            assertTrue("Expected purple tint alpha == 1f", palette.purpleTint.alpha == 1f)
            assertNotEquals(Color.Transparent, palette.skyStart)
        }
    }

    @Test
    fun `resolveGungunGlassTokens respects dark, light, and pureBlack surface modes`() {
        val darkScheme = darkColorScheme(primary = DefaultThemeColor)
        val lightScheme = lightColorScheme(primary = DefaultThemeColor)

        val darkGlass = resolveGungunGlassTokens(
            colorScheme = darkScheme,
            timePeriod = TimeOfDayPeriod.EVENING,
            isDark = true,
            pureBlack = false,
        )
        val lightGlass = resolveGungunGlassTokens(
            colorScheme = lightScheme,
            timePeriod = TimeOfDayPeriod.AFTERNOON,
            isDark = false,
            pureBlack = false,
        )
        val pureBlackGlass = resolveGungunGlassTokens(
            colorScheme = darkScheme,
            timePeriod = TimeOfDayPeriod.NIGHT,
            isDark = true,
            pureBlack = true,
        )

        assertTrue(darkGlass.cardSurfaceColor.alpha < 1f)
        assertTrue(lightGlass.cardSurfaceColor.alpha < 1f)
        assertTrue(darkGlass.cardElevatedColor.alpha > darkGlass.cardSurfaceColor.alpha)
        assertTrue(pureBlackGlass.pureBlack)
        assertTrue(pureBlackGlass.barSurfaceColor.red < 0.01f && pureBlackGlass.barSurfaceColor.blue < 0.01f)
        assertTrue(pureBlackGlass.cardSurfaceColor.alpha >= 0.85f)
    }

    @Test
    fun `default theme color is Gungun purple and time palette follows active color`() {
        assertEquals(Color(0xFF8B5CF6), DefaultThemeColor)

        val purpleNight = resolveTimeThemePalette(TimeOfDayPeriod.NIGHT, DefaultThemeColor, isDark = true)
        val tealNight = resolveTimeThemePalette(TimeOfDayPeriod.NIGHT, Color(0xFF00897B), isDark = true)
        assertNotEquals(purpleNight.purpleTint, tealNight.purpleTint)
        assertNotEquals(purpleNight.skyHorizon, tealNight.skyHorizon)
        assertNotEquals(DefaultThemeColor, complementaryThemeColor(DefaultThemeColor))
    }

    @Test
    fun `normalizeSeedColor falls back to Gungun purple for neutral or near-black colors`() {
        assertEquals(DefaultThemeColor, PlayerColorExtractor.normalizeSeedColor(Color.Gray))
        assertEquals(DefaultThemeColor, PlayerColorExtractor.normalizeSeedColor(Color.Black))
        assertEquals(DefaultThemeColor, PlayerColorExtractor.normalizeSeedColor(Color.White))

        val vividBlue = Color(0xFF1E88E5)
        val normalized = PlayerColorExtractor.normalizeSeedColor(vividBlue)
        assertNotEquals(DefaultThemeColor, normalized)
    }

    @Test
    fun `resolveSelectedThemeColor migrates legacy pink default to Gungun purple`() {
        assertEquals(DefaultThemeColor, resolveSelectedThemeColor(LEGACY_PINK_DEFAULT_ARGB))
        val blueArgb = 0xFF1E88E5.toInt()
        assertEquals(Color(blueArgb), resolveSelectedThemeColor(blueArgb))
    }
}
