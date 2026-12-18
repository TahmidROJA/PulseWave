package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.PlayerState
import com.example.data.local.TrackEntity
import com.example.data.remote.WorldLanguagePreset
import com.example.data.remote.WorldLanguagePresets
import com.example.ui.WorldSourceFilter
import com.example.ui.WorldUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.TrackListItem
import com.example.ui.theme.LocalPulseWavePalette

@Composable
fun WorldScreen(
    worldState: WorldUiState,
    savedTracks: List<TrackEntity>,
    playerState: PlayerState,
    bottomPadding: PaddingValues,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onSelectLanguage: (WorldLanguagePreset) -> Unit,
    onSelectSourceFilter: (WorldSourceFilter) -> Unit,
    onPlayTrack: (TrackEntity, List<TrackEntity>) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onToggleDownload: (TrackEntity) -> Unit,
    onAddToPlaylist: (TrackEntity) -> Unit,
    onPlayNext: (TrackEntity) -> Unit,
) {
    val palette = LocalPulseWavePalette.current
    val keyboard = LocalSoftwareKeyboardController.current
    val savedMap = remember(savedTracks) { savedTracks.associateBy { it.id } }

    // Merge remote search hits with live local favorite & download states.
    val liveResults = remember(worldState.results, savedMap) {
        worldState.results.map { remote -> savedMap[remote.id] ?: remote }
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
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(palette.secondary, palette.primary))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        tint = Color(0xFF0A0612),
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "World Music",
                        style = MaterialTheme.typography.headlineLarge,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "Hindi, Bangla, English & live global radio",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
            }
        }

        // Global search input
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = worldState.query,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            "Search Arijit, Tahsan, pop, radio…",
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.textSecondary)
                    },
                    trailingIcon = {
                        if (worldState.query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = palette.textSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            keyboard?.hide()
                            onSearchSubmit()
                        }
                    ),
                    shape = RoundedCornerShape(999.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.surface.copy(alpha = 0.82f),
                        unfocusedContainerColor = palette.surface.copy(alpha = 0.6f),
                        focusedBorderColor = palette.secondary,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.08f),
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("world_search_input"),
                )
                Button(
                    onClick = {
                        keyboard?.hide()
                        onSearchSubmit()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .size(50.dp)
                        .testTag("world_search_button"),
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search worldwide", tint = Color(0xFF0A0612))
                }
            }
        }

        // Source filter pills
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WorldSourceFilter.entries, key = { it.name }) { filter ->
                    val selected = worldState.sourceFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectSourceFilter(filter) },
                        label = { Text(filter.label) },
                        leadingIcon = if (filter == WorldSourceFilter.LIVE_RADIO) {
                            { Icon(Icons.Rounded.Radio, contentDescription = null, modifier = Modifier.size(15.dp)) }
                        } else null,
                        shape = RoundedCornerShape(999.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.secondary,
                            selectedLabelColor = Color(0xFF051115),
                            selectedLeadingIconColor = Color(0xFF051115),
                            containerColor = palette.surface.copy(alpha = 0.62f),
                            labelColor = palette.textSecondary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = Color.White.copy(alpha = 0.08f),
                            selectedBorderColor = Color.Transparent,
                        ),
                        modifier = Modifier.testTag("world_filter_${filter.name.lowercase()}"),
                    )
                }
            }
        }

        // Language explorer cards
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.Language, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp))
                Text("Explore Languages", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(WorldLanguagePresets, key = { it.id }) { preset ->
                    val selected = worldState.selectedLanguage.id == preset.id && worldState.query.isBlank()
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (selected) Brush.linearGradient(listOf(palette.primary.copy(alpha = 0.34f), palette.secondary.copy(alpha = 0.24f)))
                                else Brush.linearGradient(listOf(palette.surface.copy(alpha = 0.7f), palette.surface.copy(alpha = 0.5f)))
                            )
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) palette.secondary else Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(18.dp),
                            )
                            .clickable { onSelectLanguage(preset) }
                            .testTag("world_lang_${preset.id}"),
                        color = Color.Transparent,
                        shape = RoundedCornerShape(18.dp),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (selected) palette.textPrimary else palette.textSecondary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = preset.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) palette.secondary else palette.textMuted,
                            )
                        }
                    }
                }
            }
        }

        // Source Legend Banner
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.surface.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(16.dp)),
            ) {
                Text(
                    text = "FULL = Audius full songs · 30s = Global catalog previews · LIVE = 24/7 radio in every language",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }

        // Loading / Error / Results
        when {
            worldState.isLoading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = palette.secondary, strokeWidth = 3.dp)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Tuning into ${worldState.selectedLanguage.label} music…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                            )
                        }
                    }
                }
            }

            liveResults.isEmpty() -> {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.WifiOff,
                        title = "No worldwide tracks loaded",
                        body = worldState.errorMessage ?: "Search any song, artist, or tap a language above.",
                        actionLabel = "Retry",
                        onAction = onSearchSubmit,
                    )
                }
            }

            else -> {
                item {
                    Text(
                        text = if (worldState.query.isNotBlank()) {
                            "Results for \"${worldState.query}\" (${liveResults.size})"
                        } else {
                            "${worldState.selectedLanguage.label} Hits & Radio (${liveResults.size})"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                    )
                }
                items(liveResults, key = { it.id }) { track ->
                    TrackListItem(
                        track = track,
                        isCurrent = playerState.currentTrack?.id == track.id,
                        isPlaying = playerState.isPlaying,
                        onClick = { onPlayTrack(track, liveResults) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onToggleDownload = { onToggleDownload(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onPlayNext = { onPlayNext(track) },
                    )
                }
            }
        }
    }
}
