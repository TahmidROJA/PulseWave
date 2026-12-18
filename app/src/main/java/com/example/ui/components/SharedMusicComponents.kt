package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.artworkDrawableForKey
import com.example.audio.formatDuration
import com.example.data.local.DownloadStatus
import com.example.data.local.TrackEntity
import com.example.ui.theme.LocalPulseWavePalette
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun ArtworkTile(
    artworkKey: String,
    size: Dp,
    artworkUrl: String? = null,
    cornerRadius: Dp = 14.dp,
    isPlayingOverlay: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPulseWavePalette.current
    val fallbackPainter = painterResource(artworkDrawableForKey(artworkKey))
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .border(
                width = if (isPlayingOverlay) 1.5.dp else 1.dp,
                brush = Brush.linearGradient(
                    if (isPlayingOverlay) listOf(palette.primary, palette.secondary)
                    else listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.04f))
                ),
                shape = RoundedCornerShape(cornerRadius),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (!artworkUrl.isNullOrBlank()) {
            AsyncImage(
                model = artworkUrl,
                contentDescription = stringResource(R.string.cd_album_art),
                placeholder = fallbackPainter,
                error = fallbackPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Image(
                painter = fallbackPainter,
                contentDescription = stringResource(R.string.cd_album_art),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (isPlayingOverlay) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f)),
                contentAlignment = Alignment.Center,
            ) {
                EqualizerBars(isPlaying = true, barColor = palette.secondary, modifier = Modifier.size(width = 22.dp, height = 18.dp))
            }
        }
    }
}

