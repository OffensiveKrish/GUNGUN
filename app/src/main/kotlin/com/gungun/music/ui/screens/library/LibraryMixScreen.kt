/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.screens.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import coil3.compose.AsyncImage
import com.gungun.music.LocalDatabase
import com.gungun.music.LocalPlayerAwareWindowInsets
import com.gungun.music.LocalPlayerConnection
import com.gungun.music.R
import com.gungun.music.constants.CONTENT_TYPE_HEADER
import com.gungun.music.constants.CONTENT_TYPE_PLAYLIST
import com.gungun.music.constants.GridItemSize
import com.gungun.music.constants.GridItemsSizeKey
import com.gungun.music.constants.LibraryCardOrderKey
import com.gungun.music.constants.LibraryViewType
import com.gungun.music.constants.MixSortDescendingKey
import com.gungun.music.constants.MixSortType
import com.gungun.music.constants.MixSortTypeKey
import com.gungun.music.constants.ShowDownloadedPlaylistKey
import com.gungun.music.constants.ShowLikedPlaylistKey
import com.gungun.music.constants.ShowMostStatsPlaylistsKey
import com.gungun.music.constants.ShowTopPlaylistKey
import com.gungun.music.constants.YtmSyncKey
import com.gungun.music.db.entities.Playlist
import com.gungun.music.db.entities.PlaylistEntity
import com.gungun.music.db.entities.PodcastEntity
import com.gungun.music.db.entities.Song
import com.gungun.music.extensions.normalizeForSearch
import com.gungun.music.extensions.toMediaItem
import com.gungun.music.models.MusicLanguages
import com.gungun.music.playback.queues.ListQueue
import com.gungun.music.ui.component.AlbumGridItem
import com.gungun.music.ui.component.AlbumListItem
import com.gungun.music.ui.component.ArtistGridItem
import com.gungun.music.ui.component.ArtistListItem
import com.gungun.music.ui.component.CreatePlaylistDialog
import com.gungun.music.ui.component.EmptyPlaceholder
import com.gungun.music.ui.component.LibrarySearchEmptyPlaceholder
import com.gungun.music.ui.component.LibrarySearchHeader
import com.gungun.music.ui.component.LocalMenuState
import com.gungun.music.ui.component.PlaylistThumbnail
import com.gungun.music.ui.component.SongGridItem
import com.gungun.music.ui.component.SongListItem
import com.gungun.music.ui.component.SortHeader
import com.gungun.music.ui.menu.AlbumMenu
import com.gungun.music.ui.menu.ArtistMenu
import com.gungun.music.ui.menu.PlaylistMenu
import com.gungun.music.ui.menu.SongMenu
import com.gungun.music.ui.theme.LocalGungunGlass
import com.gungun.music.utils.rememberEnumPreference
import com.gungun.music.utils.rememberPreference
import com.gungun.music.viewmodels.LibraryMixViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.text.Collator

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LibraryMixScreen(
    navController: NavController,
    viewType: LibraryViewType,
    onViewTypeChange: (LibraryViewType) -> Unit,
    viewModel: LibraryMixViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsStateWithLifecycle()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsStateWithLifecycle()

    val (sortType, onSortTypeChange) =
        rememberEnumPreference(
            MixSortTypeKey,
            MixSortType.CREATE_DATE,
        )
    val (sortDescending, onSortDescendingChange) = rememberPreference(MixSortDescendingKey, true)
    val gridItemSize by rememberEnumPreference(GridItemsSizeKey, GridItemSize.BIG)
    val (ytmSync) = rememberPreference(YtmSyncKey, true)
    val (showLiked) = rememberPreference(ShowLikedPlaylistKey, true)
    val (showDownloaded) = rememberPreference(ShowDownloadedPlaylistKey, true)
    val (showTop) = rememberPreference(ShowTopPlaylistKey, true)
    val (showMostStatsPlaylists) = rememberPreference(ShowMostStatsPlaylistsKey, defaultValue = false)
    val (libraryCardOrderRaw, onLibraryCardOrderChange) = rememberPreference(LibraryCardOrderKey, defaultValue = "")

    var selectedRootTab by rememberSaveable { mutableStateOf(LibraryRootTab.MUSIC) }
    var selectedSection by rememberSaveable { mutableStateOf(LibraryMusicSection.OVERVIEW) }
    var isSearchActive by rememberSaveable { mutableStateOf(false) }
    var offlineOnly by rememberSaveable { mutableStateOf(false) }
    var selectedLanguageCode by rememberSaveable { mutableStateOf<String?>(null) }
    var showCreatePlaylistDialog by rememberSaveable { mutableStateOf(false) }
    var showCustomizeCardsDialog by rememberSaveable { mutableStateOf(false) }

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val debouncedSearchQuery by viewModel.debouncedSearchQuery.collectAsStateWithLifecycle()

    val resetTransientFilters: () -> Unit = {
        isSearchActive = false
        viewModel.updateSearchQuery("")
        offlineOnly = false
        selectedLanguageCode = null
        keyboardController?.hide()
    }

    BackHandler(enabled = isSearchActive || selectedRootTab == LibraryRootTab.PODCASTS || selectedSection != LibraryMusicSection.OVERVIEW) {
        when {
            isSearchActive -> {
                isSearchActive = false
                viewModel.updateSearchQuery("")
                keyboardController?.hide()
            }
            selectedRootTab == LibraryRootTab.PODCASTS -> {
                resetTransientFilters()
                selectedRootTab = LibraryRootTab.MUSIC
            }
            selectedSection != LibraryMusicSection.OVERVIEW -> {
                resetTransientFilters()
                selectedSection = LibraryMusicSection.OVERVIEW
            }
        }
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            onDismiss = { showCreatePlaylistDialog = false },
            onPlaylistCreated = { playlistId ->
                showCreatePlaylistDialog = false
                navController.navigate("local_playlist/$playlistId")
            },
        )
    }

    val normalizedQuery = remember(isSearchActive, searchQuery, debouncedSearchQuery) {
        if (isSearchActive) {
            searchQuery.normalizeForSearch()
        } else {
            debouncedSearchQuery.normalizeForSearch()
        }
    }

    val topSize by viewModel.topValue.collectAsStateWithLifecycle(initialValue = "50")
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val songs by viewModel.songs.collectAsStateWithLifecycle()
    val downloadedSongIds by viewModel.downloadedSongIds.collectAsStateWithLifecycle()
    val rawPlaylists by viewModel.playlists.collectAsStateWithLifecycle()
    val podcasts by viewModel.podcasts.collectAsStateWithLifecycle()
    val savedEpisodes by viewModel.savedEpisodes.collectAsStateWithLifecycle()
    val downloadedEpisodes by viewModel.downloadedEpisodes.collectAsStateWithLifecycle()
    val hasSufficientTopHistory by viewModel.hasSufficientTopHistory.collectAsStateWithLifecycle()

    val database = LocalDatabase.current
    LaunchedEffect(showMostStatsPlaylists) {
        if (!showMostStatsPlaylists) {
            withContext(Dispatchers.IO) {
                database.query {
                    clearPlaylist(PlaylistEntity.WEEKLY_MOST_PLAYLIST_ID)
                    clearPlaylist(PlaylistEntity.MONTHLY_MOST_PLAYLIST_ID)
                    delete(PlaylistEntity(id = PlaylistEntity.WEEKLY_MOST_PLAYLIST_ID, name = ""))
                    delete(PlaylistEntity(id = PlaylistEntity.MONTHLY_MOST_PLAYLIST_ID, name = ""))
                }
            }
        }
    }

    val baseCustomPlaylists = remember(rawPlaylists, showMostStatsPlaylists) {
        if (showMostStatsPlaylists) {
            rawPlaylists
        } else {
            rawPlaylists.filterNot {
                it.id == PlaylistEntity.WEEKLY_MOST_PLAYLIST_ID ||
                    it.id == PlaylistEntity.MONTHLY_MOST_PLAYLIST_ID
            }
        }
    }

    val locale = LocalLocale.current.platformLocale
    val collator = remember(locale) {
        Collator.getInstance(locale).apply {
            strength = Collator.PRIMARY
        }
    }

    val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val likedTitle = stringResource(R.string.library_liked_songs)
    val likedDesc = stringResource(R.string.library_liked_songs_desc)
    val downloadsTitle = stringResource(R.string.library_downloads)
    val downloadsDefaultDesc = stringResource(R.string.library_downloads_desc)
    val downloadsCountDesc =
        if (downloadedSongIds.isNotEmpty()) {
            stringResource(R.string.library_downloaded_count_fmt, downloadedSongIds.size)
        } else {
            downloadsDefaultDesc
        }
    val recentlyPlayedTitle = stringResource(R.string.library_recently_played)
    val recentlyPlayedDesc = stringResource(R.string.library_recently_played_desc)
    val myPlaylistsTitle = stringResource(R.string.library_my_playlists)
    val myPlaylistsDefaultDesc = stringResource(R.string.library_my_playlists_desc)
    val myPlaylistsCountDesc =
        if (baseCustomPlaylists.isNotEmpty()) {
            stringResource(R.string.library_playlists_count_fmt, baseCustomPlaylists.size)
        } else {
            myPlaylistsDefaultDesc
        }
    val queueSearchedSongsStr = stringResource(R.string.queue_searched_songs)
    val episodesSectionQueueTitle = stringResource(R.string.episodes_for_later)
    val downloadedEpisodesQueueTitle = stringResource(R.string.downloaded_episodes)

    val heroActionCards = remember(
        showLiked,
        showDownloaded,
        likedTitle,
        likedDesc,
        downloadsTitle,
        downloadsCountDesc,
        recentlyPlayedTitle,
        recentlyPlayedDesc,
        myPlaylistsTitle,
        myPlaylistsCountDesc,
        isDarkTheme,
        libraryCardOrderRaw,
        navController,
    ) {
        val items = buildList {
            if (showLiked) {
                add(
                    LibraryHeroCardItem(
                        id = "smart:liked",
                        title = likedTitle,
                        subtitle = likedDesc,
                        iconRes = R.drawable.favorite,
                        accentColor = if (isDarkTheme) Color(0xFFD8B4FE) else Color(0xFF7C3AED),
                        cardColors =
                            if (isDarkTheme) {
                                listOf(Color(0xFF28203D), Color(0xFF1C172B))
                            } else {
                                listOf(Color(0xFFF3E8FF), Color(0xFFEDE9FE))
                            },
                        onClick = { navController.navigate("auto_playlist/liked") },
                    ),
                )
            }
            if (showDownloaded) {
                add(
                    LibraryHeroCardItem(
                        id = "smart:downloaded",
                        title = downloadsTitle,
                        subtitle = downloadsCountDesc,
                        iconRes = R.drawable.offline,
                        accentColor = if (isDarkTheme) Color(0xFF5EEAD4) else Color(0xFF0F766E),
                        cardColors =
                            if (isDarkTheme) {
                                listOf(Color(0xFF173035), Color(0xFF122327))
                            } else {
                                listOf(Color(0xFFCCFBF1), Color(0xFFE0F2FE))
                            },
                        onClick = { navController.navigate("auto_playlist/downloaded") },
                    ),
                )
            }
            add(
                LibraryHeroCardItem(
                    id = "smart:recent",
                    title = recentlyPlayedTitle,
                    subtitle = recentlyPlayedDesc,
                    iconRes = R.drawable.history,
                    accentColor = if (isDarkTheme) Color(0xFFFCD34D) else Color(0xFFB45309),
                    cardColors =
                        if (isDarkTheme) {
                            listOf(Color(0xFF33291D), Color(0xFF231C14))
                        } else {
                            listOf(Color(0xFFFEF3C7), Color(0xFFFFEDD5))
                        },
                    onClick = { navController.navigate("history") },
                ),
            )
            add(
                LibraryHeroCardItem(
                    id = "smart:playlists",
                    title = myPlaylistsTitle,
                    subtitle = myPlaylistsCountDesc,
                    iconRes = R.drawable.queue_music,
                    accentColor = if (isDarkTheme) Color(0xFF93C5FD) else Color(0xFF1D4ED8),
                    cardColors =
                        if (isDarkTheme) {
                            listOf(Color(0xFF1B2844), Color(0xFF141E33))
                        } else {
                            listOf(Color(0xFFDBEAFE), Color(0xFFE0E7FF))
                        },
                    onClick = {
                        resetTransientFilters()
                        selectedSection = LibraryMusicSection.PLAYLISTS
                    },
                ),
            )
        }
        LibraryOrganizer.applyCardOrder(items, libraryCardOrderRaw) { it.id }
    }

    val defaultCardEntries = remember(heroActionCards, baseCustomPlaylists) {
        heroActionCards.map { LibraryCardEntry.Hero(it) } +
            baseCustomPlaylists.map { LibraryCardEntry.CustomPlaylist(it) }
    }
    val orderedCardEntries = remember(defaultCardEntries, libraryCardOrderRaw) {
        LibraryOrganizer.applyCardOrder(defaultCardEntries, libraryCardOrderRaw) { it.id }
    }

    if (showCustomizeCardsDialog) {
        CustomizeLibraryCardsDialog(
            entries = orderedCardEntries,
            defaultEntries = defaultCardEntries,
            onOrderChange = onLibraryCardOrderChange,
            onReset = { onLibraryCardOrderChange("") },
            onDismiss = { showCustomizeCardsDialog = false },
        )
    }

    val filteredPlaylists = remember(baseCustomPlaylists, normalizedQuery, sortType, sortDescending, collator, libraryCardOrderRaw) {
        val sorted = LibraryOrganizer.filterAndSortPlaylists(
            playlists = baseCustomPlaylists,
            normalizedQuery = normalizedQuery,
            sortType = sortType,
            sortDescending = sortDescending,
            collator = collator,
        )
        if (sortType == MixSortType.CREATE_DATE && libraryCardOrderRaw.isNotBlank()) {
            LibraryOrganizer.applyCardOrder(sorted, libraryCardOrderRaw) { "pl:${it.id}" }
        } else {
            sorted
        }
    }

    val activeLanguageFilter = remember(selectedLanguageCode, selectedSection) {
        if (selectedSection == LibraryMusicSection.SONGS ||
            selectedSection == LibraryMusicSection.ALBUMS ||
            selectedSection == LibraryMusicSection.ARTISTS
        ) {
            selectedLanguageCode
        } else {
            null
        }
    }

    val availableLanguageCodes = remember(selectedSection, songs, albums, artists) {
        when (selectedSection) {
            LibraryMusicSection.SONGS ->
                LibraryOrganizer.availableScriptLanguageCodes(songs) { song ->
                    listOf(song.song.title, song.song.albumName) + song.orderedArtists.map { it.name }
                }
            LibraryMusicSection.ALBUMS ->
                LibraryOrganizer.availableScriptLanguageCodes(albums) { album ->
                    listOf(album.album.title) + album.artists.map { it.name }
                }
            LibraryMusicSection.ARTISTS ->
                LibraryOrganizer.availableScriptLanguageCodes(artists) { artist ->
                    listOf(artist.artist.name)
                }
            else -> emptyList()
        }
    }

    val filteredSongs = remember(
        songs,
        normalizedQuery,
        sortType,
        sortDescending,
        collator,
        downloadedSongIds,
        offlineOnly,
        activeLanguageFilter,
    ) {
        LibraryOrganizer.filterAndSortSongs(
            songs = songs,
            normalizedQuery = normalizedQuery,
            sortType = sortType,
            sortDescending = sortDescending,
            collator = collator,
            downloadedIds = downloadedSongIds,
            offlineOnly = offlineOnly,
            languageCode = activeLanguageFilter,
        )
    }

    val filteredAlbums = remember(albums, normalizedQuery, sortType, sortDescending, collator, activeLanguageFilter) {
        LibraryOrganizer.filterAndSortAlbums(
            albums = albums,
            normalizedQuery = normalizedQuery,
            sortType = sortType,
            sortDescending = sortDescending,
            collator = collator,
            languageCode = activeLanguageFilter,
        )
    }

    val filteredArtists = remember(artists, normalizedQuery, sortType, sortDescending, collator, activeLanguageFilter) {
        LibraryOrganizer.filterAndSortArtists(
            artists = artists,
            normalizedQuery = normalizedQuery,
            sortType = sortType,
            sortDescending = sortDescending,
            collator = collator,
            languageCode = activeLanguageFilter,
        )
    }

    val filteredPodcasts = remember(podcasts, normalizedQuery, sortType, sortDescending, collator) {
        LibraryOrganizer.filterAndSortPodcasts(
            podcasts = podcasts,
            normalizedQuery = normalizedQuery,
            sortType = sortType,
            sortDescending = sortDescending,
            collator = collator,
        )
    }

    val filteredSavedEpisodes = remember(savedEpisodes, normalizedQuery, sortType, sortDescending, collator) {
        LibraryOrganizer.filterAndSortEpisodes(
            episodes = savedEpisodes,
            normalizedQuery = normalizedQuery,
            sortType = sortType,
            sortDescending = sortDescending,
            collator = collator,
        )
    }

    val filteredDownloadedEpisodes = remember(downloadedEpisodes, normalizedQuery, sortType, sortDescending, collator) {
        LibraryOrganizer.filterAndSortEpisodes(
            episodes = downloadedEpisodes,
            normalizedQuery = normalizedQuery,
            sortType = sortType,
            sortDescending = sortDescending,
            collator = collator,
        )
    }

    val totalPodcastItemsCount = remember(podcasts, savedEpisodes, downloadedEpisodes) {
        podcasts.size + (savedEpisodes.map { it.id } + downloadedEpisodes.map { it.id }).distinct().size
    }

    val lazyListState = rememberLazyListState()
    val lazyGridState = rememberLazyGridState()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val scrollToTop =
        backStackEntry?.savedStateHandle?.getStateFlow("scrollToTop", false)?.collectAsStateWithLifecycle()

    LaunchedEffect(scrollToTop?.value) {
        if (scrollToTop?.value == true) {
            when (viewType) {
                LibraryViewType.LIST -> lazyListState.animateScrollToItem(0)
                LibraryViewType.GRID -> lazyGridState.animateScrollToItem(0)
            }
            backStackEntry?.savedStateHandle?.set("scrollToTop", false)
        }
    }

    LaunchedEffect(Unit) {
        if (ytmSync) {
            withContext(Dispatchers.IO) {
                viewModel.syncAllLibrary()
            }
        }
    }

    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val pullRefreshState = rememberPullToRefreshState()

    val isOverview = selectedRootTab == LibraryRootTab.MUSIC && selectedSection == LibraryMusicSection.OVERVIEW
    val showGridLayout = !isOverview && viewType == LibraryViewType.GRID

    val topHeaderContent: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                RootSegmentPill(
                    label = stringResource(R.string.library_tab_music),
                    selected = selectedRootTab == LibraryRootTab.MUSIC,
                    onClick = {
                        if (selectedRootTab != LibraryRootTab.MUSIC) {
                            resetTransientFilters()
                            selectedRootTab = LibraryRootTab.MUSIC
                        } else if (selectedSection != LibraryMusicSection.OVERVIEW) {
                            resetTransientFilters()
                            selectedSection = LibraryMusicSection.OVERVIEW
                        }
                    },
                )
                Spacer(Modifier.width(8.dp))
                RootSegmentPill(
                    label = stringResource(R.string.filter_podcasts),
                    selected = selectedRootTab == LibraryRootTab.PODCASTS,
                    onClick = {
                        if (selectedRootTab != LibraryRootTab.PODCASTS) {
                            resetTransientFilters()
                            selectedRootTab = LibraryRootTab.PODCASTS
                        }
                    },
                )

                Spacer(Modifier.weight(1f))

                if (isOverview || selectedSection == LibraryMusicSection.PLAYLISTS) {
                    IconButton(
                        onClick = { showCustomizeCardsDialog = true },
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.drag_handle),
                            contentDescription = stringResource(R.string.customize_cards),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (!isOverview) {
                    IconButton(
                        onClick = { onViewTypeChange(viewType.toggle()) },
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            painter = painterResource(
                                when (viewType) {
                                    LibraryViewType.LIST -> R.drawable.list
                                    LibraryViewType.GRID -> R.drawable.grid_view
                                },
                            ),
                            contentDescription = stringResource(
                                when (viewType) {
                                    LibraryViewType.LIST -> R.string.switch_to_grid_view
                                    LibraryViewType.GRID -> R.string.switch_to_list_view
                                },
                            ),
                        )
                    }
                }
            }

            if (!isOverview) {
                if (selectedRootTab == LibraryRootTab.MUSIC) {
                    val sectionTitle =
                        when (selectedSection) {
                            LibraryMusicSection.PLAYLISTS -> myPlaylistsTitle
                            LibraryMusicSection.SONGS -> stringResource(R.string.filter_songs)
                            LibraryMusicSection.ALBUMS -> stringResource(R.string.filter_albums)
                            LibraryMusicSection.ARTISTS -> stringResource(R.string.filter_artists)
                            LibraryMusicSection.OVERVIEW -> ""
                        }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, end = 16.dp, top = 2.dp),
                    ) {
                        IconButton(
                            onClick = {
                                resetTransientFilters()
                                selectedSection = LibraryMusicSection.OVERVIEW
                            },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.arrow_back),
                                contentDescription = stringResource(R.string.back),
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = sectionTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                LibrarySearchHeader(
                    isSearchActive = isSearchActive,
                    searchQuery = searchQuery,
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    onBack = {
                        isSearchActive = false
                        viewModel.updateSearchQuery("")
                        keyboardController?.hide()
                    },
                    keyboardController = keyboardController,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                ) {
                    SortHeader(
                        sortType = sortType,
                        sortDescending = sortDescending,
                        onSortTypeChange = onSortTypeChange,
                        onSortDescendingChange = onSortDescendingChange,
                        sortTypeText = { type ->
                            when (type) {
                                MixSortType.CREATE_DATE -> R.string.sort_by_create_date
                                MixSortType.NAME -> R.string.sort_by_name
                                MixSortType.LAST_UPDATED -> R.string.sort_by_last_updated
                            }
                        },
                    )

                    Spacer(Modifier.weight(1f))

                    Surface(
                        onClick = { isSearchActive = true },
                        shape = CircleShape,
                        color = LocalGungunGlass.current.pillSurfaceColor,
                        border = BorderStroke(0.85.dp, LocalGungunGlass.current.glassBorderSubtleBrush),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.search),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.search),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (selectedRootTab == LibraryRootTab.MUSIC &&
                    (selectedSection == LibraryMusicSection.SONGS || availableLanguageCodes.isNotEmpty())
                ) {
                    CollectionSubFilterRow(
                        showOfflineChip = selectedSection == LibraryMusicSection.SONGS && downloadedSongIds.isNotEmpty(),
                        offlineOnly = offlineOnly,
                        onToggleOffline = { offlineOnly = !offlineOnly },
                        languageCodes = availableLanguageCodes,
                        selectedLanguageCode = selectedLanguageCode,
                        onSelectLanguage = { code ->
                            selectedLanguageCode = if (selectedLanguageCode == code) null else code
                        },
                        onResetAll = {
                            offlineOnly = false
                            selectedLanguageCode = null
                        },
                        modifier = Modifier.padding(top = 2.dp, bottom = 6.dp),
                    )
                }
            }

            if (isRefreshing) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .height(2.dp)
                        .clip(CircleShape),
                )
            }
        }
    }

    val openPlaylist: (Playlist) -> Unit = { item ->
        if (!item.playlist.isEditable && item.songCount == 0 && item.playlist.browseId != null) {
            navController.navigate("online_playlist/${item.playlist.browseId}")
        } else {
            navController.navigate("local_playlist/${item.id}")
        }
    }

    val playMusicSongAt: (String) -> Unit = { songId ->
        if (songId == mediaMetadata?.id) {
            playerConnection.togglePlayPause()
        } else {
            playerConnection.playQueue(
                ListQueue(
                    title = queueSearchedSongsStr,
                    items = filteredSongs.map { it.toMediaItem() },
                    startIndex = filteredSongs.indexOfFirst { it.id == songId }.coerceAtLeast(0),
                ),
            )
        }
    }

    val playEpisodeFromList: (List<Song>, String, String) -> Unit = { episodeList, queueTitle, episodeId ->
        if (episodeId == mediaMetadata?.id) {
            playerConnection.togglePlayPause()
        } else {
            playerConnection.playQueue(
                ListQueue(
                    title = queueTitle,
                    items = episodeList.map { it.toMediaItem() },
                    startIndex = episodeList.indexOfFirst { it.id == episodeId }.coerceAtLeast(0),
                ),
            )
        }
    }

    val isSearching = normalizedQuery.isNotBlank()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pullToRefresh(
                state = pullRefreshState,
                isRefreshing = isRefreshing,
                onRefresh = viewModel::refresh,
            ),
    ) {
        if (!showGridLayout) {
            LazyColumn(
                state = lazyListState,
                contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
            ) {
                item(key = "header", contentType = CONTENT_TYPE_HEADER) {
                    topHeaderContent()
                }

                if (selectedRootTab == LibraryRootTab.MUSIC) {
                    when (selectedSection) {
                        LibraryMusicSection.OVERVIEW -> {
                            item(key = "hero_cards_2x2", contentType = CONTENT_TYPE_PLAYLIST) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                ) {
                                    heroActionCards.chunked(2).forEach { rowCards ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            rowCards.forEach { card ->
                                                LibraryHeroActionCard(
                                                    item = card,
                                                    isDarkTheme = isDarkTheme,
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                            if (rowCards.size == 1) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "overview_divider_top") {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                                )
                            }

                            item(key = "your_collection_header", contentType = CONTENT_TYPE_HEADER) {
                                Text(
                                    text = stringResource(R.string.library_your_collection),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                )
                            }

                            item(key = "row_songs") {
                                LibraryCollectionRow(
                                    iconRes = R.drawable.music_note,
                                    title = stringResource(R.string.filter_songs),
                                    subtitle = stringResource(R.string.library_songs_desc),
                                    count = songs.size,
                                    onClick = {
                                        resetTransientFilters()
                                        selectedSection = LibraryMusicSection.SONGS
                                    },
                                )
                            }

                            item(key = "row_albums") {
                                LibraryCollectionRow(
                                    iconRes = R.drawable.album,
                                    title = stringResource(R.string.filter_albums),
                                    subtitle = stringResource(R.string.library_albums_desc),
                                    count = albums.size,
                                    onClick = {
                                        resetTransientFilters()
                                        selectedSection = LibraryMusicSection.ALBUMS
                                    },
                                )
                            }

                            item(key = "row_artists") {
                                LibraryCollectionRow(
                                    iconRes = R.drawable.mic,
                                    title = stringResource(R.string.filter_artists),
                                    subtitle = stringResource(R.string.library_artists_desc),
                                    count = artists.size,
                                    onClick = {
                                        resetTransientFilters()
                                        selectedSection = LibraryMusicSection.ARTISTS
                                    },
                                )
                            }

                            item(key = "row_saved_podcasts") {
                                LibraryCollectionRow(
                                    iconRes = R.drawable.radio,
                                    title = stringResource(R.string.library_saved_podcasts),
                                    subtitle = stringResource(R.string.library_saved_podcasts_desc),
                                    count = totalPodcastItemsCount,
                                    onClick = {
                                        resetTransientFilters()
                                        selectedRootTab = LibraryRootTab.PODCASTS
                                    },
                                )
                            }

                            if (showTop && hasSufficientTopHistory) {
                                item(key = "overview_divider_bottom") {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                                    )
                                }

                                item(key = "row_my_top_50") {
                                    LibraryCollectionRow(
                                        iconRes = R.drawable.trending_up,
                                        title = stringResource(R.string.library_my_top_fmt, topSize),
                                        subtitle = stringResource(R.string.library_my_top_desc),
                                        count = null,
                                        onClick = { navController.navigate("top_playlist/$topSize") },
                                    )
                                }
                            }
                        }

                        LibraryMusicSection.PLAYLISTS -> {
                            if (filteredPlaylists.isEmpty()) {
                                item(key = "empty_playlists") {
                                    LibraryEmptyState(
                                        section = LibraryMusicSection.PLAYLISTS,
                                        isPodcasts = false,
                                        isSearching = isSearching,
                                        onExplorePodcasts = {},
                                        modifier = Modifier.animateItem(),
                                    )
                                }
                            } else {
                                items(
                                    items = filteredPlaylists,
                                    key = { "pl_list_${it.id}" },
                                    contentType = { CONTENT_TYPE_PLAYLIST },
                                ) { item ->
                                    CustomPlaylistCompactCard(
                                        playlist = item,
                                        showMoreButton = true,
                                        onMoreClick = {
                                            menuState.show {
                                                PlaylistMenu(
                                                    playlist = item,
                                                    coroutineScope = coroutineScope,
                                                    onDismiss = menuState::dismiss,
                                                )
                                            }
                                        },
                                        onClick = { openPlaylist(item) },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            menuState.show {
                                                PlaylistMenu(
                                                    playlist = item,
                                                    coroutineScope = coroutineScope,
                                                    onDismiss = menuState::dismiss,
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 4.dp)
                                            .animateItem(),
                                    )
                                }
                            }
                        }

                        LibraryMusicSection.SONGS -> {
                            if (filteredSongs.isEmpty()) {
                                item(key = "empty_songs") {
                                    LibraryEmptyState(
                                        section = LibraryMusicSection.SONGS,
                                        isPodcasts = false,
                                        isSearching = isSearching || offlineOnly || activeLanguageFilter != null,
                                        onExplorePodcasts = {},
                                        modifier = Modifier.animateItem(),
                                    )
                                }
                            } else {
                                items(items = filteredSongs, key = { "song_list_${it.id}" }) { item ->
                                    SongListItem(
                                        song = item,
                                        showInLibraryIcon = true,
                                        showDownloadIcon = true,
                                        isActive = item.id == mediaMetadata?.id,
                                        isPlaying = isPlaying,
                                        trailingContent = {
                                            IconButton(
                                                onClick = {
                                                    menuState.show {
                                                        SongMenu(
                                                            originalSong = item,
                                                            onDismiss = menuState::dismiss,
                                                        )
                                                    }
                                                },
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.more_vert),
                                                    contentDescription = stringResource(R.string.more_options),
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .combinedClickable(
                                                onClick = { playMusicSongAt(item.id) },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    menuState.show {
                                                        SongMenu(
                                                            originalSong = item,
                                                            onDismiss = menuState::dismiss,
                                                        )
                                                    }
                                                },
                                            )
                                            .animateItem(),
                                    )
                                }
                            }
                        }

                        LibraryMusicSection.ALBUMS -> {
                            if (filteredAlbums.isEmpty()) {
                                item(key = "empty_albums") {
                                    LibraryEmptyState(
                                        section = LibraryMusicSection.ALBUMS,
                                        isPodcasts = false,
                                        isSearching = isSearching || activeLanguageFilter != null,
                                        onExplorePodcasts = {},
                                        modifier = Modifier.animateItem(),
                                    )
                                }
                            } else {
                                items(items = filteredAlbums, key = { "album_list_${it.id}" }) { item ->
                                    AlbumListItem(
                                        album = item,
                                        isActive = item.id == mediaMetadata?.album?.id,
                                        isPlaying = isPlaying,
                                        trailingContent = {
                                            IconButton(
                                                onClick = {
                                                    menuState.show {
                                                        AlbumMenu(
                                                            originalAlbum = item,
                                                            onDismiss = menuState::dismiss,
                                                        )
                                                    }
                                                },
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.more_vert),
                                                    contentDescription = stringResource(R.string.more_options),
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .combinedClickable(
                                                onClick = { navController.navigate("album/${item.id}") },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    menuState.show {
                                                        AlbumMenu(
                                                            originalAlbum = item,
                                                            onDismiss = menuState::dismiss,
                                                        )
                                                    }
                                                },
                                            )
                                            .animateItem(),
                                    )
                                }
                            }
                        }

                        LibraryMusicSection.ARTISTS -> {
                            if (filteredArtists.isEmpty()) {
                                item(key = "empty_artists") {
                                    LibraryEmptyState(
                                        section = LibraryMusicSection.ARTISTS,
                                        isPodcasts = false,
                                        isSearching = isSearching || activeLanguageFilter != null,
                                        onExplorePodcasts = {},
                                        modifier = Modifier.animateItem(),
                                    )
                                }
                            } else {
                                items(items = filteredArtists, key = { "artist_list_${it.id}" }) { item ->
                                    ArtistListItem(
                                        artist = item,
                                        trailingContent = {
                                            IconButton(
                                                onClick = {
                                                    menuState.show {
                                                        ArtistMenu(
                                                            originalArtist = item,
                                                            coroutineScope = coroutineScope,
                                                            onDismiss = menuState::dismiss,
                                                        )
                                                    }
                                                },
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.more_vert),
                                                    contentDescription = stringResource(R.string.more_options),
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .combinedClickable(
                                                onClick = { navController.navigate("artist/${item.id}") },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    menuState.show {
                                                        ArtistMenu(
                                                            originalArtist = item,
                                                            coroutineScope = coroutineScope,
                                                            onDismiss = menuState::dismiss,
                                                        )
                                                    }
                                                },
                                            )
                                            .animateItem(),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Podcasts Tab — strictly separated from music:
                    // Followed Shows, Saved Episodes, Downloaded Episodes
                    val hasAnyPodcast =
                        filteredPodcasts.isNotEmpty() ||
                            filteredSavedEpisodes.isNotEmpty() ||
                            filteredDownloadedEpisodes.isNotEmpty()

                    if (!hasAnyPodcast) {
                        item(key = "empty_podcasts") {
                            LibraryEmptyState(
                                section = LibraryMusicSection.OVERVIEW,
                                isPodcasts = true,
                                isSearching = isSearching,
                                onExplorePodcasts = { navController.navigate("discover/podcasts") },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    } else {
                        if (filteredPodcasts.isNotEmpty()) {
                            item(key = "pod_shows_header", contentType = CONTENT_TYPE_HEADER) {
                                LibrarySectionHeader(
                                    title = stringResource(R.string.your_shows),
                                    count = filteredPodcasts.size,
                                    iconRes = R.drawable.mic,
                                )
                            }
                            items(items = filteredPodcasts, key = { "pod_show_list_${it.id}" }) { podcast ->
                                PodcastLibraryListItem(
                                    podcast = podcast,
                                    onClick = { navController.navigate("online_podcast/${podcast.id}") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem(),
                                )
                            }
                        }

                        if (filteredSavedEpisodes.isNotEmpty()) {
                            item(key = "pod_saved_ep_header", contentType = CONTENT_TYPE_HEADER) {
                                LibrarySectionHeader(
                                    title = stringResource(R.string.episodes_for_later),
                                    count = filteredSavedEpisodes.size,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                            items(items = filteredSavedEpisodes, key = { "pod_saved_ep_${it.id}" }) { ep ->
                                SongListItem(
                                    song = ep,
                                    showInLibraryIcon = true,
                                    showDownloadIcon = true,
                                    isActive = ep.id == mediaMetadata?.id,
                                    isPlaying = isPlaying,
                                    trailingContent = {
                                        IconButton(
                                            onClick = {
                                                menuState.show {
                                                    SongMenu(
                                                        originalSong = ep,
                                                        onDismiss = menuState::dismiss,
                                                    )
                                                }
                                            },
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.more_vert),
                                                contentDescription = stringResource(R.string.more_options),
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = {
                                                playEpisodeFromList(
                                                    filteredSavedEpisodes,
                                                    episodesSectionQueueTitle,
                                                    ep.id,
                                                )
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                menuState.show {
                                                    SongMenu(
                                                        originalSong = ep,
                                                        onDismiss = menuState::dismiss,
                                                    )
                                                }
                                            },
                                        )
                                        .animateItem(),
                                )
                            }
                        }

                        if (filteredDownloadedEpisodes.isNotEmpty()) {
                            item(key = "pod_dl_ep_header", contentType = CONTENT_TYPE_HEADER) {
                                LibrarySectionHeader(
                                    title = stringResource(R.string.downloaded_episodes),
                                    count = filteredDownloadedEpisodes.size,
                                    iconRes = R.drawable.offline,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                            items(items = filteredDownloadedEpisodes, key = { "pod_dl_ep_${it.id}" }) { ep ->
                                SongListItem(
                                    song = ep,
                                    showInLibraryIcon = true,
                                    showDownloadIcon = true,
                                    isActive = ep.id == mediaMetadata?.id,
                                    isPlaying = isPlaying,
                                    trailingContent = {
                                        IconButton(
                                            onClick = {
                                                menuState.show {
                                                    SongMenu(
                                                        originalSong = ep,
                                                        onDismiss = menuState::dismiss,
                                                    )
                                                }
                                            },
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.more_vert),
                                                contentDescription = stringResource(R.string.more_options),
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = {
                                                playEpisodeFromList(
                                                    filteredDownloadedEpisodes,
                                                    downloadedEpisodesQueueTitle,
                                                    ep.id,
                                                )
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                menuState.show {
                                                    SongMenu(
                                                        originalSong = ep,
                                                        onDismiss = menuState::dismiss,
                                                    )
                                                }
                                            },
                                        )
                                        .animateItem(),
                                )
                            }
                        }
                    }
                }

                item(key = "bottom_fab_spacer") {
                    Spacer(modifier = Modifier.height(76.dp))
                }
            }
        } else {
            LazyVerticalGrid(
                state = lazyGridState,
                columns = GridCells.Adaptive(
                    minSize = if (gridItemSize == GridItemSize.BIG) 116.dp else 100.dp,
                ),
                contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
            ) {
                item(
                    key = "header",
                    span = { GridItemSpan(maxLineSpan) },
                    contentType = CONTENT_TYPE_HEADER,
                ) {
                    topHeaderContent()
                }

                if (selectedRootTab == LibraryRootTab.MUSIC) {
                    when (selectedSection) {
                        LibraryMusicSection.OVERVIEW -> Unit

                        LibraryMusicSection.PLAYLISTS -> {
                            if (filteredPlaylists.isEmpty()) {
                                item(key = "empty_playlists_grid", span = { GridItemSpan(maxLineSpan) }) {
                                    LibraryEmptyState(
                                        section = LibraryMusicSection.PLAYLISTS,
                                        isPodcasts = false,
                                        isSearching = isSearching,
                                        onExplorePodcasts = {},
                                        modifier = Modifier.animateItem(),
                                    )
                                }
                            } else {
                                item(
                                    key = "playlists_compact_grid",
                                    span = { GridItemSpan(maxLineSpan) },
                                    contentType = CONTENT_TYPE_PLAYLIST,
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 4.dp)
                                            .animateItem(),
                                    ) {
                                        filteredPlaylists.chunked(2).forEach { rowPlaylists ->
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                rowPlaylists.forEach { pl ->
                                                    CustomPlaylistCompactCard(
                                                        playlist = pl,
                                                        showMoreButton = false,
                                                        onMoreClick = {},
                                                        onClick = { openPlaylist(pl) },
                                                        onLongClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            menuState.show {
                                                                PlaylistMenu(
                                                                    playlist = pl,
                                                                    coroutineScope = coroutineScope,
                                                                    onDismiss = menuState::dismiss,
                                                                )
                                                            }
                                                        },
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                }
                                                if (rowPlaylists.size == 1) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        LibraryMusicSection.SONGS -> {
                            if (filteredSongs.isEmpty()) {
                                item(key = "empty_songs_grid", span = { GridItemSpan(maxLineSpan) }) {
                                    LibraryEmptyState(
                                        section = LibraryMusicSection.SONGS,
                                        isPodcasts = false,
                                        isSearching = isSearching || offlineOnly || activeLanguageFilter != null,
                                        onExplorePodcasts = {},
                                        modifier = Modifier.animateItem(),
                                    )
                                }
                            } else {
                                items(items = filteredSongs, key = { "song_grid_${it.id}" }) { item ->
                                    SongGridItem(
                                        song = item,
                                        showInLibraryIcon = true,
                                        showDownloadIcon = true,
                                        isActive = item.id == mediaMetadata?.id,
                                        isPlaying = isPlaying,
                                        fillMaxWidth = true,
                                        showPlayOverlay = false,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .combinedClickable(
                                                onClick = { playMusicSongAt(item.id) },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    menuState.show {
                                                        SongMenu(
                                                            originalSong = item,
                                                            onDismiss = menuState::dismiss,
                                                        )
                                                    }
                                                },
                                            )
                                            .animateItem(),
                                    )
                                }
                            }
                        }

                        LibraryMusicSection.ALBUMS -> {
                            if (filteredAlbums.isEmpty()) {
                                item(key = "empty_albums_grid", span = { GridItemSpan(maxLineSpan) }) {
                                    LibraryEmptyState(
                                        section = LibraryMusicSection.ALBUMS,
                                        isPodcasts = false,
                                        isSearching = isSearching || activeLanguageFilter != null,
                                        onExplorePodcasts = {},
                                        modifier = Modifier.animateItem(),
                                    )
                                }
                            } else {
                                items(items = filteredAlbums, key = { "album_grid_${it.id}" }) { item ->
                                    AlbumGridItem(
                                        album = item,
                                        isActive = item.id == mediaMetadata?.album?.id,
                                        isPlaying = isPlaying,
                                        coroutineScope = coroutineScope,
                                        fillMaxWidth = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .combinedClickable(
                                                onClick = { navController.navigate("album/${item.id}") },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    menuState.show {
                                                        AlbumMenu(
                                                            originalAlbum = item,
                                                            onDismiss = menuState::dismiss,
                                                        )
                                                    }
                                                },
                                            )
                                            .animateItem(),
                                    )
                                }
                            }
                        }

                        LibraryMusicSection.ARTISTS -> {
                            if (filteredArtists.isEmpty()) {
                                item(key = "empty_artists_grid", span = { GridItemSpan(maxLineSpan) }) {
                                    LibraryEmptyState(
                                        section = LibraryMusicSection.ARTISTS,
                                        isPodcasts = false,
                                        isSearching = isSearching || activeLanguageFilter != null,
                                        onExplorePodcasts = {},
                                        modifier = Modifier.animateItem(),
                                    )
                                }
                            } else {
                                items(items = filteredArtists, key = { "artist_grid_${it.id}" }) { item ->
                                    ArtistGridItem(
                                        artist = item,
                                        fillMaxWidth = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .combinedClickable(
                                                onClick = { navController.navigate("artist/${item.id}") },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    menuState.show {
                                                        ArtistMenu(
                                                            originalArtist = item,
                                                            coroutineScope = coroutineScope,
                                                            onDismiss = menuState::dismiss,
                                                        )
                                                    }
                                                },
                                            )
                                            .animateItem(),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    val hasAnyPodcast =
                        filteredPodcasts.isNotEmpty() ||
                            filteredSavedEpisodes.isNotEmpty() ||
                            filteredDownloadedEpisodes.isNotEmpty()

                    if (!hasAnyPodcast) {
                        item(key = "empty_podcasts_grid", span = { GridItemSpan(maxLineSpan) }) {
                            LibraryEmptyState(
                                section = LibraryMusicSection.OVERVIEW,
                                isPodcasts = true,
                                isSearching = isSearching,
                                onExplorePodcasts = { navController.navigate("discover/podcasts") },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    } else {
                        if (filteredPodcasts.isNotEmpty()) {
                            item(
                                key = "pod_shows_grid_header",
                                span = { GridItemSpan(maxLineSpan) },
                                contentType = CONTENT_TYPE_HEADER,
                            ) {
                                LibrarySectionHeader(
                                    title = stringResource(R.string.your_shows),
                                    count = filteredPodcasts.size,
                                    iconRes = R.drawable.mic,
                                )
                            }
                            items(items = filteredPodcasts, key = { "pod_show_grid_${it.id}" }) { podcast ->
                                PodcastLibraryGridItem(
                                    podcast = podcast,
                                    onClick = { navController.navigate("online_podcast/${podcast.id}") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem(),
                                )
                            }
                        }

                        if (filteredSavedEpisodes.isNotEmpty()) {
                            item(
                                key = "pod_saved_ep_grid_header",
                                span = { GridItemSpan(maxLineSpan) },
                                contentType = CONTENT_TYPE_HEADER,
                            ) {
                                LibrarySectionHeader(
                                    title = stringResource(R.string.episodes_for_later),
                                    count = filteredSavedEpisodes.size,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                            items(items = filteredSavedEpisodes, key = { "pod_saved_ep_grid_${it.id}" }) { ep ->
                                SongGridItem(
                                    song = ep,
                                    showInLibraryIcon = true,
                                    showDownloadIcon = true,
                                    isActive = ep.id == mediaMetadata?.id,
                                    isPlaying = isPlaying,
                                    fillMaxWidth = true,
                                    showPlayOverlay = false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .combinedClickable(
                                            onClick = {
                                                playEpisodeFromList(
                                                    filteredSavedEpisodes,
                                                    episodesSectionQueueTitle,
                                                    ep.id,
                                                )
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                menuState.show {
                                                    SongMenu(
                                                        originalSong = ep,
                                                        onDismiss = menuState::dismiss,
                                                    )
                                                }
                                            },
                                        )
                                        .animateItem(),
                                )
                            }
                        }

                        if (filteredDownloadedEpisodes.isNotEmpty()) {
                            item(
                                key = "pod_dl_ep_grid_header",
                                span = { GridItemSpan(maxLineSpan) },
                                contentType = CONTENT_TYPE_HEADER,
                            ) {
                                LibrarySectionHeader(
                                    title = stringResource(R.string.downloaded_episodes),
                                    count = filteredDownloadedEpisodes.size,
                                    iconRes = R.drawable.offline,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                            items(items = filteredDownloadedEpisodes, key = { "pod_dl_ep_grid_${it.id}" }) { ep ->
                                SongGridItem(
                                    song = ep,
                                    showInLibraryIcon = true,
                                    showDownloadIcon = true,
                                    isActive = ep.id == mediaMetadata?.id,
                                    isPlaying = isPlaying,
                                    fillMaxWidth = true,
                                    showPlayOverlay = false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .combinedClickable(
                                            onClick = {
                                                playEpisodeFromList(
                                                    filteredDownloadedEpisodes,
                                                    downloadedEpisodesQueueTitle,
                                                    ep.id,
                                                )
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                menuState.show {
                                                    SongMenu(
                                                        originalSong = ep,
                                                        onDismiss = menuState::dismiss,
                                                    )
                                                }
                                            },
                                        )
                                        .animateItem(),
                                )
                            }
                        }
                    }
                }

                item(key = "bottom_fab_spacer_grid", span = { GridItemSpan(maxLineSpan) }) {
                    Spacer(modifier = Modifier.height(76.dp))
                }
            }
        }

        if (selectedRootTab == LibraryRootTab.MUSIC &&
            (selectedSection == LibraryMusicSection.OVERVIEW || selectedSection == LibraryMusicSection.PLAYLISTS)
        ) {
            FloatingActionButton(
                onClick = { showCreatePlaylistDialog = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(
                        LocalPlayerAwareWindowInsets.current
                            .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                    )
                    .padding(16.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.add),
                    contentDescription = stringResource(R.string.create_playlist),
                )
            }
        }

        if (!isRefreshing && pullRefreshState.distanceFraction > 0.1f) {
            Indicator(
                isRefreshing = false,
                state = pullRefreshState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top).asPaddingValues()),
            )
        }
    }
}

@Composable
private fun RootSegmentPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val glass = LocalGungunGlass.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color =
            if (selected) {
                glass.pillSelectedColor
            } else {
                glass.pillSurfaceColor
            },
        border =
            BorderStroke(
                width = if (selected) 1.dp else 0.85.dp,
                brush = if (selected) glass.glassBorderBrush else glass.glassBorderSubtleBrush,
            ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color =
                if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun LibraryHeroActionCard(
    item: LibraryHeroCardItem,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGungunGlass.current
    Surface(
        onClick = item.onClick,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            if (isDarkTheme) glass.glassBorderBrush else glass.glassBorderSubtleBrush,
        ),
        color = Color.Transparent,
        modifier = modifier.height(92.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(item.cardColors))
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Icon(
                painter = painterResource(item.iconRes),
                contentDescription = null,
                tint = item.accentColor,
                modifier = Modifier.size(20.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun LibraryCollectionRow(
    iconRes: Int,
    title: String,
    subtitle: String,
    count: Int?,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (count != null && count > 0) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
        Icon(
            painter = painterResource(R.drawable.navigate_next),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun CollectionSubFilterRow(
    showOfflineChip: Boolean,
    offlineOnly: Boolean,
    onToggleOffline: () -> Unit,
    languageCodes: List<String>,
    selectedLanguageCode: String?,
    onSelectLanguage: (String) -> Unit,
    onResetAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val allSelected = !offlineOnly && selectedLanguageCode == null
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp),
    ) {
        SubFilterPill(
            label = stringResource(R.string.filter_all),
            selected = allSelected,
            onClick = onResetAll,
        )
        if (showOfflineChip) {
            SubFilterPill(
                label = stringResource(R.string.library_offline_only),
                selected = offlineOnly,
                onClick = onToggleOffline,
            )
        }
        languageCodes.forEach { code ->
            val label = MusicLanguages.getByCode(code)?.name ?: code
            SubFilterPill(
                label = label,
                selected = selectedLanguageCode == code,
                onClick = { onSelectLanguage(code) },
            )
        }
    }
}

@Composable
private fun SubFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val glass = LocalGungunGlass.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color =
            if (selected) {
                glass.pillSelectedColor
            } else {
                glass.pillSurfaceColor
            },
        border = BorderStroke(
            width = 0.85.dp,
            brush = if (selected) glass.glassBorderBrush else glass.glassBorderSubtleBrush,
        ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color =
                if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun LibrarySectionHeader(
    title: String,
    count: Int,
    modifier: Modifier = Modifier,
    iconRes: Int? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(18.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (count > 0) {
            Spacer(Modifier.width(8.dp))
            val glass = LocalGungunGlass.current
            Surface(
                shape = CircleShape,
                color = glass.pillSurfaceColor,
                border = BorderStroke(0.75.dp, glass.glassBorderSubtleBrush),
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun LibraryEmptyState(
    section: LibraryMusicSection,
    isPodcasts: Boolean,
    isSearching: Boolean,
    onExplorePodcasts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (isSearching) {
        LibrarySearchEmptyPlaceholder(modifier = modifier)
        return
    }

    if (isPodcasts) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 48.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.size(64.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.mic),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.library_saved_podcasts_empty),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.library_saved_podcasts_empty_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onExplorePodcasts,
                shape = CircleShape,
            ) {
                Text(stringResource(R.string.library_explore_podcasts))
            }
        }
        return
    }

    val (iconRes, labelRes) =
        when (section) {
            LibraryMusicSection.OVERVIEW -> R.drawable.library_music to R.string.library_empty_title
            LibraryMusicSection.PLAYLISTS -> R.drawable.queue_music to R.string.library_filter_playlists_empty
            LibraryMusicSection.SONGS -> R.drawable.music_note to R.string.library_filter_songs_empty
            LibraryMusicSection.ALBUMS -> R.drawable.album to R.string.library_filter_albums_empty
            LibraryMusicSection.ARTISTS -> R.drawable.artist to R.string.library_filter_artists_empty
        }
    EmptyPlaceholder(
        icon = iconRes,
        text = stringResource(labelRes),
        modifier = modifier,
    )
}

@Composable
private fun PodcastLibraryListItem(
    podcast: PodcastEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF6366F1), Color(0xFF8B5CF6)),
                    ),
                ),
        ) {
            if (!podcast.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = podcast.thumbnailUrl,
                    contentDescription = podcast.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.mic),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = podcast.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!podcast.author.isNullOrBlank()) {
                Text(
                    text = podcast.author,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PodcastLibraryGridItem(
    podcast: PodcastEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF6366F1), Color(0xFF8B5CF6)),
                    ),
                ),
        ) {
            if (!podcast.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = podcast.thumbnailUrl,
                    contentDescription = podcast.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.mic),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(36.dp),
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = podcast.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        if (!podcast.author.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = podcast.author,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private data class LibraryHeroCardItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val iconRes: Int,
    val accentColor: Color,
    val cardColors: List<Color>,
    val onClick: () -> Unit,
)

private sealed class LibraryCardEntry(val id: String) {
    data class Hero(val item: LibraryHeroCardItem) : LibraryCardEntry(item.id)
    data class CustomPlaylist(val playlist: Playlist) : LibraryCardEntry("pl:${playlist.id}")
}

@Composable
private fun CustomizeLibraryCardsDialog(
    entries: List<LibraryCardEntry>,
    defaultEntries: List<LibraryCardEntry>,
    onOrderChange: (String) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    var mutableEntries by remember(entries.map { it.id }) { mutableStateOf(entries) }
    val listState = rememberLazyListState()
    val reorderableState = rememberReorderableLazyListState(listState) { from, to ->
        val fromIdx = from.index
        val toIdx = to.index
        if (fromIdx in mutableEntries.indices && toIdx in mutableEntries.indices) {
            mutableEntries = mutableEntries.toMutableList().apply {
                add(toIdx, removeAt(fromIdx))
            }
            onOrderChange(mutableEntries.joinToString(",") { it.id })
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
            ) {
                Text(
                    text = stringResource(R.string.customize_cards_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.customize_cards_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))

                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((mutableEntries.size.coerceAtMost(8) * 60).dp),
                ) {
                    items(mutableEntries, key = { it.id }) { entry ->
                        ReorderableItem(reorderableState, key = entry.id) { isDragging ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isDragging) {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                tonalElevation = if (isDragging) 6.dp else 0.dp,
                                shadowElevation = if (isDragging) 6.dp else 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .longPressDraggableHandle(
                                        onDragStarted = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        },
                                    ),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    when (entry) {
                                        is LibraryCardEntry.Hero -> {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(52.dp)
                                                    .clip(RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp))
                                                    .background(Brush.linearGradient(entry.item.cardColors)),
                                            ) {
                                                Icon(
                                                    painter = painterResource(entry.item.iconRes),
                                                    contentDescription = null,
                                                    tint = entry.item.accentColor,
                                                    modifier = Modifier.size(22.dp),
                                                )
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Text(
                                                text = entry.item.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }

                                        is LibraryCardEntry.CustomPlaylist -> {
                                            val pl = entry.playlist
                                            if (pl.thumbnails.isNotEmpty()) {
                                                PlaylistThumbnail(
                                                    thumbnails = pl.thumbnails,
                                                    size = 52.dp,
                                                    placeHolder = {
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .background(
                                                                    Brush.linearGradient(
                                                                        listOf(Color(0xFFF43F5E), Color(0xFF9333EA)),
                                                                    ),
                                                                ),
                                                        ) {
                                                            Icon(
                                                                painter = painterResource(R.drawable.queue_music),
                                                                contentDescription = null,
                                                                tint = Color.White,
                                                                modifier = Modifier.size(22.dp),
                                                            )
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp),
                                                )
                                            } else {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(52.dp)
                                                        .clip(RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp))
                                                        .background(
                                                            Brush.linearGradient(
                                                                listOf(Color(0xFFF43F5E), Color(0xFF9333EA)),
                                                            ),
                                                        ),
                                                ) {
                                                    Icon(
                                                        painter = painterResource(R.drawable.queue_music),
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(22.dp),
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Text(
                                                text = pl.playlist.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }

                                    Icon(
                                        painter = painterResource(R.drawable.drag_handle),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .padding(horizontal = 14.dp)
                                            .size(22.dp)
                                            .draggableHandle(
                                                onDragStarted = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                },
                                            ),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TextButton(
                        onClick = {
                            onReset()
                            mutableEntries = defaultEntries
                        },
                    ) {
                        Text(stringResource(R.string.reset_order))
                    }
                    Button(
                        onClick = onDismiss,
                        shape = CircleShape,
                    ) {
                        Text(stringResource(R.string.done_label))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CustomPlaylistCompactCard(
    playlist: Playlist,
    showMoreButton: Boolean,
    onMoreClick: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val songCount = if (playlist.songCount == 0 && playlist.playlist.remoteSongCount != null) {
        playlist.playlist.remoteSongCount
    } else {
        playlist.songCount
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize(),
        ) {
            if (playlist.thumbnails.isNotEmpty()) {
                PlaylistThumbnail(
                    thumbnails = playlist.thumbnails,
                    size = 56.dp,
                    placeHolder = {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFFF43F5E), Color(0xFF9333EA)),
                                    ),
                                ),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.queue_music),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    },
                    shape = RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp),
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFF43F5E), Color(0xFF9333EA)),
                            ),
                        ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.queue_music),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = if (showMoreButton) 0.dp else 10.dp),
            ) {
                Text(
                    text = playlist.playlist.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = pluralStringResource(R.plurals.n_song, songCount, songCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (showMoreButton) {
                IconButton(onClick = onMoreClick) {
                    Icon(
                        painter = painterResource(R.drawable.more_vert),
                        contentDescription = stringResource(R.string.more_options),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
