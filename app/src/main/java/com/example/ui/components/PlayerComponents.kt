package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.PlayerState
import com.example.audio.RepeatMode as PlayerRepeatMode
import com.example.audio.formatDuration
import com.example.data.local.DownloadStatus
import com.example.data.local.TrackEntity
import com.example.ui.theme.LocalPulseWavePalette
import com.example.ui.theme.ThemePreferences
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun FloatingMiniPlayer(
    playerState: PlayerState,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = playerState.currentTrack ?: return
    val palette = LocalPulseWavePalette.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .shadow(16.dp, RoundedCornerShape(22.dp), ambientColor = palette.primary.copy(alpha = 0.35f))
            .clip(RoundedCornerShape(22.dp))
            .border(
                1.dp,
                Brush.horizontalGradient(
                    listOf(palette.primary.copy(alpha = 0.5f), palette.secondary.copy(alpha = 0.35f))
                ),
                RoundedCornerShape(22.dp),
            )
            .clickable(onClick = onExpand)
            .testTag("mini_player_bar"),
        color = palette.surfaceElevated.copy(alpha = 0.94f),
        shape = RoundedCornerShape(22.dp),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ArtworkTile(
                    artworkKey = track.artworkKey,
                    artworkUrl = track.artworkUrl,
                    size = 44.dp,
                    cornerRadius = 11.dp,
                    isPlayingOverlay = playerState.isPlaying,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (playerState.isBuffering) "Buffering…" else track.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        SourcePill(
                            isOffline = playerState.isPlayingOfflineSource,
                            isLocal = track.isLocalImport,
                            isLive = playerState.isLiveStream,
                            sourceProvider = track.sourceProvider,
                        )
                    }
                }
                FavoriteHeartButton(
                    isFavorite = track.isFavorite,
                    onClick = { onToggleFavorite(track) },
                )
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.testTag("mini_play_pause_button"),
                ) {
                    if (playerState.isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = palette.primary,
                            strokeWidth = 2.5.dp,
                        )
                    } else {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(
                                if (playerState.isPlaying) R.string.cd_pause else R.string.cd_play
                            ),
                            tint = palette.textPrimary,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier.testTag("mini_next_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.cd_next),
                        tint = palette.textSecondary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            LinearProgressIndicator(
                progress = { playerState.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = palette.primary,
                trackColor = Color.White.copy(alpha = 0.08f),
            )
        }
    }
}

