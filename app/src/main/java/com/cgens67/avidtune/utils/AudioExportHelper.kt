package com.cgens67.avidtune.utils

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaExtractor
import android.media.MediaFormat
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
import com.cgens67.avidtune.local.LocalMediaArtworkFetcher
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
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.ConnectionPool
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import timber.log.Timber
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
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
    ENCODING_MP3,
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
    private const val CHUNK_SIZE_BYTES = 512 * 1024L
    private const val MAX_PARALLEL_CHUNKS = 4
    private const val MAX_CHUNK_RETRIES = 3
    private const val METADATA_FETCH_TIMEOUT_MS = 10_000L

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .proxy(YouTube.proxy)
            .proxyAuthenticator { _, response ->
                YouTube.proxyAuth?.let { auth ->
                    response.request.newBuilder()
                        .header("Proxy-Authorization", auth)
                        .build()
                } ?: response.request
            }
            .connectionPool(ConnectionPool(8, 2, TimeUnit.MINUTES))
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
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

        val audioStreams = YTPlayerUtils.getAudioStreamsForExportWithHeaders(songId).getOrNull()
        if (!audioStreams.isNullOrEmpty()) {
            for (exportStream in audioStreams) {
                val format = exportStream.format
                val streamUrl = exportStream.url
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
                        sizeBytes = format.contentLength ?: 0L,
                        headers = exportStream.headers,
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
                connectivityManager = connectivityManager,
                context = context,
                requireProgressiveForDownload = true,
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
                        sizeBytes = format.contentLength ?: 0L,
                        headers = playbackData.streamHeaders,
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
        val isMp3 = preferredFormat.equals("mp3", ignoreCase = true)
        val candidatePool = if (isMp3) {
            streams
        } else {
            streams.filter { it.ext.equals(preferredFormat, ignoreCase = true) }
                .ifEmpty { streams }
        }
        return when (preferredQuality) {
            "Default" -> candidatePool.find { it.itag == 140 }
                ?: candidatePool.maxByOrNull { it.bitrate }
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
        if (dbFormat == null || dbFormat.bitrate <= 0) {
            return null
        }

        val targetIsMp3 = options.format.equals("mp3", ignoreCase = true)
        val applyEffects = AudioEffectsExportProcessor.hasEffects(options.tempo, options.pitch)
        val willTranscode = targetIsMp3 || applyEffects

        val tempDir = File(context.cacheDir, "export_tmp").apply { mkdirs() }
        val rawTempFile = File(tempDir, "${song.id}_${System.nanoTime()}.cache.raw")
        val taggedTempFile = File(tempDir, "${song.id}_${System.nanoTime()}.cache.tagged")

        try {
            val sourceLabel = context.getString(R.string.cached)

            for (cache in listOf(downloadCache, playerCache)) {
                currentCoroutineContext().ensureActive()
                val contentLength = ContentMetadata.getContentLength(cache.getContentMetadata(mediaId))
                if (contentLength <= 0L) continue
                if (dbFormat.contentLength > 0L && contentLength != dbFormat.contentLength) {
                    Timber.tag(TAG).d(
                        "Skipping cache for %s: length %d != db length %d",
                        mediaId, contentLength, dbFormat.contentLength
                    )
                    continue
                }
                if (!cache.isCached(mediaId, 0L, contentLength)) {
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

                            val detectedExt = detectCachedContainerExt(header, headerRead) ?: run {
                                return@coroutineScope null
                            }
                            if (!isContainerConsistentWithMime(header, headerRead, dbFormat.mimeType)) {
                                Timber.tag(TAG).d("Skipping cache for %s: header disagrees with mime %s", mediaId, dbFormat.mimeType)
                                return@coroutineScope null
                            }

                            val isOggContainer = headerRead >= 4 &&
                                header[0] == 'O'.code.toByte() &&
                                header[1] == 'g'.code.toByte() &&
                                header[2] == 'g'.code.toByte() &&
                                header[3] == 'S'.code.toByte()
                            val oggUnsupportedForTranscode = isOggContainer &&
                                willTranscode &&
                                Build.VERSION.SDK_INT < Build.VERSION_CODES.Q

                            val formatMatches = !oggUnsupportedForTranscode && (
                                willTranscode || detectedExt.equals(options.format, ignoreCase = true)
                                )
                            val qualityMatches = matchesRequestedCacheQuality(
                                preferredQuality = options.quality,
                                cachedBitrateBps = dbFormat.bitrate,
                                cachedExt = detectedExt,
                                itag = dbFormat.itag,
                                preferredFormat = options.format,
                            )

                            if (!formatMatches || !qualityMatches) {
                                return@coroutineScope null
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

                            val lengthOk = totalBytesRead == contentLength &&
                                rawTempFile.exists() &&
                                rawTempFile.length() == contentLength
                            val containerOk = lengthOk && verifyContainerIntegrity(
                                file = rawTempFile,
                                expectedLength = contentLength,
                                songDurationSec = song.song.duration,
                            )
                            if (!containerOk) {
                                Timber.tag(TAG).w("Cached stream failed integrity validation for %s; falling back to network", mediaId)
                                runCatching { rawTempFile.delete() }
                                return@coroutineScope null
                            }

                            onCacheHit(detectedExt, contentLength, sourceLabel)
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

                            cacheReadComplete = true
                            awaitIfPaused()
                            onProgress(totalBytesRead, contentLength, 1f)

                            finalizeAndSaveExport(
                                context = context,
                                song = song,
                                rawTempFile = rawTempFile,
                                taggedTempFile = taggedTempFile,
                                ext = detectedExt,
                                sourceLabel = sourceLabel,
                                options = options,
                                trackNumber = trackNumber,
                                totalTracks = totalTracks,
                                lyricsDeferred = lyricsDeferred,
                                artworkDeferred = artworkDeferred,
                                onPhase = onPhase,
                                onProcessingProgress = { frac ->
                                    onProgress(0L, 0L, frac)
                                },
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

                val effectiveHeaders = resolveExportHeaders(stream.url, song.id, stream.headers)
                val (downloadedBytes, totalContentLength) = downloadStreamFast(
                    context = context,
                    url = stream.url,
                    knownSizeBytes = stream.sizeBytes,
                    headers = effectiveHeaders,
                    targetFile = rawTempFile,
                    onProgress = onProgress,
                    awaitIfPaused = awaitIfPaused,
                )

                currentCoroutineContext().ensureActive()
                awaitIfPaused()
                if (downloadedBytes <= 0L || !rawTempFile.exists()) {
                    throw IllegalStateException(context.getString(R.string.export_error_zero_bytes))
                }
                onProgress(downloadedBytes, totalContentLength.coerceAtLeast(downloadedBytes), 1f)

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
                    onProcessingProgress = { frac ->
                        onProgress(0L, 0L, frac)
                    },
                    awaitIfPaused = awaitIfPaused,
                )
            }
        } finally {
            runCatching { rawTempFile.delete() }
            runCatching { taggedTempFile.delete() }
        }
    }

    /**
     * Downloads using HTTP Range chunks (up to 4 concurrent 512 KB range requests) to bypass
     * YouTube's single-connection real-time playback bandwidth throttling. Falls back seamlessly
     * to a single full GET stream if the server does not return HTTP 206 Partial Content.
     */
    private fun resolveExportHeaders(
        url: String,
        songId: String,
        explicitHeaders: Map<String, String>,
    ): Map<String, String> = buildMap {
        val httpUrl = url.toHttpUrlOrNull()
        val inferred = if (httpUrl != null) {
            YTPlayerUtils.resolveMediaRequestHeaders(httpUrl, songId)
        } else {
            emptyMap()
        }
        putAll(inferred)
        putAll(explicitHeaders)
        val host = httpUrl?.host.orEmpty()
        if (host.endsWith("saavncdn.com") || host.endsWith("jio.com") || host.endsWith("jiosaavn.com")) {
            putIfAbsent("Referer", "https://www.jiosaavn.com/")
            putIfAbsent("Origin", "https://www.jiosaavn.com")
        }
        if (keys.none { it.equals("User-Agent", ignoreCase = true) }) {
            put("User-Agent", SPOOFED_AGENT)
        }
    }

    private fun Request.Builder.applyExportHeaders(headers: Map<String, String>): Request.Builder {
        headers.forEach { (key, value) ->
            if (value.isNotBlank()) header(key, value)
        }
        header("Connection", "keep-alive")
        header("Accept", "*/*")
        return this
    }

    private suspend fun downloadStreamFast(
        context: Context,
        url: String,
        knownSizeBytes: Long,
        headers: Map<String, String>,
        targetFile: File,
        onProgress: (downloadedBytes: Long, totalBytes: Long, fraction: Float) -> Unit,
        awaitIfPaused: suspend () -> Unit,
    ): Pair<Long, Long> {
        val firstEnd = if (knownSizeBytes > 0L) {
            minOf(CHUNK_SIZE_BYTES - 1L, knownSizeBytes - 1L)
        } else {
            CHUNK_SIZE_BYTES - 1L
        }

        val probeReq = Request.Builder()
            .url(url)
            .applyExportHeaders(headers)
            .header("Range", "bytes=0-$firstEnd")
            .build()

        var singleFallbackTotal = knownSizeBytes
        var singleFallbackWritten = 0L
        var resolvedTotalLength = knownSizeBytes
        var firstChunkSize = 0L
        var useRangeChunks = false

        val probeCall = downloadClient.newCall(probeReq)
        val probeCancel = currentCoroutineContext()[Job]?.invokeOnCompletion {
            runCatching { probeCall.cancel() }
        }
        try {
            probeCall.execute().use { response ->
                if (response.code == 416 && knownSizeBytes > 0L) {
                    // Range error despite size; fallback to plain single stream
                    useRangeChunks = false
                } else if (!response.isSuccessful) {
                    throw IllegalStateException(
                        context.getString(R.string.export_error_stream_restricted, response.code)
                    )
                } else if (response.code == 206) {
                    val contentRange = response.header("Content-Range")
                    val rangeTotal = parseContentRangeTotal(contentRange)
                    val body = response.body
                        ?: throw IllegalStateException(context.getString(R.string.export_error_empty_response))

                    resolvedTotalLength = rangeTotal.takeIf { it > 0L } ?: knownSizeBytes
                    val bodyBytes = body.bytes()
                    firstChunkSize = bodyBytes.size.toLong()

                    if (resolvedTotalLength <= 0L) {
                        resolvedTotalLength = firstChunkSize
                    }

                    RandomAccessFile(targetFile, "rw").use { raf ->
                        raf.setLength(resolvedTotalLength.coerceAtLeast(firstChunkSize))
                        raf.seek(0L)
                        raf.write(bodyBytes)
                    }
                    onProgress(
                        firstChunkSize,
                        resolvedTotalLength,
                        (firstChunkSize.toFloat() / resolvedTotalLength.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                    )

                    if (firstChunkSize >= resolvedTotalLength) {
                        return firstChunkSize to resolvedTotalLength
                    }
                    useRangeChunks = true
                } else {
                    // Server returned 200 OK instead of 206; consume this stream directly without re-requesting
                    val body = response.body
                        ?: throw IllegalStateException(context.getString(R.string.export_error_empty_response))
                    if (body.contentLength() > 0L) {
                        singleFallbackTotal = body.contentLength()
                    }
                    singleFallbackWritten = writeStreamSequentially(
                        inputStream = body.byteStream(),
                        targetFile = targetFile,
                        contentLength = singleFallbackTotal,
                        onProgress = onProgress,
                        awaitIfPaused = awaitIfPaused,
                    )
                    return singleFallbackWritten to singleFallbackTotal.coerceAtLeast(singleFallbackWritten)
                }
            }
        } finally {
            probeCancel?.dispose()
        }

        if (!useRangeChunks) {
            return downloadSingleStreamFallback(
                context = context,
                url = url,
                knownSizeBytes = knownSizeBytes,
                headers = headers,
                targetFile = targetFile,
                onProgress = onProgress,
                awaitIfPaused = awaitIfPaused,
            )
        }

        // Download remaining ranges in parallel chunks with positional FileChannel writes
        val ranges = buildList {
            var offset = firstChunkSize
            while (offset < resolvedTotalLength) {
                val end = minOf(offset + CHUNK_SIZE_BYTES - 1L, resolvedTotalLength - 1L)
                add(offset to end)
                offset = end + 1L
            }
        }

        val totalDownloaded = AtomicLong(firstChunkSize)
        val lastUiUpdate = AtomicLong(System.currentTimeMillis())
        val semaphore = Semaphore(MAX_PARALLEL_CHUNKS)

        RandomAccessFile(targetFile, "rw").use { raf ->
            raf.channel.use { channel ->
                coroutineScope {
                    ranges.map { (start, end) ->
                        async(Dispatchers.IO) {
                            semaphore.withPermit {
                                downloadChunkWithRetry(
                                    context = context,
                                    url = url,
                                    headers = headers,
                                    start = start,
                                    end = end,
                                    totalLength = resolvedTotalLength,
                                    channel = channel,
                                    totalDownloaded = totalDownloaded,
                                    lastUiUpdate = lastUiUpdate,
                                    onProgress = onProgress,
                                    awaitIfPaused = awaitIfPaused,
                                )
                            }
                        }
                    }.awaitAll()
                }
            }
        }

        return totalDownloaded.get() to resolvedTotalLength
    }

    private suspend fun downloadChunkWithRetry(
        context: Context,
        url: String,
        headers: Map<String, String>,
        start: Long,
        end: Long,
        totalLength: Long,
        channel: FileChannel,
        totalDownloaded: AtomicLong,
        lastUiUpdate: AtomicLong,
        onProgress: (Long, Long, Float) -> Unit,
        awaitIfPaused: suspend () -> Unit,
    ) {
        val expectedChunkLen = end - start + 1L
        var attempt = 0
        var lastError: Throwable? = null

        while (attempt < MAX_CHUNK_RETRIES) {
            attempt++
            currentCoroutineContext().ensureActive()
            awaitIfPaused()

            var writtenInAttempt = 0L
            val req = Request.Builder()
                .url(url)
                .applyExportHeaders(headers)
                .header("Range", "bytes=$start-$end")
                .build()

            val call = downloadClient.newCall(req)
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

                    body.byteStream().use { input ->
                        val buffer = ByteArray(64 * 1024)
                        var bytesRead: Int
                        var filePos = start
                        while (input.read(buffer).also { bytesRead = it } != -1) {
                            currentCoroutineContext().ensureActive()
                            awaitIfPaused()
                            val toWrite = minOf(bytesRead.toLong(), expectedChunkLen - writtenInAttempt).toInt()
                            if (toWrite <= 0) break

                            val bb = ByteBuffer.wrap(buffer, 0, toWrite)
                            while (bb.hasRemaining()) {
                                filePos += channel.write(bb, filePos)
                            }
                            writtenInAttempt += toWrite
                            val currentTotal = totalDownloaded.addAndGet(toWrite.toLong())

                            val now = System.currentTimeMillis()
                            val prevUpdate = lastUiUpdate.get()
                            if (now - prevUpdate > 120L && lastUiUpdate.compareAndSet(prevUpdate, now)) {
                                val frac = (currentTotal.toFloat() / totalLength.coerceAtLeast(1L).toFloat())
                                    .coerceIn(0f, 1f)
                                onProgress(currentTotal, totalLength, frac)
                            }
                            if (writtenInAttempt >= expectedChunkLen) break
                        }
                    }
                }
                if (writtenInAttempt == expectedChunkLen) {
                    return
                }
                throw IllegalStateException("Incomplete chunk read: $writtenInAttempt / $expectedChunkLen")
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                if (writtenInAttempt > 0L) {
                    totalDownloaded.addAndGet(-writtenInAttempt)
                }
                lastError = t
                if (attempt < MAX_CHUNK_RETRIES) {
                    delay(200L * attempt)
                }
            } finally {
                cancelHandle?.dispose()
            }
        }
        throw lastError ?: IllegalStateException(context.getString(R.string.export_error_network))
    }

    private suspend fun downloadSingleStreamFallback(
        context: Context,
        url: String,
        knownSizeBytes: Long,
        headers: Map<String, String>,
        targetFile: File,
        onProgress: (Long, Long, Float) -> Unit,
        awaitIfPaused: suspend () -> Unit,
    ): Pair<Long, Long> {
        val request = Request.Builder()
            .url(url)
            .applyExportHeaders(headers)
            .build()

        var contentLength = knownSizeBytes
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
                totalBytesRead = writeStreamSequentially(
                    inputStream = body.byteStream(),
                    targetFile = targetFile,
                    contentLength = contentLength,
                    onProgress = onProgress,
                    awaitIfPaused = awaitIfPaused,
                )
            }
        } finally {
            cancelHandle?.dispose()
        }
        return totalBytesRead to contentLength.coerceAtLeast(totalBytesRead)
    }

    private suspend fun writeStreamSequentially(
        inputStream: InputStream,
        targetFile: File,
        contentLength: Long,
        onProgress: (Long, Long, Float) -> Unit,
        awaitIfPaused: suspend () -> Unit,
    ): Long {
        var totalBytesRead = 0L
        inputStream.use { stream ->
            FileOutputStream(targetFile).use { fos ->
                val buffer = ByteArray(64 * 1024)
                var bytesRead: Int
                var lastUpdateTime = System.currentTimeMillis()
                try {
                    while (stream.read(buffer).also { bytesRead = it } != -1) {
                        currentCoroutineContext().ensureActive()
                        awaitIfPaused()
                        fos.write(buffer, 0, bytesRead)
                        totalBytesRead += bytesRead
                        val now = System.currentTimeMillis()
                        if (now - lastUpdateTime > 120) {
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
        return totalBytesRead
    }

    private fun parseContentRangeTotal(contentRange: String?): Long {
        if (contentRange.isNullOrBlank()) return 0L
        val totalPart = contentRange.substringAfterLast('/', "").trim()
        return if (totalPart == "*") 0L else totalPart.toLongOrNull() ?: 0L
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
        onProcessingProgress: (Float) -> Unit,
        awaitIfPaused: suspend () -> Unit = {},
    ): ExportedTrackOutcome {
        val artistStr = song.artists.joinToString { it.name }.ifBlank { "Unknown Artist" }
        val albumTitle = song.album?.title ?: song.song.albumName
        val shouldTag = options.embedMetadata || options.embedArtwork || options.embedLyrics
        val targetIsMp3 = options.format.equals("mp3", ignoreCase = true)
        val applyEffects = AudioEffectsExportProcessor.hasEffects(options.tempo, options.pitch)
        val processedM4aFile = File(rawTempFile.parentFile, "${rawTempFile.nameWithoutExtension}.processed.m4a")
        val processedMp3File = File(rawTempFile.parentFile, "${rawTempFile.nameWithoutExtension}.processed.mp3")

        try {
            val sourceAudioFile: File
            val effectiveExt: String
            when {
                targetIsMp3 -> {
                    currentCoroutineContext().ensureActive()
                    awaitIfPaused()
                    if (applyEffects) {
                        onPhase(ExportPhase.PROCESSING_AUDIO)
                    } else {
                        onPhase(ExportPhase.ENCODING_MP3)
                    }
                    onProcessingProgress(0f)
                    val targetKbps = resolveTargetExportBitrateKbps(options.quality, defaultKbps = 192)
                    AudioEffectsExportProcessor.processToMp3(
                        inputFile = rawTempFile,
                        outputFile = processedMp3File,
                        tempo = options.tempo,
                        pitch = options.pitch,
                        targetBitrateKbps = targetKbps,
                        onProgress = onProcessingProgress,
                        awaitIfPaused = awaitIfPaused,
                    )
                    if (!processedMp3File.exists() || processedMp3File.length() <= 0L) {
                        throw IllegalStateException("MP3 encoding produced an empty file")
                    }
                    sourceAudioFile = processedMp3File
                    effectiveExt = "mp3"
                }
                applyEffects -> {
                    currentCoroutineContext().ensureActive()
                    awaitIfPaused()
                    onPhase(ExportPhase.PROCESSING_AUDIO)
                    onProcessingProgress(0f)
                    val targetBps = resolveTargetExportBitrateKbps(options.quality, defaultKbps = 192) * 1000
                    AudioEffectsExportProcessor.processToM4a(
                        inputFile = rawTempFile,
                        outputFile = processedM4aFile,
                        tempo = options.tempo,
                        pitch = options.pitch,
                        targetBitrateBps = targetBps,
                        onProgress = onProcessingProgress,
                        awaitIfPaused = awaitIfPaused,
                    )
                    if (!processedM4aFile.exists() || processedM4aFile.length() <= 0L) {
                        throw IllegalStateException("Audio processing produced an empty file")
                    }
                    sourceAudioFile = processedM4aFile
                    effectiveExt = "m4a"
                }
                else -> {
                    sourceAudioFile = rawTempFile
                    effectiveExt = ext
                }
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
                "mp3" -> "audio/mpeg"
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
            runCatching { processedM4aFile.delete() }
            runCatching { processedMp3File.delete() }
        }
    }

    private fun resolveTargetExportBitrateKbps(preferredQuality: String, defaultKbps: Int): Int {
        return when (preferredQuality) {
            "Default" -> defaultKbps
            "Lossless", "Highest" -> 320
            "Lowest" -> 64
            else -> preferredQuality.substringBefore(" ").toIntOrNull() ?: defaultKbps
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

    private fun isContainerConsistentWithMime(header: ByteArray, length: Int, mimeType: String): Boolean {
        val lower = mimeType.lowercase()
        return when {
            length >= 8 &&
                header[4] == 'f'.code.toByte() &&
                header[5] == 't'.code.toByte() &&
                header[6] == 'y'.code.toByte() &&
                header[7] == 'p'.code.toByte() ->
                lower.contains("mp4") || lower.contains("m4a") || lower.contains("aac")
            length >= 4 &&
                header[0] == 'O'.code.toByte() &&
                header[1] == 'g'.code.toByte() &&
                header[2] == 'g'.code.toByte() &&
                header[3] == 'S'.code.toByte() ->
                lower.contains("ogg") || lower.contains("opus")
            length >= 4 &&
                (header[0].toInt() and 0xFF) == 0x1A &&
                (header[1].toInt() and 0xFF) == 0x45 &&
                (header[2].toInt() and 0xFF) == 0xDF &&
                (header[3].toInt() and 0xFF) == 0xA3 ->
                lower.contains("webm") || lower.contains("opus")
            else -> false
        }
    }

    private fun matchesRequestedCacheQuality(
        preferredQuality: String,
        cachedBitrateBps: Int,
        cachedExt: String,
        itag: Int,
        preferredFormat: String,
    ): Boolean {
        if (cachedBitrateBps <= 0) return false
        val cachedKbps = cachedBitrateBps / 1000
        return when (preferredQuality) {
            "Default" -> cachedKbps >= 110
            "Highest" -> {
                if (preferredFormat.equals("m4a", ignoreCase = true) && cachedExt == "m4a") {
                    itag == 141 || cachedKbps >= 120
                } else {
                    cachedKbps >= 150 || itag == 251 || itag == 141
                }
            }
            "Lowest" -> cachedKbps in 1..75
            else -> {
                val target = preferredQuality.substringBefore(" ").toIntOrNull() ?: return false
                abs(cachedKbps - target) <= 20
            }
        }
    }

    private fun verifyContainerIntegrity(
        file: File,
        expectedLength: Long,
        songDurationSec: Int,
    ): Boolean {
        if (!file.exists() || file.length() != expectedLength || expectedLength < 1024L) {
            return false
        }
        val header = ByteArray(16)
        FileInputStream(file).use { fis ->
            if (fis.read(header) < 8) return false
        }

        val containerOk = when {
            header[4] == 'f'.code.toByte() &&
                header[5] == 't'.code.toByte() &&
                header[6] == 'y'.code.toByte() &&
                header[7] == 'p'.code.toByte() -> verifyMp4Integrity(file, expectedLength)
            header[0] == 'O'.code.toByte() &&
                header[1] == 'g'.code.toByte() &&
                header[2] == 'g'.code.toByte() &&
                header[3] == 'S'.code.toByte() -> verifyOggIntegrity(file, expectedLength)
            (header[0].toInt() and 0xFF) == 0x1A &&
                (header[1].toInt() and 0xFF) == 0x45 &&
                (header[2].toInt() and 0xFF) == 0xDF &&
                (header[3].toInt() and 0xFF) == 0xA3 -> verifyWebmIntegrity(file, expectedLength)
            else -> false
        }
        if (!containerOk) return false

        // Verify Android MediaExtractor sees a valid playable audio track with plausible duration
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(file.absolutePath)
            var foundAudio = false
            var durationUs = 0L
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME)
                if (mime != null && mime.startsWith("audio/")) {
                    foundAudio = true
                    if (fmt.containsKey(MediaFormat.KEY_DURATION)) {
                        durationUs = fmt.getLong(MediaFormat.KEY_DURATION)
                    }
                    break
                }
            }
            if (!foundAudio) return false
            if (songDurationSec > 5 && durationUs > 0L) {
                val extractedSec = durationUs / 1_000_000L
                if (extractedSec * 2L < songDurationSec.toLong()) {
                    return false
                }
            }
            true
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { extractor.release() }
        }
    }

    private fun verifyMp4Integrity(file: File, fileLen: Long): Boolean {
        return try {
            var hasFtyp = false
            var hasMoov = false
            var hasMdat = false
            RandomAccessFile(file, "r").use { raf ->
                var pos = 0L
                while (pos + 8L <= fileLen) {
                    raf.seek(pos)
                    val size32 = raf.readInt().toLong() and 0xFFFFFFFFL
                    val typeBytes = ByteArray(4)
                    raf.readFully(typeBytes)
                    val type = String(typeBytes, StandardCharsets.ISO_8859_1)
                    var headerSize = 8L
                    val boxSize = when (size32) {
                        0L -> fileLen - pos
                        1L -> {
                            if (pos + 16L > fileLen) return false
                            headerSize = 16L
                            raf.readLong()
                        }
                        else -> size32
                    }
                    if (boxSize < headerSize || pos + boxSize > fileLen) {
                        return false
                    }
                    when (type) {
                        "ftyp" -> hasFtyp = true
                        "moov" -> hasMoov = true
                        "mdat" -> hasMdat = true
                    }
                    pos += boxSize
                }
                pos == fileLen && hasFtyp && hasMoov && hasMdat
            }
        } catch (_: Throwable) {
            false
        }
    }

    private fun verifyOggIntegrity(file: File, fileLen: Long): Boolean {
        return try {
            RandomAccessFile(file, "r").use { raf ->
                var pos = 0L
                var pageCount = 0
                var sawOpusHead = false
                var sawEos = false
                val hdr = ByteArray(27)
                while (pos + 27L <= fileLen) {
                    raf.seek(pos)
                    raf.readFully(hdr)
                    if (hdr[0] != 'O'.code.toByte() || hdr[1] != 'g'.code.toByte() ||
                        hdr[2] != 'g'.code.toByte() || hdr[3] != 'S'.code.toByte()
                    ) {
                        return false
                    }
                    val headerType = hdr[5].toInt() and 0xFF
                    if ((headerType and 0x04) != 0) sawEos = true
                    val numSegs = hdr[26].toInt() and 0xFF
                    if (pos + 27L + numSegs > fileLen) return false
                    val segTable = ByteArray(numSegs)
                    raf.readFully(segTable)
                    var bodyLen = 0L
                    for (s in segTable) {
                        bodyLen += (s.toInt() and 0xFF)
                    }
                    val bodyStart = pos + 27L + numSegs
                    if (bodyStart + bodyLen > fileLen) return false
                    if (pageCount == 0 && bodyLen >= 8L) {
                        val magic = ByteArray(8)
                        raf.readFully(magic)
                        if (String(magic, StandardCharsets.US_ASCII) == "OpusHead") {
                            sawOpusHead = true
                        }
                    }
                    pageCount++
                    pos = bodyStart + bodyLen
                }
                pos == fileLen && pageCount >= 3 && sawOpusHead && sawEos
            }
        } catch (_: Throwable) {
            false
        }
    }

    private fun verifyWebmIntegrity(file: File, fileLen: Long): Boolean {
        if (fileLen < 4096L) return false
        return try {
            var hasTracks = false
            var hasCluster = false
            // Tracks element ID = 16 54 AE 6B, Cluster element ID = 1F 43 B6 75
            val headBytes = ByteArray(minOf(fileLen, 64L * 1024L).toInt())
            FileInputStream(file).use { fis ->
                var read = 0
                while (read < headBytes.size) {
                    val n = fis.read(headBytes, read, headBytes.size - read)
                    if (n <= 0) break
                    read += n
                }
                for (i in 0 until read - 3) {
                    val b0 = headBytes[i].toInt() and 0xFF
                    val b1 = headBytes[i + 1].toInt() and 0xFF
                    val b2 = headBytes[i + 2].toInt() and 0xFF
                    val b3 = headBytes[i + 3].toInt() and 0xFF
                    if (b0 == 0x16 && b1 == 0x54 && b2 == 0xAE && b3 == 0x6B) hasTracks = true
                    if (b0 == 0x1F && b1 == 0x43 && b2 == 0xB6 && b3 == 0x75) hasCluster = true
                    if (hasTracks && hasCluster) break
                }
            }
            hasTracks && hasCluster
        } catch (_: Throwable) {
            false
        }
    }

    private suspend fun resolveLyrics(
        database: MusicDatabase,
        lyricsHelper: LyricsHelper?,
        song: Song,
    ): String? {
        return try {
            val dbLyrics = database.lyrics(song.id).firstOrNull()?.lyrics
            cleanLyricsForExport(dbLyrics)?.let { return it }

            val fetched = withTimeoutOrNull(METADATA_FETCH_TIMEOUT_MS) {
                lyricsHelper?.getLyrics(song.toMediaMetadata())?.lyrics
            }
            cleanLyricsForExport(fetched)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Timber.tag(TAG).d(t, "Could not resolve lyrics for export")
            null
        }
    }

    private fun cleanLyricsForExport(raw: String?): String? {
        if (raw.isNullOrBlank() || raw == LYRICS_NOT_FOUND) return null
        val cleaned = raw
            .replace("\r\n", "\n")
            .lineSequence()
            .filterNot { line ->
                val trimmed = line.trim()
                trimmed.startsWith("[provider:", ignoreCase = true) ||
                    trimmed.startsWith("[offset:", ignoreCase = true)
            }
            .map { line ->
                // Strip inline karaoke word-timing tags (<00:12.34>) while keeping standard line [00:12.34] LRC tags
                line.replace(Regex("""<\d{1,2}:\d{2}(?:\.\d{1,3})?>"""), "").trimEnd()
            }
            .joinToString("\n")
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()
        return cleaned.takeIf { it.isNotEmpty() && it != LYRICS_NOT_FOUND }
    }

    @OptIn(ExperimentalCoilApi::class)
    private suspend fun fetchCoverArtworkBytes(
        context: Context,
        thumbnailUrl: String?,
    ): ByteArray? {
        if (thumbnailUrl.isNullOrBlank()) return null
        return try {
            val parsed = thumbnailUrl.toUri()
            val scheme = parsed.scheme?.lowercase()
            if (scheme == "content" || scheme == "file") {
                val localBmp = LocalMediaArtworkFetcher.decodeLocalBitmap(context, parsed)
                if (localBmp != null) {
                    val out = ByteArrayOutputStream()
                    localBmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
                    localBmp.recycle()
                    return normalizeArtworkBytes(out.toByteArray())
                }
            }

            val candidates = buildCoverArtworkCandidates(thumbnailUrl)
            val diskCache = context.imageLoader.diskCache
            if (diskCache != null) {
                for (cacheKey in candidates) {
                    val cachedBytes = runCatching {
                        diskCache.openSnapshot(cacheKey)?.use { snapshot ->
                            snapshot.data.toFile()
                                .takeIf { it.exists() && it.length() > 0L }
                                ?.readBytes()
                        }
                    }.getOrNull()
                    if (cachedBytes != null && cachedBytes.isNotEmpty()) {
                        normalizeArtworkBytes(cachedBytes)?.let { return it }
                    }
                }
            }

            val networkCandidates = listOfNotNull(
                thumbnailUrl.resize(1080, 1080),
                thumbnailUrl.resize(600, 600),
                thumbnailUrl,
                candidates.lastOrNull(),
            ).distinct()

            withTimeoutOrNull(METADATA_FETCH_TIMEOUT_MS) {
                for (candidateUrl in networkCandidates) {
                    currentCoroutineContext().ensureActive()
                    val req = Request.Builder()
                        .url(candidateUrl)
                        .header("User-Agent", SPOOFED_AGENT)
                        .build()
                    val call = downloadClient.newCall(req)
                    val cancelHandle = currentCoroutineContext()[Job]?.invokeOnCompletion {
                        runCatching { call.cancel() }
                    }
                    val bytes = try {
                        call.execute().use { res ->
                            if (!res.isSuccessful) null
                            else res.body?.bytes()?.let { normalizeArtworkBytes(it) }
                        }
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Throwable) {
                        null
                    } finally {
                        cancelHandle?.dispose()
                    }
                    if (bytes != null && bytes.isNotEmpty()) {
                        return@withTimeoutOrNull bytes
                    }
                }
                null
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Timber.tag(TAG).d(t, "Artwork fetch failed")
            null
        }
    }

    private fun buildCoverArtworkCandidates(thumbnailUrl: String): List<String> {
        val list = mutableListOf(
            thumbnailUrl.resize(1200, 1200),
            thumbnailUrl.resize(1080, 1080),
            thumbnailUrl.resize(800, 800),
            thumbnailUrl.resize(600, 600),
            thumbnailUrl.resize(544, 544),
            thumbnailUrl.resize(512, 512),
            thumbnailUrl.resize(300, 300),
            thumbnailUrl,
        )
        val ytMatch = Regex("""(?:i\d?\.ytimg\.com/vi(?:_webp)?/)([A-Za-z0-9_-]{6,})""")
            .find(thumbnailUrl)
        val videoId = ytMatch?.groupValues?.getOrNull(1)
        if (!videoId.isNullOrBlank()) {
            list += "https://i.ytimg.com/vi/$videoId/maxresdefault.jpg"
            list += "https://i.ytimg.com/vi/$videoId/sddefault.jpg"
            list += "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        }
        return list.distinct()
    }

    private fun normalizeArtworkBytes(rawBytes: ByteArray): ByteArray? {
        if (rawBytes.isEmpty()) return null
        val bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return null
        return try {
            if (rawBytes.size <= 350 * 1024 && isJpeg(rawBytes) && bmp.width <= 1200 && bmp.height <= 1200) {
                rawBytes
            } else {
                val maxDim = 800
                val scaled = if (bmp.width > maxDim || bmp.height > maxDim) {
                    val scale = minOf(maxDim.toFloat() / bmp.width, maxDim.toFloat() / bmp.height)
                    val targetW = (bmp.width * scale).toInt().coerceAtLeast(1)
                    val targetH = (bmp.height * scale).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(bmp, targetW, targetH, true)
                } else {
                    bmp
                }
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 90, out)
                if (scaled !== bmp) scaled.recycle()
                out.toByteArray()
            }
        } finally {
            bmp.recycle()
        }
    }

    private fun isJpeg(bytes: ByteArray): Boolean =
        bytes.size >= 3 &&
            (bytes[0].toInt() and 0xFF) == 0xFF &&
            (bytes[1].toInt() and 0xFF) == 0xD8 &&
            (bytes[2].toInt() and 0xFF) == 0xFF
}
