/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gungun.music.ui.screens.Screens
import com.gungun.music.ui.theme.LocalGungunGlass
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

@Stable
private fun isRouteSelected(
    currentRoute: String?,
    screenRoute: String,
    navigationItems: List<Screens>,
): Boolean {
    if (currentRoute == null) return false
    if (currentRoute == screenRoute) return true
    if (navigationItems.any { it.route == screenRoute } &&
        currentRoute.startsWith("$screenRoute/")
    ) {
        return true
    }

    if (screenRoute == Screens.Search.route &&
        (currentRoute.startsWith("search/") || currentRoute == "search/{query}")
    ) {
        return true
    }

    return false
}

@Composable
private fun rememberNavigationClickHandler(
    isSelected: Boolean,
    isSearchItem: Boolean,
    onSearchLongClick: (() -> Unit)?,
    onItemClick: (Boolean) -> Unit,
): Pair<MutableInteractionSource, () -> Unit> {
    val haptics = LocalHapticFeedback.current
    val viewConfiguration = LocalViewConfiguration.current
    val currentIsSelected by rememberUpdatedState(isSelected)
    val currentOnSearchLongClick by rememberUpdatedState(onSearchLongClick)
    val currentOnItemClick by rememberUpdatedState(onItemClick)
    val interactionSource = remember { MutableInteractionSource() }
    var suppressNextClick by remember { mutableStateOf(false) }

    if (isSearchItem && onSearchLongClick != null) {
        LaunchedEffect(interactionSource) {
            interactionSource.interactions.collectLatest { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> {
                        suppressNextClick = false
                        delay(viewConfiguration.longPressTimeoutMillis)
                        suppressNextClick = true
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        currentOnSearchLongClick?.invoke()
                    }
                    is PressInteraction.Cancel -> {
                        suppressNextClick = false
                    }
                    else -> Unit
                }
            }
        }
    }

    val onClick = {
        if (suppressNextClick) {
            suppressNextClick = false
        } else {
            currentOnItemClick(currentIsSelected)
        }
    }
    return interactionSource to onClick
}

