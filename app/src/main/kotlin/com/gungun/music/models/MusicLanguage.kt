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
    val SUPPORTED = listOf(
        // Indian Languages (Priority)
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

        // International Languages
        MusicLanguage("ko", "Korean", "한국어 / K-Pop"),
        MusicLanguage("ja", "Japanese", "日本語 / J-Pop"),
        MusicLanguage("es", "Spanish", "Español"),
        MusicLanguage("fr", "French", "Français"),
        MusicLanguage("de", "German", "Deutsch"),
        MusicLanguage("pt", "Portuguese", "Português"),
        MusicLanguage("ar", "Arabic", "العربية"),
        MusicLanguage("ru", "Russian", "Русский"),
        MusicLanguage("id", "Indonesian", "Bahasa Indonesia"),
        MusicLanguage("tr", "Turkish", "Türkçe"),
        MusicLanguage("it", "Italian", "Italiano"),
        MusicLanguage("zh", "Chinese", "中文"),
    )

    fun getByCode(code: String): MusicLanguage? =
        SUPPORTED.find { it.code.equals(code, ignoreCase = true) }

    fun getDisplayName(code: String): String =
        getByCode(code)?.let { "${it.name} (${it.nativeName})" } ?: code
}
