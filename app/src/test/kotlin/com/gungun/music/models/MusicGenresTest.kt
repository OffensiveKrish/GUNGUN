/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicGenresTest {
    @Test
    fun supportedGenresHaveUniqueIdsAndLabels() {
        val ids = MusicGenres.SUPPORTED.map { it.id }
        val labels = MusicGenres.SUPPORTED.map { it.label }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(labels.size, labels.toSet().size)
        assertTrue(ids.size >= 10)
    }

    @Test
    fun sanitizeDropsUnknownValuesAndNormalizesCase() {
        val cleaned = MusicGenres.sanitize(setOf(" Romance ", "LOFI", "action", "crime", "documentary"))
        assertEquals(setOf("romance", "lofi"), cleaned)
    }

    @Test
    fun matchesChipTitlePrioritizesSelectedMoods() {
        assertTrue(MusicGenres.matchesChipTitle("Romance", setOf("romance")))
        assertTrue(MusicGenres.matchesChipTitle("Relax", setOf("chill")))
        assertTrue(MusicGenres.matchesChipTitle("Feel good", setOf("feel_good")))
        assertTrue(MusicGenres.matchesChipTitle("Happy", setOf("feel_good")))
        assertTrue(MusicGenres.matchesChipTitle("Workout", setOf("workout")))
        assertTrue(MusicGenres.matchesChipTitle("Dance & Electronic", setOf("dance")))
        assertTrue(MusicGenres.matchesChipTitle("Devotional Bhajan", setOf("devotional")))
        assertFalse(MusicGenres.matchesChipTitle("Podcasts", setOf("romance", "chill")))
    }

    @Test
    fun canonicalMoodKeyDeduplicatesSynonymousMoodLabels() {
        assertEquals(MusicGenres.canonicalMoodKey("Romance"), MusicGenres.canonicalMoodKey("Romantic"))
        assertEquals(MusicGenres.canonicalMoodKey("Chill"), MusicGenres.canonicalMoodKey("Relax"))
        assertEquals(MusicGenres.canonicalMoodKey("Feel good"), MusicGenres.canonicalMoodKey("Happy"))
        assertEquals(MusicGenres.canonicalMoodKey("Sad"), MusicGenres.canonicalMoodKey("Sad & Soulful"))
    }
}
