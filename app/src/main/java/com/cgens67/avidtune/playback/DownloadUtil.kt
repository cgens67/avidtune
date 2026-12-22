package com.cgens67.avidtune.playback

import android.content.Context
import android.net.ConnectivityManager
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.media3.common.util.NotificationUtil
import androidx.media3.database.DatabaseProvider
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadNotificationHelper
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.AudioQuality
import com.cgens67.avidtune.constants.AudioQualityKey
import com.cgens67.avidtune.db.MusicDatabase
import com.cgens67.avidtune.db.entities.FormatEntity
import com.cgens67.avidtune.di.DownloadCache
import com.cgens67.avidtune.di.PlayerCache
import com.cgens67.avidtune.utils.YTPlayerUtils
import com.cgens67.avidtune.utils.enumPreference
import com.cgens67.innertube.YouTube
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import timber.log.Timber
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DownloadUtil
@Inject
constructor(
    @ApplicationContext context: Context,
    val database: MusicDatabase,
    val databaseProvider: DatabaseProvider,
    @DownloadCache val downloadCache: SimpleCache,
    @PlayerCache val playerCache: SimpleCache,
) {
    private val connectivityManager = context.getSystemService<ConnectivityManager>()!!
    private val audioQuality by enumPreference(context, AudioQualityKey, AudioQuality.AUTO)
    private val songUrlCache = ConcurrentHashMap<String, Pair<String, Long>>()
    private val streamHeadersByMediaId = ConcurrentHashMap<String, Map<String, String>>()
    private val defaultUserAgent =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private val dataSourceFactory =
        ResolvingDataSource.Factory(
            CacheDataSource
                .Factory()
                .setCache(playerCache)
                .setCacheWriteDataSinkFactory(null)
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
                .setUpstreamDataSourceFactory(
                    OkHttpDataSource.Factory(
                        OkHttpClient
                            .Builder()
                            .proxy(YouTube.proxy)
                            .proxyAuthenticator { _, response ->
                                YouTube.proxyAuth?.let { auth ->
                                    response.request.newBuilder()
                                        .header("Proxy-Authorization", auth)
                                        .build()
                                } ?: response.request
                            }
                            .retryOnConnectionFailure(true)
                            .connectTimeout(30, TimeUnit.SECONDS)
                            .readTimeout(30, TimeUnit.SECONDS)
                            .addInterceptor { chain ->
                                val req = chain.request()
                                val mediaId = req.header(HEADER_MEDIA_ID)
                                val host = req.url.host
                                val builder = req.newBuilder().removeHeader(HEADER_MEDIA_ID)

                                when {
                                    host.endsWith("saavncdn.com") || host.endsWith("jio.com") || host.endsWith("jiosaavn.com") -> {
                                        builder.header("Referer", "https://www.jiosaavn.com/")
                                        builder.header("Origin", "https://www.jiosaavn.com")
                                        if (req.header("User-Agent") == null) {
                                            builder.header("User-Agent", defaultUserAgent)
                                        }
                                    }
                                    host.endsWith("googlevideo.com") -> {
                                        val clientHeaders = mediaId?.let { streamHeadersByMediaId[it] }
                                            ?.takeIf { it.isNotEmpty() }
                                            ?: YTPlayerUtils.resolveMediaRequestHeaders(
                                                url = req.url,
                                                activeMediaId = mediaId,
                                            )
                                        if (clientHeaders.isNotEmpty()) {
                                            clientHeaders.forEach { (key, value) ->
                                                builder.header(key, value)
                                            }
                                        }
                                        if (clientHeaders.keys.none { it.equals("User-Agent", ignoreCase = true) }) {
                                            builder.header("User-Agent", defaultUserAgent)
                                        }
                                    }
                                    else -> {
                                        if (req.header("User-Agent") == null) {
                                            builder.header("User-Agent", defaultUserAgent)
                                        }
                                    }
                                }
                                chain.proceed(builder.build())
                            }
                            .build(),
                    ).setUserAgent(null)
                ),
        ) { dataSpec ->
            val mediaId = dataSpec.key ?: error("No media id")

            if (mediaId.startsWith("local:")) {
                return@Factory dataSpec.withUri(mediaId.removePrefix("local:").toUri())
            }
            if (mediaId.startsWith("content://") || mediaId.startsWith("file://")) {
                return@Factory dataSpec.withUri(mediaId.toUri())
            }

            if (dataSpec.uri.scheme == "http" || dataSpec.uri.scheme == "https") {
                val headers = streamHeadersByMediaId[mediaId].orEmpty() + mapOf(HEADER_MEDIA_ID to mediaId)
                return@Factory dataSpec.withAdditionalHeaders(headers)
            }

            songUrlCache[mediaId]?.takeIf { it.second > System.currentTimeMillis() }?.let { cached ->
                val headers = streamHeadersByMediaId[mediaId].orEmpty() + mapOf(HEADER_MEDIA_ID to mediaId)
                return@Factory dataSpec
                    .withUri(cached.first.toUri())
                    .withAdditionalHeaders(headers)
            }

            val isFullyCached = runCatching {
                val playerContentLength = ContentMetadata.getContentLength(playerCache.getContentMetadata(mediaId))
                playerContentLength > 0L && playerCache.isCached(mediaId, 0L, playerContentLength)
            }.getOrDefault(false)
            if (isFullyCached) {
                return@Factory dataSpec
            }

            val playbackData = runBlocking(Dispatchers.IO) {
                YTPlayerUtils.playerResponseForPlayback(
                    videoId = mediaId,
                    audioQuality = audioQuality,
                    connectivityManager = connectivityManager,
                    context = context,
                    requireProgressiveForDownload = true,
                )
            }.getOrThrow()

            if (playbackData.isLive || YTPlayerUtils.isHlsUrl(playbackData.streamUrl)) {
                throw IllegalStateException("Livestreams cannot be downloaded")
            }

            val format = playbackData.format
            val existingLoudness = runCatching {
                runBlocking(Dispatchers.IO) {
                    database.format(mediaId).first()?.loudnessDb
                }
            }.getOrNull()
            val loudnessDb = playbackData.audioConfig?.loudnessDb ?: existingLoudness

            runCatching {
                database.query {
                    upsert(
                        FormatEntity(
                            id = mediaId,
                            itag = format.itag,
                            mimeType = format.mimeType.substringBefore(";").trim(),
                            codecs = format.mimeType.split("codecs=").getOrNull(1)?.removeSurrounding("\"")?.trim() ?: "",
                            bitrate = format.bitrate,
                            sampleRate = format.audioSampleRate,
                            contentLength = format.contentLength ?: 0L,
                            loudnessDb = loudnessDb,
                            playbackUrl = playbackData.playbackTracking?.videostatsPlaybackUrl?.baseUrl
                        ),
                    )
                }
            }

            val streamUrl = playbackData.streamUrl
            val resolvedHeaders = playbackData.streamHeaders
            if (resolvedHeaders.isNotEmpty()) {
                streamHeadersByMediaId[mediaId] = resolvedHeaders
            }
            YTPlayerUtils.rememberPlaybackClient(context, mediaId, playbackData.clientName)

            songUrlCache[mediaId] =
                streamUrl to System.currentTimeMillis() + (playbackData.streamExpiresInSeconds * 1000L)

            val requestHeaders = mapOf(HEADER_MEDIA_ID to mediaId)
            dataSpec
                .withUri(streamUrl.toUri())
                .withAdditionalHeaders(requestHeaders)
        }

    val downloadNotificationHelper =
        DownloadNotificationHelper(context, ExoDownloadService.CHANNEL_ID)
    val downloadManager: DownloadManager =
        DownloadManager(
            context,
            databaseProvider,
            downloadCache,
            dataSourceFactory,
            Executor(Runnable::run)
        ).apply {
            maxParallelDownloads = 3
            addListener(
                ExoDownloadService.TerminalStateNotificationHelper(
                    context = context,
                    notificationHelper = downloadNotificationHelper,
                    nextNotificationId = ExoDownloadService.NOTIFICATION_ID + 1,
                ),
            )
        }
    val downloads = MutableStateFlow<Map<String, Download>>(emptyMap())

    fun getDownload(songId: String): Flow<Download?> = downloads.map { it[songId] }

    fun clearCachedUrl(mediaId: String) {
        songUrlCache.remove(mediaId)
        streamHeadersByMediaId.remove(mediaId)
    }

    fun clearAllCachedUrls(): Int {
        val count = songUrlCache.size + streamHeadersByMediaId.size
        songUrlCache.clear()
        streamHeadersByMediaId.clear()
        return count
    }

    init {
        runCatching {
            NotificationUtil.createNotificationChannel(
                context,
                ExoDownloadService.CHANNEL_ID,
                R.string.download,
                0,
                NotificationUtil.IMPORTANCE_LOW,
            )
        }
        val result = mutableMapOf<String, Download>()
        val cursor = downloadManager.downloadIndex.getDownloads()
        while (cursor.moveToNext()) {
            result[cursor.download.request.id] = cursor.download
        }
        downloads.value = result
        downloadManager.addListener(
            object : DownloadManager.Listener {
                override fun onDownloadChanged(
                    downloadManager: DownloadManager,
                    download: Download,
                    finalException: Exception?,
                ) {
                    val id = download.request.id
                    when (download.state) {
                        Download.STATE_FAILED -> {
                            songUrlCache.remove(id)
                            streamHeadersByMediaId.remove(id)
                            val httpCode = finalException?.let { ex ->
                                generateSequence<Throwable>(ex) { it.cause }
                                    .filterIsInstance<HttpDataSource.InvalidResponseCodeException>()
                                    .firstOrNull()
                                    ?.responseCode
                            }
                            if (httpCode in setOf(403, 404, 410)) {
                                val failedClient = YTPlayerUtils.getRememberedPlaybackClient(context, id)
                                    ?: YTPlayerUtils.getLastAttemptedClient(id)
                                YTPlayerUtils.markClientFailed(id, failedClient)
                                YTPlayerUtils.clearRememberedPlaybackClient(context, id)
                                YTPlayerUtils.clearStreamHeaders(id)
                                Timber.tag(TAG).w("Download HTTP $httpCode for $id (client=${failedClient ?: "unknown"}); cleared cached URL & marked client failed")
                            } else if (finalException != null) {
                                YTPlayerUtils.clearStreamHeaders(id)
                            }
                        }
                        Download.STATE_COMPLETED, Download.STATE_REMOVING -> {
                            streamHeadersByMediaId.remove(id)
                        }
                        else -> Unit
                    }
                    downloads.update { map ->
                        map.toMutableMap().apply {
                            set(id, download)
                        }
                    }
                }

                override fun onDownloadRemoved(
                    downloadManager: DownloadManager,
                    download: Download,
                ) {
                    val id = download.request.id
                    songUrlCache.remove(id)
                    streamHeadersByMediaId.remove(id)
                }
            },
        )
    }

    companion object {
        private const val TAG = "DownloadUtil"
        private const val HEADER_MEDIA_ID = "X-AvidTune-MediaId"
    }
}