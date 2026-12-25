/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.screens.wrapped.pages

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gungun.music.R
import com.gungun.music.ui.screens.wrapped.WrappedConstants
import com.gungun.music.ui.screens.wrapped.WrappedState
import com.gungun.music.ui.screens.wrapped.components.RecapEyebrowPill
import com.gungun.music.ui.screens.wrapped.components.RecapPalette
import com.gungun.music.ui.screens.wrapped.components.formatRecapNumber

@Composable
fun ConclusionPage(
    state: WrappedState? = null,
    onClose: () -> Unit,
) {
    val year = remember { WrappedConstants.YEAR }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 92.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(104.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFF111015))
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                RecapPalette.Rose.copy(alpha = 0.56f),
                                RecapPalette.Coral.copy(alpha = 0.36f),
                            ),
                        ),
                        shape = RoundedCornerShape(28.dp),
                    ),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.gungun_music_symbol),
                    contentDescription = stringResource(R.string.wrapped_logo_content_description),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(68.dp),
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            RecapEyebrowPill(
                text = "${stringResource(R.string.recap_badge_label)} · $year",
                accentColor = RecapPalette.Coral,
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.wrapped_thank_you),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 36.sp,
                ),
                color = Color.White,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.wrapped_special_thanks),
                style = MaterialTheme.typography.bodyMedium,
                color = RecapPalette.Muted,
                textAlign = TextAlign.Center,
            )

            if (state != null && (state.totalMinutes > 0L || state.uniqueSongCount > 0 || state.uniqueArtistCount > 0)) {
                Spacer(modifier = Modifier.height(28.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SummaryStatTile(
                        value = formatRecapNumber(state.totalMinutes),
                        label = stringResource(R.string.recap_summary_minutes_label),
                        modifier = Modifier.weight(1f),
                    )
                    SummaryStatTile(
                        value = formatRecapNumber(state.uniqueSongCount.toLong()),
                        label = stringResource(R.string.recap_summary_songs_label),
                        modifier = Modifier.weight(1f),
                    )
                    SummaryStatTile(
                        value = formatRecapNumber(state.uniqueArtistCount.toLong()),
                        label = stringResource(R.string.recap_summary_artists_label),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(34.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(CircleShape)
                    .background(RecapPalette.PrimaryGradient)
                    .clickable(onClick = onClose),
            ) {
                Text(
                    text = stringResource(R.string.wrapped_close),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun SummaryStatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(RecapPalette.CardSurface.copy(alpha = 0.84f))
            .border(1.dp, RecapPalette.CardBorder, RoundedCornerShape(18.dp))
            .padding(horizontal = 8.dp, vertical = 14.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum",
            ),
            color = Color.White,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = RecapPalette.Muted,
            maxLines = 1,
        )
    }
}