@Composable
fun EqualizerBars(
    isPlaying: Boolean,
    barColor: Color = LocalPulseWavePalette.current.primary,
    barCount: Int = 4,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "eq_phase",
    )

    Canvas(modifier = modifier) {
        val gap = size.width * 0.14f
        val barWidth = (size.width - gap * (barCount - 1)) / barCount
        for (i in 0 until barCount) {
            val fraction = if (isPlaying) {
                0.28f + 0.68f * abs(sin(phase + i * 1.15f))
            } else {
                0.22f + 0.08f * (i % 2)
            }
            val barH = size.height * fraction
            drawRoundRect(
                color = barColor,
                topLeft = Offset(i * (barWidth + gap), size.height - barH),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

@Composable
fun DownloadActionIcon(
    track: TrackEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPulseWavePalette.current
    IconButton(
        onClick = onClick,
        modifier = modifier.testTag("download_button_${track.id}"),
    ) {
        when {
            track.status == DownloadStatus.DOWNLOADING -> {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(26.dp)) {
                    CircularProgressIndicator(
                        progress = { (track.downloadProgress / 100f).coerceIn(0.05f, 1f) },
                        modifier = Modifier.size(24.dp),
                        color = palette.secondary,
                        trackColor = Color.White.copy(alpha = 0.16f),
                        strokeWidth = 2.5.dp,
                    )
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cancel download",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
            track.isAvailableOffline -> {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = stringResource(R.string.cd_remove_download),
                    tint = StatusSuccess,
                    modifier = Modifier.size(21.dp),
                )
            }
            track.status == DownloadStatus.FAILED -> {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = "Retry download",
                    tint = StatusError,
                    modifier = Modifier.size(21.dp),
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Rounded.DownloadForOffline,
                    contentDescription = stringResource(R.string.cd_download),
                    tint = palette.textSecondary,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
    }
}

@Composable
fun FavoriteHeartButton(
    isFavorite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPulseWavePalette.current
    val scale by animateFloatAsState(
        targetValue = if (isFavorite) 1.15f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 450f),
        label = "fav_scale",
    )
    IconButton(
        onClick = onClick,
        modifier = modifier,
    ) {
        Icon(
            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = stringResource(R.string.cd_favorite),
            tint = if (isFavorite) palette.tertiary else palette.textSecondary,
            modifier = Modifier
                .size(21.dp)
                .scale(scale),
        )
    }
}

@Composable
fun SourcePill(
    isOffline: Boolean,
    isLocal: Boolean = false,
    isLive: Boolean = false,
    sourceProvider: String = "CURATED",
    modifier: Modifier = Modifier,
) {
    val palette = LocalPulseWavePalette.current
    val color = when {
        isLive -> StatusError
        isLocal -> palette.tertiary
        isOffline -> StatusSuccess
        sourceProvider == "AUDIUS" -> palette.primary
        sourceProvider == "ITUNES" -> palette.secondary
        else -> palette.secondary
    }
    val label = when {
        isLive -> "LIVE"
        isLocal -> stringResource(R.string.local_badge)
        isOffline -> stringResource(R.string.offline_badge)
        sourceProvider == "AUDIUS" -> "FULL"
        sourceProvider == "ITUNES" -> "30s"
        else -> stringResource(R.string.streaming_badge)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.18f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = if (isOffline || isLocal) Icons.Rounded.OfflinePin else Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(11.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
fun TrackListItem(
    track: TrackEntity,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleDownload: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onPlayNext: () -> Unit,
    extraMenuAction: (@Composable (dismiss: () -> Unit) -> Unit)? = null,
    leadingTrailingContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPulseWavePalette.current
    var menuExpanded by remember { mutableStateOf(false) }

    val cardBg = if (isCurrent) {
        Brush.horizontalGradient(
            listOf(palette.primary.copy(alpha = 0.24f), palette.surface.copy(alpha = 0.72f))
        )
    } else {
        Brush.horizontalGradient(
            listOf(palette.surface.copy(alpha = 0.56f), palette.surface.copy(alpha = 0.42f))
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .border(
                width = 1.dp,
                color = if (isCurrent) palette.primary.copy(alpha = 0.48f) else Color.White.copy(alpha = 0.06f),
                shape = RoundedCornerShape(18.dp),
            )
            .clickable(onClick = onClick)
            .testTag("track_item_${track.id}"),
        color = Color.Transparent,
        shape = RoundedCornerShape(18.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ArtworkTile(
                artworkKey = track.artworkKey,
                artworkUrl = track.artworkUrl,
                size = 52.dp,
                cornerRadius = 12.dp,
                isPlayingOverlay = isCurrent && isPlaying,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isCurrent) palette.primary else palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val subtitleText = if (track.isLiveStream) {
                        "${track.artist} · ${track.album}"
                    } else {
                        "${track.artist} · ${formatDuration(track.durationMs)}"
                    }
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (track.isLiveStream) {
                        SourcePill(isOffline = false, isLive = true, sourceProvider = track.sourceProvider)
                    } else if (track.isAvailableOffline) {
                        SourcePill(isOffline = true, isLocal = track.isLocalImport)
                    } else if (track.status == DownloadStatus.DOWNLOADING) {
                        Text(
                            text = "${track.downloadProgress}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.secondary,
                        )
                    } else if (track.sourceProvider == "AUDIUS" || track.sourceProvider == "ITUNES") {
                        SourcePill(isOffline = false, sourceProvider = track.sourceProvider)
                    }
                }
            }

            if (leadingTrailingContent != null) {
                leadingTrailingContent()
            } else {
                if (!track.isLiveStream) {
                    DownloadActionIcon(track = track, onClick = onToggleDownload)
                } else {
                    FavoriteHeartButton(isFavorite = track.isFavorite, onClick = onToggleFavorite)
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.cd_more_options),
                            tint = palette.textSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = palette.surfaceElevated,
                    ) {
                        DropdownMenuItem(
                            text = { Text("Play Next", color = palette.textPrimary) },
                            leadingIcon = {
                                Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null, tint = palette.secondary)
                            },
                            onClick = {
                                menuExpanded = false
                                onPlayNext()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Add to Playlist", color = palette.textPrimary) },
                            leadingIcon = {
                                Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null, tint = palette.primary)
                            },
                            onClick = {
                                menuExpanded = false
                                onAddToPlaylist()
                            },
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (track.isFavorite) "Remove Favorite" else "Add to Favorites",
                                    color = palette.textPrimary,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = null,
                                    tint = palette.tertiary,
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onToggleFavorite()
                            },
                        )
                        if (!track.isLiveStream) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        when {
                                            track.isLocalImport -> "Delete Local Import"
                                            track.isAvailableOffline -> "Remove Offline Copy"
                                            track.status == DownloadStatus.DOWNLOADING -> "Cancel Download"
                                            else -> "Download Offline"
                                        },
                                        color = if (track.isAvailableOffline) StatusError else palette.textPrimary,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        if (track.isAvailableOffline) Icons.Rounded.DeleteOutline else Icons.Rounded.DownloadForOffline,
                                        contentDescription = null,
                                        tint = if (track.isAvailableOffline) StatusError else StatusSuccess,
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onToggleDownload()
                                },
                            )
                        }
                        extraMenuAction?.invoke { menuExpanded = false }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPulseWavePalette.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = palette.surface.copy(alpha = 0.62f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(palette.primary.copy(alpha = 0.25f), palette.secondary.copy(alpha = 0.25f))
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(30.dp),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(actionLabel, color = Color(0xFF0A0612), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
