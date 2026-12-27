/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gungun.music.R
import com.gungun.music.ui.theme.BrandAccentRose

private val GungunObsidianBadgeGradient = Brush.radialGradient(
    colors = listOf(
        Color(0xFF31161F),
        Color(0xFF141017),
        Color(0xFF0E0B11),
    ),
)

@Composable
fun GungunBrandBadge(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
) {
    val cornerRadius = size * 0.24f
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(GungunObsidianBadgeGradient)
            .border(width = 0.75.dp, color = Color.White.copy(alpha = 0.10f), shape = shape),
    ) {
        Image(
            painter = painterResource(R.drawable.gungun_music_symbol),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(size * 0.78f),
        )
    }
}

@Composable
fun GungunWordmark(
    modifier: Modifier = Modifier,
    badgeSize: Dp = 30.dp,
    showBengaliSubtitle: Boolean = false,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    fontSize: TextUnit = 21.sp,
) {
    val appName = stringResource(R.string.app_name)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = appName
        },
    ) {
        GungunBrandBadge(size = badgeSize)
        Spacer(modifier = Modifier.width(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "Gungun",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = fontSize,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.6).sp,
                ),
                color = textColor,
                maxLines = 1,
            )
            Box(
                modifier = Modifier
                    .padding(start = 2.dp, bottom = 5.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(BrandAccentRose),
            )
        }
        if (showBengaliSubtitle) {
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.app_name_bengali),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