@Composable
fun AppNavigationRail(
    navigationItems: List<Screens>,
    currentRoute: String?,
    onItemClick: (Screens, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    selectedTabRoute: String? = null,
    pureBlack: Boolean = false,
    onSearchLongClick: (() -> Unit)? = null,
) {
    val glass = LocalGungunGlass.current
    val containerColor = if (pureBlack) Color.Black else glass.barSurfaceColor
    val effectiveRoute = selectedTabRoute ?: currentRoute

    NavigationRail(
        modifier = modifier,
        containerColor = containerColor,
    ) {
        Spacer(modifier = Modifier.weight(1f))

        navigationItems.forEach { screen ->
            key(screen.route) {
                val isSelected =
                    remember(effectiveRoute, screen.route) {
                        isRouteSelected(effectiveRoute, screen.route, navigationItems)
                    }
                val iconRes =
                    remember(isSelected, screen) {
                        if (isSelected) screen.iconIdActive else screen.iconIdInactive
                    }
                val (interactionSource, handleClick) =
                    rememberNavigationClickHandler(
                        isSelected = isSelected,
                        isSearchItem = screen == Screens.Search && onSearchLongClick != null,
                        onSearchLongClick = onSearchLongClick,
                        onItemClick = { selectedNow -> onItemClick(screen, selectedNow) },
                    )

                NavigationRailItem(
                    selected = isSelected,
                    onClick = handleClick,
                    interactionSource = interactionSource,
                    icon = {
                        Icon(
                            painter = painterResource(id = iconRes),
                            contentDescription = stringResource(screen.titleId),
                        )
                    },
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))
    }
}

@Composable
fun AppNavigationBar(
    navigationItems: List<Screens>,
    currentRoute: String?,
    onItemClick: (Screens, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    selectedTabRoute: String? = null,
    pureBlack: Boolean = false,
    slimNav: Boolean = false,
    onSearchLongClick: (() -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val glass = LocalGungunGlass.current
    val isDarkSurface = pureBlack || colorScheme.surface.luminance() < 0.5f
    val backdropColor = if (pureBlack) Color.Black else glass.barSurfaceColor.copy(alpha = 0.95f)
    val effectiveRoute = selectedTabRoute ?: currentRoute

    val capsuleGradient =
        remember(pureBlack, glass, colorScheme, isDarkSurface) {
            if (pureBlack) {
                Brush.verticalGradient(
                    colors = listOf(
                        colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                        Color.Black.copy(alpha = 0.99f),
                    ),
                )
            } else {
                Brush.verticalGradient(
                    colors = listOf(
                        glass.barSurfaceColor.copy(alpha = 0.94f),
                        androidx.compose.ui.graphics.lerp(
                            glass.barSurfaceColor,
                            if (isDarkSurface) colorScheme.background else colorScheme.surfaceContainerLowest,
                            if (isDarkSurface) 0.30f else 0.20f,
                        ).copy(alpha = 0.97f),
                    ),
                )
            }
        }

    val capsuleBorder =
        remember(pureBlack, glass) {
            if (pureBlack) {
                BorderStroke(
                    width = 1.dp,
                    brush = glass.glassBorderSubtleBrush,
                )
            } else {
                BorderStroke(
                    width = 1.dp,
                    brush = glass.glassBorderBrush,
                )
            }
        }

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0.0f to backdropColor.copy(alpha = 0.0f),
                        0.22f to backdropColor.copy(alpha = 0.78f),
                        0.55f to backdropColor.copy(alpha = 0.94f),
                        1.0f to backdropColor,
                    ),
                )
                .windowInsetsPadding(
                    WindowInsets.navigationBars.only(
                        WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
                    ),
                )
                .padding(
                    horizontal = 16.dp,
                    vertical = if (slimNav) 4.dp else 6.dp,
                ),
    ) {
        Surface(
            shape = RoundedCornerShape(34.dp),
            color = Color.Transparent,
            shadowElevation = if (isDarkSurface) 10.dp else 6.dp,
            border = capsuleBorder,
            modifier =
                Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(capsuleGradient)
                        .padding(horizontal = 8.dp),
            ) {
                navigationItems.forEach { screen ->
                    key(screen.route) {
                        val isSelected =
                            remember(effectiveRoute, screen.route) {
                                isRouteSelected(effectiveRoute, screen.route, navigationItems)
                            }
                        val iconRes =
                            remember(isSelected, screen) {
                                if (isSelected) screen.iconIdActive else screen.iconIdInactive
                            }
                        val (interactionSource, handleClick) =
                            rememberNavigationClickHandler(
                                isSelected = isSelected,
                                isSearchItem = screen == Screens.Search && onSearchLongClick != null,
                                onSearchLongClick = onSearchLongClick,
                                onItemClick = { selectedNow -> onItemClick(screen, selectedNow) },
                            )

                        NavigationCapsuleTabItem(
                            label = stringResource(screen.titleId),
                            iconRes = iconRes,
                            isSelected = isSelected,
                            isDarkSurface = isDarkSurface,
                            slimNav = slimNav,
                            interactionSource = interactionSource,
                            onClick = handleClick,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavigationCapsuleTabItem(
    label: String,
    iconRes: Int,
    isSelected: Boolean,
    isDarkSurface: Boolean,
    slimNav: Boolean,
    interactionSource: MutableInteractionSource,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val unselectedColor =
        if (isDarkSurface) {
            colorScheme.onSurface.copy(alpha = 0.80f)
        } else {
            colorScheme.onSurfaceVariant
        }
    val tintColor by animateColorAsState(
        targetValue = if (isSelected) colorScheme.primary else unselectedColor,
        animationSpec = tween(durationMillis = 180),
        label = "navItemTint",
    )
    val indicatorWidth by animateDpAsState(
        targetValue = if (isSelected) 42.dp else 0.dp,
        animationSpec = tween(durationMillis = 200),
        label = "navIndicatorWidth",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .fillMaxHeight()
                .clip(RoundedCornerShape(28.dp))
                .semantics { selected = isSelected }
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    role = Role.Tab,
                    onClick = onClick,
                ),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(top = 2.dp),
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = label,
                tint = tintColor,
                modifier = Modifier.size(if (slimNav) 22.dp else 24.dp),
            )
            if (!slimNav) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = label,
                    color = tintColor,
                    style =
                        MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 11.5.sp,
                            lineHeight = 14.sp,
                            letterSpacing = 0.1.sp,
                        ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier =
                    Modifier
                        .width(indicatorWidth)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(colorScheme.primary),
            )
        }
    }
}
