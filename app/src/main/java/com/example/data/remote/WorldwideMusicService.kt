package com.example.data.remote

import com.example.data.local.DownloadStatus
import com.example.data.local.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class WorldLanguagePreset(
    val id: String,
    val label: String,
    val songQuery: String,
    val radioLanguage: String,
    val itunesCountry: String,
    val subtitle: String,
)

val WorldLanguagePresets: List<WorldLanguagePreset> = listOf(
    WorldLanguagePreset("global", "Global", "top hits 2025", "english", "US", "Worldwide trending"),
    WorldLanguagePreset("hindi", "Hindi", "hindi bollywood hits", "hindi", "IN", "Bollywood & Indie"),
    WorldLanguagePreset("bangla", "Bangla", "bangla song bengali", "bengali", "BD", "Dhaka & Kolkata"),
    WorldLanguagePreset("english", "English", "english pop hits", "english", "US", "Pop, Rock & Chill"),
    WorldLanguagePreset("punjabi", "Punjabi", "punjabi hits", "punjabi", "IN", "Bhangra & Pop"),
    WorldLanguagePreset("urdu", "Urdu", "urdu song coke studio", "urdu", "PK", "Ghazal & Fusion"),
    WorldLanguagePreset("tamil", "Tamil", "tamil hits", "tamil", "IN", "Kollywood Beats"),
    WorldLanguagePreset("arabic", "Arabic", "arabic music hits", "arabic", "AE", "Classic & Modern"),
    WorldLanguagePreset("spanish", "Spanish", "latin pop spanish", "spanish", "ES", "Latin & Reggaeton"),
    WorldLanguagePreset("korean", "K-Pop", "kpop korean hits", "korean", "KR", "Seoul Pop & R&B"),
    WorldLanguagePreset("japanese", "J-Pop", "jpop anime music", "japanese", "JP", "Tokyo & Soundtracks"),
    WorldLanguagePreset("french", "French", "french pop chanson", "french", "FR", "Chanson & Electro"),
)

