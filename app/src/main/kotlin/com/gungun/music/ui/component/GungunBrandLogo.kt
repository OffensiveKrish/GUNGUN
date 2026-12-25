/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gungun.music.R
import com.gungun.music.ui.theme.BrandAccentCrimson
import com.gungun.music.ui.theme.BrandAccentPlum
import com.gungun.music.ui.theme.BrandAccentRose

private val GungunBrandGradient = Brush.linearGradient(
    colors = listOf(
        BrandAccentRose,
        BrandAccentCrimson,
        BrandAccentPlum,
    ),
)

@Composable
fun GungunBrandBadge(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
) {
    val cornerRadius = size * 0.24f
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(GungunBrandGradient),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_gungun_mark),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.68f),
        )
    }
}

@Composable
fun GungunWordmark(
    modifier: Modifier = Modifier,
    badgeSize: Dp = 30.dp,
    showBengaliSubtitle: Boolean = false,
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
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.6).sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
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
