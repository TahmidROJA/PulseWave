package com.example.audio

import android.content.Context
import com.example.data.local.DownloadStatus
import com.example.data.local.TrackEntity
import com.example.data.repository.MusicRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class TrackDownloader(
    private val context: Context,
    private val repository: MusicRepository,
    private val scope: CoroutineScope,
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val activeJobs = ConcurrentHashMap<String, Job>()

    private val downloadDir: File
        get() = File(context.filesDir, "downloads").apply { if (!exists()) mkdirs() }

    fun isDownloading(trackId: String): Boolean = activeJobs[trackId]?.isActive == true

    fun startDownload(
        track: TrackEntity,
        onFinished: (Boolean, String) -> Unit = { _, _ -> },
    ) {
        if (track.isLiveStream) {
            onFinished(false, "Live radio streams can't be downloaded offline.")
            return
        }
        if (track.isLocalImport || track.streamUrl.isBlank()) {
            onFinished(false, "This track is already stored locally.")
            return
        }
        if (isDownloading(track.id)) return

        val ext = if (track.streamUrl.contains(".m4a", ignoreCase = true) || track.sourceProvider == "ITUNES") {
            "m4a"
        } else {
            "mp3"
        }

        val job = scope.launch(Dispatchers.IO) {
            val partFile = File(downloadDir, "${track.id}.$ext.part")
            val finalFile = File(downloadDir, "${track.id}.$ext")
            try {
                repository.ensureTrackSaved(track)
                repository.updateDownloadState(track.id, DownloadStatus.DOWNLOADING, 1, null, 0L)

                val request = Request.Builder()
                    .url(track.streamUrl)
                    .header("User-Agent", "PulseWave-Android/1.0")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("Server responded with ${response.code}")
                    }
                    val body = response.body ?: error("Empty audio response")
                    val totalBytes = body.contentLength()
                    var downloadedBytes = 0L
                    var lastReportedProgress = 0
                    val buffer = ByteArray(16 * 1024)

                    body.byteStream().use { input ->
                        partFile.outputStream().use { output ->
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloadedBytes += read
                                val progress = if (totalBytes > 0L) {
                                    ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(1, 99)
                                } else {
                                    ((downloadedBytes / (1024 * 60)).toInt()).coerceIn(5, 95)
                                }
                                if (progress - lastReportedProgress >= 2 || progress == 99) {
                                    lastReportedProgress = progress
                                    repository.updateDownloadState(
                                        track.id,
                                        DownloadStatus.DOWNLOADING,
                                        progress,
                                        null,
                                        downloadedBytes,
                                    )
                                }
                            }
                            output.flush()
                        }
                    }

                    if (finalFile.exists()) finalFile.delete()
                    val renamed = partFile.renameTo(finalFile)
                    val storedFile = if (renamed) finalFile else partFile
                    repository.updateDownloadState(
                        track.id,
                        DownloadStatus.DOWNLOADED,
                        100,
                        storedFile.absolutePath,
                        storedFile.length(),
                    )
                    onFinished(true, "Saved \"${track.title}\" for offline listening")
                }
            } catch (_: CancellationException) {
                runCatching { partFile.delete() }
                repository.updateDownloadState(track.id, DownloadStatus.NONE, 0, null, 0L)
            } catch (e: Exception) {
                runCatching { partFile.delete() }
                repository.updateDownloadState(track.id, DownloadStatus.FAILED, 0, null, 0L)
                onFinished(false, "Download failed: ${e.localizedMessage ?: "Check connection"}")
            } finally {
                activeJobs.remove(track.id)
            }
        }
        activeJobs[track.id] = job
    }

    fun cancelDownload(trackId: String) {
        activeJobs.remove(trackId)?.cancel()
    }

    fun cancelAll() {
        activeJobs.values.forEach { it.cancel() }
        activeJobs.clear()
    }
}
