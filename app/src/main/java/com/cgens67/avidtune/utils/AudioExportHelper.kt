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
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.SimpleCache
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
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
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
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
    val tempo: Float = 1.0f,
    val pitch: Float = 1.0f,
)

enum class ExportPhase {
    FETCHING_STREAM,
    DOWNLOADING,
    PROCESSING_AUDIO,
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

    @OptIn(UnstableApi::class)
    suspend fun tryExportFromLocalCache(
        context: Context,
        database: MusicDatabase,
        lyricsHelper: LyricsHelper?,
        downloadCache: SimpleCache,
        playerCache: SimpleCache,
        song: Song,
        options: AudioExportOptions,
        trackNumber: Int? = null,
        totalTracks: Int? = null,
        onCacheHit: (ext: String, totalBytes: Long, source: String) -> Unit = { _, _, _ -> },
        onPhase: (ExportPhase) -> Unit = {},
        onProgress: (downloadedBytes: Long, totalBytes: Long, fraction: Float) -> Unit = { _, _, _ -> },
        awaitIfPaused: suspend () -> Unit = {},
    ): ExportedTrackOutcome? {
        val mediaId = song.song.id
        val dbFormat = runCatching { database.format(mediaId).firstOrNull() }.getOrNull()
        val tempDir = File(context.cacheDir, "export_tmp").apply { mkdirs() }
        val rawTempFile = File(tempDir, "${song.id}_${System.nanoTime()}.cache.raw")
        val taggedTempFile = File(tempDir, "${song.id}_${System.nanoTime()}.cache.tagged")

        try {
            val sourceLabel = context.getString(R.string.cached)
            var matchedExt: String? = null

            for (cache in listOf(downloadCache, playerCache)) {
                currentCoroutineContext().ensureActive()
                val contentLength = ContentMetadata.getContentLength(cache.getContentMetadata(mediaId))
                if (contentLength <= 0L || !cache.isCached(mediaId, 0L, contentLength)) {
                    continue
                }

                var cacheReadComplete = false
                val outcomeFromThisCache: ExportedTrackOutcome? = try {
                    coroutineScope {
                        val dataSource = CacheDataSource.Factory()
                            .setCache(cache)
                            .setCacheWriteDataSinkFactory(null)
                            .setUpstreamDataSourceFactory(null)
                            .createDataSource()

                        try {
                            val dataSpec = DataSpec.Builder()
                                .setUri("cache://$mediaId".toUri())
                                .setKey(mediaId)
                                .setPosition(0L)
                                .setLength(contentLength)
                                .build()
                            dataSource.open(dataSpec)

                            val header = ByteArray(16)
                            var headerRead = 0
                            while (headerRead < header.size) {
                                val r = dataSource.read(header, headerRead, header.size - headerRead)
                                if (r == C.RESULT_END_OF_INPUT) break
                                if (r > 0) headerRead += r
                            }

                            val detectedExt = detectCachedContainerExt(header, headerRead)
                            val isOggContainer = headerRead >= 4 &&
                                header[0] == 'O'.code.toByte() &&
                                header[1] == 'g'.code.toByte() &&
                                header[2] == 'g'.code.toByte() &&
                                header[3] == 'S'.code.toByte()
                            val oggUnsupportedForEffects = isOggContainer &&
                                AudioEffectsExportProcessor.hasEffects(options.tempo, options.pitch) &&
                                Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                            val formatMatches = detectedExt != null &&
                                !oggUnsupportedForEffects &&
                                detectedExt.equals(options.format, ignoreCase = true)
                            val qualityMatches = matchesRequestedCacheQuality(
                                preferredQuality = options.quality,
                                cachedBitrateBps = dbFormat?.bitrate ?: 0,
                            )

                            if (!formatMatches || !qualityMatches) {
                                return@coroutineScope null
                            }

                            matchedExt = detectedExt
                            onCacheHit(detectedExt!!, contentLength, sourceLabel)
                            onPhase(ExportPhase.DOWNLOADING)

                            val shouldTag = options.embedMetadata || options.embedArtwork || options.embedLyrics
                            val lyricsDeferred = async(Dispatchers.IO) {
                                if (shouldTag && options.embedLyrics) {
                                    resolveLyrics(database, lyricsHelper, song)
                                } else null
                            }
                            val artworkDeferred = async(Dispatchers.IO) {
                                if (shouldTag && options.embedArtwork) {
                                    fetchCoverArtworkBytes(context, song.song.thumbnailUrl)
                                } else null
                            }

                            var totalBytesRead = 0L
                            FileOutputStream(rawTempFile).use { fos ->
                                if (headerRead > 0) {
                                    fos.write(header, 0, headerRead)
                                    totalBytesRead += headerRead
                                }
                                val buffer = ByteArray(128 * 1024)
                                var lastUpdateTime = System.currentTimeMillis()
                                while (totalBytesRead < contentLength) {
                                    currentCoroutineContext().ensureActive()
                                    awaitIfPaused()
                                    val bytesRead = dataSource.read(buffer, 0, buffer.size)
                                    if (bytesRead == C.RESULT_END_OF_INPUT) break
                                    if (bytesRead > 0) {
                                        fos.write(buffer, 0, bytesRead)
                                        totalBytesRead += bytesRead
                                        val now = System.currentTimeMillis()
                                        if (now - lastUpdateTime > 120) {
                                            val fraction = (totalBytesRead.toFloat() / contentLength.toFloat())
                                                .coerceIn(0f, 1f)
                                            onProgress(totalBytesRead, contentLength, fraction)
                                            lastUpdateTime = now
                                        }
                                    }
                                }
                                fos.flush()
                            }

                            if (totalBytesRead != contentLength || !rawTempFile.exists() || rawTempFile.length() <= 0L) {
                                lyricsDeferred.cancel()
                                artworkDeferred.cancel()
                                runCatching { rawTempFile.delete() }
                                return@coroutineScope null
                            }

                            cacheReadComplete = true
                            awaitIfPaused()
                            onProgress(totalBytesRead, contentLength, 1f)

                            finalizeAndSaveExport(
                                context = context,
                                song = song,
                                rawTempFile = rawTempFile,
                                taggedTempFile = taggedTempFile,
                                ext = matchedExt!!,
                                sourceLabel = sourceLabel,
                                options = options,
                                trackNumber = trackNumber,
                                totalTracks = totalTracks,
                                lyricsDeferred = lyricsDeferred,
                                artworkDeferred = artworkDeferred,
                                onPhase = onPhase,
                                awaitIfPaused = awaitIfPaused,
                            )
                        } finally {
                            runCatching { dataSource.close() }
                        }
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    if (cacheReadComplete) {
                        throw t
                    }
                    Timber.tag(TAG).w(t, "Cache fast-path read failed for %s; falling back", mediaId)
                    runCatching { rawTempFile.delete() }
                    null
                }

                if (outcomeFromThisCache != null) {
                    return outcomeFromThisCache
                }
            }
            return null
        } finally {
            runCatching { rawTempFile.delete() }
            runCatching { taggedTempFile.delete() }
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
        awaitIfPaused: suspend () -> Unit = {},
    ): ExportedTrackOutcome {
        val tempDir = File(context.cacheDir, "export_tmp").apply { mkdirs() }
        val rawTempFile = File(tempDir, "${song.id}_${System.nanoTime()}.raw")
        val taggedTempFile = File(tempDir, "${song.id}_${System.nanoTime()}.tagged")

        try {
            return coroutineScope {
                currentCoroutineContext().ensureActive()
                onPhase(ExportPhase.DOWNLOADING)

                val shouldTag = options.embedMetadata || options.embedArtwork || options.embedLyrics
                val lyricsDeferred = async(Dispatchers.IO) {
                    if (shouldTag && options.embedLyrics) {
                        resolveLyrics(database, lyricsHelper, song)
                    } else null
                }
                val artworkDeferred = async(Dispatchers.IO) {
                    if (shouldTag && options.embedArtwork) {
                        fetchCoverArtworkBytes(context, song.song.thumbnailUrl)
                    } else null
                }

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
                                        awaitIfPaused()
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
                awaitIfPaused()
                if (totalBytesRead <= 0L || !rawTempFile.exists()) {
                    throw IllegalStateException(context.getString(R.string.export_error_zero_bytes))
                }
                onProgress(totalBytesRead, contentLength.coerceAtLeast(totalBytesRead), 1f)

                val ext = if (stream.ext == "webm") "opus" else stream.ext
                finalizeAndSaveExport(
                    context = context,
                    song = song,
                    rawTempFile = rawTempFile,
                    taggedTempFile = taggedTempFile,
                    ext = ext,
                    sourceLabel = stream.source,
                    options = options,
                    trackNumber = trackNumber,
                    totalTracks = totalTracks,
                    lyricsDeferred = lyricsDeferred,
                    artworkDeferred = artworkDeferred,
                    onPhase = onPhase,
                    awaitIfPaused = awaitIfPaused,
                )
            }
        } finally {
            runCatching { rawTempFile.delete() }
            runCatching { taggedTempFile.delete() }
        }
    }

    private suspend fun finalizeAndSaveExport(
        context: Context,
        song: Song,
        rawTempFile: File,
        taggedTempFile: File,
        ext: String,
        sourceLabel: String,
        options: AudioExportOptions,
        trackNumber: Int?,
        totalTracks: Int?,
        lyricsDeferred: Deferred<String?>,
        artworkDeferred: Deferred<ByteArray?>,
        onPhase: (ExportPhase) -> Unit,
        awaitIfPaused: suspend () -> Unit = {},
    ): ExportedTrackOutcome {
        val artistStr = song.artists.joinToString { it.name }.ifBlank { "Unknown Artist" }
        val albumTitle = song.album?.title ?: song.song.albumName
        val shouldTag = options.embedMetadata || options.embedArtwork || options.embedLyrics
        val applyEffects = AudioEffectsExportProcessor.hasEffects(options.tempo, options.pitch)
        val processedTempFile = File(rawTempFile.parentFile, "${rawTempFile.nameWithoutExtension}.processed.m4a")

        try {
            val sourceAudioFile: File
            val effectiveExt: String
            if (applyEffects) {
                currentCoroutineContext().ensureActive()
                awaitIfPaused()
                onPhase(ExportPhase.PROCESSING_AUDIO)
                AudioEffectsExportProcessor.processToM4a(
                    inputFile = rawTempFile,
                    outputFile = processedTempFile,
                    tempo = options.tempo,
                    pitch = options.pitch,
                    awaitIfPaused = awaitIfPaused,
                )
                if (!processedTempFile.exists() || processedTempFile.length() <= 0L) {
                    throw IllegalStateException("Audio processing produced an empty file")
                }
                sourceAudioFile = processedTempFile
                effectiveExt = "m4a"
            } else {
                sourceAudioFile = rawTempFile
                effectiveExt = ext
            }

            var lyricsText: String? = null
            var artworkBytes: ByteArray? = null
            if (shouldTag) {
                currentCoroutineContext().ensureActive()
                onPhase(ExportPhase.EMBEDDING_METADATA)
                lyricsText = lyricsDeferred.await()
                artworkBytes = artworkDeferred.await()
            } else {
                lyricsDeferred.cancel()
                artworkDeferred.cancel()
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
                    inputFile = sourceAudioFile,
                    outputFile = taggedTempFile,
                    targetExt = effectiveExt,
                    metadata = metadata
                )
                if (taggedOk && taggedTempFile.exists() && taggedTempFile.length() > 0L) {
                    fileToSave = taggedTempFile
                    tagsEmbedded = true
                } else {
                    fileToSave = sourceAudioFile
                }
            } else {
                fileToSave = sourceAudioFile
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

            val mimeType = when (effectiveExt.lowercase()) {
                "opus", "ogg" -> "audio/ogg"
                else -> "audio/mp4"
            }

            val contentValues = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, "$baseFilename.$effectiveExt")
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
                source = sourceLabel,
                ext = effectiveExt,
                bytesWritten = savedBytes,
                tagsEmbedded = tagsEmbedded,
            )
        } finally {
            runCatching { processedTempFile.delete() }
        }
    }

