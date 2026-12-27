/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.component

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.gungun.music.R
import com.gungun.music.constants.ThumbnailCornerRadius
import com.gungun.music.models.HomeGenreMoodCard
import com.gungun.music.ui.theme.LocalGungunGlass
import com.gungun.music.ui.utils.resize

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GenreMoodArtworkCard(
    card: HomeGenreMoodCard,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    fillMaxWidth: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGungunGlass.current
    val gradientStart = remember(card.accentStart) { Color(card.accentStart) }
    val gradientEnd = remember(card.accentEnd) { Color(card.accentEnd) }

    GridItem(
        title = card.title,
        subtitle = card.subtitle,
        thumbnailContent = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(ThumbnailCornerRadius))
                    .background(Brush.linearGradient(listOf(gradientStart, gradientEnd)))
                    .border(
                        width = 1.dp,
                        brush = glass.glassBorderBrush,
                        shape = RoundedCornerShape(ThumbnailCornerRadius),
                    ),
            ) {
                if (card.thumbnailUrl.isNullOrBlank()) {
                    Icon(
                        painter = painterResource(R.drawable.discover_tune),
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(40.dp),
                    )
                } else {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(card.thumbnailUrl.resize(544, 544))
                            .crossfade(true)
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .networkCachePolicy(CachePolicy.ENABLED)
                            .build(),
                        contentDescription = card.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        },
        thumbnailRatio = 1f,
        fillMaxWidth = fillMaxWidth,
        modifier = modifier.combinedClickable(
            onClick = onClick,
            onLongClick = onLongClick,
        ),
    )
}
