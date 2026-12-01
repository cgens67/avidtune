package com.cgens67.avidtune.utils

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.AudioQuality
import com.cgens67.avidtune.db.MusicDatabase
import com.cgens67.avidtune.db.entities.LyricsEntity.Companion.LYRICS_NOT_FOUND
import com.cgens67.avidtune.db.entities.Song
import com.cgens67.avidtune.lyrics.LyricsHelper
import com.cgens67.avidtune.models.toMediaMetadata
import com.cgens67.avidtune.ui.component.StreamInfo
import com.cgens67.avidtune.ui.utils.resize
import com.cgens67.innertube.YouTube
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.firstOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext
import kotlin.math.abs

data class AudioExportOptions(
    val format: String = "m4a",
    val quality: String = "Default",
    val embedMetadata: Boolean = true,
    val embedArtwork: Boolean = true,
    val embedLyrics: Boolean = true,
    val filenameTemplate: String = "{title} - {artist}",
    val createSubfolder: Boolean = false,
    val subfolderName: String? = null,
)

enum class ExportPhase {
    FETCHING_STREAM,
    DOWNLOADING,
    EMBEDDING_METADATA,
    SAVING_TO_MEDIASTORE,
}

data class ExportedTrackOutcome(
    val uri: Uri?,
    val source: String,
    val ext: String,
    val bytesWritten: Long,
    val tagsEmbedded: Boolean,
)

object AudioExportHelper {
    private const val TAG = "AudioExportHelper"
    private const val SPOOFED_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .proxy(YouTube.proxy)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    suspend fun fetchCandidateStreams(
        context: Context,
        database: MusicDatabase,
        songId: String,
    ): List<StreamInfo> {
        val fetchedStreams = mutableListOf<StreamInfo>()
        val sourceName = context.getString(R.string.source_google_innertube)

        val audioStreams = YTPlayerUtils.getAudioStreamsForExport(songId).getOrNull()
        if (!audioStreams.isNullOrEmpty()) {
            for ((format, streamUrl) in audioStreams) {
                val isWebm = format.mimeType.contains("webm", ignoreCase = true) ||
                    format.mimeType.contains("opus", ignoreCase = true)
                val ext = if (isWebm) "opus" else "m4a"
                val bitrate = (format.bitrate.takeIf { it > 0 } ?: when (format.itag) {
                    140 -> 128000
                    251 -> 160000
                    139 -> 48000
                    249 -> 50000
                    250 -> 70000
                    else -> 128000
                }) / 1000

                fetchedStreams.add(
                    StreamInfo(
                        url = streamUrl,
                        ext = ext,
                        bitrate = bitrate,
                        itag = format.itag,
                        source = sourceName,
                        sizeBytes = format.contentLength ?: 0L
                    )
                )
            }
        }

        if (fetchedStreams.isEmpty()) {
            val connectivityManager =
                context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val playbackData = YTPlayerUtils.playerResponseForPlayback(
                videoId = songId,
                audioQuality = AudioQuality.HIGH,
                connectivityManager = connectivityManager
            ).getOrNull()

            if (playbackData != null) {
                val format = playbackData.format
                val isWebm = format.mimeType.contains("webm", ignoreCase = true) ||
                    format.mimeType.contains("opus", ignoreCase = true)
                val ext = if (isWebm) "opus" else "m4a"
                val bitrate = (format.bitrate.takeIf { it > 0 } ?: 128000) / 1000
                fetchedStreams.add(
                    StreamInfo(
                        url = playbackData.streamUrl,
                        ext = ext,
                        bitrate = bitrate,
                        itag = format.itag,
                        source = sourceName,
                        sizeBytes = format.contentLength ?: 0L
                    )
                )
            }
        }

        if (fetchedStreams.isEmpty()) {
            val dbFormat = database.format(songId).firstOrNull()
            if (dbFormat != null && !dbFormat.playbackUrl.isNullOrBlank()) {
                val isWebm = dbFormat.mimeType.contains("webm", ignoreCase = true) ||
                    dbFormat.mimeType.contains("opus", ignoreCase = true)
                val ext = if (isWebm) "opus" else "m4a"
                fetchedStreams.add(
                    StreamInfo(
                        url = dbFormat.playbackUrl,
                        ext = ext,
                        bitrate = dbFormat.bitrate / 1000,
                        itag = dbFormat.itag,
                        source = sourceName,
                        sizeBytes = dbFormat.contentLength
                    )
                )
            }
        }

        return fetchedStreams
            .distinctBy { "${it.bitrate}_${it.ext}" }
            .sortedByDescending { it.bitrate }
    }

