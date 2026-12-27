/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.screens

import android.content.res.Configuration.ORIENTATION_LANDSCAPE
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton as MaterialIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import com.gungun.music.ui.theme.LocalGungunGlass
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.gungun.music.LocalPlayerAwareWindowInsets
import com.gungun.music.R
import com.gungun.music.models.HomePersonalization
import com.gungun.music.models.MusicLanguages
import com.gungun.music.ui.component.ChipsRow
import com.gungun.music.ui.component.GenreMoodArtworkCard
import com.gungun.music.ui.component.IconButton
import com.gungun.music.ui.component.LocalMenuState
import com.gungun.music.ui.component.NavigationTitle
import com.gungun.music.ui.component.shimmer.ListItemPlaceHolder
import com.gungun.music.ui.component.shimmer.ShimmerHost
import com.gungun.music.ui.menu.YouTubePlaylistMenu
import com.gungun.music.ui.theme.LocalIsDarkTheme
import com.gungun.music.ui.utils.backToMain
import com.gungun.music.viewmodels.MoodAndGenresViewModel
import kotlin.math.abs
import com.gungun.music.ui.theme.gungunAdaptiveTopBar
import com.gungun.music.ui.theme.gungunTopAppBarColors

private val MoodAccentColors = listOf(
    Color(0xFFE11D48), // rose
    Color(0xFF7C3AED), // violet
    Color(0xFF0EA5E9), // sky
    Color(0xFF10B981), // emerald
    Color(0xFFF59E0B), // amber
    Color(0xFFEC4899), // pink
    Color(0xFF6366F1), // indigo
    Color(0xFF14B8A6), // teal
    Color(0xFFEA580C), // orange
    Color(0xFF8B5CF6), // purple
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MoodAndGenresScreen(
    navController: NavController,
    viewModel: MoodAndGenresViewModel = hiltViewModel(),
) {
    val localConfiguration = LocalConfiguration.current
    val itemsPerRow = if (localConfiguration.orientation == ORIENTATION_LANDSCAPE) 3 else 2
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val moodAndGenresList by viewModel.moodAndGenres.collectAsStateWithLifecycle()
    val featuredCards by viewModel.featuredCards.collectAsStateWithLifecycle()
    val selectedLanguageCode by viewModel.selectedLanguageCode.collectAsStateWithLifecycle()
    val userLanguages by viewModel.userLanguages.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    val forYouLabel = stringResource(R.string.for_you)
    val languageChips = remember(userLanguages, forYouLabel) {
        listOf(null to forYouLabel) + MusicLanguages.orderedForUser(userLanguages).map { it.code to it.name }
    }
    val selectedLanguageName = remember(selectedLanguageCode) {
        selectedLanguageCode?.let { MusicLanguages.getByCode(it)?.name }
    }

    val lazyListState = rememberLazyListState()
    val pullRefreshState = rememberPullToRefreshState()

    LaunchedEffect(selectedLanguageCode) {
        lazyListState.scrollToItem(0)
    }

    val glass = LocalGungunGlass.current
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = gungunTopAppBarColors(),
                title = { Text(stringResource(R.string.top_genres_and_moods)) },
                navigationIcon = {
                    IconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain,
                    ) {
                        Icon(
                            painterResource(R.drawable.arrow_back),
                            contentDescription = stringResource(R.string.dismiss),
                        )
                    }
                },
                actions = {
                    MaterialIconButton(
                        onClick = { viewModel.loadMoodAndGenres(force = true, isRefresh = true) },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.refresh),
                            contentDescription = stringResource(R.string.refresh),
                        )
                    }
                },
                modifier = Modifier.gungunAdaptiveTopBar(),
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            ChipsRow(
                chips = languageChips,
                currentValue = selectedLanguageCode,
                onValueUpdate = { viewModel.selectLanguage(it) },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { viewModel.loadMoodAndGenres(force = true, isRefresh = true) },
                state = pullRefreshState,
                indicator = {
                    Indicator(
                        modifier = Modifier.align(Alignment.TopCenter),
                        isRefreshing = isRefreshing,
                        state = pullRefreshState,
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (error != null && moodAndGenresList.isNullOrEmpty() && featuredCards.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.discover_tune),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(56.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.failed_to_load),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = { viewModel.loadMoodAndGenres(force = true) }) {
                            Text(stringResource(R.string.retry))
                        }
                    }
                } else {
                    LazyColumn(
                        state = lazyListState,
                        contentPadding = LocalPlayerAwareWindowInsets.current
                            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                            .asPaddingValues(),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (isLoading && moodAndGenresList == null && featuredCards.isEmpty()) {
                            item(key = "mood_and_genres_shimmer") {
                                ShimmerHost(
                                    modifier = Modifier.animateItem(),
                                ) {
                                    repeat(8) {
                                        ListItemPlaceHolder()
                                    }
                                }
                            }
                        }

                        if (featuredCards.isNotEmpty()) {
                            item(key = "mood_featured_cards_header") {
                                NavigationTitle(
                                    title = stringResource(R.string.featured_mixes),
                                    showViewAll = false,
                                )
                            }
                            item(key = "mood_featured_cards_grid") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    featuredCards.chunked(itemsPerRow).forEach { row ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            row.forEach { card ->
                                                val localizedTitle = if (
                                                    selectedLanguageName != null &&
                                                    card.targetLanguageCode == null
                                                ) {
                                                    "$selectedLanguageName ${card.title}"
                                                } else {
                                                    card.title
                                                }
                                                val localizedQuery = if (
                                                    selectedLanguageName != null &&
                                                    card.targetLanguageCode == null
                                                ) {
                                                    "$selectedLanguageName ${card.queryKeyword}"
                                                } else {
                                                    card.queryKeyword
                                                }
                                                GenreMoodArtworkCard(
                                                    card = card,
                                                    fillMaxWidth = true,
                                                    onClick = {
                                                        navController.navigate(
                                                            HomePersonalization.buildYouTubeBrowseRoute(
                                                                browseId = card.browseEndpoint?.browseId,
                                                                params = card.browseEndpoint?.params,
                                                                title = localizedTitle,
                                                                query = localizedQuery,
                                                            ),
                                                        )
                                                    },
                                                    onLongClick = card.playlist?.let { playlistItem ->
                                                        {
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            menuState.show {
                                                                YouTubePlaylistMenu(
                                                                    playlist = playlistItem,
                                                                    coroutineScope = scope,
                                                                    onDismiss = menuState::dismiss,
                                                                )
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                            repeat(itemsPerRow - row.size) {
                                                Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        moodAndGenresList?.forEachIndexed { index, moodAndGenres ->
                            item(key = "mood_and_genres_section_$index") {
                                Column(
                                    modifier = Modifier
                                        .animateItem()
                                        .padding(horizontal = 8.dp),
                                ) {
                                    NavigationTitle(
                                        title = moodAndGenres.title,
                                        showViewAll = false,
                                    )
                                    moodAndGenres.items.chunked(itemsPerRow).forEach { row ->
                                        Row {
                                            row.forEach { item ->
                                                val queryWithLang = if (
                                                    selectedLanguageName != null &&
                                                    !item.title.contains(selectedLanguageName, ignoreCase = true)
                                                ) {
                                                    "$selectedLanguageName ${item.title}"
                                                } else {
                                                    item.title
                                                }
                                                val titleWithLang = if (
                                                    selectedLanguageName != null &&
                                                    !item.title.contains(selectedLanguageName, ignoreCase = true) &&
                                                    MusicLanguages.getByCode(selectedLanguageCode ?: "")?.name != item.title
                                                ) {
                                                    "$selectedLanguageName ${item.title}"
                                                } else {
                                                    item.title
                                                }
                                                MoodAndGenresButton(
                                                    title = item.title,
                                                    onClick = {
                                                        navController.navigate(
                                                            HomePersonalization.buildYouTubeBrowseRoute(
                                                                browseId = item.endpoint.browseId,
                                                                params = item.endpoint.params,
                                                                title = titleWithLang,
                                                                query = queryWithLang,
                                                            ),
                                                        )
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .padding(6.dp),
                                                )
                                            }

                                            repeat(itemsPerRow - row.size) {
                                                Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MoodAndGenresButton(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val accent = MoodAccentColors[abs(title.hashCode()) % MoodAccentColors.size]
    val backgroundBrush = if (isDark) {
        Brush.horizontalGradient(
            colors = listOf(
                accent.copy(alpha = 0.28f),
                MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(
                accent.copy(alpha = 0.16f),
                MaterialTheme.colorScheme.surfaceContainer,
            ),
        )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(MoodAndGenresButtonHeight)
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundBrush)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .width(5.dp)
                .height(MoodAndGenresButtonHeight)
                .background(accent),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
        )
    }
}

val MoodAndGenresButtonHeight = 52.dp
