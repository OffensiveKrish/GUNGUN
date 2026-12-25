package com.gungun.music.models

import org.junit.Assert.assertEquals
import org.junit.Test

class MusicLanguagesDefaultTest {
    @Test
    fun indiaDefaultsToHindiAndEnglishWhenNoRegionalLocale() {
        assertEquals(setOf("hi", "en"), MusicLanguages.defaultForRegion("IN", "en"))
        assertEquals(setOf("hi", "en"), MusicLanguages.defaultForRegion("in", "hi"))
    }

    @Test
    fun indiaPairsRegionalDeviceLanguageWithHindi() {
        assertEquals(setOf("bn", "hi"), MusicLanguages.defaultForRegion("IN", "bn"))
        assertEquals(setOf("ta", "hi"), MusicLanguages.defaultForRegion("IN", "ta"))
        assertEquals(setOf("te", "hi"), MusicLanguages.defaultForRegion("IN", "te"))
    }

    @Test
    fun otherRegionsUseTheirRegionalLanguages() {
        assertEquals(setOf("bn", "en"), MusicLanguages.defaultForRegion("BD", "en"))
        assertEquals(setOf("ur", "pa"), MusicLanguages.defaultForRegion("PK", "ur"))
        assertEquals(setOf("ta", "en"), MusicLanguages.defaultForRegion("LK", "si"))
        assertEquals(setOf("ja", "en"), MusicLanguages.defaultForRegion("JP", "ja"))
        assertEquals(setOf("ko", "en"), MusicLanguages.defaultForRegion("KR", "ko"))
        assertEquals(setOf("es", "en"), MusicLanguages.defaultForRegion("MX", "es"))
        assertEquals(setOf("en"), MusicLanguages.defaultForRegion("US", "en"))
    }

    @Test
    fun unknownRegionFallsBackToSupportedLocaleOrEnglish() {
        assertEquals(setOf("fr", "en"), MusicLanguages.defaultForRegion("ZZ", "fr"))
        assertEquals(setOf("en"), MusicLanguages.defaultForRegion(null, null))
    }

    @Test
    fun allIndianStatePresetsCoverSupportedLanguages() {
        assertEquals(36, MusicLanguages.INDIAN_STATE_PRESETS.size)
        MusicLanguages.INDIAN_STATE_PRESETS.forEach { preset ->
            assert(preset.languageCodes.isNotEmpty()) { "${preset.name} must have languages" }
            preset.languageCodes.forEach { code ->
                assert(MusicLanguages.getByCode(code) != null) { "Unsupported code $code in ${preset.name}" }
            }
        }
        assertEquals(setOf("bn", "hi"), MusicLanguages.defaultForIndianState("WB"))
        assertEquals(setOf("ta", "en"), MusicLanguages.defaultForIndianState("Tamil Nadu"))
        assertEquals(setOf("mr", "hi"), MusicLanguages.defaultForIndianState("MH"))
        assertEquals(setOf("te", "hi"), MusicLanguages.defaultForIndianState("Telangana"))
    }
}
