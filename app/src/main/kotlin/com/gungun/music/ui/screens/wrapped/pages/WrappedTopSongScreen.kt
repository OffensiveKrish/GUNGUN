/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.screens.wrapped.pages

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.gungun.music.R
import com.gungun.music.db.entities.SongWithStats
import com.gungun.music.ui.screens.wrapped.WrappedConstants
import com.gungun.music.ui.screens.wrapped.components.RecapAccent
import com.gungun.music.ui.screens.wrapped.components.RecapSpotlightPage
import com.gungun.music.ui.screens.wrapped.components.formatRecapMinutes

@Composable
fun WrappedTopSongScreen(
    topSong: SongWithStats?,
    isVisible: Boolean,
) {
    val andWord = stringResource(R.string.and)
    val artists = topSong?.artists
        ?.joinToString(" $andWord ") { it.name }
        ?.ifBlank { topSong.artistName.orEmpty() }
        .orEmpty()

    RecapSpotlightPage(
        eyebrow = stringResource(R.string.recap_eyebrow_top_song, WrappedConstants.YEAR),
        headline = stringResource(id = R.string.wrapped_top_song_title),
        title = topSong?.title ?: stringResource(id = R.string.wrapped_no_data),
        subtitle = artists.ifBlank { null },
        imageUrl = topSong?.thumbnailUrl,
        imageContentDescription = stringResource(id = R.string.wrapped_top_song_album_art_content_description),
        statPillText = formatRecapMinutes(topSong?.timeListened),
        accent = RecapAccent.VioletRose,
        isVisible = isVisible,
        isCircular = false,
        fallbackIconRes = R.drawable.music_note,
    )
}
