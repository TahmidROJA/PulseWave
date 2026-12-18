package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation

enum class DownloadStatus {
    NONE,
    DOWNLOADING,
    DOWNLOADED,
    FAILED,
}

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val durationMs: Long,
    val streamUrl: String,
    val artworkKey: String,
    val artworkUrl: String? = null,
    val sourceProvider: String = "CURATED",
    val isLiveStream: Boolean = false,
    val isFavorite: Boolean = false,
    val isLocalImport: Boolean = false,
    val localFilePath: String? = null,
    val downloadStatus: String = DownloadStatus.NONE.name,
    val downloadProgress: Int = 0,
    val fileSizeBytes: Long = 0L,
    val playCount: Int = 0,
    val addedAt: Long = System.currentTimeMillis(),
) {
    val status: DownloadStatus
        get() = runCatching { DownloadStatus.valueOf(downloadStatus) }.getOrDefault(DownloadStatus.NONE)

    val isAvailableOffline: Boolean
        get() = !isLiveStream && (isLocalImport || (status == DownloadStatus.DOWNLOADED && !localFilePath.isNullOrBlank()))

    val isItunesPreview: Boolean
        get() = sourceProvider == "ITUNES"

    val isFullOnlineTrack: Boolean
        get() = sourceProvider == "AUDIUS" || sourceProvider == "CURATED"
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val moodTag: String,
    val coverKey: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "playlist_track_cross_ref",
    primaryKeys = ["playlistId", "trackId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = TrackEntity::class,
            parentColumns = ["id"],
            childColumns = ["trackId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("trackId"), Index("playlistId")],
)
data class PlaylistTrackCrossRef(
    val playlistId: String,
    val trackId: String,
    val position: Int = 0,
    val addedAt: Long = System.currentTimeMillis(),
)

data class PlaylistWithTracks(
    @Embedded val playlist: PlaylistEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = PlaylistTrackCrossRef::class,
            parentColumn = "playlistId",
            entityColumn = "trackId",
        ),
    )
    val tracks: List<TrackEntity>,
)
