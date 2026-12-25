/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.screens.wrapped.pages

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gungun.music.R
import com.gungun.music.db.entities.SongWithStats
import com.gungun.music.ui.screens.wrapped.components.RecapAccent
import com.gungun.music.ui.screens.wrapped.components.RecapEyebrowPill
import com.gungun.music.ui.screens.wrapped.components.RecapLeaderboardRow
import com.gungun.music.ui.screens.wrapped.components.formatRecapMinutes
import kotlinx.coroutines.delay

@Composable
fun WrappedTop5SongsScreen(
    topSongs: List<SongWithStats>,
    isVisible: Boolean,
) {
    var visible by remember { mutableStateOf(false) }
    val andWord = stringResource(R.string.and)

    LaunchedEffect(isVisible) {
        if (isVisible) {
            delay(100)
            visible = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 92.dp)
                .widthIn(max = 540.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(420)) + slideInVertically(tween(420)) { -16 },
            ) {
                RecapEyebrowPill(
                    text = stringResource(R.string.recap_eyebrow_top_5_songs),
                    accentColor = RecapAccent.VioletRose.primary,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(480, delayMillis = 80)) + slideInVertically(tween(480, delayMillis = 80)) { 18 },
            ) {
                Text(
                    text = stringResource(id = R.string.wrapped_top_5_songs_title),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 36.sp,
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                topSongs.forEachIndexed { index, song ->
                    val artistSubtitle = song.artists
                        .joinToString(" $andWord ") { it.name }
                        .ifBlank { song.artistName.orEmpty() }

                    AnimatedVisibility(
                        visible = visible,
                        enter = fadeIn(tween(420, delayMillis = 160 + index * 90)) +
                            slideInVertically(tween(420, delayMillis = 160 + index * 90)) { 28 },
                    ) {
                        RecapLeaderboardRow(
                            rank = index + 1,
                            title = song.title,
                            subtitle = artistSubtitle,
                            imageUrl = song.thumbnailUrl,
                            imageContentDescription = stringResource(R.string.wrapped_top_song_album_art_content_description),
                            accent = RecapAccent.VioletRose,
                            isCircular = false,
                            trailingPill = formatRecapMinutes(song.timeListened),
                            fallbackIconRes = R.drawable.music_note,
                        )
                    }
                }
            }
        }
    }
}
