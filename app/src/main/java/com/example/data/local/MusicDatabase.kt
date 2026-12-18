package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [TrackEntity::class, PlaylistEntity::class, PlaylistTrackCrossRef::class],
    version = 2,
    exportSchema = false,
)
abstract class MusicDatabase : RoomDatabase() {
    abstract fun musicDao(): MusicDao

    companion object {
        @Volatile
        private var instance: MusicDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tracks ADD COLUMN artworkUrl TEXT")
                db.execSQL("ALTER TABLE tracks ADD COLUMN sourceProvider TEXT NOT NULL DEFAULT 'CURATED'")
                db.execSQL("ALTER TABLE tracks ADD COLUMN isLiveStream INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): MusicDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MusicDatabase::class.java,
                    "pulsewave_music.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}

object SeedCatalog {
    fun initialTracks(): List<TrackEntity> {
        val now = System.currentTimeMillis()
        return listOf(
            TrackEntity(
                id = "track_01",
                title = "Prismatic Drift",
                artist = "SoundHelix Studio",
                album = "Obsidian Sessions",
                genre = "Synthwave",
                durationMs = 372_000L,
                streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
                artworkKey = "midnight_synth",
                isFavorite = true,
                addedAt = now - 1_000L,
            ),
            TrackEntity(
                id = "track_02",
                title = "Northern Veil",
                artist = "SoundHelix Studio",
                album = "Aurora Echoes",
                genre = "Ambient",
                durationMs = 425_000L,
                streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
                artworkKey = "aurora_chill",
                isFavorite = true,
                addedAt = now - 2_000L,
            ),
            TrackEntity(
                id = "track_03",
                title = "Golden Horizon",
                artist = "SoundHelix Studio",
                album = "Velvet Skies",
                genre = "Lo-Fi",
                durationMs = 344_000L,
                streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3",
                artworkKey = "sunset_lofi",
                addedAt = now - 3_000L,
            ),
            TrackEntity(
                id = "track_04",
                title = "Chrome Pulse",
                artist = "SoundHelix Studio",
                album = "Sub Bass Lab",
                genre = "Electronic",
                durationMs = 302_000L,
                streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3",
                artworkKey = "deep_bass",
                isFavorite = true,
                addedAt = now - 4_000L,
            ),
            TrackEntity(
                id = "track_05",
                title = "Neon Skyline",
                artist = "SoundHelix Studio",
                album = "Obsidian Sessions",
                genre = "Synthwave",
                durationMs = 353_000L,
                streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-5.mp3",
                artworkKey = "midnight_synth",
                addedAt = now - 5_000L,
            ),
            TrackEntity(
                id = "track_06",
                title = "Glacier Mirror",
                artist = "SoundHelix Studio",
                album = "Aurora Echoes",
                genre = "Chill",
                durationMs = 279_000L,
                streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-6.mp3",
                artworkKey = "aurora_chill",
                addedAt = now - 6_000L,
            ),
            TrackEntity(
                id = "track_07",
                title = "Dusk Overlook",
                artist = "SoundHelix Studio",
                album = "Velvet Skies",
                genre = "Lo-Fi",
                durationMs = 420_000L,
                streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-7.mp3",
                artworkKey = "sunset_lofi",
                addedAt = now - 7_000L,
            ),
            TrackEntity(
                id = "track_08",
                title = "Kinetic Surge",
                artist = "SoundHelix Studio",
                album = "Sub Bass Lab",
                genre = "Electronic",
                durationMs = 325_000L,
                streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-8.mp3",
                artworkKey = "deep_bass",
                addedAt = now - 8_000L,
            ),
            TrackEntity(
                id = "track_09",
                title = "Starlight Vector",
                artist = "SoundHelix Studio",
                album = "Night Transit",
                genre = "Focus",
                durationMs = 389_000L,
                streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-9.mp3",
                artworkKey = "midnight_synth",
                addedAt = now - 9_000L,
            ),
            TrackEntity(
                id = "track_10",
                title = "Mist & Timber",
                artist = "SoundHelix Studio",
                album = "Aurora Echoes",
                genre = "Ambient",
                durationMs = 527_000L,
                streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-10.mp3",
                artworkKey = "aurora_chill",
                addedAt = now - 10_000L,
            ),
            TrackEntity(
                id = "track_11",
                title = "Warm Static",
                artist = "SoundHelix Studio",
                album = "Velvet Skies",
                genre = "Chill",
                durationMs = 445_000L,
                streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-11.mp3",
                artworkKey = "sunset_lofi",
                addedAt = now - 11_000L,
            ),
            TrackEntity(
                id = "track_12",
                title = "Liquid Voltage",
                artist = "SoundHelix Studio",
                album = "Sub Bass Lab",
                genre = "Focus",
                durationMs = 398_000L,
                streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-12.mp3",
                artworkKey = "deep_bass",
                addedAt = now - 12_000L,
            ),
        )
    }

    fun initialPlaylists(): Pair<List<PlaylistEntity>, List<PlaylistTrackCrossRef>> {
        val now = System.currentTimeMillis()
        val playlists = listOf(
            PlaylistEntity(
                id = "pl_late_night",
                name = "Late Night Drives",
                description = "Glowing synths and deep nocturnal beats.",
                moodTag = "Synthwave",
                coverKey = "midnight_synth",
                createdAt = now - 1_000L,
            ),
            PlaylistEntity(
                id = "pl_focus_flow",
                name = "Focus Flow",
                description = "Calm ambient textures for deep creative sessions.",
                moodTag = "Focus",
                coverKey = "aurora_chill",
                createdAt = now - 2_000L,
            ),
            PlaylistEntity(
                id = "pl_neon_energy",
                name = "Neon Energy",
                description = "High-contrast electronic rhythms that keep you moving.",
                moodTag = "Electronic",
                coverKey = "deep_bass",
                createdAt = now - 3_000L,
            ),
        )
        val crossRefs = listOf(
            PlaylistTrackCrossRef("pl_late_night", "track_01", 0),
            PlaylistTrackCrossRef("pl_late_night", "track_05", 1),
            PlaylistTrackCrossRef("pl_late_night", "track_03", 2),
            PlaylistTrackCrossRef("pl_late_night", "track_07", 3),
            PlaylistTrackCrossRef("pl_focus_flow", "track_02", 0),
            PlaylistTrackCrossRef("pl_focus_flow", "track_06", 1),
            PlaylistTrackCrossRef("pl_focus_flow", "track_09", 2),
            PlaylistTrackCrossRef("pl_focus_flow", "track_10", 3),
            PlaylistTrackCrossRef("pl_neon_energy", "track_04", 0),
            PlaylistTrackCrossRef("pl_neon_energy", "track_08", 1),
            PlaylistTrackCrossRef("pl_neon_energy", "track_12", 2),
        )
        return playlists to crossRefs
    }
}
