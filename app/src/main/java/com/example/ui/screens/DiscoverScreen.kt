package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.PlayerState
import com.example.audio.artworkDrawableForKey
import com.example.audio.formatDuration
import com.example.data.local.TrackEntity
import com.example.ui.HomeUiState
import com.example.ui.components.ArtworkTile
import com.example.ui.components.DownloadActionIcon
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FavoriteHeartButton
import com.example.ui.components.SourcePill
import com.example.ui.components.TrackListItem
import com.example.ui.theme.LocalPulseWavePalette
import com.example.ui.theme.StatusSuccess

@Composable
fun DiscoverScreen(
    uiState: HomeUiState,
    playerState: PlayerState,
    bottomPadding: PaddingValues,
    onSearchChange: (String) -> Unit,
    onGenreSelect: (String) -> Unit,
    onToggleOfflineOnly: (Boolean) -> Unit,
    onOpenThemes: () -> Unit,
    onPlayTrack: (TrackEntity, List<TrackEntity>) -> Unit,
    onShuffleAll: (List<TrackEntity>) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onToggleDownload: (TrackEntity) -> Unit,
    onAddToPlaylist: (TrackEntity) -> Unit,
    onPlayNext: (TrackEntity) -> Unit,
) {
    val palette = LocalPulseWavePalette.current
    val tracks = uiState.filteredDiscoverTracks
    val featured = uiState.featuredTrack

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Branded Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(palette.primary, palette.secondary))),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = Color(0xFF0A0612),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineLarge,
                            color = palette.textPrimary,
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (uiState.themePreferences.offlineOnlyMode) {
                            "Offline Only · ${uiState.offlineTracks.size} ready"
                        } else {
                            stringResource(R.string.greeting_subtitle)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (uiState.themePreferences.offlineOnlyMode) StatusSuccess else palette.textSecondary,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(
                        selected = uiState.themePreferences.offlineOnlyMode,
                        onClick = { onToggleOfflineOnly(!uiState.themePreferences.offlineOnlyMode) },
                        label = {
                            Text(
                                text = "Offline",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StatusSuccess.copy(alpha = 0.22f),
                            selectedLabelColor = StatusSuccess,
                            selectedLeadingIconColor = StatusSuccess,
                            containerColor = palette.surface.copy(alpha = 0.65f),
                            labelColor = palette.textSecondary,
                            iconColor = palette.textSecondary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = uiState.themePreferences.offlineOnlyMode,
                            borderColor = Color.White.copy(alpha = 0.1f),
                            selectedBorderColor = StatusSuccess.copy(alpha = 0.5f),
                        ),
                        modifier = Modifier.testTag("offline_mode_chip"),
                    )
                    IconButton(
                        onClick = onOpenThemes,
                        modifier = Modifier.testTag("header_theme_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = "Customize theme",
                            tint = palette.primary,
                        )
                    }
                }
            }
        }

        // Search input
        item {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchChange,
                placeholder = {
                    Text(
                        stringResource(R.string.search_placeholder),
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.textSecondary)
                },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = palette.textSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(999.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = palette.surface.copy(alpha = 0.78f),
                    unfocusedContainerColor = palette.surface.copy(alpha = 0.56f),
                    focusedBorderColor = palette.primary.copy(alpha = 0.7f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.08f),
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("discover_search_input"),
            )
        }

        // Featured Hero Banner
        if (featured != null && uiState.searchQuery.isBlank()) {
            item {
                AnimatedVisibility(visible = true, enter = fadeIn() + slideInVertically { it / 6 }) {
                    FeaturedHeroCard(
                        track = featured,
                        isPlaying = playerState.currentTrack?.id == featured.id && playerState.isPlaying,
                        onPlay = { onPlayTrack(featured, tracks.ifEmpty { uiState.allTracks }) },
                        onToggleFavorite = { onToggleFavorite(featured) },
                        onToggleDownload = { onToggleDownload(featured) },
                    )
                }
            }
        }

        // Mood / Genre Filter Strip
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(uiState.genres, key = { it }) { genre ->
                    val selected = uiState.selectedGenre == genre
                    FilterChip(
                        selected = selected,
                        onClick = { onGenreSelect(genre) },
                        label = { Text(genre) },
                        shape = RoundedCornerShape(999.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.primary,
                            selectedLabelColor = Color(0xFF0A0612),
                            containerColor = palette.surface.copy(alpha = 0.62f),
                            labelColor = palette.textSecondary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = Color.White.copy(alpha = 0.08f),
                            selectedBorderColor = Color.Transparent,
                        ),
                    )
                }
            }
        }

        // Favorites Horizontal Carousel
        if (uiState.favoriteTracks.isNotEmpty() && uiState.searchQuery.isBlank()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = palette.tertiary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.favorites_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(uiState.favoriteTracks, key = { "fav_${it.id}" }) { track ->
                        val isCurrent = playerState.currentTrack?.id == track.id
                        Column(
                            modifier = Modifier
                                .width(136.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(palette.surface.copy(alpha = 0.56f))
                                .border(
                                    1.dp,
                                    if (isCurrent) palette.primary.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.06f),
                                    RoundedCornerShape(18.dp),
                                )
                                .clickable { onPlayTrack(track, uiState.favoriteTracks) }
                                .padding(8.dp),
                        ) {
                            Box {
                                ArtworkTile(
                                    artworkKey = track.artworkKey,
                                    artworkUrl = track.artworkUrl,
                                    size = 120.dp,
                                    cornerRadius = 12.dp,
                                    isPlayingOverlay = isCurrent && playerState.isPlaying,
                                )
                                if (track.isAvailableOffline) {
                                    SourcePill(
                                        isOffline = true,
                                        isLocal = track.isLocalImport,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isCurrent) palette.primary else palette.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = formatDuration(track.durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                            )
                        }
                    }
                }
            }
        }

        // Section title + Shuffle button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (uiState.themePreferences.offlineOnlyMode) {
                        "Available Offline (${tracks.size})"
                    } else {
                        "${stringResource(R.string.discover_streams)} (${tracks.size})"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                )
                if (tracks.isNotEmpty()) {
                    Surface(
                        onClick = { onShuffleAll(tracks) },
                        shape = RoundedCornerShape(999.dp),
                        color = palette.secondary.copy(alpha = 0.16f),
                        modifier = Modifier.testTag("discover_shuffle_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = null,
                                tint = palette.secondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Shuffle",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.secondary,
                            )
                        }
                    }
                }
            }
        }

        // Track list or empty state
        if (tracks.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = if (uiState.themePreferences.offlineOnlyMode) Icons.Rounded.CloudOff else Icons.Rounded.MusicNote,
                    title = if (uiState.themePreferences.offlineOnlyMode) {
                        "No offline matches yet"
                    } else {
                        "No songs found"
                    },
                    body = if (uiState.themePreferences.offlineOnlyMode) {
                        "Disable Offline Only mode or download songs to listen without internet."
                    } else {
                        "Try clearing your search or choosing another mood filter."
                    },
                    actionLabel = if (uiState.themePreferences.offlineOnlyMode) "Show All Streams" else "Reset Filter",
                    onAction = {
                        if (uiState.themePreferences.offlineOnlyMode) onToggleOfflineOnly(false)
                        else {
                            onSearchChange("")
                            onGenreSelect("All")
                        }
                    },
                )
            }
        } else {
            items(tracks, key = { it.id }) { track ->
                TrackListItem(
                    track = track,
                    isCurrent = playerState.currentTrack?.id == track.id,
                    isPlaying = playerState.isPlaying,
                    onClick = { onPlayTrack(track, tracks) },
                    onToggleFavorite = { onToggleFavorite(track) },
                    onToggleDownload = { onToggleDownload(track) },
                    onAddToPlaylist = { onAddToPlaylist(track) },
                    onPlayNext = { onPlayNext(track) },
                )
            }
        }
    }
}

