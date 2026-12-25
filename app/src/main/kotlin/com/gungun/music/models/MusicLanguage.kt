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

data class IndianStateMusicPreset(
    val code: String,
    val name: String,
    val languageCodes: Set<String>,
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

    /**
     * Returns region- and locale-aware default music languages when the user
     * hasn't explicitly chosen preferences yet.
     */
    fun defaultForRegion(
        countryCode: String?,
        localeLanguage: String? = null,
    ): Set<String> {
        val cc = countryCode?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
        val lang = localeLanguage?.trim()?.lowercase()?.takeIf { getByCode(it) != null }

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
            "JP" -> setOf("ja", "en")
            "KR" -> setOf("ko", "en")
            "ES", "MX", "AR", "CO", "CL", "PE", "VE", "EC", "UY" -> setOf("es", "en")
            "FR", "BE", "CH", "SN", "CI" -> setOf("fr", "en")
            "DE", "AT" -> setOf("de", "en")
            "BR", "PT", "AO", "MZ" -> setOf("pt", "en")
            "IT" -> setOf("it", "en")
            "RU", "KZ", "BY" -> setOf("ru", "en")
            "TR" -> setOf("tr", "en")
            "ID" -> setOf("id", "en")
            "CN", "TW", "HK", "SG" -> setOf("zh", "en")
            "SA", "AE", "EG", "QA", "KW", "OM", "BH", "MA", "DZ", "TN", "JO", "IQ", "LB" -> setOf("ar", "en")
            "US", "GB", "CA", "AU", "NZ", "IE" -> setOf("en")
            else -> if (lang != null && lang != "en") setOf(lang, "en") else setOf("en")
        }

        return regional.filter { getByCode(it) != null }.toSet().ifEmpty { setOf("en") }
    }

    /**
     * Privacy-friendly (zero location permission) preset mapping for all
     * 28 Indian states and 8 union territories.
     */
    val INDIAN_STATE_PRESETS: List<IndianStateMusicPreset> = listOf(
        IndianStateMusicPreset("AN", "Andaman & Nicobar", setOf("hi", "en")),
        IndianStateMusicPreset("AP", "Andhra Pradesh", setOf("te", "hi")),
        IndianStateMusicPreset("AR", "Arunachal Pradesh", setOf("hi", "en")),
        IndianStateMusicPreset("AS", "Assam", setOf("as", "hi")),
        IndianStateMusicPreset("BR", "Bihar", setOf("bho", "hi")),
        IndianStateMusicPreset("CH", "Chandigarh", setOf("pa", "hi")),
        IndianStateMusicPreset("CG", "Chhattisgarh", setOf("hi", "en")),
        IndianStateMusicPreset("DN", "Dadra & Nagar Haveli and Daman & Diu", setOf("gu", "hi")),
        IndianStateMusicPreset("DL", "Delhi", setOf("hi", "en")),
        IndianStateMusicPreset("GA", "Goa", setOf("mr", "hi")),
        IndianStateMusicPreset("GJ", "Gujarat", setOf("gu", "hi")),
        IndianStateMusicPreset("HR", "Haryana", setOf("bgc", "hi")),
        IndianStateMusicPreset("HP", "Himachal Pradesh", setOf("hi", "en")),
        IndianStateMusicPreset("JK", "Jammu & Kashmir", setOf("ur", "hi")),
        IndianStateMusicPreset("JH", "Jharkhand", setOf("bho", "hi")),
        IndianStateMusicPreset("KA", "Karnataka", setOf("kn", "en")),
        IndianStateMusicPreset("KL", "Kerala", setOf("ml", "en")),
        IndianStateMusicPreset("LA", "Ladakh", setOf("ur", "hi")),
        IndianStateMusicPreset("LD", "Lakshadweep", setOf("ml", "en")),
        IndianStateMusicPreset("MP", "Madhya Pradesh", setOf("hi", "en")),
        IndianStateMusicPreset("MH", "Maharashtra", setOf("mr", "hi")),
        IndianStateMusicPreset("MN", "Manipur", setOf("hi", "en")),
        IndianStateMusicPreset("ML", "Meghalaya", setOf("hi", "en")),
        IndianStateMusicPreset("MZ", "Mizoram", setOf("hi", "en")),
        IndianStateMusicPreset("NL", "Nagaland", setOf("hi", "en")),
        IndianStateMusicPreset("OD", "Odisha", setOf("or", "hi")),
        IndianStateMusicPreset("PY", "Puducherry", setOf("ta", "en")),
        IndianStateMusicPreset("PB", "Punjab", setOf("pa", "hi")),
        IndianStateMusicPreset("RJ", "Rajasthan", setOf("raj", "hi")),
        IndianStateMusicPreset("SK", "Sikkim", setOf("hi", "en")),
        IndianStateMusicPreset("TN", "Tamil Nadu", setOf("ta", "en")),
        IndianStateMusicPreset("TS", "Telangana", setOf("te", "hi")),
        IndianStateMusicPreset("TR", "Tripura", setOf("bn", "hi")),
        IndianStateMusicPreset("UP", "Uttar Pradesh", setOf("hi", "en")),
        IndianStateMusicPreset("UK", "Uttarakhand", setOf("hi", "en")),
        IndianStateMusicPreset("WB", "West Bengal", setOf("bn", "hi")),
    )

    fun defaultForIndianState(stateCodeOrName: String): Set<String>? {
        val needle = stateCodeOrName.trim()
        if (needle.isEmpty()) return null
        return INDIAN_STATE_PRESETS.find {
            it.code.equals(needle, ignoreCase = true) ||
                it.name.equals(needle, ignoreCase = true)
        }?.languageCodes
    }
}