class WorldwideMusicService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val fallbackArtworkKeys = listOf("midnight_synth", "aurora_chill", "sunset_lofi", "deep_bass")

    suspend fun searchItunesSongs(
        query: String,
        country: String = "US",
        limit: Int = 20,
    ): Result<List<TrackEntity>> = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = "https://itunes.apple.com/search?term=$encoded&media=music&entity=song&country=$country&limit=$limit"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "PulseWave-Android/1.0")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("Catalog request failed (${response.code})")
                val body = response.body?.string() ?: error("Empty catalog response")
                val results = JSONObject(body).optJSONArray("results") ?: JSONArray()
                buildList {
                    for (i in 0 until results.length()) {
                        val obj = results.optJSONObject(i) ?: continue
                        val previewUrl = obj.optString("previewUrl").takeIf { it.startsWith("https://") } ?: continue
                        val trackId = obj.optLong("trackId", 0L)
                        if (trackId == 0L) continue
                        val title = obj.optString("trackName").ifBlank { continue }
                        val artist = obj.optString("artistName").ifBlank { "Unknown Artist" }
                        val album = obj.optString("collectionName").ifBlank { "Single" }
                        val genre = obj.optString("primaryGenreName").ifBlank { "World" }
                        val art100 = obj.optString("artworkUrl100")
                        val artHiRes = if (art100.isNotBlank()) {
                            art100.replace("100x100bb", "512x512bb")
                        } else null
                        val durationMs = 30_000L // iTunes Search API returns 30-second previews
                        add(
                            TrackEntity(
                                id = "itunes_$trackId",
                                title = title,
                                artist = artist,
                                album = album,
                                genre = genre,
                                durationMs = durationMs,
                                streamUrl = previewUrl,
                                artworkKey = fallbackArtworkKeys[i % fallbackArtworkKeys.size],
                                artworkUrl = artHiRes,
                                sourceProvider = "ITUNES",
                                isLiveStream = false,
                                downloadStatus = DownloadStatus.NONE.name,
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun searchAudiusTracks(
        query: String,
        limit: Int = 18,
    ): Result<List<TrackEntity>> = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = "https://api.audius.co/v1/tracks/search?query=$encoded&limit=$limit&app_name=PulseWave"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "PulseWave-Android/1.0")
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("Audius request failed (${response.code})")
                val body = response.body?.string() ?: error("Empty Audius response")
                val data = JSONObject(body).optJSONArray("data") ?: JSONArray()
                buildList {
                    for (i in 0 until data.length()) {
                        val obj = data.optJSONObject(i) ?: continue
                        val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                        val title = obj.optString("title").takeIf { it.isNotBlank() } ?: continue
                        val user = obj.optJSONObject("user")
                        val artist = user?.optString("name")?.takeIf { it.isNotBlank() } ?: "Independent Artist"
                        val genre = obj.optString("genre").takeIf { it.isNotBlank() } ?: "Global"
                        val durationSec = obj.optLong("duration", 180L).coerceAtLeast(10L)
                        val artworkObj = obj.optJSONObject("artwork")
                        val artUrl = artworkObj?.optString("480x480")
                            ?.takeIf { it.startsWith("https://") }
                            ?: artworkObj?.optString("150x150")?.takeIf { it.startsWith("https://") }
                        val streamUrl = "https://api.audius.co/v1/tracks/$id/stream?app_name=PulseWave"
                        add(
                            TrackEntity(
                                id = "audius_$id",
                                title = title,
                                artist = artist,
                                album = "Audius Global",
                                genre = genre,
                                durationMs = durationSec * 1000L,
                                streamUrl = streamUrl,
                                artworkKey = fallbackArtworkKeys[i % fallbackArtworkKeys.size],
                                artworkUrl = artUrl,
                                sourceProvider = "AUDIUS",
                                isLiveStream = false,
                                downloadStatus = DownloadStatus.NONE.name,
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun searchRadioStations(
        query: String? = null,
        language: String? = null,
        limit: Int = 20,
    ): Result<List<TrackEntity>> = withContext(Dispatchers.IO) {
        runCatching {
            val params = mutableListOf(
                "limit=$limit",
                "hidebroken=true",
                "order=votes",
                "reverse=true",
            )
            if (!language.isNullOrBlank()) {
                params += "language=${URLEncoder.encode(language.trim().lowercase(), "UTF-8")}"
            }
            if (!query.isNullOrBlank()) {
                params += "name=${URLEncoder.encode(query.trim(), "UTF-8")}"
            }
            val url = "https://de1.api.radio-browser.info/json/stations/search?${params.joinToString("&")}"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "PulseWave-Android/1.0")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("Radio directory failed (${response.code})")
                val body = response.body?.string() ?: error("Empty radio response")
                val arr = JSONArray(body)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val streamUrl = obj.optString("url_resolved")
                            .ifBlank { obj.optString("url") }
                            .takeIf { it.startsWith("https://") } ?: continue
                        val uuid = obj.optString("stationuuid").ifBlank { continue }
                        val name = obj.optString("name").trim().ifBlank { continue }
                        val country = obj.optString("country").trim().ifBlank { "Worldwide" }
                        val lang = obj.optString("language").trim().replaceFirstChar { it.uppercase() }
                        val favicon = obj.optString("favicon").takeIf { it.startsWith("https://") }
                        val bitrate = obj.optInt("bitrate", 0)
                        val albumLabel = buildString {
                            append(country)
                            if (bitrate > 0) append(" · ${bitrate} kbps")
                        }
                        add(
                            TrackEntity(
                                id = "radio_$uuid",
                                title = name,
                                artist = if (lang.isNotBlank()) "$lang Live Radio" else "Live Global Radio",
                                album = albumLabel,
                                genre = lang.ifBlank { "Radio" },
                                durationMs = 0L,
                                streamUrl = streamUrl,
                                artworkKey = fallbackArtworkKeys[i % fallbackArtworkKeys.size],
                                artworkUrl = favicon,
                                sourceProvider = "RADIO",
                                isLiveStream = true,
                                downloadStatus = DownloadStatus.NONE.name,
                            )
                        )
                    }
                }
            }
        }
    }
}
