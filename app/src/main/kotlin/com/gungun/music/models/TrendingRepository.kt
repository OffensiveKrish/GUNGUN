/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.models

import com.gungun.innertube.models.SongItem
import javax.inject.Inject
import javax.inject.Singleton

/**
 * In-memory session cache sharing live YouTube Music Trending Now tracks between
 * [com.gungun.music.viewmodels.HomeViewModel] and [com.gungun.music.viewmodels.TrendingNowViewModel]
 * so opening "View all" renders current songs immediately while loading additional pages.
 */
@Singleton
class TrendingRepository @Inject constructor() {

    companion object {
        const val FRESH_TTL_MS = 10 * 60 * 1000L
    }

    data class IndiaChartsSnapshot(
        val songs: List<SongItem>,
        val continuation: String?,
        val fetchedAtMs: Long,
    )

    data class PersonalizedSnapshot(
        val key: String,
        val songs: List<SongItem>,
        val fetchedAtMs: Long,
    )

    @Volatile
    private var indiaSnapshot: IndiaChartsSnapshot? = null

    @Volatile
    private var personalizedSnapshot: PersonalizedSnapshot? = null

    fun updateIndiaCharts(songs: List<SongItem>, continuation: String?) {
        val clean = songs.filter { !it.isEpisode }.distinctBy { it.id }
        if (clean.isEmpty()) return
        indiaSnapshot = IndiaChartsSnapshot(
            songs = clean,
            continuation = continuation?.takeIf { it.isNotBlank() },
            fetchedAtMs = System.currentTimeMillis(),
        )
    }

    fun getFreshIndiaCharts(nowMs: Long = System.currentTimeMillis()): IndiaChartsSnapshot? {
        val snap = indiaSnapshot ?: return null
        return snap.takeIf { (nowMs - it.fetchedAtMs) < FRESH_TTL_MS }
    }

    fun updatePersonalized(key: String, songs: List<SongItem>) {
        val clean = songs.filter { !it.isEpisode }.distinctBy { it.id }
        if (clean.isEmpty()) return
        personalizedSnapshot = PersonalizedSnapshot(
            key = key,
            songs = clean,
            fetchedAtMs = System.currentTimeMillis(),
        )
    }

    fun getFreshPersonalized(key: String, nowMs: Long = System.currentTimeMillis()): List<SongItem>? {
        val snap = personalizedSnapshot ?: return null
        if (snap.key != key || (nowMs - snap.fetchedAtMs) >= FRESH_TTL_MS) return null
        return snap.songs
    }

    fun clear() {
        indiaSnapshot = null
        personalizedSnapshot = null
    }
}
