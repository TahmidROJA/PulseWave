package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TrackEntity
import com.example.data.repository.OrderedPlaylist
import com.example.ui.theme.LocalPulseWavePalette
import com.example.ui.theme.StatusSuccess

private val CoverChoices = listOf("midnight_synth", "aurora_chill", "sunset_lofi", "deep_bass")
private val MoodChoices = listOf("Synthwave", "Chill", "Focus", "Lo-Fi", "Electronic", "Workout")

@Composable
fun CreateOrEditPlaylistDialog(
    initialName: String = "",
    initialDescription: String = "",
    initialMood: String = "Chill",
    initialCoverKey: String = "midnight_synth",
    isEditing: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String, moodTag: String, coverKey: String) -> Unit,
) {
    val palette = LocalPulseWavePalette.current
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }
    var mood by remember { mutableStateOf(initialMood) }
    var coverKey by remember { mutableStateOf(initialCoverKey) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceElevated,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textSecondary,
        title = {
            Text(
                if (isEditing) "Edit Playlist" else "Create Playlist",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.primary,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        focusedLabelColor = palette.primary,
                        unfocusedLabelColor = palette.textSecondary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist_name_input"),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    maxLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.primary,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        focusedLabelColor = palette.primary,
                        unfocusedLabelColor = palette.textSecondary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Mood Tag", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MoodChoices) { tag ->
                        FilterChip(
                            selected = mood == tag,
                            onClick = { mood = tag },
                            label = { Text(tag) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.primary.copy(alpha = 0.28f),
                                selectedLabelColor = palette.textPrimary,
                                containerColor = palette.surface,
                                labelColor = palette.textSecondary,
                            ),
                        )
                    }
                }
                if (!isEditing) {
                    Text("Cover Art", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CoverChoices.forEach { key ->
                            val selected = coverKey == key
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) palette.secondary else Color.Transparent,
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                    .clickable { coverKey = key },
                                contentAlignment = Alignment.Center,
                            ) {
                                ArtworkTile(artworkKey = key, size = 48.dp, cornerRadius = 12.dp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, description, mood, coverKey) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                modifier = Modifier.testTag("confirm_playlist_button"),
            ) {
                Text(if (isEditing) "Save" else "Create", color = Color(0xFF0A0612), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.textSecondary)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistBottomSheet(
    track: TrackEntity,
    playlists: List<OrderedPlaylist>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (OrderedPlaylist) -> Unit,
    onCreateNewPlaylist: () -> Unit,
) {
    val palette = LocalPulseWavePalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            Text("Add to Playlist", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                "\"${track.title}\" by ${track.artist}",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        onDismiss()
                        onCreateNewPlaylist()
                    },
                color = palette.primary.copy(alpha = 0.16f),
                shape = RoundedCornerShape(16.dp),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Create New Playlist", style = MaterialTheme.typography.titleMedium, color = palette.primary)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(playlists, key = { it.playlist.id }) { item ->
                    val alreadyAdded = item.tracks.any { it.id == track.id }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.surface.copy(alpha = 0.7f))
                            .clickable(enabled = !alreadyAdded) {
                                onSelectPlaylist(item)
                                onDismiss()
                            }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ArtworkTile(artworkKey = item.playlist.coverKey, size = 46.dp, cornerRadius = 11.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.playlist.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text(
                                "${item.tracks.size} songs · ${item.playlist.moodTag}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                        if (alreadyAdded) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Already added", tint = StatusSuccess)
                        }
                    }
                }
            }
        }
    }
}