    private fun detectCachedContainerExt(header: ByteArray, length: Int): String? {
        if (length >= 8 &&
            header[4] == 'f'.code.toByte() &&
            header[5] == 't'.code.toByte() &&
            header[6] == 'y'.code.toByte() &&
            header[7] == 'p'.code.toByte()
        ) {
            return "m4a"
        }
        if (length >= 4 &&
            header[0] == 'O'.code.toByte() &&
            header[1] == 'g'.code.toByte() &&
            header[2] == 'g'.code.toByte() &&
            header[3] == 'S'.code.toByte()
        ) {
            return "opus"
        }
        if (length >= 4 &&
            (header[0].toInt() and 0xFF) == 0x1A &&
            (header[1].toInt() and 0xFF) == 0x45 &&
            (header[2].toInt() and 0xFF) == 0xDF &&
            (header[3].toInt() and 0xFF) == 0xA3
        ) {
            return "opus"
        }
        return null
    }

    private fun matchesRequestedCacheQuality(
        preferredQuality: String,
        cachedBitrateBps: Int,
    ): Boolean {
        val cachedKbps = cachedBitrateBps / 1000
        return when (preferredQuality) {
            "Default" -> true
            "Highest" -> cachedKbps <= 0 || cachedKbps >= 120
            "Lowest" -> cachedKbps in 1..80
            else -> {
                val target = preferredQuality.substringBefore(" ").toIntOrNull()
                target == null || (cachedKbps > 0 && abs(cachedKbps - target) <= 25)
            }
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

    @OptIn(ExperimentalCoilApi::class)
    private suspend fun fetchCoverArtworkBytes(
        context: Context,
        thumbnailUrl: String?,
    ): ByteArray? {
        if (thumbnailUrl.isNullOrBlank()) return null
        return try {
            val highResUrl = thumbnailUrl.resize(600, 600)
            val diskCache = context.imageLoader.diskCache
            if (diskCache != null) {
                for (cacheKey in listOf(highResUrl, thumbnailUrl).distinct()) {
                    val cachedBytes = runCatching {
                        diskCache.openSnapshot(cacheKey)?.use { snapshot ->
                            snapshot.data.toFile()
                                .takeIf { it.exists() && it.length() > 0L }
                                ?.readBytes()
                        }
                    }.getOrNull()
                    if (cachedBytes != null && cachedBytes.isNotEmpty()) {
                        return normalizeArtworkBytes(cachedBytes)
                    }
                }
            }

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
                    normalizeArtworkBytes(rawBytes)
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

    private fun normalizeArtworkBytes(rawBytes: ByteArray): ByteArray {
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
        return out.toByteArray()
    }

    private fun isJpeg(bytes: ByteArray): Boolean =
        bytes.size >= 3 &&
            (bytes[0].toInt() and 0xFF) == 0xFF &&
            (bytes[1].toInt() and 0xFF) == 0xD8 &&
            (bytes[2].toInt() and 0xFF) == 0xFF
}
