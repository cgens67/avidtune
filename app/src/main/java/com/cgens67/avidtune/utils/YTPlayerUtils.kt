package com.cgens67.avidtune.utils

import android.content.Context
import android.net.ConnectivityManager
import androidx.media3.common.PlaybackException
import com.cgens67.avidtune.App
import com.cgens67.avidtune.constants.AudioQuality
import com.cgens67.avidtune.constants.EnableSaavnStreamingKey
import com.cgens67.avidtune.constants.PlaybackClientOrderKey
import com.cgens67.avidtune.constants.SaavnAudioQuality
import com.cgens67.avidtune.constants.SaavnAudioQualityKey
import com.cgens67.avidtune.di.DatabaseEntryPoint
import com.cgens67.avidtune.models.MediaMetadata
import com.cgens67.avidtune.playback.AlternativeStreamClient
import com.cgens67.avidtune.utils.potoken.PoTokenGenerator
import com.cgens67.innertube.YouTube
import com.cgens67.innertube.models.ORIGIN_YOUTUBE
import com.cgens67.innertube.models.REFERER_YOUTUBE
import com.cgens67.innertube.models.response.PlayerResponse
import com.cgens67.jiosaavn.SaavnRepository
import com.cgens67.jiosaavn.matching.MatchQuery
import com.cgens67.jiosaavn.model.SaavnResolutionResult
import com.cgens67.jiosaavn.model.SaavnStreamTier
import com.metrolist.innertubex.extraction.AudioQuality as InnerTubeXAudioQuality
import com.metrolist.innertubex.extraction.ContentHints
import com.metrolist.innertubex.extraction.ExtractedStream
import com.metrolist.innertubex.extraction.PoTokenResult as InnerTubeXPoTokenResult
import com.metrolist.innertubex.extraction.TokenProvider
import com.metrolist.innertubex.extraction.TokenProviderCapabilities
import com.metrolist.innertubex.extraction.strategy.PoTokenProviderKind
import com.metrolist.innertubex.models.YouTubeClient
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.firstOrNull
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber
import java.util.concurrent.ConcurrentHashMap

object YTPlayerUtils {
    private const val logTag = "YTPlayerUtils"
    private const val CLIENT_REGISTRY_PREFS = "playback_client_registry"
    private const val MAX_CLIENT_REGISTRY_ENTRIES = 500

    const val CLIENT_ALTERNATIVE_STREAMS = "ALTERNATIVE_CLIENTS"
    const val CLIENT_JIOSAAVN = "JIOSAAVN"
    val SPECIAL_PLAYBACK_SOURCES = setOf(CLIENT_ALTERNATIVE_STREAMS, CLIENT_JIOSAAVN)

    private val trackMetadataCache = ConcurrentHashMap<String, MediaMetadata>()
    private val playbackClientCache = ConcurrentHashMap<String, String>()
    private val lastAttemptedClientByVideoId = ConcurrentHashMap<String, String>()
    private val streamHeadersByVideoId = ConcurrentHashMap<String, Map<String, String>>()
    @Volatile
    private var lastActiveStreamHeaders: Map<String, String> = emptyMap()
    private val failedClientsByVideoId = ConcurrentHashMap<String, MutableSet<String>>()
    private val playbackResolutionScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inFlightPlaybackRequests = ConcurrentHashMap<String, Deferred<Result<PlaybackData>>>()

    private fun normalizeClientKey(clientName: String?): String? {
        val cleaned = clientName
            ?.trim()
            ?.substringBefore(" (")
            ?.trim()
            ?.uppercase()
            ?.takeIf { it.isNotBlank() }
            ?: return null
        return cleaned.substringBefore("__").trim().takeIf { it.isNotBlank() }
    }

    fun getLastAttemptedClient(videoId: String?): String? {
        val vid = videoId?.takeIf { it.isNotBlank() } ?: return null
        return lastAttemptedClientByVideoId[vid]
    }

    fun clearStreamHeaders(videoId: String?) {
        val vid = videoId?.takeIf { it.isNotBlank() } ?: return
        streamHeadersByVideoId.remove(vid)
    }

    fun markClientFailed(videoId: String?, clientName: String?) {
        val vid = videoId?.takeIf { it.isNotBlank() } ?: return
        val key = normalizeClientKey(clientName) ?: return
        if (key == "OFFLINE" || key == "CACHED") return
        val set = failedClientsByVideoId.getOrPut(vid) { java.util.Collections.synchronizedSet(HashSet()) }
        set.add(key)
        if (failedClientsByVideoId.size > MAX_CLIENT_REGISTRY_ENTRIES) {
            val iterator = failedClientsByVideoId.keys.iterator()
            var removed = 0
            while (iterator.hasNext() && removed < 100) {
                iterator.next()
                iterator.remove()
                removed++
            }
        }
    }

    fun clearFailedClients(videoId: String?) {
        val vid = videoId?.takeIf { it.isNotBlank() } ?: return
        failedClientsByVideoId.remove(vid)
    }

    fun rememberPlaybackClient(context: Context = App.instance, videoId: String, clientName: String) {
        if (videoId.isBlank() || clientName.isBlank()) return
        playbackClientCache[videoId] = clientName
        if (playbackClientCache.size > MAX_CLIENT_REGISTRY_ENTRIES) {
            val iterator = playbackClientCache.keys.iterator()
            var removed = 0
            while (iterator.hasNext() && removed < 100) {
                iterator.next()
                iterator.remove()
                removed++
            }
        }
        runCatching {
            val prefs = context.applicationContext.getSharedPreferences(CLIENT_REGISTRY_PREFS, Context.MODE_PRIVATE)
            if (prefs.all.size > MAX_CLIENT_REGISTRY_ENTRIES) {
                prefs.edit().clear().putString(videoId, clientName).apply()
            } else {
                prefs.edit().putString(videoId, clientName).apply()
            }
        }
    }

    fun getRememberedPlaybackClient(context: Context = App.instance, videoId: String): String? {
        if (videoId.isBlank()) return null
        playbackClientCache[videoId]?.let { return it }
        return runCatching {
            val prefs = context.applicationContext.getSharedPreferences(CLIENT_REGISTRY_PREFS, Context.MODE_PRIVATE)
            prefs.getString(videoId, null)?.also { saved ->
                playbackClientCache[videoId] = saved
            }
        }.getOrNull()
    }

    fun clearRememberedPlaybackClient(context: Context = App.instance, videoId: String) {
        if (videoId.isBlank()) return
        playbackClientCache.remove(videoId)
        runCatching {
            context.applicationContext
                .getSharedPreferences(CLIENT_REGISTRY_PREFS, Context.MODE_PRIVATE)
                .edit()
                .remove(videoId)
                .apply()
        }
    }

