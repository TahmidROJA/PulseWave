package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.audio.formatFileSize
import com.example.data.local.DownloadStatus
import com.example.data.local.TrackEntity
import com.example.ui.HomeUiState
import com.example.ui.components.ArtworkTile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.TrackListItem
import com.example.ui.theme.LocalPulseWavePalette
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess

@Composable
fun OfflineScreen(
    uiState: HomeUiState,
    playerState: PlayerState,
    bottomPadding: PaddingValues,
    onToggleOfflineOnly: (Boolean) -> Unit,
    onImportAudioClick: () -> Unit,
    onClearAllDownloads: () -> Unit,
    onCancelDownload: (String) -> Unit,
    onPlayTrack: (TrackEntity, List<TrackEntity>) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onToggleDownload: (TrackEntity) -> Unit,
    onAddToPlaylist: (TrackEntity) -> Unit,
    onPlayNext: (TrackEntity) -> Unit,
) {
    val palette = LocalPulseWavePalette.current
    var showClearConfirm by remember { mutableStateOf(false) }

    val availableToDownload = remember(uiState.allTracks) {
        uiState.allTracks.filter { !it.isAvailableOffline && it.status != DownloadStatus.DOWNLOADING }.take(6)
    }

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
            Column {
                Text(
                    text = "Offline Library",
                    style = MaterialTheme.typography.headlineLarge,
                    color = palette.textPrimary,
                )
                Text(
                    text = "Listen anywhere without an internet connection",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
        }

        // Storage & Offline Mode Gauge Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(palette.primary.copy(alpha = 0.2f), palette.surface.copy(alpha = 0.85f))
                        )
                    )
                    .border(1.dp, palette.primary.copy(alpha = 0.28f), RoundedCornerShape(24.dp)),
                color = Color.Transparent,
                shape = RoundedCornerShape(24.dp),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(StatusSuccess.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Storage, contentDescription = null, tint = StatusSuccess)
                            }
                            Column {
                                Text(
                                    text = formatFileSize(uiState.totalOfflineBytes),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = "${uiState.offlineTracks.size} tracks ready offline",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                )
                            }
                        }
                        if (uiState.offlineTracks.any { !it.isLocalImport }) {
                            IconButton(
                                onClick = { showClearConfirm = true },
                                modifier = Modifier.testTag("clear_downloads_button"),
                            ) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = stringResource(R.string.clear_offline_cache), tint = StatusError)
                            }
                        }
                    }

                    // Offline only toggle row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.background.copy(alpha = 0.45f))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(stringResource(R.string.offline_only), style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Text("Hide streams requiring internet", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                            }
                        }
                        Switch(
                            checked = uiState.themePreferences.offlineOnlyMode,
                            onCheckedChange = onToggleOfflineOnly,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF0A0612),
                                checkedTrackColor = StatusSuccess,
                            ),
                            modifier = Modifier.testTag("offline_only_switch"),
                        )
                    }

                    // Import device audio via zero-permission SAF document picker
                    Button(
                        onClick = onImportAudioClick,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.secondary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_audio_button"),
                    ) {
                        Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = Color(0xFF051115), modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            stringResource(R.string.import_audio),
                            color = Color(0xFF051115),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // Active Downloads
        if (uiState.downloadingTracks.isNotEmpty()) {
            item {
                Text("Downloading Now", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            }
            items(uiState.downloadingTracks, key = { "dl_${it.id}" }) { track ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surface.copy(alpha = 0.72f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.secondary.copy(alpha = 0.35f), RoundedCornerShape(18.dp)),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ArtworkTile(
                                artworkKey = track.artworkKey,
                                artworkUrl = track.artworkUrl,
                                size = 44.dp,
                                cornerRadius = 10.dp,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${track.downloadProgress}% · ${formatFileSize(track.fileSizeBytes)} downloaded",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.secondary,
                                )
                            }
                            IconButton(onClick = { onCancelDownload(track.id) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cancel download", tint = palette.textSecondary)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (track.downloadProgress / 100f).coerceIn(0.02f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = palette.secondary,
                            trackColor = Color.White.copy(alpha = 0.1f),
                        )
                    }
                }
            }
        }

        // Saved Offline Tracks
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.OfflinePin, contentDescription = null, tint = StatusSuccess, modifier = Modifier.size(19.dp))
                Text(
                    "Saved on Device (${uiState.offlineTracks.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                )
            }
        }

        if (uiState.offlineTracks.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.DownloadForOffline,
                    title = stringResource(R.string.offline_empty_title),
                    body = stringResource(R.string.offline_empty_body),
                    actionLabel = stringResource(R.string.import_audio),
                    onAction = onImportAudioClick,
                )
            }
        } else {
            items(uiState.offlineTracks, key = { "offline_${it.id}" }) { track ->
                TrackListItem(
                    track = track,
                    isCurrent = playerState.currentTrack?.id == track.id,
                    isPlaying = playerState.isPlaying,
                    onClick = { onPlayTrack(track, uiState.offlineTracks) },
                    onToggleFavorite = { onToggleFavorite(track) },
                    onToggleDownload = { onToggleDownload(track) },
                    onAddToPlaylist = { onAddToPlaylist(track) },
                    onPlayNext = { onPlayNext(track) },
                )
            }
        }

        // Quick download suggestions
        if (availableToDownload.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Quick Save for Later",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                )
                Text(
                    "Tap the download arrow to cache any stream offline",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
            items(availableToDownload, key = { "avail_${it.id}" }) { track ->
                TrackListItem(
                    track = track,
                    isCurrent = playerState.currentTrack?.id == track.id,
                    isPlaying = playerState.isPlaying,
                    onClick = { onPlayTrack(track, uiState.allTracks) },
                    onToggleFavorite = { onToggleFavorite(track) },
                    onToggleDownload = { onToggleDownload(track) },
                    onAddToPlaylist = { onAddToPlaylist(track) },
                    onPlayNext = { onPlayNext(track) },
                )
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = palette.surfaceElevated,
            title = { Text("Clear downloaded songs?", color = palette.textPrimary) },
            text = {
                Text(
                    "This removes cached MP3 downloads to free up ${formatFileSize(uiState.totalOfflineBytes)}. Your playlists and imported local files stay intact.",
                    color = palette.textSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearAllDownloads()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError),
                ) {
                    Text("Clear All", color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            },
        )
    }
}
