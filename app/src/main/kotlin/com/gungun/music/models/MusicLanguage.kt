/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.models

data class MusicLanguage(
    val code: String,
    val name: String,
    val nativeName: String,
)

object MusicLanguages {
    /**
     * Strict curated list of the 17 approved content languages.
     * No foreign, country, state, or regional entries may be added here.
     */
    val SUPPORTED: List<MusicLanguage> = listOf(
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

    private val SUPPORTED_CODES: Set<String> = SUPPORTED.map { it.code.lowercase() }.toSet()

    /**
     * Native YouTube Music `FEmusic_moods_and_genres_category` browse params.
     * Each entry returns curated Songs, Playlists, Albums, and Artists in a
     * single fast request without triggering `youtubei/v1/search` rate limits.
     */
    val BROWSE_PARAMS: Map<String, String> = mapOf(
        "hi" to "ggMPOg1uX2ZvbzNJMzJwRkFT", // Hindi
        "bn" to "ggMPOg1uX1ZEZzBvYUp0TGNI", // Bengali
        "en" to "ggMPOg1uX1lLQkxHbHhWQUUy", // English (Pop)
        "ta" to "ggMPOg1uX2p2emtjU3J3ZVFB", // Tamil
        "te" to "ggMPOg1uX0syaEVmTXhSOVl6", // Telugu
        "pa" to "ggMPOg1uX1ZKNkRodjF2YWxv", // Punjabi
        "ml" to "ggMPOg1uX050dDRiSWN3R1ZN", // Malayalam
        "kn" to "ggMPOg1uX29zOEp0MzY3djA5", // Kannada
        "mr" to "ggMPOg1uX2Y4V2dyOWVRUHZm", // Marathi
        "gu" to "ggMPOg1uX0RXaUs0U3dTcWtD", // Gujarati
        "bho" to "ggMPOg1uX05iYWtoenBuUkZX", // Bhojpuri
        "bgc" to "ggMPOg1uXzVTb3lITFZwQ2w1", // Haryanvi
    )

    /**
     * Returns the 17 approved languages with the user's selected languages
     * floated to the front while preserving order inside each group.
     */
    fun orderedForUser(selectedCodes: Set<String>): List<MusicLanguage> {
        val clean = sanitize(selectedCodes)
        if (clean.isEmpty()) return SUPPORTED
        val (selected, others) = SUPPORTED.partition { it.code in clean }
        return selected + others
    }

    fun getByCode(code: String): MusicLanguage? =
        SUPPORTED.find { it.code.equals(code, ignoreCase = true) }

    fun getDisplayName(code: String): String =
        getByCode(code)?.let { lang ->
            if (lang.nativeName == lang.name) lang.name else "${lang.name} – ${lang.nativeName}"
        } ?: code

    /**
     * Drops any legacy, unknown, or non-approved language codes so only the
     * 17 approved languages can ever be stored, displayed, or queried.
     */
    fun sanitize(codes: Set<String>): Set<String> =
        codes
            .map { it.trim().lowercase() }
            .filter { it in SUPPORTED_CODES }
            .toSet()

    /**
     * Returns default languages restricted strictly to the 17 approved
     * languages based on country/locale when the user hasn't picked any yet.
     */
    fun defaultForRegion(
        countryCode: String?,
        localeLanguage: String? = null,
    ): Set<String> {
        val cc = countryCode?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
        val lang = localeLanguage?.trim()?.lowercase()?.takeIf { it in SUPPORTED_CODES }

        val regional = when (cc) {
            "IN" -> {
                if (lang != null && lang != "en" && lang != "hi") {
                    setOf(lang, "hi")
                } else {
                    setOf("hi", "en")
                }
            }
            "BD" -> setOf("bn", "en")
            "PK" -> setOf("ur", "pa")
            "NP" -> setOf("hi", "en")
            "LK" -> setOf("ta", "en")
            else -> if (lang != null && lang != "en") setOf(lang, "en") else setOf("en")
        }

        return sanitize(regional).ifEmpty { setOf("en") }
    }
}
