package com.example.data.repository

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.DownloadStatus
import com.example.data.local.MusicDao
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackCrossRef
import com.example.data.local.PlaylistWithTracks
import com.example.data.local.SeedCatalog
import com.example.data.local.ThemePreferencesStore
import com.example.data.local.TrackEntity
import com.example.ui.theme.AmbientMotionStyle
import com.example.ui.theme.ThemePreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class OrderedPlaylist(
    val playlist: PlaylistEntity,
    val tracks: List<TrackEntity>,
) {
    val totalDurationMs: Long get() = tracks.sumOf { it.durationMs }
    val offlineCount: Int get() = tracks.count { it.isAvailableOffline }
}

class MusicRepository(
    private val context: Context,
    private val dao: MusicDao,
    private val prefsStore: ThemePreferencesStore,
) {
    val allTracks: Flow<List<TrackEntity>> = dao.observeAllTracks()
    val favorites: Flow<List<TrackEntity>> = dao.observeFavorites()
    val offlineTracks: Flow<List<TrackEntity>> = dao.observeOfflineTracks()
    val themePreferences: Flow<ThemePreferences> = prefsStore.preferencesFlow

    val orderedPlaylists: Flow<List<OrderedPlaylist>> = combine(
        dao.observePlaylistsWithTracks(),
        dao.observeAllCrossRefs(),
    ) { playlistsWithTracks, crossRefs ->
        val orderMap = crossRefs.groupBy { it.playlistId }
            .mapValues { (_, list) -> list.associateBy({ it.trackId }, { it.position }) }
        playlistsWithTracks.map { item: PlaylistWithTracks ->
            val positions = orderMap[item.playlist.id].orEmpty()
            val sorted = item.tracks.sortedBy { positions[it.id] ?: Int.MAX_VALUE }
            OrderedPlaylist(item.playlist, sorted)
        }
    }

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (dao.getTrackCount() == 0) {
            dao.insertTracks(SeedCatalog.initialTracks())
            val (playlists, refs) = SeedCatalog.initialPlaylists()
            playlists.forEach { dao.insertPlaylist(it) }
            refs.forEach { dao.addTrackToPlaylist(it) }
        }
        // Reset any downloads interrupted when the process was previously closed.
        dao.getStuckDownloads().forEach { stuck ->
            val fileExists = stuck.localFilePath?.let { File(it).exists() } == true
            if (fileExists) {
                val size = File(stuck.localFilePath!!).length()
                dao.updateDownloadState(stuck.id, DownloadStatus.DOWNLOADED.name, 100, stuck.localFilePath, size)
            } else {
                dao.updateDownloadState(stuck.id, DownloadStatus.NONE.name, 0, null, 0L)
            }
        }
    }

    suspend fun ensureTrackSaved(track: TrackEntity) = withContext(Dispatchers.IO) {
        if (dao.getTrackById(track.id) == null) {
            dao.upsertTrack(track.copy(addedAt = System.currentTimeMillis()))
        }
    }

    suspend fun toggleFavorite(track: TrackEntity) = withContext(Dispatchers.IO) {
        val existing = dao.getTrackById(track.id)
        if (existing == null) {
            dao.upsertTrack(track.copy(isFavorite = true, addedAt = System.currentTimeMillis()))
        } else {
            dao.setFavorite(track.id, !existing.isFavorite)
        }
    }

    suspend fun recordPlay(trackId: String) = withContext(Dispatchers.IO) {
        dao.incrementPlayCount(trackId)
    }

    suspend fun updateDownloadState(
        trackId: String,
        status: DownloadStatus,
        progress: Int,
        filePath: String?,
        fileSizeBytes: Long,
    ) = withContext(Dispatchers.IO) {
        dao.updateDownloadState(trackId, status.name, progress, filePath, fileSizeBytes)
    }

    suspend fun createPlaylist(name: String, description: String, moodTag: String, coverKey: String): PlaylistEntity =
        withContext(Dispatchers.IO) {
            val playlist = PlaylistEntity(
                id = "pl_${UUID.randomUUID().toString().take(8)}",
                name = name.trim(),
                description = description.trim(),
                moodTag = moodTag.trim().ifBlank { "Mix" },
                coverKey = coverKey,
            )
            dao.insertPlaylist(playlist)
            playlist
        }

    suspend fun updatePlaylist(playlistId: String, name: String, description: String, moodTag: String) =
        withContext(Dispatchers.IO) {
            dao.updatePlaylist(playlistId, name.trim(), description.trim(), moodTag.trim().ifBlank { "Mix" })
        }

    suspend fun deletePlaylist(playlistId: String) = withContext(Dispatchers.IO) {
        dao.deletePlaylistById(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: String, track: TrackEntity) = withContext(Dispatchers.IO) {
        ensureTrackSaved(track)
        val nextPos = dao.getMaxPositionInPlaylist(playlistId) + 1
        dao.addTrackToPlaylist(PlaylistTrackCrossRef(playlistId, track.id, nextPos))
    }

    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String) = withContext(Dispatchers.IO) {
        dao.removeTrackFromPlaylist(playlistId, trackId)
    }

    suspend fun moveTrackInPlaylist(playlistId: String, currentOrder: List<TrackEntity>, fromIndex: Int, toIndex: Int) =
        withContext(Dispatchers.IO) {
            if (fromIndex !in currentOrder.indices || toIndex !in currentOrder.indices || fromIndex == toIndex) return@withContext
            val mutable = currentOrder.toMutableList()
            val moved = mutable.removeAt(fromIndex)
            mutable.add(toIndex, moved)
            mutable.forEachIndexed { idx, track ->
                dao.updateTrackPosition(playlistId, track.id, idx)
            }
        }

    suspend fun importLocalAudio(uri: Uri): Result<TrackEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            var displayName = "Imported Track"
            var fileSize = 0L
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx)?.substringBeforeLast('.') ?: displayName
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) fileSize = cursor.getLong(sizeIdx)
                }
            }

            // Copy into app-private offline storage so playback always works offline without broad permissions.
            val importDir = File(context.filesDir, "imports").apply { mkdirs() }
            val ext = resolver.getType(uri)?.substringAfter('/')?.takeIf { it.length in 2..5 } ?: "mp3"
            val id = "local_${UUID.randomUUID().toString().take(8)}"
            val targetFile = File(importDir, "$id.$ext")
            resolver.openInputStream(uri)?.use { input ->
                targetFile.outputStream().use { output -> input.copyTo(output) }
            } ?: error("Unable to open selected audio file.")

            val retriever = MediaMetadataRetriever()
            var title = displayName
            var artist = "Local Library"
            var album = "Device Import"
            var durationMs = 0L
            runCatching {
                retriever.setDataSource(targetFile.absolutePath)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }?.let { title = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }?.let { artist = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }?.let { album = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let { durationMs = it }
            }
            runCatching { retriever.release() }

            val artworkKeys = listOf("midnight_synth", "aurora_chill", "sunset_lofi", "deep_bass")
            val track = TrackEntity(
                id = id,
                title = title,
                artist = artist,
                album = album,
                genre = "Local",
                durationMs = if (durationMs > 0L) durationMs else 180_000L,
                streamUrl = "",
                artworkKey = artworkKeys[id.hashCode().let { if (it < 0) -it else it } % artworkKeys.size],
                isFavorite = false,
                isLocalImport = true,
                localFilePath = targetFile.absolutePath,
                downloadStatus = DownloadStatus.DOWNLOADED.name,
                downloadProgress = 100,
                fileSizeBytes = if (fileSize > 0L) fileSize else targetFile.length(),
            )
            dao.upsertTrack(track)
            track
        }
    }

    suspend fun removeDownloadedCopy(track: TrackEntity) = withContext(Dispatchers.IO) {
        track.localFilePath?.let { path ->
            runCatching { File(path).delete() }
        }
        if (track.isLocalImport) {
            dao.deleteTrackById(track.id)
        } else {
            dao.updateDownloadState(track.id, DownloadStatus.NONE.name, 0, null, 0L)
        }
    }

    suspend fun clearAllDownloads(tracks: List<TrackEntity>) = withContext(Dispatchers.IO) {
        tracks.filter { !it.isLocalImport && it.status == DownloadStatus.DOWNLOADED }.forEach { track ->
            track.localFilePath?.let { path -> runCatching { File(path).delete() } }
            dao.updateDownloadState(track.id, DownloadStatus.NONE.name, 0, null, 0L)
        }
    }

    // Theme & mode preferences
    suspend fun selectThemePreset(presetId: String) = prefsStore.setPreset(presetId)
    suspend fun setCustomPrimary(argb: Long?) = prefsStore.setCustomPrimary(argb)
    suspend fun setCustomSecondary(argb: Long?) = prefsStore.setCustomSecondary(argb)
    suspend fun setMotionStyle(style: AmbientMotionStyle) = prefsStore.setMotionStyle(style)
    suspend fun setBackgroundPhotoUri(uri: String?) = prefsStore.setBackgroundPhotoUri(uri)
    suspend fun setBackdropDimming(dimming: Float) = prefsStore.setBackdropDimming(dimming)
    suspend fun setOfflineOnlyMode(enabled: Boolean) = prefsStore.setOfflineOnlyMode(enabled)
}