    fun selectBestStream(
        streams: List<StreamInfo>,
        preferredFormat: String,
        preferredQuality: String,
    ): StreamInfo? {
        if (streams.isEmpty()) return null
        val candidatePool = streams.filter { it.ext.equals(preferredFormat, ignoreCase = true) }
            .ifEmpty { streams }
        return when (preferredQuality) {
            "Default" -> candidatePool.find { it.itag == 140 } ?: candidatePool.maxByOrNull { it.bitrate }
            "Highest" -> candidatePool.maxByOrNull { it.bitrate }
            "Lowest" -> candidatePool.minByOrNull { it.bitrate }
            else -> {
                val target = preferredQuality.substringBefore(" ").toIntOrNull() ?: 128
                candidatePool.minByOrNull { abs(it.bitrate - target) } ?: candidatePool.firstOrNull()
            }
        }
    }

    suspend fun exportSongWithStream(
        context: Context,
        database: MusicDatabase,
        lyricsHelper: LyricsHelper?,
        song: Song,
        stream: StreamInfo,
        options: AudioExportOptions,
        trackNumber: Int? = null,
        totalTracks: Int? = null,
        onPhase: (ExportPhase) -> Unit = {},
        onProgress: (downloadedBytes: Long, totalBytes: Long, fraction: Float) -> Unit = { _, _, _ -> },
    ): ExportedTrackOutcome {
        val tempDir = File(context.cacheDir, "export_tmp").apply { mkdirs() }
        val rawTempFile = File(tempDir, "${song.id}_${System.nanoTime()}.raw")
        val taggedTempFile = File(tempDir, "${song.id}_${System.nanoTime()}.tagged")

        try {
            currentCoroutineContext().ensureActive()
            onPhase(ExportPhase.DOWNLOADING)
            val request = Request.Builder()
                .url(stream.url)
                .header("User-Agent", SPOOFED_AGENT)
                .header("Connection", "keep-alive")
                .header("Accept", "*/*")
                .build()

            var contentLength = stream.sizeBytes
            var totalBytesRead = 0L

            val call = downloadClient.newCall(request)
            val cancelHandle = currentCoroutineContext()[Job]?.invokeOnCompletion {
                runCatching { call.cancel() }
            }
            try {
                call.execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException(
                            context.getString(R.string.export_error_stream_restricted, response.code)
                        )
                    }
                    val body = response.body
                        ?: throw IllegalStateException(context.getString(R.string.export_error_empty_response))
                    if (body.contentLength() > 0) {
                        contentLength = body.contentLength()
                    }

                    body.byteStream().use { inputStream ->
                        FileOutputStream(rawTempFile).use { fos ->
                            val buffer = ByteArray(64 * 1024)
                            var bytesRead: Int
                            var lastUpdateTime = System.currentTimeMillis()
                            try {
                                while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                                    currentCoroutineContext().ensureActive()
                                    fos.write(buffer, 0, bytesRead)
                                    totalBytesRead += bytesRead
                                    val now = System.currentTimeMillis()
                                    if (now - lastUpdateTime > 180) {
                                        val fraction = if (contentLength > 0) {
                                            (totalBytesRead.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f)
                                        } else 0f
                                        onProgress(totalBytesRead, contentLength, fraction)
                                        lastUpdateTime = now
                                    }
                                }
                            } catch (ce: CancellationException) {
                                throw ce
                            } catch (e: Exception) {
                                currentCoroutineContext().ensureActive()
                                val acceptablePartial = (contentLength > 0 && totalBytesRead.toFloat() / contentLength >= 0.95f) ||
                                    (contentLength <= 0 && totalBytesRead > 1048576)
                                if (!acceptablePartial) throw e
                            }
                            fos.flush()
                        }
                    }
                }
            } finally {
                cancelHandle?.dispose()
            }

            currentCoroutineContext().ensureActive()
            if (totalBytesRead <= 0L || !rawTempFile.exists()) {
                throw IllegalStateException(context.getString(R.string.export_error_zero_bytes))
            }
            onProgress(totalBytesRead, contentLength.coerceAtLeast(totalBytesRead), 1f)

            val ext = if (stream.ext == "webm") "opus" else stream.ext
            val artistStr = song.artists.joinToString { it.name }.ifBlank { "Unknown Artist" }
            val albumTitle = song.album?.title ?: song.song.albumName

            var lyricsText: String? = null
            var artworkBytes: ByteArray? = null

            val shouldTag = options.embedMetadata || options.embedArtwork || options.embedLyrics
            if (shouldTag) {
                currentCoroutineContext().ensureActive()
                onPhase(ExportPhase.EMBEDDING_METADATA)
                if (options.embedLyrics) {
                    lyricsText = resolveLyrics(database, lyricsHelper, song)
                }
                if (options.embedArtwork) {
                    artworkBytes = fetchCoverArtworkBytes(song.song.thumbnailUrl)
                }
            }

            currentCoroutineContext().ensureActive()
            val metadata = AudioExportMetadata(
                title = song.song.title,
                artist = artistStr,
                album = albumTitle,
                albumArtist = artistStr,
                year = song.song.year,
                trackNumber = trackNumber,
                totalTracks = totalTracks,
                lyrics = if (options.embedLyrics) lyricsText else null,
                artworkBytes = if (options.embedArtwork) artworkBytes else null,
                artworkMimeType = "image/jpeg"
            )

            val fileToSave: File
            var tagsEmbedded = false
            if (shouldTag) {
                val taggedOk = AudioTagWriter.writeTags(
                    inputFile = rawTempFile,
                    outputFile = taggedTempFile,
                    targetExt = ext,
                    metadata = metadata
                )
                if (taggedOk && taggedTempFile.exists() && taggedTempFile.length() > 0L) {
                    fileToSave = taggedTempFile
                    tagsEmbedded = true
                } else {
                    fileToSave = rawTempFile
                }
            } else {
                fileToSave = rawTempFile
            }

            currentCoroutineContext().ensureActive()
            onPhase(ExportPhase.SAVING_TO_MEDIASTORE)
            val baseFilename = AudioTagWriter.formatExportFilename(options.filenameTemplate, metadata)
            val sanitizedSubfolder = options.subfolderName
                ?.replace(Regex("""[\\/:*?"<>|]"""), "_")
                ?.trim()
                ?.take(64)
                ?.takeIf { options.createSubfolder && it.isNotEmpty() }

            val relativePath = if (sanitizedSubfolder != null) {
                "${Environment.DIRECTORY_MUSIC}/AvidTune/$sanitizedSubfolder"
            } else {
                "${Environment.DIRECTORY_MUSIC}/AvidTune"
            }

            val mimeType = when (ext.lowercase()) {
                "opus", "ogg" -> "audio/ogg"
                else -> "audio/mp4"
            }

            val contentValues = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, "$baseFilename.$ext")
                put(MediaStore.Audio.Media.TITLE, song.song.title)
                put(MediaStore.Audio.Media.ARTIST, artistStr)
                albumTitle?.let { put(MediaStore.Audio.Media.ALBUM, it) }
                song.song.year?.takeIf { it > 0 }?.let { put(MediaStore.Audio.Media.YEAR, it) }
                trackNumber?.takeIf { it > 0 }?.let { put(MediaStore.Audio.Media.TRACK, it) }
                put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Audio.Media.RELATIVE_PATH, relativePath)
                    put(MediaStore.Audio.Media.IS_PENDING, 1)
                }
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, contentValues)
                ?: throw IllegalStateException(context.getString(R.string.export_error_mediastore))

            var savedBytes = 0L
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(fileToSave).use { fis ->
                        val buffer = ByteArray(64 * 1024)
                        var n: Int
                        while (fis.read(buffer).also { n = it } != -1) {
                            currentCoroutineContext().ensureActive()
                            out.write(buffer, 0, n)
                            savedBytes += n
                        }
                    }
                    out.flush()
                } ?: throw IllegalStateException(context.getString(R.string.export_error_mediastore))

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val publishValues = ContentValues().apply {
                        put(MediaStore.Audio.Media.IS_PENDING, 0)
                    }
                    resolver.update(uri, publishValues, null, null)
                }
            } catch (e: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw e
            }

            return ExportedTrackOutcome(
                uri = uri,
                source = stream.source,
                ext = ext,
                bytesWritten = savedBytes,
                tagsEmbedded = tagsEmbedded,
            )
        } finally {
            runCatching { rawTempFile.delete() }
            runCatching { taggedTempFile.delete() }
        }
    }

    private suspend fun resolveLyrics(
        database: MusicDatabase,
        lyricsHelper: LyricsHelper?,
        song: Song,
    ): String? {
        return try {
            val dbLyrics = database.lyrics(song.id).firstOrNull()?.lyrics
            if (!dbLyrics.isNullOrBlank() && dbLyrics != LYRICS_NOT_FOUND) {
                return dbLyrics
            }
            val fetched = lyricsHelper?.getLyrics(song.toMediaMetadata())?.lyrics
            if (!fetched.isNullOrBlank() && fetched != LYRICS_NOT_FOUND) fetched else null
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Timber.tag(TAG).d(t, "Could not resolve lyrics for export")
            null
        }
    }

    private suspend fun fetchCoverArtworkBytes(thumbnailUrl: String?): ByteArray? {
        if (thumbnailUrl.isNullOrBlank()) return null
        return try {
            val highResUrl = thumbnailUrl.resize(600, 600)
            val req = Request.Builder()
                .url(highResUrl)
                .header("User-Agent", SPOOFED_AGENT)
                .build()
            val call = downloadClient.newCall(req)
            val cancelHandle = currentCoroutineContext()[Job]?.invokeOnCompletion {
                runCatching { call.cancel() }
            }
            try {
                call.execute().use { res ->
                    if (!res.isSuccessful) return null
                    val rawBytes = res.body?.bytes() ?: return null
                    if (rawBytes.size <= 350 * 1024 && isJpeg(rawBytes)) {
                        return rawBytes
                    }
                    val bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return rawBytes
                    val scaled = if (bmp.width > 600 || bmp.height > 600) {
                        Bitmap.createScaledBitmap(bmp, 600, 600, true)
                    } else {
                        bmp
                    }
                    val out = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
                    if (scaled !== bmp) scaled.recycle()
                    bmp.recycle()
                    out.toByteArray()
                }
            } finally {
                cancelHandle?.dispose()
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Timber.tag(TAG).d(t, "Artwork fetch failed")
            null
        }
    }

    private fun isJpeg(bytes: ByteArray): Boolean =
        bytes.size >= 3 &&
            (bytes[0].toInt() and 0xFF) == 0xFF &&
            (bytes[1].toInt() and 0xFF) == 0xD8 &&
            (bytes[2].toInt() and 0xFF) == 0xFF
}
