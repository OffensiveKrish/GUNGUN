package com.gungun.music.models

import org.junit.Assert.assertEquals
import org.junit.Test

class MusicLanguagesDefaultTest {
    private val expectedOrderedLanguages = listOf(
        MusicLanguage("hi", "Hindi", "हिन्दी"),
        MusicLanguage("bn", "Bengali", "বাংলা"),
        MusicLanguage("en", "English", "English"),
        MusicLanguage("ta", "Tamil", "தமிழ்"),
        MusicLanguage("te", "Telugu", "తెలుగు"),
        MusicLanguage("pa", "Punjabi", "ਪੰਜਾਬੀ"),
        MusicLanguage("ml", "Malayalam", "മലയാളം"),
        MusicLanguage("kn", "Kannada", "ಕನ್ನಡ"),
        MusicLanguage("mr", "Marathi", "मराठी"),
        MusicLanguage("gu", "Gujarati", "ગુજરાતી"),
        MusicLanguage("bho", "Bhojpuri", "भोजपुरी"),
        MusicLanguage("as", "Assamese", "অসমীয়া"),
        MusicLanguage("or", "Odia", "ଓଡ଼ିଆ"),
        MusicLanguage("ur", "Urdu", "اردو"),
        MusicLanguage("sa", "Sanskrit", "संस्कृतम्"),
        MusicLanguage("raj", "Rajasthani", "राजस्थानी"),
        MusicLanguage("bgc", "Haryanvi", "हरियाणवी"),
    )

    @Test
    fun supportedListContainsOnlyThe17ApprovedLanguagesInExactOrder() {
        assertEquals(17, MusicLanguages.SUPPORTED.size)
        assertEquals(expectedOrderedLanguages, MusicLanguages.SUPPORTED)
    }

    @Test
    fun sanitizeDropsAllForeignAndUnknownLanguages() {
        val raw = setOf("hi", "bn", "ko", "ja", "es", "fr", "de", "pt", "ar", "ru", "id", "tr", "it", "zh", "xx", "TA")
        assertEquals(setOf("hi", "bn", "ta"), MusicLanguages.sanitize(raw))
    }

    @Test
    fun displayNameMatchesExpectedFormat() {
        assertEquals("Hindi – हिन्दी", MusicLanguages.getDisplayName("hi"))
        assertEquals("English", MusicLanguages.getDisplayName("en"))
        assertEquals("Haryanvi – हरियाणवी", MusicLanguages.getDisplayName("bgc"))
    }

    @Test
    fun defaultForRegionOnlyReturnsApprovedLanguages() {
        val approved = expectedOrderedLanguages.map { it.code }.toSet()
        val samples = listOf(
            "IN" to "en",
            "IN" to "bn",
            "IN" to "ta",
            "IN" to "te",
            "BD" to "bn",
            "PK" to "ur",
            "NP" to "hi",
            "LK" to "ta",
            "US" to "en",
            "JP" to "ja",
            "KR" to "ko",
            "ZZ" to "fr",
            null to null,
        )
        samples.forEach { (cc, lang) ->
            val result = MusicLanguages.defaultForRegion(cc, lang)
            assert(result.isNotEmpty()) { "Empty default for $cc/$lang" }
            assert(result.all { it in approved }) { "Non-approved code in $result for $cc/$lang" }
        }
        assertEquals(setOf("hi", "en"), MusicLanguages.defaultForRegion("IN", "en"))
        assertEquals(setOf("bn", "hi"), MusicLanguages.defaultForRegion("IN", "bn"))
        assertEquals(setOf("ta", "hi"), MusicLanguages.defaultForRegion("IN", "ta"))
        assertEquals(setOf("bn", "en"), MusicLanguages.defaultForRegion("BD", "bn"))
        assertEquals(setOf("ur", "pa"), MusicLanguages.defaultForRegion("PK", "ur"))
        assertEquals(setOf("en"), MusicLanguages.defaultForRegion("JP", "ja"))
    }

    @Test
    fun orderedForUserFloatsSelectedLanguagesAndKeepsAll17Approved() {
        val ordered = MusicLanguages.orderedForUser(setOf("bn", "pa", "ko"))
        assertEquals(17, ordered.size)
        assertEquals(listOf("bn", "pa"), ordered.take(2).map { it.code })
        assertEquals(expectedOrderedLanguages.map { it.code }.toSet(), ordered.map { it.code }.toSet())
    }

    @Test
    fun browseParamsOnlyReferenceApprovedLanguages() {
        val approved = expectedOrderedLanguages.map { it.code }.toSet()
        assert(MusicLanguages.BROWSE_PARAMS.isNotEmpty())
        assert(MusicLanguages.BROWSE_PARAMS.keys.all { it in approved })
    }
}
