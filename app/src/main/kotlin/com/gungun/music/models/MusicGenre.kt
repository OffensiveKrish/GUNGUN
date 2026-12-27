/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.models

data class MusicGenre(
    val id: String,
    val label: String,
    val queryKeyword: String,
    val accentStart: Long,
    val accentEnd: Long,
)

object MusicGenres {
    /**
     * Curated music-only moods and genres used for onboarding personalization,
     * the missing-selection prompt, and Home mood/genre prioritization.
     */
    val SUPPORTED: List<MusicGenre> = listOf(
        MusicGenre("romance", "Romance", "Romantic", 0xFFD81B60, 0xFF880E4F),
        MusicGenre("pop", "Pop", "Pop Hits", 0xFF2563EB, 0xFF3730A3),
        MusicGenre("chill", "Chill", "Chill", 0xFF0D9488, 0xFF155E75),
        MusicGenre("feel_good", "Feel good", "Feel Good", 0xFFD97706, 0xFFC2410C),
        MusicGenre("party", "Party", "Party Dance", 0xFF9333EA, 0xFF701A75),
        MusicGenre("workout", "Workout", "Workout Energy", 0xFFDC2626, 0xFF9A3412),
        MusicGenre("devotional", "Devotional", "Devotional Bhajan", 0xFFB45309, 0xFF78350F),
        MusicGenre("lofi", "Lo-Fi", "Lo-Fi", 0xFF4338CA, 0xFF312E81),
        MusicGenre("sad", "Sad & Soulful", "Sad Songs", 0xFF334155, 0xFF1E293B),
        MusicGenre("retro", "Retro Classics", "Old Classic", 0xFF991B1B, 0xFF7C2D12),
        MusicGenre("hiphop", "Hip-Hop", "Hip Hop Rap", 0xFF15803D, 0xFF115E59),
        MusicGenre("folk", "Classical & Folk", "Classical Folk", 0xFF166534, 0xFF134E4A),
        MusicGenre("dance", "Dance", "Dance Hits", 0xFFDB2777, 0xFF7C3AED),
    )

    val ESSENTIAL_MOODS: List<MusicGenre> = listOf(
        MusicGenre("romance", "Romantic", "Romantic", 0xFFD81B60, 0xFF880E4F),
        MusicGenre("devotional", "Devotional", "Devotional Bhajan", 0xFFB45309, 0xFF78350F),
        MusicGenre("sad", "Sad", "Sad Songs", 0xFF334155, 0xFF1E293B),
        MusicGenre("feel_good", "Happy", "Happy Feel Good", 0xFFD97706, 0xFFC2410C),
        MusicGenre("chill", "Relax", "Relax Chill", 0xFF0D9488, 0xFF155E75),
        MusicGenre("party", "Party", "Party Hits", 0xFF9333EA, 0xFF701A75),
        MusicGenre("workout", "Workout", "Workout Energy", 0xFFDC2626, 0xFF9A3412),
        MusicGenre("dance", "Dance", "Dance Hits", 0xFFDB2777, 0xFF7C3AED),
    )

    private val SUPPORTED_IDS: Set<String> = SUPPORTED.map { it.id }.toSet()

    fun getById(id: String): MusicGenre? =
        SUPPORTED.find { it.id.equals(id, ignoreCase = true) }

    fun sanitize(ids: Set<String>): Set<String> =
        ids
            .map { it.trim().lowercase() }
            .filter { it in SUPPORTED_IDS }
            .toSet()

    fun orderedForUser(selectedGenreIds: Set<String>): List<MusicGenre> {
        val clean = sanitize(selectedGenreIds)
        if (clean.isEmpty()) return SUPPORTED
        val (preferred, rest) = SUPPORTED.partition { it.id in clean }
        return preferred + rest
    }

    /**
     * Maps YouTube Music mood/genre titles and internal labels to a stable canonical
     * key so synonymous categories (e.g. "Romance" and "Romantic") never duplicate.
     */
    fun canonicalMoodKey(rawTitle: String): String {
        val normalized = rawTitle.trim().lowercase()
        return when {
            normalized.contains("romanc") || normalized.contains("romant") || normalized.contains("love") -> "romance"
            normalized.contains("devotion") || normalized.contains("bhakti") || normalized.contains("bhajan") || normalized.contains("spiritual") -> "devotional"
            normalized.contains("sad") || normalized.contains("melanch") || normalized.contains("heartbreak") || normalized.contains("soulful") -> "sad"
            normalized.contains("happy") || normalized.contains("feel good") || normalized.contains("feel-good") || normalized.contains("joy") -> "feel_good"
            normalized.contains("relax") || normalized.contains("chill") || normalized.contains("calm") || normalized.contains("peace") -> "chill"
            normalized.contains("workout") || normalized.contains("gym") || normalized.contains("fitness") || normalized.contains("energ") -> "workout"
            normalized.contains("dance") || normalized.contains("edm") || normalized.contains("electronic") || normalized.contains("club") -> "dance"
            normalized.contains("party") -> "party"
            normalized.contains("lo-fi") || normalized.contains("lofi") || normalized.contains("focus") || normalized.contains("sleep") -> "lofi"
            normalized.contains("retro") || normalized.contains("classic") || normalized.contains("90s") || normalized.contains("80s") -> "retro"
            normalized.contains("hip") || normalized.contains("rap") -> "hiphop"
            normalized.contains("folk") || normalized.contains("classical") -> "folk"
            normalized == "pop" || normalized.contains("indian pop") -> "pop"
            else -> normalized.replace(Regex("[^a-z0-9]+"), "_").trim('_')
        }
    }

    /**
     * Checks whether a YouTube Music chip title matches any of the user's
     * preferred genres/moods so matching chips can be floated to the front.
     */
    fun matchesChipTitle(chipTitle: String, selectedGenreIds: Set<String>): Boolean {
        val normalized = chipTitle.trim().lowercase()
        if (normalized.isEmpty()) return false
        return sanitize(selectedGenreIds).any { id ->
            when (id) {
                "romance" -> normalized.contains("romance") || normalized.contains("romantic") || normalized.contains("love")
                "pop" -> normalized.contains("pop")
                "chill" -> normalized.contains("chill") || normalized.contains("relax") || normalized.contains("calm") || normalized.contains("peace")
                "feel_good" -> normalized.contains("feel good") || normalized.contains("happy") || normalized.contains("joy") || normalized.contains("energ")
                "party" -> normalized.contains("party") || normalized.contains("dance") || normalized.contains("club")
                "workout" -> normalized.contains("workout") || normalized.contains("gym") || normalized.contains("energy")
                "devotional" -> normalized.contains("devotion") || normalized.contains("spiritual") || normalized.contains("bhakti") || normalized.contains("bhajan") || normalized.contains("sufi")
                "lofi" -> normalized.contains("lo-fi") || normalized.contains("lofi") || normalized.contains("focus") || normalized.contains("sleep")
                "sad" -> normalized.contains("sad") || normalized.contains("melanch") || normalized.contains("heartbreak") || normalized.contains("soulful")
                "retro" -> normalized.contains("retro") || normalized.contains("classic") || normalized.contains("90s")
                "hiphop" -> normalized.contains("hip") || normalized.contains("rap")
                "folk" -> normalized.contains("folk") || normalized.contains("classical") || normalized.contains("commute")
                "dance" -> normalized.contains("dance") || normalized.contains("edm") || normalized.contains("electronic") || normalized.contains("party")
                else -> false
            }
        }
    }
}
