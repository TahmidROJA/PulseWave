package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.OfflinePin
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AppDestination
import com.example.ui.MusicViewModel
import com.example.ui.components.AddToPlaylistBottomSheet
import com.example.ui.components.AnimatedThemeBackdrop
import com.example.ui.components.CreateOrEditPlaylistDialog
import com.example.ui.components.FloatingMiniPlayer
import com.example.ui.components.FullScreenNowPlaying
import com.example.ui.components.QueueBottomSheet
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.OfflineScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.screens.ThemesScreen
import com.example.ui.screens.WorldScreen
import com.example.ui.theme.LocalPulseWavePalette
import com.example.ui.theme.PulseWaveTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MusicViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent {
            PulseWaveApp(viewModel = viewModel)
        }
    }
}

private data class NavItemSpec(
    val destination: AppDestination,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val NavItems = listOf(
    NavItemSpec(AppDestination.DISCOVER, Icons.Rounded.Explore, Icons.Outlined.Explore),
    NavItemSpec(AppDestination.WORLD, Icons.Rounded.Public, Icons.Outlined.Public),
    NavItemSpec(AppDestination.PLAYLISTS, Icons.AutoMirrored.Rounded.QueueMusic, Icons.AutoMirrored.Outlined.QueueMusic),
    NavItemSpec(AppDestination.OFFLINE, Icons.Rounded.OfflinePin, Icons.Outlined.OfflinePin),
    NavItemSpec(AppDestination.THEMES, Icons.Rounded.Palette, Icons.Outlined.Palette),
)

@Composable
fun PulseWaveApp(viewModel: MusicViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val worldState by viewModel.worldState.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Zero-permission Android Photo Picker for custom background wallpaper
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.setBackgroundPhotoUri(uri)
        }
    }

    // Zero-permission SAF document picker for importing local audio files offline
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importAudioFile(uri)
        }
    }

    PulseWaveTheme(preferences = uiState.themePreferences) {
        val palette = LocalPulseWavePalette.current

        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedThemeBackdrop(
                preferences = uiState.themePreferences,
                modifier = Modifier.fillMaxSize(),
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp
                    val miniPlayerClearance = if (playerState.currentTrack != null) 82.dp else 0.dp
                    val contentBottomPadding = PaddingValues(
                        bottom = if (useRail) miniPlayerClearance + 16.dp else miniPlayerClearance + 88.dp
                    )

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = palette.surface.copy(alpha = 0.72f),
                                contentColor = palette.textPrimary,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .statusBarsPadding()
                                    .windowInsetsPadding(WindowInsets.navigationBars),
                            ) {
                                NavItems.forEach { item ->
                                    val selected = uiState.selectedDestination == item.destination
                                    val badgeCount = if (item.destination == AppDestination.OFFLINE) {
                                        uiState.downloadingTracks.size
                                    } else 0
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectDestination(item.destination) },
                                        icon = {
                                            NavBadgeIcon(item, selected, badgeCount, palette.primary, palette.secondary)
                                        },
                                        label = { Text(item.destination.label) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = palette.primary,
                                            selectedTextColor = palette.primary,
                                            unselectedIconColor = palette.textSecondary,
                                            unselectedTextColor = palette.textSecondary,
                                            indicatorColor = palette.primary.copy(alpha = 0.2f),
                                        ),
                                        modifier = Modifier.testTag("nav_${item.destination.name.lowercase()}"),
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .statusBarsPadding(),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 820.dp)
                                    .align(Alignment.TopCenter),
                            ) {
                                AnimatedContent(
                                    targetState = uiState.selectedDestination,
                                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                                    label = "tab_content",
                                ) { destination ->
                                    when (destination) {
                                        AppDestination.DISCOVER -> DiscoverScreen(
                                            uiState = uiState,
                                            playerState = playerState,
                                            bottomPadding = contentBottomPadding,
                                            onSearchChange = viewModel::updateSearchQuery,
                                            onGenreSelect = viewModel::selectGenre,
                                            onToggleOfflineOnly = viewModel::setOfflineOnlyMode,
                                            onOpenThemes = { viewModel.selectDestination(AppDestination.THEMES) },
                                            onPlayTrack = viewModel::playTrack,
                                            onShuffleAll = viewModel::playShuffled,
                                            onToggleFavorite = viewModel::toggleFavorite,
                                            onToggleDownload = viewModel::toggleDownload,
                                            onAddToPlaylist = { viewModel.openAddToPlaylistSheet(it) },
                                            onPlayNext = viewModel::playNext,
                                        )
                                        AppDestination.WORLD -> WorldScreen(
                                            worldState = worldState,
                                            savedTracks = uiState.allTracks,
                                            playerState = playerState,
                                            bottomPadding = contentBottomPadding,
                                            onQueryChange = viewModel::updateWorldQuery,
                                            onSearchSubmit = { viewModel.searchWorldMusic() },
                                            onSelectLanguage = viewModel::selectWorldLanguage,
                                            onSelectSourceFilter = viewModel::selectWorldSourceFilter,
                                            onPlayTrack = viewModel::playTrack,
                                            onToggleFavorite = viewModel::toggleFavorite,
                                            onToggleDownload = viewModel::toggleDownload,
                                            onAddToPlaylist = { viewModel.openAddToPlaylistSheet(it) },
                                            onPlayNext = viewModel::playNext,
                                        )
                                        AppDestination.PLAYLISTS -> PlaylistsScreen(
                                            uiState = uiState,
                                            playerState = playerState,
                                            bottomPadding = contentBottomPadding,
                                            onCreatePlaylistClick = { viewModel.setCreatePlaylistDialogOpen(true) },
                                            onOpenPlaylist = viewModel::openPlaylist,
                                            onClosePlaylistDetail = viewModel::closePlaylistDetail,
                                            onUpdatePlaylist = viewModel::updatePlaylist,
                                            onDeletePlaylist = viewModel::deletePlaylist,
                                            onAddTrackToPlaylist = viewModel::addTrackToPlaylist,
                                            onRemoveTrackFromPlaylist = viewModel::removeTrackFromPlaylist,
                                            onMoveTrack = viewModel::moveTrackInPlaylist,
                                            onDownloadPlaylistOffline = viewModel::downloadPlaylistOffline,
                                            onPlayTrack = viewModel::playTrack,
                                            onShufflePlaylist = viewModel::playShuffled,
                                            onToggleFavorite = viewModel::toggleFavorite,
                                            onToggleDownload = viewModel::toggleDownload,
                                            onOpenAddToPlaylistSheet = { viewModel.openAddToPlaylistSheet(it) },
                                            onPlayNext = viewModel::playNext,
                                        )
                                        AppDestination.OFFLINE -> OfflineScreen(
                                            uiState = uiState,
                                            playerState = playerState,
                                            bottomPadding = contentBottomPadding,
                                            onToggleOfflineOnly = viewModel::setOfflineOnlyMode,
                                            onImportAudioClick = {
                                                audioPickerLauncher.launch(arrayOf("audio/*"))
                                            },
                                            onClearAllDownloads = viewModel::clearAllDownloads,
                                            onCancelDownload = viewModel::cancelDownload,
                                            onPlayTrack = viewModel::playTrack,
                                            onToggleFavorite = viewModel::toggleFavorite,
                                            onToggleDownload = viewModel::toggleDownload,
                                            onAddToPlaylist = { viewModel.openAddToPlaylistSheet(it) },
                                            onPlayNext = viewModel::playNext,
                                        )
                                        AppDestination.THEMES -> ThemesScreen(
                                            preferences = uiState.themePreferences,
                                            bottomPadding = contentBottomPadding,
                                            onSelectPreset = viewModel::selectThemePreset,
                                            onSelectCustomPrimary = viewModel::setCustomPrimary,
                                            onSelectCustomSecondary = viewModel::setCustomSecondary,
                                            onSelectMotionStyle = viewModel::setMotionStyle,
                                            onPickBackgroundPhoto = {
                                                photoPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            onClearBackgroundPhoto = { viewModel.setBackgroundPhotoUri(null) },
                                            onBackdropDimmingChange = viewModel::setBackdropDimming,
                                        )
                                    }
                                }
                            }

                            // Floating Mini-Player & bottom NavigationBar anchored cleanly with insets
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth(),
                            ) {
                                AnimatedVisibility(
                                    visible = playerState.currentTrack != null,
                                    enter = slideInVertically { it } + fadeIn(),
                                    exit = slideOutVertically { it } + fadeOut(),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(if (useRail) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        FloatingMiniPlayer(
                                            playerState = playerState,
                                            onExpand = { viewModel.setNowPlayingExpanded(true) },
                                            onTogglePlayPause = viewModel::togglePlayPause,
                                            onSkipNext = viewModel::skipNext,
                                            onToggleFavorite = viewModel::toggleFavorite,
                                            modifier = Modifier.widthIn(max = 680.dp),
                                        )
                                    }
                                }

                                if (!useRail) {
                                    NavigationBar(
                                        containerColor = palette.surface.copy(alpha = 0.88f),
                                        windowInsets = WindowInsets.navigationBars,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(
                                                width = 0.5.dp,
                                                color = Color.White.copy(alpha = 0.08f),
                                                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                                            ),
                                    ) {
                                        NavItems.forEach { item ->
                                            val selected = uiState.selectedDestination == item.destination
                                            val badgeCount = if (item.destination == AppDestination.OFFLINE) {
                                                uiState.downloadingTracks.size
                                            } else 0
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { viewModel.selectDestination(item.destination) },
                                                icon = {
                                                    NavBadgeIcon(item, selected, badgeCount, palette.primary, palette.secondary)
                                                },
                                                label = {
                                                    Text(
                                                        text = item.destination.label,
                                                        style = MaterialTheme.typography.labelMedium,
                                                    )
                                                },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = palette.primary,
                                                    selectedTextColor = palette.primary,
                                                    unselectedIconColor = palette.textSecondary,
                                                    unselectedTextColor = palette.textSecondary,
                                                    indicatorColor = palette.primary.copy(alpha = 0.2f),
                                                ),
                                                modifier = Modifier.testTag("nav_${item.destination.name.lowercase()}"),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Full-Screen Now Playing Sheet Overlay
            AnimatedVisibility(
                visible = uiState.isNowPlayingExpanded && playerState.currentTrack != null,
                enter = slideInVertically(animationSpec = tween(300)) { it } + fadeIn(tween(220)),
                exit = slideOutVertically(animationSpec = tween(260)) { it } + fadeOut(tween(180)),
            ) {
                FullScreenNowPlaying(
                    playerState = playerState,
                    preferences = uiState.themePreferences,
                    onCollapse = { viewModel.setNowPlayingExpanded(false) },
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onSkipNext = viewModel::skipNext,
                    onSkipPrevious = viewModel::skipPrevious,
                    onSeekTo = viewModel::seekTo,
                    onToggleShuffle = viewModel::toggleShuffle,
                    onCycleRepeat = viewModel::cycleRepeatMode,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onToggleDownload = viewModel::toggleDownload,
                    onAddToPlaylist = { viewModel.openAddToPlaylistSheet(it) },
                    onOpenQueue = { viewModel.setQueueSheetOpen(true) },
                )
            }

            // Global snackbar overlay
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (playerState.currentTrack != null) 168.dp else 96.dp, start = 16.dp, end = 16.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars),
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = palette.surfaceElevated,
                    contentColor = palette.textPrimary,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .background(Color.Transparent)
                        .border(1.dp, palette.primary.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
                )
            }

            // Modal Dialogs & Bottom Sheets
            if (uiState.isCreatePlaylistDialogOpen) {
                CreateOrEditPlaylistDialog(
                    onDismiss = { viewModel.setCreatePlaylistDialogOpen(false) },
                    onConfirm = viewModel::createPlaylist,
                )
            }

            uiState.trackForPlaylistSheet?.let { track ->
                AddToPlaylistBottomSheet(
                    track = track,
                    playlists = uiState.playlists,
                    onDismiss = { viewModel.openAddToPlaylistSheet(null) },
                    onSelectPlaylist = { playlist ->
                        viewModel.addTrackToPlaylist(playlist.playlist.id, track, playlist.playlist.name)
                    },
                    onCreateNewPlaylist = { viewModel.setCreatePlaylistDialogOpen(true) },
                )
            }

            if (uiState.isQueueSheetOpen) {
                QueueBottomSheet(
                    playerState = playerState,
                    onDismiss = { viewModel.setQueueSheetOpen(false) },
                    onPlayTrack = { track -> viewModel.playTrack(track, playerState.queue) },
                )
            }
        }
    }
}

@Composable
private fun NavBadgeIcon(
    item: NavItemSpec,
    selected: Boolean,
    badgeCount: Int,
    primaryColor: Color,
    secondaryColor: Color,
) {
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(containerColor = secondaryColor, contentColor = Color(0xFF051115)) {
                    Text(badgeCount.toString())
                }
            }
        ) {
            Icon(
                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                contentDescription = item.destination.label,
            )
        }
    } else {
        Icon(
            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
            contentDescription = item.destination.label,
        )
    }
}