@Composable
private fun FeaturedHeroCard(
    track: TrackEntity,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleDownload: () -> Unit,
) {
    val palette = LocalPulseWavePalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(212.dp)
            .clip(RoundedCornerShape(28.dp))
            .border(
                1.dp,
                Brush.linearGradient(listOf(palette.primary.copy(alpha = 0.65f), palette.secondary.copy(alpha = 0.35f))),
                RoundedCornerShape(28.dp),
            )
            .clickable(onClick = onPlay)
            .testTag("featured_hero_card"),
    ) {
        Image(
            painter = painterResource(artworkDrawableForKey(track.artworkKey)),
            contentDescription = stringResource(R.string.cd_album_art),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.18f),
                            palette.background.copy(alpha = 0.62f),
                            palette.background.copy(alpha = 0.94f),
                        )
                    )
                )
        )
        // Top pill row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.48f),
            ) {
                Text(
                    text = "${stringResource(R.string.featured_label)} · ${track.genre}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.secondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            SourcePill(isOffline = track.isAvailableOffline, isLocal = track.isLocalImport)
        }
        // Bottom content row
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.displaySmall,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${track.artist} · ${formatDuration(track.durationMs)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onPlay,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("hero_play_button"),
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color(0xFF0A0612),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (isPlaying) "Playing" else "Listen Now",
                            color = Color(0xFF0A0612),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.44f),
                    ) {
                        DownloadActionIcon(track = track, onClick = onToggleDownload)
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.44f),
                    ) {
                        FavoriteHeartButton(isFavorite = track.isFavorite, onClick = onToggleFavorite)
                    }
                }
            }
        }
    }
}
