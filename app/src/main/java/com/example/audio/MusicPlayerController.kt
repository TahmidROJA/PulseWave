package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.PowerManager
import com.example.data.local.TrackEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

enum class RepeatMode { OFF, ALL, ONE }

data class PlayerState(
    val currentTrack: TrackEntity? = null,
    val queue: List<TrackEntity> = emptyList(),
    val queueIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isPlayingOfflineSource: Boolean = false,
    val isLiveStream: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val errorMessage: String? = null,
) {
    val progressFraction: Float
        get() = if (!isLiveStream && durationMs > 0L) {
            (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

class MusicPlayerController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onTrackStarted: (String) -> Unit,
    private val onErrorMessage: (String) -> Unit,
) {
    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var tickerJob: Job? = null
    private var prepareToken = 0

    fun syncTrackMetadata(allTracks: List<TrackEntity>) {
        if (allTracks.isEmpty()) return
        val map = allTracks.associateBy { it.id }
        _state.update { current ->
            val updatedCurrent = current.currentTrack?.let { map[it.id] ?: it }
            val updatedQueue = current.queue.map { map[it.id] ?: it }
            current.copy(currentTrack = updatedCurrent, queue = updatedQueue)
        }
    }

    fun playTrack(
        track: TrackEntity,
        newQueue: List<TrackEntity>,
        offlineOnlyMode: Boolean = false,
    ) {
        val queueToUse = if (newQueue.isNotEmpty()) newQueue else listOf(track)
        val idx = queueToUse.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        startTrackInternal(track, queueToUse, idx, offlineOnlyMode)
    }

    fun addToQueueNext(track: TrackEntity) {
        _state.update { current ->
            if (current.currentTrack == null) return@update current
            val mutable = current.queue.toMutableList()
            val insertAt = (current.queueIndex + 1).coerceIn(0, mutable.size)
            mutable.removeAll { it.id == track.id && mutable.indexOf(it) != current.queueIndex }
            val safeInsert = insertAt.coerceIn(0, mutable.size)
            mutable.add(safeInsert, track)
            current.copy(queue = mutable)
        }
    }

    private fun startTrackInternal(
        track: TrackEntity,
        queue: List<TrackEntity>,
        queueIndex: Int,
        offlineOnlyMode: Boolean,
    ) {
        val localFile = track.localFilePath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
        val useOffline = localFile != null

        if (!useOffline && offlineOnlyMode) {
            val msg = "Offline Only mode is active. Download \"${track.title}\" first."
            _state.update { it.copy(errorMessage = msg, isBuffering = false, isPlaying = false) }
            onErrorMessage(msg)
            return
        }

        if (!useOffline && track.streamUrl.isBlank()) {
            val msg = "Audio file is no longer available on device."
            _state.update { it.copy(errorMessage = msg, isBuffering = false, isPlaying = false) }
            onErrorMessage(msg)
            return
        }

        val myToken = ++prepareToken
        releasePlayer()

        _state.update {
            it.copy(
                currentTrack = track,
                queue = queue,
                queueIndex = queueIndex,
                isPlaying = false,
                isBuffering = true,
                isPlayingOfflineSource = useOffline,
                isLiveStream = track.isLiveStream,
                positionMs = 0L,
                durationMs = if (track.isLiveStream) 0L else track.durationMs,
                errorMessage = null,
            )
        }

        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                runCatching { setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK) }
                if (useOffline && localFile != null) {
                    setDataSource(localFile.absolutePath)
                } else {
                    setDataSource(track.streamUrl)
                }
                setOnPreparedListener { mp ->
                    if (myToken != prepareToken) return@setOnPreparedListener
                    val dur = if (track.isLiveStream) 0L else mp.duration.toLong().takeIf { it > 0L } ?: track.durationMs
                    mp.start()
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            isPlaying = true,
                            durationMs = dur,
                            positionMs = 0L,
                            errorMessage = null,
                        )
                    }
                    onTrackStarted(track.id)
                    startTicker()
                }
                setOnCompletionListener {
                    if (myToken != prepareToken) return@setOnCompletionListener
                    handleTrackCompleted(offlineOnlyMode)
                }
                setOnInfoListener { _, what, _ ->
                    if (myToken != prepareToken) return@setOnInfoListener false
                    when (what) {
                        MediaPlayer.MEDIA_INFO_BUFFERING_START ->
                            _state.update { it.copy(isBuffering = true) }
                        MediaPlayer.MEDIA_INFO_BUFFERING_END ->
                            _state.update { it.copy(isBuffering = false) }
                    }
                    false
                }
                setOnErrorListener { _, _, _ ->
                    if (myToken != prepareToken) return@setOnErrorListener true
                    stopTicker()
                    val msg = if (useOffline) {
                        "Unable to play offline copy of \"${track.title}\"."
                    } else {
                        "Couldn't stream \"${track.title}\". Check internet or play an offline track."
                    }
                    _state.update {
                        it.copy(isBuffering = false, isPlaying = false, errorMessage = msg)
                    }
                    onErrorMessage(msg)
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (e: Exception) {
            val msg = "Playback error: ${e.localizedMessage ?: "Unable to open audio"}"
            _state.update { it.copy(isBuffering = false, isPlaying = false, errorMessage = msg) }
            onErrorMessage(msg)
        }
    }

    fun togglePlayPause(offlineOnlyMode: Boolean = false) {
        val current = _state.value
        val mp = mediaPlayer
        if (mp != null && !current.isBuffering) {
            runCatching {
                if (mp.isPlaying) {
                    mp.pause()
                    stopTicker()
                    _state.update { it.copy(isPlaying = false) }
                } else {
                    mp.start()
                    _state.update { it.copy(isPlaying = true, errorMessage = null) }
                    startTicker()
                }
            }.onFailure {
                current.currentTrack?.let { track ->
                    playTrack(track, current.queue, offlineOnlyMode)
                }
            }
        } else if (current.currentTrack != null && !current.isBuffering) {
            playTrack(current.currentTrack, current.queue, offlineOnlyMode)
        }
    }

    fun seekTo(positionMs: Long) {
        if (_state.value.isLiveStream) return
        val mp = mediaPlayer ?: return
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L))
        runCatching {
            mp.seekTo(clamped.toInt())
            _state.update { it.copy(positionMs = clamped) }
        }
    }

    fun skipNext(offlineOnlyMode: Boolean = false) {
        val current = _state.value
        val queue = current.queue
        if (queue.isEmpty()) return
        val candidates = if (offlineOnlyMode) queue.filter { it.isAvailableOffline } else queue
        if (candidates.isEmpty()) {
            onErrorMessage("No offline songs in queue.")
            return
        }
        val nextTrack = if (current.shuffleEnabled && candidates.size > 1) {
            candidates.filter { it.id != current.currentTrack?.id }.random()
        } else {
            val currentIdx = candidates.indexOfFirst { it.id == current.currentTrack?.id }
            val nextIdx = if (currentIdx < 0) 0 else (currentIdx + 1) % candidates.size
            candidates[nextIdx]
        }
        val idxInQueue = queue.indexOfFirst { it.id == nextTrack.id }.coerceAtLeast(0)
        startTrackInternal(nextTrack, queue, idxInQueue, offlineOnlyMode)
    }

    fun skipPrevious(offlineOnlyMode: Boolean = false) {
        val current = _state.value
        if (current.positionMs > 3500L) {
            seekTo(0L)
            return
        }
        val queue = current.queue
        if (queue.isEmpty()) return
        val candidates = if (offlineOnlyMode) queue.filter { it.isAvailableOffline } else queue
        if (candidates.isEmpty()) return
        val currentIdx = candidates.indexOfFirst { it.id == current.currentTrack?.id }
        val prevIdx = if (currentIdx <= 0) candidates.lastIndex else currentIdx - 1
        val prevTrack = candidates[prevIdx]
        val idxInQueue = queue.indexOfFirst { it.id == prevTrack.id }.coerceAtLeast(0)
        startTrackInternal(prevTrack, queue, idxInQueue, offlineOnlyMode)
    }

    fun toggleShuffle() {
        _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _state.update {
            val next = when (it.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            it.copy(repeatMode = next)
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun handleTrackCompleted(offlineOnlyMode: Boolean) {
        val current = _state.value
        val queue = current.queue
        when (current.repeatMode) {
            RepeatMode.ONE -> {
                current.currentTrack?.let {
                    startTrackInternal(it, queue, current.queueIndex.coerceAtLeast(0), offlineOnlyMode)
                }
            }
            RepeatMode.ALL -> skipNext(offlineOnlyMode)
            RepeatMode.OFF -> {
                val hasNext = current.shuffleEnabled && queue.size > 1 ||
                    current.queueIndex in 0 until queue.lastIndex
                if (hasNext) {
                    skipNext(offlineOnlyMode)
                } else {
                    stopTicker()
                    _state.update { it.copy(isPlaying = false, positionMs = it.durationMs) }
                }
            }
        }
    }

    private fun startTicker() {
        stopTicker()
        tickerJob = scope.launch {
            while (true) {
                val mp = mediaPlayer
                if (mp != null && runCatching { mp.isPlaying }.getOrDefault(false)) {
                    val isLive = _state.value.isLiveStream
                    val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
                    val dur = if (isLive) 0L else runCatching { mp.duration.toLong() }.getOrDefault(_state.value.durationMs)
                    _state.update {
                        it.copy(
                            positionMs = pos,
                            durationMs = if (!isLive && dur > 0L) dur else it.durationMs,
                        )
                    }
                }
                delay(250L)
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun releasePlayer() {
        stopTicker()
        mediaPlayer?.let { mp ->
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
        mediaPlayer = null
    }

    fun release() {
        releasePlayer()
    }
}