    fun clearAllPlaybackCaches(context: Context = App.instance): Int {
        val total = playbackClientCache.size +
            lastAttemptedClientByVideoId.size +
            streamHeadersByVideoId.size +
            failedClientsByVideoId.size +
            inFlightPlaybackRequests.size
        playbackClientCache.clear()
        lastAttemptedClientByVideoId.clear()
        streamHeadersByVideoId.clear()
        lastActiveStreamHeaders = emptyMap()
        failedClientsByVideoId.clear()
        inFlightPlaybackRequests.values.forEach { deferred ->
            deferred.cancel()
        }
        inFlightPlaybackRequests.clear()
        runCatching {
            context.applicationContext
                .getSharedPreferences(CLIENT_REGISTRY_PREFS, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply()
        }
        return total
    }

    fun rememberTrackMetadata(metadata: MediaMetadata?) {
        if (metadata == null || metadata.id.isBlank() || metadata.title.isBlank()) return
        trackMetadataCache[metadata.id] = metadata
        if (trackMetadataCache.size > 300) {
            val iterator = trackMetadataCache.keys.iterator()
            var removed = 0
            while (iterator.hasNext() && removed < 60) {
                iterator.next()
                iterator.remove()
                removed++
            }
        }
    }

    private val httpClient = OkHttpClient.Builder()
        .proxy(YouTube.proxy)
        .proxyAuthenticator { _, response ->
            YouTube.proxyAuth?.let { auth ->
                response.request.newBuilder()
                    .header("Proxy-Authorization", auth)
                    .build()
            } ?: response.request
        }
        .build()

    private val probeClient = httpClient.newBuilder()
        .connectTimeout(4, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(4, java.util.concurrent.TimeUnit.SECONDS)
        .callTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
        .build()

    val tokenProvider: TokenProvider = object : TokenProvider {
        override val capabilities = TokenProviderCapabilities(
            providers = setOf(PoTokenProviderKind.WEB_BOTGUARD),
            usesWebView = true,
        )

        override suspend fun getPoToken(
            videoId: String,
            visitorData: String,
            cookie: String?,
        ): InnerTubeXPoTokenResult? {
            val sessionId = if (!cookie.isNullOrBlank()) {
                YouTube.dataSyncId?.takeIf { it.isNotBlank() } ?: visitorData
            } else {
                visitorData
            }
            if (sessionId.isBlank()) return null
            val generated = PoTokenGenerator.getPoTokenSuspending(videoId, sessionId) ?: return null
            return InnerTubeXPoTokenResult(
                playerRequestToken = generated.playerRequestPoToken,
                streamingDataToken = generated.streamingDataPoToken,
                visitorData = visitorData,
            )
        }
    }

    val BASE_EXCLUDED_CLIENTS = setOf(
        "VISIONOS_0_1",
        "VISIONOS_SABR",
        "ANDROID_VR_1_65_10",
        "ANDROID_VR_1_43_32",
        "ANDROID_VR_1_61_48",
        "ANDROID_VR_NO_AUTH",
        "ANDROID_VR_SABR",
        "ANDROID_VR",
        "IOS",
        "IOS_SABR",
        "IPADOS",
        "ANDROID",
        "ANDROID_NO_SDK",
        "ANDROID_SABR",
        "ANDROID_MUSIC",
        "ANDROID_CREATOR",
        "TVHTML5",
        "TVHTML5_SABR",
        "TVHTML5_DOWNGRADED",
        "TVHTML5_SIMPLY_EMBEDDED_PLAYER",
        "WEB_EMBEDDED_PLAYER",
        "WEB_SAFARI",
        "WEB_SAFARI_SABR",
        "MWEB",
        "MWEB_SABR",
        "MOBILE",
    )

    fun mediaHeadersForClient(client: YouTubeClient): Map<String, String> = buildMap {
        put("User-Agent", client.userAgent)
        when {
            client.clientName == "WEB_REMIX" -> {
                put("Origin", YouTubeClient.ORIGIN_YOUTUBE_MUSIC)
                put("Referer", YouTubeClient.REFERER_YOUTUBE_MUSIC)
            }
            client.clientName == "WEB_CREATOR" -> {
                put("Origin", "https://studio.youtube.com")
                put("Referer", "https://studio.youtube.com/")
            }
            client.clientName.startsWith("WEB") ||
                client.clientName.startsWith("TVHTML5") -> {
                put("Origin", YouTubeClient.ORIGIN_YOUTUBE)
                put("Referer", YouTubeClient.REFERER_YOUTUBE)
            }
        }
    }

    fun extractClientParam(url: okhttp3.HttpUrl): String? {
        url.queryParameter("c")?.trim()?.takeIf { it.isNotBlank() }?.let { return it }
        val segments = url.pathSegments
        val cIndex = segments.indexOfFirst { it.equals("c", ignoreCase = true) }
        if (cIndex >= 0 && cIndex + 1 < segments.size) {
            segments[cIndex + 1].trim().takeIf { it.isNotBlank() }?.let { return it }
        }
        return null
    }

    fun mediaHeadersForClientQueryParam(cParam: String?): Map<String, String> {
        val key = normalizeClientKey(cParam) ?: return emptyMap()
        val matchedClient = when (key) {
            "WEB_REMIX" -> YouTubeClient.WEB_REMIX
            "WEB" -> YouTubeClient.WEB
            "WEB_CREATOR" -> YouTubeClient.WEB_CREATOR
            "WEB_KIDS" -> YouTubeClient.WEB_KIDS
            "ANDROID_KIDS" -> YouTubeClient.ANDROID_KIDS
            "IOS_PRODUCER" -> YouTubeClient.IOS_PRODUCER
            "TVHTML5_SIMPLY" -> YouTubeClient.TVHTML5_SIMPLY
            "TVHTML5_SAMSUNG" -> YouTubeClient.TVHTML5_SAMSUNG
            "TVHTML5" -> YouTubeClient.TVHTML5_SIMPLY
            "VISIONOS" -> YouTubeClient.VISIONOS
            else -> AVAILABLE_CLIENTS[key]
        } ?: return emptyMap()
        return mediaHeadersForClient(matchedClient)
    }

    fun resolveMediaRequestHeaders(url: okhttp3.HttpUrl, activeMediaId: String?): Map<String, String> {
        val cParam = extractClientParam(url)
        val paramKey = normalizeClientKey(cParam)
        val paramHeaders = mediaHeadersForClientQueryParam(paramKey)
        val cachedForMedia = activeMediaId?.takeIf { it.isNotBlank() }?.let { streamHeadersByVideoId[it] }
        val activeClientKey = activeMediaId?.takeIf { it.isNotBlank() }?.let {
            normalizeClientKey(playbackClientCache[it] ?: lastAttemptedClientByVideoId[it])
        }
        return when {
            paramHeaders.isNotEmpty() && cachedForMedia != null && paramKey == activeClientKey -> {
                paramHeaders + cachedForMedia
            }
            paramHeaders.isNotEmpty() -> paramHeaders
            cachedForMedia != null -> cachedForMedia
            activeClientKey != null -> mediaHeadersForClientQueryParam(activeClientKey)
            else -> lastActiveStreamHeaders
        }
    }

    private fun probeAudioStreamUrl(url: String, headers: Map<String, String>): Boolean {
        return runCatching {
            val builder = Request.Builder()
                .url(url)
                .header("Range", "bytes=0-511")
            headers.forEach { (k, v) -> builder.header(k, v) }
            probeClient.newCall(builder.build()).execute().use { res ->
                val ok = res.code in 200..299 || res.code == 416
                if (!ok) {
                    Timber.tag(logTag).w("Stream CDN probe returned HTTP ${res.code} for host=${res.request.url.host}")
                }
                ok
            }
        }.getOrElse { e ->
            Timber.tag(logTag).w("Stream CDN probe failed: ${e.message}")
            false
        }
    }

    private fun extractFirstUriTag(line: String): String? {
        val idx = line.indexOf("URI=\"", ignoreCase = true)
        if (idx < 0) return null
        val start = idx + 5
        val end = line.indexOf('"', start)
        if (end <= start) return null
        return line.substring(start, end).trim().takeIf { it.isNotBlank() }
    }

    private fun probeHlsManifestUrl(url: String, headers: Map<String, String>): Boolean {
        return runCatching {
            fun fetchText(targetUrl: String): Pair<okhttp3.HttpUrl, String>? {
                val builder = Request.Builder().url(targetUrl)
                headers.forEach { (k, v) -> builder.header(k, v) }
                return probeClient.newCall(builder.build()).execute().use { res ->
                    if (!res.isSuccessful) {
                        Timber.tag(logTag).w("HLS manifest probe returned HTTP ${res.code} for host=${res.request.url.host}")
                        return null
                    }
                    val body = res.body?.string().orEmpty()
                    if (!body.contains("#EXTM3U")) {
                        Timber.tag(logTag).w("HLS manifest probe returned non-M3U8 payload for host=${res.request.url.host}")
                        return null
                    }
                    res.request.url to body
                }
            }

            val (masterUrl, masterBody) = fetchText(url) ?: return@runCatching false
            val masterLines = masterBody.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
            val nestedPlaylistUri = masterLines.firstNotNullOfOrNull { line ->
                if (line.startsWith("#EXT-X-MEDIA", ignoreCase = true)) {
                    extractFirstUriTag(line)
                } else {
                    null
                }
            } ?: run {
                val streamInfIdx = masterLines.indexOfFirst { it.startsWith("#EXT-X-STREAM-INF", ignoreCase = true) }
                if (streamInfIdx >= 0) {
                    masterLines.drop(streamInfIdx + 1).firstOrNull { !it.startsWith("#") }
                } else {
                    masterLines.firstOrNull { !it.startsWith("#") && isHlsUrl(it) }
                }
            }

            val (mediaUrl, mediaLines) = if (nestedPlaylistUri != null) {
                val resolvedNested = masterUrl.resolve(nestedPlaylistUri)?.toString()
                if (resolvedNested == null) {
                    masterUrl to masterLines
                } else {
                    val (u, body) = fetchText(resolvedNested) ?: return@runCatching false
                    u to body.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
                }
            } else {
                masterUrl to masterLines
            }

            val firstSegmentRaw = mediaLines.firstNotNullOfOrNull { line ->
                if (line.startsWith("#EXT-X-MAP", ignoreCase = true)) extractFirstUriTag(line) else null
            } ?: mediaLines.firstOrNull { !it.startsWith("#") }

            if (firstSegmentRaw != null) {
                val segmentUrl = mediaUrl.resolve(firstSegmentRaw)?.toString()
                if (segmentUrl != null && !probeAudioStreamUrl(segmentUrl, headers)) {
                    return@runCatching false
                }
            }
            true
        }.getOrElse { e ->
            Timber.tag(logTag).w("HLS manifest probe failed: ${e.message}")
            false
        }
    }

    data class PlaybackData(
        val audioConfig: PlayerResponse.PlayerConfig.AudioConfig?,
        val videoDetails: PlayerResponse.VideoDetails?,
        val playbackTracking: PlayerResponse.PlaybackTracking?,
        val format: PlayerResponse.StreamingData.Format,
        val streamUrl: String,
        val streamExpiresInSeconds: Int,
        val clientName: String = "",
        val musicVideoType: String? = null,
        val isLive: Boolean = false,
        val streamHeaders: Map<String, String> = emptyMap(),
    )

    val LIVE_PREFERRED_CLIENTS = listOf(
        "TVHTML5_SIMPLY",
        "VISIONOS",
        "IOS_PRODUCER",
        "WEB_CREATOR",
        "WEB_REMIX",
    )

    fun isHlsUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        return url.contains(".m3u8", ignoreCase = true) ||
            url.contains("/api/manifest/hls", ignoreCase = true) ||
            url.contains("/hls_playlist/", ignoreCase = true) ||
            url.contains("/hls_variant/", ignoreCase = true) ||
            url.contains("mime=application%2Fx-mpegurl", ignoreCase = true)
    }

    val AVAILABLE_CLIENTS = mapOf(
        "WEB_REMIX" to YouTubeClient.WEB_REMIX,
        "TVHTML5_SIMPLY" to YouTubeClient.TVHTML5_SIMPLY,
        "WEB_CREATOR" to YouTubeClient.WEB_CREATOR,
        "WEB_KIDS" to YouTubeClient.WEB_KIDS,
        "ANDROID_KIDS" to YouTubeClient.ANDROID_KIDS,
        "IOS_PRODUCER" to YouTubeClient.IOS_PRODUCER,
        "TVHTML5_SAMSUNG" to YouTubeClient.TVHTML5_SAMSUNG,
        "VISIONOS" to YouTubeClient.VISIONOS,
    )

    val DEFAULT_CLIENT_FALLBACK_CHAIN = listOf(
        "WEB_REMIX",
        "TVHTML5_SIMPLY",
        "WEB_CREATOR",
        "WEB_KIDS",
        "ANDROID_KIDS",
        "IOS_PRODUCER",
        "TVHTML5_SAMSUNG",
        "VISIONOS",
        CLIENT_ALTERNATIVE_STREAMS,
        CLIENT_JIOSAAVN,
    )

    fun getClientForName(name: String): YouTubeClient? {
        val key = name.trim().uppercase()
        return AVAILABLE_CLIENTS[key] ?: if (key == "WEB") YouTubeClient.WEB else null
    }

    fun getOrderedPlaybackKeys(context: Context = App.instance): List<String> {
        val validKeys = AVAILABLE_CLIENTS.keys + SPECIAL_PLAYBACK_SOURCES
        val saavnEnabled = runCatching { context.dataStore[EnableSaavnStreamingKey] ?: false }.getOrDefault(false)
        val orderStr = runCatching { context.dataStore[PlaybackClientOrderKey] }.getOrNull()
        val baseOrder = if (orderStr.isNullOrBlank()) {
            DEFAULT_CLIENT_FALLBACK_CHAIN
        } else {
            val saved = orderStr.split(",")
                .map { it.trim().uppercase() }
                .filter { it in validKeys }
            val savedSet = saved.toSet()
            val missing = DEFAULT_CLIENT_FALLBACK_CHAIN.filter { it !in savedSet }
            (saved + missing).distinct()
        }

        // When JioSaavn streaming is enabled, lock it cleanly at the top (#1) of fallback priority.
        return if (saavnEnabled) {
            listOf(CLIENT_JIOSAAVN) + baseOrder.filterNot { it == CLIENT_JIOSAAVN }
        } else {
            baseOrder
        }
    }

    fun getClientFallbackChain(): List<Pair<String, YouTubeClient>> {
        return getOrderedPlaybackKeys()
            .mapNotNull { key -> AVAILABLE_CLIENTS[key]?.let { key to it } }
    }

    suspend fun playerResponseForPlayback(
        videoId: String,
        playlistId: String? = null,
        audioQuality: AudioQuality,
        connectivityManager: ConnectivityManager?,
        context: Context = App.instance,
        requireProgressiveForDownload: Boolean = false,
    ): Result<PlaybackData> {
        val requestKey = "$videoId|${audioQuality.name}|dl=$requireProgressiveForDownload"
        while (true) {
            currentCoroutineContext().ensureActive()
            val existingDeferred = inFlightPlaybackRequests[requestKey]
            if (existingDeferred != null && !existingDeferred.isCancelled) {
                try {
                    return existingDeferred.await()
                } catch (ce: CancellationException) {
                    currentCoroutineContext().ensureActive()
                    inFlightPlaybackRequests.remove(requestKey, existingDeferred)
                    continue
                }
            }

            val deferred = playbackResolutionScope.async {
                executePlayerResponseForPlayback(
                    videoId = videoId,
                    playlistId = playlistId,
                    audioQuality = audioQuality,
                    connectivityManager = connectivityManager,
                    context = context,
                    requireProgressiveForDownload = requireProgressiveForDownload,
                )
            }
            val raceWinner = inFlightPlaybackRequests.putIfAbsent(requestKey, deferred)
            if (raceWinner != null) {
                deferred.cancel()
                if (!raceWinner.isCancelled) {
                    try {
                        return raceWinner.await()
                    } catch (ce: CancellationException) {
                        currentCoroutineContext().ensureActive()
                        inFlightPlaybackRequests.remove(requestKey, raceWinner)
                        continue
                    }
                }
                continue
            }

            deferred.invokeOnCompletion {
                inFlightPlaybackRequests.remove(requestKey, deferred)
            }
            try {
                return deferred.await()
            } catch (ce: CancellationException) {
                currentCoroutineContext().ensureActive()
                inFlightPlaybackRequests.remove(requestKey, deferred)
                continue
            }
        }
    }

    private suspend fun executePlayerResponseForPlayback(
        videoId: String,
        playlistId: String? = null,
        audioQuality: AudioQuality,
        connectivityManager: ConnectivityManager?,
        context: Context = App.instance,
        requireProgressiveForDownload: Boolean = false,
    ): Result<PlaybackData> = try {
        val saavnEnabled = runCatching { context.dataStore[EnableSaavnStreamingKey] ?: false }.getOrDefault(false)
        val saavnQuality = runCatching {
            val raw = context.dataStore[SaavnAudioQualityKey] ?: SaavnAudioQuality.HIGH.name
            SaavnAudioQuality.valueOf(raw)
        }.getOrDefault(SaavnAudioQuality.HIGH)

        var saavnAttempted = false

        val isLoggedIn = YouTube.cookie != null
        var resolvedPlaybackData: PlaybackData? = null
        var cachedMetadataFallback: PlayerResponse.VideoDetails? = null

        val orderedKeys = getOrderedPlaybackKeys(context)
        val excludedClients = failedClientsByVideoId[videoId]?.let { synchronized(it) { it.toSet() } }.orEmpty()
        val effectiveExcluded = if (excludedClients.isNotEmpty() && orderedKeys.none { it !in excludedClients }) {
            failedClientsByVideoId.remove(videoId)
            emptySet()
        } else {
            excludedClients
        }
        val pendingClients = ArrayDeque(orderedKeys)
        val attemptedClients = HashSet<String>()
        var detectedLivestream = com.cgens67.avidtune.playback.MusicService.instance?.isMediaLive(videoId) == true

        if (detectedLivestream) {
            for (hlsClient in LIVE_PREFERRED_CLIENTS.asReversed()) {
                if (hlsClient !in effectiveExcluded) {
                    pendingClients.addFirst(hlsClient)
                }
            }
        }

        val extractor = YouTube.extractor(tokenProvider)
        val mappedQuality = when (audioQuality) {
            AudioQuality.AUTO -> if (connectivityManager?.isActiveNetworkMetered == true) {
                InnerTubeXAudioQuality.LOW
            } else {
                InnerTubeXAudioQuality.AUTO
            }
            AudioQuality.HIGH -> InnerTubeXAudioQuality.HIGH
            AudioQuality.MEDIUM -> InnerTubeXAudioQuality.AUTO
            AudioQuality.LOW -> InnerTubeXAudioQuality.LOW
        }

        while (pendingClients.isNotEmpty()) {
            val clientKey = pendingClients.removeFirst()
            if (!attemptedClients.add(clientKey)) continue
            if (clientKey in effectiveExcluded) {
                Timber.tag(logTag).d("Skipping previously failed client $clientKey for videoId: $videoId")
                continue
            }

            if (clientKey == CLIENT_ALTERNATIVE_STREAMS) {
                if (detectedLivestream) continue
                Timber.tag(logTag).d("Attempting alternative stream clients (Piped/Invidious) for videoId: $videoId")
                val alt = AlternativeStreamClient.getStreamData(videoId, audioQuality)
                if (alt != null) {
                    val altFormat = PlayerResponse.StreamingData.Format(
                        itag = alt.itag,
                        url = alt.streamUrl,
                        mimeType = "${alt.mimeType}; codecs=\"${alt.codecs}\"",
                        bitrate = alt.bitrate,
                        width = null,
                        height = null,
                        contentLength = alt.contentLength.takeIf { it > 0L },
                        quality = "tiny",
                        fps = null,
                        qualityLabel = null,
                        averageBitrate = alt.bitrate,
                        audioQuality = "AUDIO_QUALITY_MEDIUM",
                        approxDurationMs = null,
                        audioSampleRate = alt.sampleRate,
                        audioChannels = 2,
                        loudnessDb = null,
                        lastModified = null,
                        signatureCipher = null,
                        cipher = null,
                        audioTrack = null,
                    )
                    return Result.success(PlaybackData(
                        audioConfig = null,
                        videoDetails = null,
                        playbackTracking = null,
                        format = altFormat,
                        streamUrl = alt.streamUrl,
                        streamExpiresInSeconds = 21600,
                        clientName = alt.clientName,
                        musicVideoType = null,
                    ))
                }
                continue
            }

            if (clientKey == CLIENT_JIOSAAVN) {
                if (detectedLivestream) continue
                if (!saavnAttempted) {
                    saavnAttempted = true
                    Timber.tag(logTag).d("Attempting JioSaavn playback for videoId: $videoId (enabled=$saavnEnabled)")
                    resolveJioSaavnPlayback(
                        videoId = videoId,
                        context = context,
                        saavnQuality = saavnQuality,
                        saavnEnabled = saavnEnabled,
                        preFetchedDetails = cachedMetadataFallback,
                    )?.let { return Result.success(it) }
                }
                continue
            }

            val client = AVAILABLE_CLIENTS[clientKey] ?: continue
            if (client.loginRequired && !isLoggedIn) {
                continue
            }

            lastAttemptedClientByVideoId[videoId] = clientKey
            Timber.tag(logTag).d("Attempting InnerTubeX extraction with client: $clientKey for videoId: $videoId")
            val hints = ContentHints(
                isLive = detectedLivestream.takeIf { it },
                playbackClientOverrideId = clientKey,
            ).withStreamCapabilities(
                allowHls = !requireProgressiveForDownload,
                allowSabr = false,
                allowBoundedRange = true,
                allowProgressive = requireProgressiveForDownload || clientKey == "IOS_PRODUCER",
                allowWebmVideo = false,
            )

            val stream: ExtractedStream = try {
                extractor.extract(
                    videoId = videoId,
                    hints = hints,
                    excludedClients = BASE_EXCLUDED_CLIENTS + effectiveExcluded,
                    audioQuality = mappedQuality,
                ) ?: continue
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Timber.tag(logTag).w("Client $clientKey failed (${t.message ?: t.javaClass.simpleName}), trying next client...")
                continue
            }

            val meta = stream.mediaMetadata
            if (cachedMetadataFallback == null && meta != null) {
                cachedMetadataFallback = PlayerResponse.VideoDetails(
                    videoId = videoId,
                    title = meta.title,
                    author = meta.author,
                    channelId = meta.channelId.orEmpty(),
                    lengthSeconds = meta.durationSeconds?.toString() ?: "0",
                    musicVideoType = meta.musicVideoType,
                    viewCount = meta.viewCount,
                    isLive = meta.isLive,
                )
            }

            val audioUrl = stream.audioUrl.takeIf { it.isNotBlank() } ?: continue
            val isHls = isHlsUrl(audioUrl)
            if (requireProgressiveForDownload && isHls) {
                if (meta?.isLive == true) {
                    detectedLivestream = true
                }
                Timber.tag(logTag).d("Skipping HLS stream from client $clientKey during download resolution for videoId: $videoId")
                continue
            }
            val streamIsLive = meta?.isLive == true || isHls
            if (streamIsLive && !detectedLivestream) {
                detectedLivestream = true
                if (!requireProgressiveForDownload) {
                    for (hlsClient in LIVE_PREFERRED_CLIENTS.asReversed()) {
                        if (hlsClient !in effectiveExcluded && hlsClient !in attemptedClients) {
                            pendingClients.addFirst(hlsClient)
                        }
                    }
                }
            }

            val rawClientName = stream.clientName.takeIf { it.isNotBlank() }
                ?: stream.profileId.substringBefore("__").takeIf { it.isNotBlank() }
                ?: clientKey
            val resolvedClientName = normalizeClientKey(rawClientName) ?: clientKey
            val probeHeaders = buildMap {
                putAll(mediaHeadersForClient(getClientForName(resolvedClientName) ?: client))
                putAll(stream.headers)
            }

            val streamReachable = if (streamIsLive) {
                probeHlsManifestUrl(audioUrl, probeHeaders)
            } else {
                probeAudioStreamUrl(audioUrl, probeHeaders)
            }
            if (!streamReachable) {
                markClientFailed(videoId, resolvedClientName)
                if (resolvedClientName != clientKey) {
                    markClientFailed(videoId, clientKey)
                }
                Timber.tag(logTag).w("Stream URL from client $resolvedClientName failed CDN probe (live=$streamIsLive), trying next client...")
                continue
            }

            lastAttemptedClientByVideoId[videoId] = resolvedClientName
            streamHeadersByVideoId[videoId] = probeHeaders
            lastActiveStreamHeaders = probeHeaders

            val baseMimeType = stream.mimeType?.takeIf { it.isNotBlank() }
                ?: if (streamIsLive) "application/x-mpegURL" else "audio/mp4"
            val fullMimeType = if (!stream.codecs.isNullOrBlank() && !baseMimeType.contains("codecs=", ignoreCase = true)) {
                """$baseMimeType; codecs="${stream.codecs}""""
            } else {
                baseMimeType
            }
            val format = PlayerResponse.StreamingData.Format(
                itag = stream.itag,
                url = audioUrl,
                mimeType = fullMimeType,
                bitrate = stream.bitrate ?: 128_000,
                contentLength = stream.contentLengthBytes,
                quality = if (streamIsLive) "live" else "",
                qualityLabel = if (streamIsLive) "LIVE" else null,
                averageBitrate = stream.bitrate,
                audioSampleRate = stream.sampleRate,
                audioChannels = 2,
                loudnessDb = stream.loudnessDb,
            )
            val audioConfig = stream.loudnessDb?.let { loudness ->
                PlayerResponse.PlayerConfig.AudioConfig(
                    loudnessDb = loudness,
                    perceptualLoudnessDb = stream.perceptualLoudnessDb,
                )
            }
            val videoDetails = meta?.let {
                PlayerResponse.VideoDetails(
                    videoId = videoId,
                    title = it.title,
                    author = it.author,
                    channelId = it.channelId.orEmpty(),
                    lengthSeconds = it.durationSeconds?.toString() ?: "0",
                    musicVideoType = it.musicVideoType,
                    viewCount = it.viewCount,
                    isLive = it.isLive,
                )
            }
            val playbackTracking = stream.playbackTracking?.let { pt ->
                PlayerResponse.PlaybackTracking(
                    videostatsPlaybackUrl = pt.playbackUrl?.let { PlayerResponse.PlaybackTracking.VideostatsPlaybackUrl(it) },
                    videostatsWatchtimeUrl = pt.watchtimeUrl?.let { PlayerResponse.PlaybackTracking.VideostatsWatchtimeUrl(it) },
                )
            }
            val expiresInSeconds = stream.expiresAt
                ?.let { ((it.toEpochMilliseconds() - System.currentTimeMillis()) / 1000L).toInt().coerceIn(60, 21600) }
                ?: 21600
            val displayClientName = if (streamIsLive) "$resolvedClientName (Live)" else resolvedClientName

            Timber.tag(logTag).i("Successfully obtained stream using InnerTubeX client: $displayClientName")
            resolvedPlaybackData = PlaybackData(
                audioConfig = audioConfig,
                videoDetails = videoDetails,
                playbackTracking = playbackTracking,
                format = format,
                streamUrl = audioUrl,
                streamExpiresInSeconds = expiresInSeconds,
                clientName = displayClientName,
                musicVideoType = meta?.musicVideoType,
                isLive = streamIsLive,
                streamHeaders = probeHeaders,
            )
            break
        }

        if (resolvedPlaybackData == null) {
            val (premiereFallback, upcomingReason) = resolvePremiereOrLiveFallback(
                videoId = videoId,
                playlistId = playlistId,
                requireProgressiveForDownload = requireProgressiveForDownload,
                isLoggedIn = isLoggedIn,
            )
            if (premiereFallback != null) {
                resolvedPlaybackData = premiereFallback
            } else if (!upcomingReason.isNullOrBlank()) {
                throw PlaybackException(
                    upcomingReason,
                    null,
                    PlaybackException.ERROR_CODE_REMOTE_ERROR
                )
            }
        }

        if (resolvedPlaybackData == null) {
            if (!saavnAttempted && !detectedLivestream) {
                saavnAttempted = true
                Timber.tag(logTag).d("Attempting final JioSaavn fallback for videoId: $videoId")
                resolveJioSaavnPlayback(
                    videoId = videoId,
                    context = context,
                    saavnQuality = saavnQuality,
                    saavnEnabled = saavnEnabled,
                    preFetchedDetails = cachedMetadataFallback,
                )?.let { return Result.success(it) }
            }
            val saavnHint = SaavnDiagnostics.getReportForMedia(videoId)?.summary
            val message = when {
                detectedLivestream -> "Unable to obtain livestream HLS manifest from any client"
                saavnEnabled && !saavnHint.isNullOrBlank() -> "Unable to obtain playback stream. JioSaavn: $saavnHint"
                else -> "Unable to obtain playback stream from any client (bot detection or restrictions)"
            }
            throw PlaybackException(
                message,
                null,
                PlaybackException.ERROR_CODE_REMOTE_ERROR
            )
        }

        Result.success(resolvedPlaybackData)
    } catch (e: CancellationException) {
        throw e
    } catch (t: Throwable) {
        Result.failure(t)
    }

    private suspend fun resolvePremiereOrLiveFallback(
        videoId: String,
        playlistId: String?,
        requireProgressiveForDownload: Boolean,
        isLoggedIn: Boolean,
    ): Pair<PlaybackData?, String?> {
        val clients = listOf(
            "TVHTML5_SIMPLY" to YouTubeClient.TVHTML5_SIMPLY,
            "WEB" to YouTubeClient.WEB,
            "WEB_CREATOR" to YouTubeClient.WEB_CREATOR,
            "WEB_REMIX" to YouTubeClient.WEB_REMIX,
        )
        val sessionId = if (isLoggedIn) YouTube.dataSyncId else YouTube.visitorData
        var poTokenResult: com.cgens67.avidtune.utils.potoken.PoTokenResult? = null
        var poTokenFetched = false
        var upcomingReason: String? = null

        for ((clientKey, client) in clients) {
            if (client.loginRequired && !isLoggedIn) continue
            val poToken = if (client.useWebPoTokens) {
                if (!poTokenFetched) {
                    poTokenFetched = true
                    poTokenResult = PoTokenGenerator.getPoTokenSuspending(videoId, sessionId ?: "")
                }
                poTokenResult?.playerRequestPoToken
            } else {
                null
            }

            val response = YouTube.player(
                videoId = videoId,
                playlistId = playlistId,
                client = client,
                poToken = poToken,
            ).getOrNull() ?: continue

            val status = response.playabilityStatus.status
            val reason = response.playabilityStatus.reason?.takeIf { it.isNotBlank() }
            if (status.equals("LIVE_STREAM_OFFLINE", ignoreCase = true) ||
                reason?.contains("premiere", ignoreCase = true) == true
            ) {
                if (upcomingReason == null) upcomingReason = reason
                continue
            }

            if (!status.equals("OK", ignoreCase = true)) continue

            val details = response.videoDetails
            val isPremiereContent = response.isUpcomingOrPremiere ||
                (details?.isLiveContent == true && (details.lengthSeconds.toLongOrNull() ?: 0L) > 0L)
            val isLiveLike = response.isActiveLiveStream || details?.isLive == true || isPremiereContent
            if (!isLiveLike) continue

            val headers = mediaHeadersForClient(client)
            val hlsUrl = response.streamingData?.hlsManifestUrl?.takeIf { it.isNotBlank() }
            if (hlsUrl != null && !requireProgressiveForDownload && probeHlsManifestUrl(hlsUrl, headers)) {
                lastAttemptedClientByVideoId[videoId] = clientKey
                streamHeadersByVideoId[videoId] = headers
                lastActiveStreamHeaders = headers

                val label = if (isPremiereContent && !response.isActiveLiveStream) {
                    "$clientKey (Premiere)"
                } else if (isPremiereContent) {
                    "$clientKey (Premiere Live)"
                } else {
                    "$clientKey (Live)"
                }
                val format = PlayerResponse.StreamingData.Format(
                    itag = 94,
                    url = hlsUrl,
                    mimeType = "application/x-mpegURL",
                    bitrate = 128_000,
                    quality = "live",
                    qualityLabel = if (isPremiereContent) "PREMIERE" else "LIVE",
                    audioChannels = 2,
                )
                return PlaybackData(
                    audioConfig = response.playerConfig?.audioConfig,
                    videoDetails = details,
                    playbackTracking = response.playbackTracking,
                    format = format,
                    streamUrl = hlsUrl,
                    streamExpiresInSeconds = response.streamingData?.expiresInSeconds?.coerceIn(60, 21600) ?: 21600,
                    clientName = label,
                    musicVideoType = details?.musicVideoType,
                    isLive = true,
                    streamHeaders = headers,
                ) to null
            }

            // Finished premieres still report isLiveContent=true but serve standard adaptive audio formats.
            val audioFormat = response.streamingData?.adaptiveFormats
                ?.filter { it.isAudio }
                ?.maxByOrNull { it.bitrate }
            if (audioFormat != null) {
                var url = resolveFormatUrl(audioFormat, videoId)
                val streamingPot = poTokenResult?.streamingDataPoToken
                if (url != null && client.useWebPoTokens && !streamingPot.isNullOrBlank() && !url.contains("pot=")) {
                    val separator = if (url.contains("?")) "&" else "?"
                    url = "$url${separator}pot=$streamingPot"
                }
                if (url != null && probeAudioStreamUrl(url, headers)) {
                    lastAttemptedClientByVideoId[videoId] = clientKey
                    streamHeadersByVideoId[videoId] = headers
                    lastActiveStreamHeaders = headers
                    return PlaybackData(
                        audioConfig = response.playerConfig?.audioConfig,
                        videoDetails = details,
                        playbackTracking = response.playbackTracking,
                        format = audioFormat.copy(url = url),
                        streamUrl = url,
                        streamExpiresInSeconds = response.streamingData?.expiresInSeconds?.coerceIn(60, 21600) ?: 21600,
                        clientName = clientKey,
                        musicVideoType = details?.musicVideoType,
                        isLive = false,
                        streamHeaders = headers,
                    ) to null
                }
            }
        }

        return null to upcomingReason
    }

    private suspend fun resolveJioSaavnPlayback(
        videoId: String,
        context: Context,
        saavnQuality: SaavnAudioQuality,
        saavnEnabled: Boolean,
        preFetchedDetails: PlayerResponse.VideoDetails? = null,
    ): PlaybackData? {
        var resolvedTitle = ""
        var resolvedArtists: List<String> = emptyList()

        return try {
            SaavnRepository.configureProxy(YouTube.proxy, YouTube.proxyAuth)

            val cachedMeta = trackMetadataCache[videoId]
            val dbSong = runCatching {
                val db = EntryPointAccessors.fromApplication(
                    context.applicationContext,
                    DatabaseEntryPoint::class.java
                ).musicDatabase()
                db.song(videoId).firstOrNull()
            }.getOrNull()

            var title = cachedMeta?.title?.trim().takeIf { !it.isNullOrBlank() }
                ?: dbSong?.song?.title?.trim().orEmpty()
            var artists = cachedMeta?.artists?.map { it.name }?.filter { it.isNotBlank() }.orEmpty()
                .ifEmpty { dbSong?.artists?.map { it.name }?.filter { it.isNotBlank() }.orEmpty() }
            var album = cachedMeta?.album?.title?.takeIf { it.isNotBlank() }
                ?: dbSong?.album?.title
                ?: dbSong?.song?.albumName
            var durationSec = cachedMeta?.duration?.takeIf { it > 0 }
                ?: dbSong?.song?.duration?.takeIf { it > 0 }
            var artistsAreLikelyUploader = false

            if (title.isBlank() && preFetchedDetails != null) {
                title = preFetchedDetails.title.orEmpty().trim()
                val preFetchedAuthor = preFetchedDetails.author?.trim()
                if (artists.isEmpty() && !preFetchedAuthor.isNullOrEmpty()) {
                    artists = listOf(preFetchedAuthor)
                    artistsAreLikelyUploader = true
                }
                if (durationSec == null) {
                    durationSec = preFetchedDetails.lengthSeconds.toIntOrNull()?.takeIf { it > 0 }
                }
            }

            if (title.isBlank()) {
                val queueSong = YouTube.queue(listOf(videoId)).getOrNull()?.firstOrNull()
                if (queueSong != null) {
                    title = queueSong.title.trim()
                    if (artists.isEmpty()) {
                        artists = queueSong.artists.map { it.name }.filter { it.isNotBlank() }
                        artistsAreLikelyUploader = false
                    }
                    if (album.isNullOrBlank()) {
                        album = queueSong.album?.name
                    }
                    if (durationSec == null) {
                        durationSec = queueSong.duration?.takeIf { it > 0 }
                    }
                }
            }

            if (title.isBlank()) {
                val mediaInfo = YouTube.getMediaInfo(videoId).getOrNull()
                if (mediaInfo != null) {
                    title = mediaInfo.title.orEmpty().trim()
                    val mediaAuthor = mediaInfo.author?.trim()
                    if (artists.isEmpty() && !mediaAuthor.isNullOrEmpty()) {
                        artists = listOf(mediaAuthor)
                        artistsAreLikelyUploader = true
                    }
                }
            }

            if (title.isBlank()) {
                val meta = playerResponseForMetadata(videoId).getOrNull()?.videoDetails
                if (meta != null) {
                    title = meta.title.orEmpty().trim()
                    val metaAuthor = meta.author?.trim()
                    if (artists.isEmpty() && !metaAuthor.isNullOrEmpty()) {
                        artists = listOf(metaAuthor)
                        artistsAreLikelyUploader = true
                    }
                    if (durationSec == null) {
                        durationSec = meta.lengthSeconds.toIntOrNull()?.takeIf { it > 0 }
                    }
                }
            }

            resolvedTitle = title
            resolvedArtists = artists

            if (title.isBlank()) {
                SaavnDiagnostics.reportFailure(
                    videoId = videoId,
                    trackTitle = "",
                    artists = emptyList(),
                    stage = "METADATA",
                    summary = "Could not resolve track title/artist metadata for JioSaavn search",
                    details = "Queue cache, local Room DB, YouTube.queue, getMediaInfo, and WEB_REMIX metadata all returned blank title for videoId=$videoId.",
                    notifyUser = saavnEnabled,
                )
                return null
            }

            val tier = when (saavnQuality) {
                SaavnAudioQuality.HIGH -> SaavnStreamTier.HIGH_320
                SaavnAudioQuality.MEDIUM -> SaavnStreamTier.MEDIUM_160
                SaavnAudioQuality.LOW -> SaavnStreamTier.LOW_96
            }

            val resolution = SaavnRepository.resolvePlaybackStreamDetailed(
                videoId = videoId,
                query = MatchQuery(
                    title = title,
                    artists = artists,
                    album = album,
                    durationSeconds = durationSec,
                    isExplicit = cachedMeta?.explicit?.takeIf { it },
                    isVideo = cachedMeta?.isVideo == true,
                    artistsAreLikelyUploader = artistsAreLikelyUploader,
                ),
                tier = tier,
            )

            val resolved = when (resolution) {
                is SaavnResolutionResult.Success -> resolution.stream
                is SaavnResolutionResult.Failure -> {
                    SaavnDiagnostics.reportFailure(
                        videoId = videoId,
                        trackTitle = title,
                        artists = artists,
                        stage = resolution.stage,
                        summary = resolution.summary,
                        details = resolution.details,
                        cause = resolution.cause,
                        notifyUser = saavnEnabled,
                    )
                    return null
                }
            }

            SaavnDiagnostics.clearReportForMedia(videoId)

            val contentLength = if (resolved.durationSeconds > 0 && resolved.bitrateBps > 0) {
                resolved.durationSeconds.toLong() * (resolved.bitrateBps / 8L)
            } else {
                null
            }
            val itag = when (resolved.tier) {
                SaavnStreamTier.HIGH_320 -> 141
                SaavnStreamTier.MEDIUM_160 -> 140
                SaavnStreamTier.LOW_96 -> 139
            }

            val format = PlayerResponse.StreamingData.Format(
                itag = itag,
                url = resolved.streamUrl,
                mimeType = "audio/mp4; codecs=\"mp4a.40.2\"",
                bitrate = resolved.bitrateBps,
                width = null,
                height = null,
                contentLength = contentLength,
                quality = if (resolved.tier == SaavnStreamTier.HIGH_320) "high" else "medium",
                fps = null,
                qualityLabel = null,
                averageBitrate = resolved.bitrateBps,
                audioQuality = "AUDIO_QUALITY_HIGH",
                approxDurationMs = (resolved.durationSeconds.takeIf { it > 0 }?.times(1000L))?.toString(),
                audioSampleRate = resolved.sampleRate,
                audioChannels = 2,
                loudnessDb = null,
                lastModified = null,
                signatureCipher = null,
                cipher = null,
                audioTrack = null,
            )

            Timber.tag(logTag).i("Resolved JioSaavn stream (${resolved.tier.bitrateKbps} kbps) for videoId: $videoId")

            PlaybackData(
                audioConfig = null,
                videoDetails = null,
                playbackTracking = null,
                format = format,
                streamUrl = resolved.streamUrl,
                streamExpiresInSeconds = 21600,
                clientName = "JioSaavn (${resolved.tier.bitrateKbps} kbps)",
                musicVideoType = null,
                streamHeaders = mapOf(
                    "Referer" to "https://www.jiosaavn.com/",
                    "Origin" to "https://www.jiosaavn.com",
                ),
            )
        } catch (t: Throwable) {
            SaavnDiagnostics.reportFailure(
                videoId = videoId,
                trackTitle = resolvedTitle,
                artists = resolvedArtists,
                stage = "UNEXPECTED",
                summary = "Unexpected JioSaavn error: ${t.message ?: t.javaClass.simpleName}",
                details = "Exception while resolving JioSaavn stream for videoId=$videoId",
                cause = t,
                notifyUser = saavnEnabled,
            )
            null
        }
    }

    private fun probeContentLength(url: String, durationSec: Int? = null, bitrateBps: Int? = null): Long? {
        val calculated = if (durationSec != null && durationSec > 0 && bitrateBps != null && bitrateBps > 0) {
            (durationSec.toLong() * (bitrateBps / 8L))
        } else null

        val probed = runCatching {
            val req = Request.Builder()
                .url(url)
                .head()
                .header("Referer", "https://www.jiosaavn.com/")
                .header("Origin", "https://www.jiosaavn.com")
                .build()
            httpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use null
                res.header("Content-Length")?.toLongOrNull()?.takeIf { it > 0L }
            }
        }.getOrNull()

        return probed ?: calculated
    }

