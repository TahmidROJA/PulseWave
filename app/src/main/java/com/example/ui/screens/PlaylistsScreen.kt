package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.PlayerState
import com.example.audio.formatDuration
import com.example.audio.formatTotalDuration
import com.example.data.local.TrackEntity
import com.example.data.repository.OrderedPlaylist
import com.example.ui.HomeUiState
import com.example.ui.components.ArtworkTile
import com.example.ui.components.CreateOrEditPlaylistDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.TrackListItem
import com.example.ui.theme.LocalPulseWavePalette
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess

@Composable
fun PlaylistsScreen(
    uiState: HomeUiState,
    playerState: PlayerState,
    bottomPadding: PaddingValues,
    onCreatePlaylistClick: () -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onClosePlaylistDetail: () -> Unit,
    onUpdatePlaylist: (String, String, String, String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onAddTrackToPlaylist: (String, TrackEntity, String) -> Unit,
    onRemoveTrackFromPlaylist: (String, TrackEntity) -> Unit,
    onMoveTrack: (String, List<TrackEntity>, Int, Int) -> Unit,
    onDownloadPlaylistOffline: (OrderedPlaylist) -> Unit,
    onPlayTrack: (TrackEntity, List<TrackEntity>) -> Unit,
    onShufflePlaylist: (List<TrackEntity>) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onToggleDownload: (TrackEntity) -> Unit,
    onOpenAddToPlaylistSheet: (TrackEntity) -> Unit,
    onPlayNext: (TrackEntity) -> Unit,
) {
    val selected = uiState.selectedPlaylist
    if (selected != null) {
        PlaylistDetailContent(
            playlist = selected,
            allTracks = uiState.allTracks,
            playerState = playerState,
            bottomPadding = bottomPadding,
            onBack = onClosePlaylistDetail,
            onUpdate = { name, desc, mood -> onUpdatePlaylist(selected.playlist.id, name, desc, mood) },
            onDelete = { onDeletePlaylist(selected.playlist.id) },
            onAddTrack = { track -> onAddTrackToPlaylist(selected.playlist.id, track, selected.playlist.name) },
            onRemoveTrack = { track -> onRemoveTrackFromPlaylist(selected.playlist.id, track) },
            onMoveTrack = { from, to -> onMoveTrack(selected.playlist.id, selected.tracks, from, to) },
            onDownloadAll = { onDownloadPlaylistOffline(selected) },
            onPlayTrack = { track -> onPlayTrack(track, selected.tracks) },
            onShuffle = { onShufflePlaylist(selected.tracks) },
            onToggleFavorite = onToggleFavorite,
            onToggleDownload = onToggleDownload,
            onOpenAddToPlaylistSheet = onOpenAddToPlaylistSheet,
            onPlayNext = onPlayNext,
        )
    } else {
        PlaylistsGalleryContent(
            playlists = uiState.playlists,
            bottomPadding = bottomPadding,
            onCreateClick = onCreatePlaylistClick,
            onOpenPlaylist = onOpenPlaylist,
            onPlayPlaylist = { item ->
                item.tracks.firstOrNull()?.let { first -> onPlayTrack(first, item.tracks) }
            },
        )
    }
}

@Composable
private fun PlaylistsGalleryContent(
    playlists: List<OrderedPlaylist>,
    bottomPadding: PaddingValues,
    onCreateClick: () -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onPlayPlaylist: (OrderedPlaylist) -> Unit,
) {
    val palette = LocalPulseWavePalette.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.nav_playlists),
                        style = MaterialTheme.typography.headlineLarge,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "${playlists.size} collections organized",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
                Button(
                    onClick = onCreateClick,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                    modifier = Modifier.testTag("create_playlist_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = Color(0xFF0A0612),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "New",
                        color = Color(0xFF0A0612),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        if (playlists.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                    title = stringResource(R.string.playlists_empty_title),
                    body = stringResource(R.string.playlists_empty_body),
                    actionLabel = stringResource(R.string.new_playlist),
                    onAction = onCreateClick,
                )
            }
        } else {
            items(playlists, key = { it.playlist.id }) { item ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(palette.surfaceElevated.copy(alpha = 0.8f), palette.surface.copy(alpha = 0.62f))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(22.dp))
                        .clickable { onOpenPlaylist(item.playlist.id) }
                        .testTag("playlist_card_${item.playlist.id}"),
                    color = Color.Transparent,
                    shape = RoundedCornerShape(22.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ArtworkTile(artworkKey = item.playlist.coverKey, size = 76.dp, cornerRadius = 16.dp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.primary.copy(alpha = 0.18f),
                            ) {
                                Text(
                                    text = item.playlist.moodTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = item.playlist.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (item.playlist.description.isNotBlank()) {
                                Text(
                                    text = item.playlist.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "${item.tracks.size} songs · ${formatTotalDuration(item.totalDurationMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted,
                                )
                                if (item.offlineCount > 0) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.OfflinePin,
                                            contentDescription = null,
                                            tint = StatusSuccess,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Text(
                                            "${item.offlineCount} offline",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusSuccess,
                                        )
                                    }
                                }
                            }
                        }
                        IconButton(
                            onClick = { onPlayPlaylist(item) },
                            enabled = item.tracks.isNotEmpty(),
                            modifier = Modifier.testTag("play_playlist_${item.playlist.id}"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (item.tracks.isNotEmpty()) Brush.linearGradient(listOf(palette.primary, palette.secondary))
                                        else Brush.linearGradient(listOf(Color.Gray, Color.DarkGray))
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Play playlist",
                                    tint = Color(0xFF0A0612),
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistDetailContent(
    playlist: OrderedPlaylist,
    allTracks: List<TrackEntity>,
    playerState: PlayerState,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    onUpdate: (String, String, String) -> Unit,
    onDelete: () -> Unit,
    onAddTrack: (TrackEntity) -> Unit,
    onRemoveTrack: (TrackEntity) -> Unit,
    onMoveTrack: (Int, Int) -> Unit,
    onDownloadAll: () -> Unit,
    onPlayTrack: (TrackEntity) -> Unit,
    onShuffle: () -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onToggleDownload: (TrackEntity) -> Unit,
    onOpenAddToPlaylistSheet: (TrackEntity) -> Unit,
    onPlayNext: (TrackEntity) -> Unit,
) {
    BackHandler(onBack = onBack)

    val palette = LocalPulseWavePalette.current
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showAddSongsSheet by remember { mutableStateOf(false) }
    var reorderMode by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Top nav row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("playlist_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = palette.textPrimary,
                    )
                }
                Row {
                    IconButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("edit_playlist_button")) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit playlist", tint = palette.textSecondary)
                    }
                    IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.testTag("delete_playlist_button")) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete playlist", tint = StatusError)
                    }
                }
            }
        }

        // Hero Header
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.primary.copy(alpha = 0.28f), RoundedCornerShape(26.dp)),
                shape = RoundedCornerShape(26.dp),
                color = palette.surfaceElevated.copy(alpha = 0.72f),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ArtworkTile(artworkKey = playlist.playlist.coverKey, size = 124.dp, cornerRadius = 24.dp)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = playlist.playlist.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary,
                    )
                    if (playlist.playlist.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = playlist.playlist.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${playlist.tracks.size} songs · ${formatTotalDuration(playlist.totalDurationMs)} · ${playlist.offlineCount} saved offline",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.secondary,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { playlist.tracks.firstOrNull()?.let(onPlayTrack) },
                            enabled = playlist.tracks.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF0A0612), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Play All", color = Color(0xFF0A0612), fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onShuffle,
                            enabled = playlist.tracks.isNotEmpty(),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Shuffle", color = palette.secondary)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onDownloadAll,
                            enabled = playlist.tracks.isNotEmpty(),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.DownloadForOffline, contentDescription = null, tint = StatusSuccess, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save All", color = StatusSuccess, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showAddSongsSheet = true },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f).testTag("add_songs_to_playlist_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Songs", color = palette.textPrimary, maxLines = 1)
                        }
                    }
                }
            }
        }

        if (playlist.tracks.size > 1) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Track Order", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    TextButton(onClick = { reorderMode = !reorderMode }) {
                        Text(if (reorderMode) "Done" else "Reorder", color = palette.primary)
                    }
                }
            }
        }

        if (playlist.tracks.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.LibraryMusic,
                    title = "Playlist is empty",
                    body = "Add streams or local offline files to build your perfect mix.",
                    actionLabel = "Add Songs",
                    onAction = { showAddSongsSheet = true },
                )
            }
        } else {
            itemsIndexed(playlist.tracks, key = { _, t -> "${playlist.playlist.id}_${t.id}" }) { index, track ->
                TrackListItem(
                    track = track,
                    isCurrent = playerState.currentTrack?.id == track.id,
                    isPlaying = playerState.isPlaying,
                    onClick = { onPlayTrack(track) },
                    onToggleFavorite = { onToggleFavorite(track) },
                    onToggleDownload = { onToggleDownload(track) },
                    onAddToPlaylist = { onOpenAddToPlaylistSheet(track) },
                    onPlayNext = { onPlayNext(track) },
                    leadingTrailingContent = if (reorderMode) {
                        {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onMoveTrack(index, index - 1) },
                                    enabled = index > 0,
                                ) {
                                    Icon(
                                        Icons.Rounded.ArrowUpward,
                                        contentDescription = "Move up",
                                        tint = if (index > 0) palette.textPrimary else palette.textMuted,
                                    )
                                }
                                IconButton(
                                    onClick = { onMoveTrack(index, index + 1) },
                                    enabled = index < playlist.tracks.lastIndex,
                                ) {
                                    Icon(
                                        Icons.Rounded.ArrowDownward,
                                        contentDescription = "Move down",
                                        tint = if (index < playlist.tracks.lastIndex) palette.textPrimary else palette.textMuted,
                                    )
                                }
                                IconButton(onClick = { onRemoveTrack(track) }) {
                                    Icon(
                                        Icons.Rounded.RemoveCircleOutline,
                                        contentDescription = "Remove from playlist",
                                        tint = StatusError,
                                    )
                                }
                            }
                        }
                    } else null,
                    extraMenuAction = { dismiss ->
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text("Remove from Playlist", color = StatusError) },
                            leadingIcon = { Icon(Icons.Rounded.RemoveCircleOutline, contentDescription = null, tint = StatusError) },
                            onClick = {
                                dismiss()
                                onRemoveTrack(track)
                            },
                        )
                    },
                )
            }
        }
    }

    if (showEditDialog) {
        CreateOrEditPlaylistDialog(
            initialName = playlist.playlist.name,
            initialDescription = playlist.playlist.description,
            initialMood = playlist.playlist.moodTag,
            initialCoverKey = playlist.playlist.coverKey,
            isEditing = true,
            onDismiss = { showEditDialog = false },
            onConfirm = { name, desc, mood, _ ->
                onUpdate(name, desc, mood)
                showEditDialog = false
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = palette.surfaceElevated,
            title = { Text("Delete \"${playlist.playlist.name}\"?", color = palette.textPrimary) },
            text = {
                Text(
                    "Your songs and offline downloads will stay safe in your library.",
                    color = palette.textSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError),
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            },
        )
    }

    if (showAddSongsSheet) {
        val existingIds = playlist.tracks.map { it.id }.toSet()
        val available = allTracks.filterNot { it.id in existingIds }
        ModalBottomSheet(
            onDismissRequest = { showAddSongsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.surfaceElevated,
            contentColor = palette.textPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
            ) {
                Text("Add Songs", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                if (available.isEmpty()) {
                    Text(
                        "Every song in your library is already in this playlist.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(vertical = 20.dp),
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(available, key = { it.id }) { track ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.surface.copy(alpha = 0.65f))
                                    .clickable { onAddTrack(track) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ArtworkTile(
                                    artworkKey = track.artworkKey,
                                    artworkUrl = track.artworkUrl,
                                    size = 44.dp,
                                    cornerRadius = 10.dp,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(track.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, maxLines = 1)
                                    Text(
                                        "${track.artist} · ${formatDuration(track.durationMs)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                    )
                                }
                                Icon(Icons.Rounded.Add, contentDescription = "Add", tint = palette.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