@Composable
fun FullScreenNowPlaying(
    playerState: PlayerState,
    preferences: ThemePreferences,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onToggleDownload: (TrackEntity) -> Unit,
    onAddToPlaylist: (TrackEntity) -> Unit,
    onOpenQueue: () -> Unit,
) {
    val track = playerState.currentTrack ?: return
    val palette = LocalPulseWavePalette.current

    BackHandler(onBack = onCollapse)

    val artScale by animateFloatAsState(
        targetValue = if (playerState.isPlaying) 1f else 0.90f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 260f),
        label = "art_scale",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "player_anim")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "wave_phase",
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
        label = "glow_pulse",
    )

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubValue by remember { mutableStateOf(0f) }
    val displayProgress = if (isScrubbing) scrubValue else playerState.progressFraction

    AnimatedThemeBackdrop(
        preferences = preferences,
        isIntensified = true,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onCollapse,
                    modifier = Modifier.testTag("close_player_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.cd_close_player),
                        tint = palette.textPrimary,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = when {
                            playerState.isLiveStream -> "LIVE GLOBAL RADIO"
                            playerState.isPlayingOfflineSource -> "PLAYING OFFLINE"
                            track.sourceProvider == "ITUNES" -> "30s PREVIEW"
                            else -> "STREAMING LIVE"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = track.album,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = onOpenQueue,
                    modifier = Modifier.testTag("open_queue_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = stringResource(R.string.cd_open_queue),
                        tint = palette.textPrimary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.weight(0.55f))

            // Glowing animated artwork centerpiece
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(278.dp)
                        .scale(if (playerState.isPlaying) glowPulse else 0.92f)
                        .clip(RoundedCornerShape(44.dp))
                        .background(
                            Brush.radialGradient(
                                listOf(palette.primary.copy(alpha = 0.45f), palette.secondary.copy(alpha = 0.16f), Color.Transparent)
                            )
                        )
                )
                ArtworkTile(
                    artworkKey = track.artworkKey,
                    artworkUrl = track.artworkUrl,
                    size = 256.dp,
                    cornerRadius = 32.dp,
                    modifier = Modifier
                        .scale(artScale)
                        .shadow(28.dp, RoundedCornerShape(32.dp), ambientColor = palette.primary),
                )
            }

            Spacer(modifier = Modifier.weight(0.45f))

            // Track info + Favorite
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = track.title,
                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                        label = "title_change",
                    ) { title ->
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineLarge,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        SourcePill(
                            isOffline = playerState.isPlayingOfflineSource,
                            isLocal = track.isLocalImport,
                            isLive = playerState.isLiveStream,
                            sourceProvider = track.sourceProvider,
                        )
                    }
                }
                FavoriteHeartButton(
                    isFavorite = track.isFavorite,
                    onClick = { onToggleFavorite(track) },
                    modifier = Modifier.testTag("player_favorite_button"),
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Expressive animated waveform visualizer
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
            ) {
                val barCount = 34
                val gap = 4.dp.toPx()
                val barW = (size.width - gap * (barCount - 1)) / barCount
                for (i in 0 until barCount) {
                    val norm = i.toFloat() / barCount.toFloat()
                    val energy = if (playerState.isPlaying) {
                        0.22f + 0.72f * abs(sin(wavePhase + i * 0.42f)) * (0.65f + 0.35f * sin(norm * 3.14f))
                    } else {
                        0.16f + 0.14f * abs(sin(i * 0.7f))
                    }
                    val h = (size.height * energy).coerceAtLeast(4.dp.toPx())
                    val color = if (norm <= displayProgress) palette.primary else Color.White.copy(alpha = 0.2f)
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(i * (barW + gap), (size.height - h) / 2f),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Seek slider (hidden for infinite live radio streams)
            if (!playerState.isLiveStream) {
                Slider(
                    value = displayProgress,
                    onValueChange = {
                        isScrubbing = true
                        scrubValue = it
                    },
                    onValueChangeFinished = {
                        isScrubbing = false
                        val targetMs = (scrubValue * playerState.durationMs).toLong()
                        onSeekTo(targetMs)
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = palette.secondary,
                        activeTrackColor = palette.primary,
                        inactiveTrackColor = Color.White.copy(alpha = 0.14f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("player_seek_slider"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val elapsed = if (isScrubbing) (scrubValue * playerState.durationMs).toLong() else playerState.positionMs
                    Text(formatDuration(elapsed), style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    Text(formatDuration(playerState.durationMs), style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                }
            } else {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Continuous live broadcast · ${formatDuration(playerState.positionMs)} elapsed",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.secondary,
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Main transport controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onToggleShuffle, modifier = Modifier.testTag("player_shuffle_button")) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = stringResource(R.string.cd_shuffle),
                        tint = if (playerState.shuffleEnabled) palette.secondary else palette.textMuted,
                        modifier = Modifier.size(24.dp),
                    )
                }
                IconButton(onClick = onSkipPrevious, modifier = Modifier.testTag("player_previous_button")) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = stringResource(R.string.cd_previous),
                        tint = palette.textPrimary,
                        modifier = Modifier.size(36.dp),
                    )
                }
                Surface(
                    onClick = onTogglePlayPause,
                    shape = CircleShape,
                    color = Color.Transparent,
                    modifier = Modifier
                        .size(76.dp)
                        .shadow(20.dp, CircleShape, ambientColor = palette.primary)
                        .background(
                            Brush.linearGradient(listOf(palette.primary, palette.secondary)),
                            CircleShape,
                        )
                        .testTag("player_play_pause_button"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        if (playerState.isBuffering) {
                            CircularProgressIndicator(
                                color = Color(0xFF0A0612),
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(30.dp),
                            )
                        } else {
                            Icon(
                                imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(
                                    if (playerState.isPlaying) R.string.cd_pause else R.string.cd_play
                                ),
                                tint = Color(0xFF0A0612),
                                modifier = Modifier.size(40.dp),
                            )
                        }
                    }
                }
                IconButton(onClick = onSkipNext, modifier = Modifier.testTag("player_next_button")) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.cd_next),
                        tint = palette.textPrimary,
                        modifier = Modifier.size(36.dp),
                    )
                }
                IconButton(onClick = onCycleRepeat, modifier = Modifier.testTag("player_repeat_button")) {
                    Icon(
                        imageVector = if (playerState.repeatMode == PlayerRepeatMode.ONE) {
                            Icons.Rounded.RepeatOne
                        } else {
                            Icons.Rounded.Repeat
                        },
                        contentDescription = stringResource(R.string.cd_repeat),
                        tint = if (playerState.repeatMode != PlayerRepeatMode.OFF) palette.secondary else palette.textMuted,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Secondary action strip: Offline download & Add to playlist
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.surface.copy(alpha = 0.72f),
                modifier = Modifier
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(999.dp)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!track.isLiveStream) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onToggleDownload(track) }
                                .padding(horizontal = 8.dp),
                        ) {
                            DownloadActionIcon(track = track, onClick = { onToggleDownload(track) })
                            Text(
                                text = when {
                                    track.status == DownloadStatus.DOWNLOADING -> "${track.downloadProgress}%"
                                    track.isAvailableOffline -> "Saved Offline"
                                    else -> "Save Offline"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textPrimary,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(22.dp)
                                .background(Color.White.copy(alpha = 0.14f)),
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onAddToPlaylist(track) }
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                            .testTag("player_add_to_playlist_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            contentDescription = stringResource(R.string.cd_add_to_playlist),
                            tint = palette.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Playlist",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueBottomSheet(
    playerState: PlayerState,
    onDismiss: () -> Unit,
    onPlayTrack: (TrackEntity) -> Unit,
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
                .padding(bottom = 24.dp),
        ) {
            Text("Up Next Queue", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "${playerState.queue.size} songs lined up",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
            )
            Spacer(modifier = Modifier.height(14.dp))
            if (playerState.queue.isEmpty()) {
                Text(
                    "Your queue is empty. Tap any song to start listening.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    itemsIndexed(playerState.queue, key = { index, t -> "${t.id}_$index" }) { _, track ->
                        val isCurrent = track.id == playerState.currentTrack?.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isCurrent) palette.primary.copy(alpha = 0.2f) else palette.surface.copy(alpha = 0.5f)
                                )
                                .clickable {
                                    onPlayTrack(track)
                                    onDismiss()
                                }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ArtworkTile(
                                artworkKey = track.artworkKey,
                                artworkUrl = track.artworkUrl,
                                size = 44.dp,
                                cornerRadius = 10.dp,
                                isPlayingOverlay = isCurrent && playerState.isPlaying,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    track.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isCurrent) palette.primary else palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "${track.artist} · ${formatDuration(track.durationMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                )
                            }
                            if (track.isAvailableOffline) {
                                SourcePill(isOffline = true, isLocal = track.isLocalImport)
                            }
                        }
                    }
                }
            }
        }
    }
}