    suspend fun playerResponseForMetadata(
        videoId: String,
        playlistId: String? = null,
    ): Result<PlayerResponse> {
        val sessionId = if (YouTube.cookie != null) YouTube.dataSyncId else YouTube.visitorData
        val poToken = PoTokenGenerator.getPoTokenSuspending(videoId, sessionId ?: "")?.playerRequestPoToken
        return YouTube.player(videoId, playlistId, client = YouTubeClient.WEB_REMIX, poToken = poToken)
    }

    data class ExportAudioStream(
        val format: PlayerResponse.StreamingData.Format,
        val url: String,
        val headers: Map<String, String>,
    )

    suspend fun getAudioStreamsForExport(
        videoId: String,
        playlistId: String? = null
    ): Result<List<Pair<PlayerResponse.StreamingData.Format, String>>> =
        getAudioStreamsForExportWithHeaders(videoId, playlistId)
            .map { streams -> streams.map { it.format to it.url } }

    suspend fun getAudioStreamsForExportWithHeaders(
        videoId: String,
        playlistId: String? = null
    ): Result<List<ExportAudioStream>> = runCatching {
        val isLoggedIn = YouTube.cookie != null
        val sessionId = if (isLoggedIn) YouTube.dataSyncId else YouTube.visitorData
        var cachedSignatureTimestamp: Int? = null
        var sigFetched = false
        var cachedPoTokenResult: com.cgens67.avidtune.utils.potoken.PoTokenResult? = null
        var poTokenFetched = false

        val validStreams = mutableListOf<ExportAudioStream>()
        val clientChain = getClientFallbackChain()

        for ((clientKey, client) in clientChain) {
            if (client.loginRequired && !isLoggedIn) continue

            val signatureTimestamp = if (client.useSignatureTimestamp) {
                if (!sigFetched) {
                    sigFetched = true
                    cachedSignatureTimestamp = YouTube.getSignatureTimestamp(videoId)
                }
                cachedSignatureTimestamp
            } else {
                null
            }

            val poTokenResult = if (client.useWebPoTokens) {
                if (!poTokenFetched) {
                    poTokenFetched = true
                    cachedPoTokenResult = PoTokenGenerator.getPoTokenSuspending(videoId, sessionId ?: "")
                }
                cachedPoTokenResult
            } else {
                null
            }

            val response = YouTube.player(
                videoId = videoId,
                playlistId = playlistId,
                client = client,
                signatureTimestamp = signatureTimestamp,
                poToken = poTokenResult?.playerRequestPoToken,
            ).getOrNull()

            if (response?.playabilityStatus?.status == "OK") {
                if (response.isActiveLiveStream) {
                    throw IllegalStateException("Livestreams cannot be exported")
                }
                val audioFormats = response.streamingData?.adaptiveFormats
                    ?.filter { it.isAudio } ?: emptyList()

                val clientHeaders = mediaHeadersForClient(client)
                val candidates = mutableListOf<ExportAudioStream>()
                for (format in audioFormats) {
                    var url = resolveFormatUrl(format, videoId) ?: continue
                    val streamingPot = poTokenResult?.streamingDataPoToken
                    if (client.useWebPoTokens && !streamingPot.isNullOrBlank() && !url.contains("pot=")) {
                        val separator = if (url.contains("?")) "&" else "?"
                        url = "$url${separator}pot=$streamingPot"
                    }
                    if (candidates.none { it.format.itag == format.itag }) {
                        candidates.add(ExportAudioStream(format = format, url = url, headers = clientHeaders))
                    }
                }

                if (candidates.isNotEmpty()) {
                    val sampleCandidate = candidates.firstOrNull { it.format.itag == 140 }
                        ?: candidates.maxByOrNull { it.format.bitrate }
                        ?: candidates.first()
                    val sampleUrl = sampleCandidate.url
                    val resolvedHeaders = sampleUrl.toHttpUrlOrNull()?.let { httpUrl ->
                        resolveMediaRequestHeaders(httpUrl, videoId).ifEmpty { clientHeaders }
                    } ?: clientHeaders

                    if (probeAudioStreamUrl(sampleUrl, resolvedHeaders)) {
                        lastAttemptedClientByVideoId[videoId] = clientKey
                        streamHeadersByVideoId[videoId] = resolvedHeaders
                        lastActiveStreamHeaders = resolvedHeaders
                        for (candidate in candidates) {
                            if (validStreams.none { it.format.itag == candidate.format.itag }) {
                                validStreams.add(candidate.copy(headers = resolvedHeaders))
                            }
                        }
                        break
                    } else {
                        markClientFailed(videoId, clientKey)
                        Timber.tag(logTag).w("Export stream URL from client $clientKey failed CDN probe, trying next client...")
                    }
                }
            }
        }

        if (validStreams.isEmpty()) {
            throw Exception("No valid audio streams found across all clients")
        }

        validStreams
    }

    private suspend fun resolveFormatUrl(
        format: PlayerResponse.StreamingData.Format,
        videoId: String,
    ): String? {
        return YouTube.deobfuscateFormatUrl(
            videoId = videoId,
            url = format.url,
            signatureCipher = format.signatureCipher,
            cipher = format.cipher,
        ) ?: format.url?.takeIf { it.isNotBlank() }
    }
}