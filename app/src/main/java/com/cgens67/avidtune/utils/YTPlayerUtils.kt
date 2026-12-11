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
import com.cgens67.innertube.models.YouTubeClient
import com.cgens67.innertube.models.response.PlayerResponse
import com.cgens67.innertube.pages.NewPipeUtils
import com.cgens67.jiosaavn.SaavnRepository
import com.cgens67.jiosaavn.matching.MatchQuery
import com.cgens67.jiosaavn.model.SaavnResolutionResult
import com.cgens67.jiosaavn.model.SaavnStreamTier
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.firstOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

object YTPlayerUtils {
    private const val logTag = "YTPlayerUtils"
    private const val CLIENT_REGISTRY_PREFS = "playback_client_registry"
    private const val MAX_CLIENT_REGISTRY_ENTRIES = 500

    const val CLIENT_ALTERNATIVE_STREAMS = "ALTERNATIVE_CLIENTS"
    const val CLIENT_JIOSAAVN = "JIOSAAVN"
    val SPECIAL_PLAYBACK_SOURCES = setOf(CLIENT_ALTERNATIVE_STREAMS, CLIENT_JIOSAAVN)

    private val trackMetadataCache = ConcurrentHashMap<String, MediaMetadata>()
    private val playbackClientCache = ConcurrentHashMap<String, String>()
    private val failedClientsByVideoId = ConcurrentHashMap<String, MutableSet<String>>()
    private val inFlightPlaybackRequests = ConcurrentHashMap<String, CompletableDeferred<Result<PlaybackData>>>()

    private fun normalizeClientKey(clientName: String?): String? {
        val raw = clientName?.trim()?.substringBefore(" (")?.trim()?.uppercase()?.takeIf { it.isNotBlank() }
            ?: return null
        return raw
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

    fun mediaHeadersForClient(client: YouTubeClient): Map<String, String> = buildMap {
        put("User-Agent", client.userAgent)
        when {
            client.clientName == "WEB_REMIX" -> {
                put("Origin", YouTubeClient.ORIGIN_YOUTUBE_MUSIC)
                put("Referer", YouTubeClient.REFERER_YOUTUBE_MUSIC)
            }
            client.clientName.startsWith("WEB") ||
                client.clientName == "MWEB" ||
                client.clientName.startsWith("TVHTML5") -> {
                put("Origin", YouTubeClient.ORIGIN_YOUTUBE)
                put("Referer", YouTubeClient.REFERER_YOUTUBE)
            }
        }
    }

    fun mediaHeadersForClientQueryParam(cParam: String?): Map<String, String> {
        val key = cParam?.trim()?.uppercase()?.takeIf { it.isNotBlank() } ?: return emptyMap()
        val matchedClient = when (key) {
            "VISIONOS" -> YouTubeClient.VISIONOS
            "IOS" -> YouTubeClient.IOS
            "ANDROID" -> YouTubeClient.ANDROID_NO_SDK
            "ANDROID_VR" -> YouTubeClient.ANDROID_VR_1_65_10
            "ANDROID_CREATOR" -> YouTubeClient.ANDROID_CREATOR
            "WEB_REMIX" -> YouTubeClient.WEB_REMIX
            "WEB" -> YouTubeClient.WEB
            "WEB_CREATOR" -> YouTubeClient.WEB_CREATOR
            "MWEB" -> YouTubeClient.MWEB
            "TVHTML5" -> YouTubeClient.TVHTML5
            "TVHTML5_SIMPLY" -> YouTubeClient.TVHTML5_SIMPLY
            "TVHTML5_SIMPLY_EMBEDDED_PLAYER" -> YouTubeClient.TVHTML5_SIMPLY_EMBEDDED_PLAYER
            else -> AVAILABLE_CLIENTS[key]
        } ?: return emptyMap()
        return mediaHeadersForClient(matchedClient)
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
    )

    val LIVE_PREFERRED_CLIENTS = listOf(
        "IOS",
        "TVHTML5",
        "WEB_REMIX",
        "WEB",
        "IPADOS",
        "MWEB",
        "TVHTML5_SIMPLY",
    )

    fun isHlsUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        return url.contains(".m3u8", ignoreCase = true) ||
            url.contains("/api/manifest/hls", ignoreCase = true) ||
            url.contains("/hls_playlist/", ignoreCase = true) ||
            url.contains("mime=application%2Fx-mpegurl", ignoreCase = true)
    }

    val AVAILABLE_CLIENTS = mapOf(
        "VISIONOS" to YouTubeClient.VISIONOS,
        "VISIONOS_0_1" to YouTubeClient.VISIONOS_0_1,
        "ANDROID_NO_SDK" to YouTubeClient.ANDROID_NO_SDK,
        "ANDROID_CREATOR" to YouTubeClient.ANDROID_CREATOR,
        "ANDROID_VR_1_43_32" to YouTubeClient.ANDROID_VR_1_43_32,
        "TVHTML5_SIMPLY_EMBEDDED_PLAYER" to YouTubeClient.TVHTML5_SIMPLY_EMBEDDED_PLAYER,
        "WEB_REMIX" to YouTubeClient.WEB_REMIX,
        "TVHTML5" to YouTubeClient.TVHTML5,
        "TVHTML5_SIMPLY" to YouTubeClient.TVHTML5_SIMPLY,
        "WEB_CREATOR" to YouTubeClient.WEB_CREATOR,
        "MWEB" to YouTubeClient.MWEB,
        "WEB" to YouTubeClient.WEB,
        "IOS" to YouTubeClient.IOS,
        "IPADOS" to YouTubeClient.IPADOS,
        "MOBILE" to YouTubeClient.MOBILE,
        "ANDROID_VR_NO_AUTH" to YouTubeClient.ANDROID_VR_NO_AUTH,
        "ANDROID_VR_1_65_10" to YouTubeClient.ANDROID_VR_1_65_10,
        "ANDROID_VR_1_61_48" to YouTubeClient.ANDROID_VR_1_61_48
    )

    val DEFAULT_CLIENT_FALLBACK_CHAIN = listOf(
        "VISIONOS",
        "VISIONOS_0_1",
        "ANDROID_NO_SDK",
        "ANDROID_CREATOR",
        "ANDROID_VR_1_43_32",
        "TVHTML5_SIMPLY_EMBEDDED_PLAYER",
        "WEB_REMIX",
        "TVHTML5",
        "TVHTML5_SIMPLY",
        "WEB_CREATOR",
        "MWEB",
        "WEB",
        "IOS",
        "IPADOS",
        "MOBILE",
        "ANDROID_VR_NO_AUTH",
        "ANDROID_VR_1_65_10",
        "ANDROID_VR_1_61_48",
        CLIENT_ALTERNATIVE_STREAMS,
        CLIENT_JIOSAAVN
    )

    fun getClientForName(name: String): YouTubeClient? = AVAILABLE_CLIENTS[name.trim().uppercase()]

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
    ): Result<PlaybackData> {
        val requestKey = "$videoId|${audioQuality.name}"
        val existingDeferred = inFlightPlaybackRequests[requestKey]
        if (existingDeferred != null && !existingDeferred.isCancelled) {
            return existingDeferred.await()
        }

        val deferred = CompletableDeferred<Result<PlaybackData>>()
        val raceWinner = inFlightPlaybackRequests.putIfAbsent(requestKey, deferred)
        if (raceWinner != null && !raceWinner.isCancelled) {
            return raceWinner.await()
        }

        return try {
            val result = executePlayerResponseForPlayback(
                videoId = videoId,
                playlistId = playlistId,
                audioQuality = audioQuality,
                connectivityManager = connectivityManager,
                context = context,
            )
            deferred.complete(result)
            result
        } catch (t: Throwable) {
            val failure = Result.failure<PlaybackData>(t)
            deferred.complete(failure)
            failure
        } finally {
            inFlightPlaybackRequests.remove(requestKey, deferred)
        }
    }

    private suspend fun executePlayerResponseForPlayback(
        videoId: String,
        playlistId: String? = null,
        audioQuality: AudioQuality,
        connectivityManager: ConnectivityManager?,
        context: Context = App.instance,
    ): Result<PlaybackData> = runCatching {
        val saavnEnabled = runCatching { context.dataStore[EnableSaavnStreamingKey] ?: false }.getOrDefault(false)
        val saavnQuality = runCatching {
            val raw = context.dataStore[SaavnAudioQualityKey] ?: SaavnAudioQuality.HIGH.name
            SaavnAudioQuality.valueOf(raw)
        }.getOrDefault(SaavnAudioQuality.HIGH)

        var saavnAttempted = false

        val isLoggedIn = YouTube.cookie != null
        val sessionId = if (isLoggedIn) YouTube.dataSyncId else YouTube.visitorData
        var cachedSignatureTimestamp: Int? = null
        var sigFetched = false
        var cachedWebPoToken: String? = null
        var poTokenFetched = false

        var successfulResponse: PlayerResponse? = null
        var chosenFormat: PlayerResponse.StreamingData.Format? = null
        var chosenStreamUrl: String? = null
        var chosenExpiresInSeconds: Int? = null
        var chosenClientName = ""
        var chosenIsLive = false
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
                    return@runCatching PlaybackData(
                        audioConfig = null,
                        videoDetails = null,
                        playbackTracking = null,
                        format = altFormat,
                        streamUrl = alt.streamUrl,
                        streamExpiresInSeconds = 21600,
                        clientName = alt.clientName,
                        musicVideoType = null,
                    )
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
                    )?.let { return@runCatching it }
                }
                continue
            }

            val client = AVAILABLE_CLIENTS[clientKey] ?: continue
            if (client.loginRequired && !isLoggedIn) {
                continue
            }

            if (!sigFetched && client.useSignatureTimestamp) {
                sigFetched = true
                cachedSignatureTimestamp = getSignatureTimestampOrNull(videoId)
            }

            val clientPoToken = if (client.useWebPoTokens) {
                if (!poTokenFetched) {
                    poTokenFetched = true
                    cachedWebPoToken = PoTokenGenerator.getWebClientPoToken(videoId, sessionId ?: "")?.playerRequestPoToken
                }
                cachedWebPoToken
            } else {
                null
            }

            Timber.tag(logTag).d("Attempting player fetch with client: $clientKey for videoId: $videoId")
            val playerResult = YouTube.player(
                videoId = videoId,
                playlistId = playlistId,
                client = client,
                signatureTimestamp = if (client.useSignatureTimestamp) cachedSignatureTimestamp else null,
                poToken = clientPoToken,
            )
            val playerRes = playerResult.getOrNull()

            if (playerRes == null) {
                val reason = playerResult.exceptionOrNull()?.message ?: "unknown error"
                Timber.tag(logTag).w("Client $clientKey failed ($reason), trying next client...")
                continue
            }

            if (cachedMetadataFallback == null && playerRes.videoDetails != null) {
                cachedMetadataFallback = playerRes.videoDetails
            }

            val isLiveMeta = playerRes.isLiveMetadata || playerRes.isActiveLiveStream
            if (isLiveMeta && !detectedLivestream) {
                detectedLivestream = true
                Timber.tag(logTag).i("Detected active livestream for videoId: $videoId via $clientKey; prioritizing HLS clients")
                for (hlsClient in LIVE_PREFERRED_CLIENTS.asReversed()) {
                    if (hlsClient !in attemptedClients && hlsClient !in effectiveExcluded) {
                        pendingClients.addFirst(hlsClient)
                    }
                }
            }

            val status = playerRes.playabilityStatus.status
            if (status != "OK") {
                Timber.tag(logTag).w("Client $clientKey unplayable: $status (${playerRes.playabilityStatus.reason}), trying next client...")
                continue
            }

            val isLiveStream = playerRes.isActiveLiveStream ||
                (detectedLivestream && !playerRes.streamingData?.hlsManifestUrl.isNullOrBlank())

            if (isLiveStream) {
                val hlsUrl = playerRes.streamingData?.hlsManifestUrl?.takeIf { it.isNotBlank() }
                if (hlsUrl != null) {
                    val hlsBitrate = playerRes.streamingData?.adaptiveFormats
                        ?.filter { it.isAudio || it.audioSampleRate != null }
                        ?.maxOfOrNull { it.bitrate }
                        ?.takeIf { it > 0 }
                        ?: playerRes.streamingData?.formats
                            ?.maxOfOrNull { it.bitrate }
                            ?.takeIf { it > 0 }
                        ?: 128_000
                    val hlsFormat = PlayerResponse.StreamingData.Format(
                        itag = 0,
                        url = hlsUrl,
                        mimeType = "application/x-mpegURL",
                        bitrate = hlsBitrate,
                        quality = "live",
                        qualityLabel = "LIVE",
                        averageBitrate = hlsBitrate,
                        audioQuality = "AUDIO_QUALITY_MEDIUM",
                        audioSampleRate = 48_000,
                        audioChannels = 2,
                        loudnessDb = playerRes.playerConfig?.audioConfig?.loudnessDb,
                    )
                    successfulResponse = playerRes
                    chosenFormat = hlsFormat
                    chosenStreamUrl = hlsUrl
                    chosenExpiresInSeconds = playerRes.streamingData?.expiresInSeconds?.takeIf { it > 0 } ?: 21600
                    chosenClientName = "$clientKey (Live)"
                    chosenIsLive = true
                    Timber.tag(logTag).i("Successfully obtained livestream HLS manifest using client: $chosenClientName")
                    break
                } else {
                    Timber.tag(logTag).w("Livestream playable on $clientKey without hlsManifestUrl, trying next HLS client...")
                    continue
                }
            }

            val clientHeaders = mediaHeadersForClient(client)
            val candidateFormats = findCandidateFormats(playerRes, audioQuality, connectivityManager)
            var rejectedByCdn = false
            for (candidate in candidateFormats) {
                val candidateUrl = findUrlOrNull(candidate, videoId)
                if (!candidateUrl.isNullOrBlank()) {
                    if (probeAudioStreamUrl(candidateUrl, clientHeaders)) {
                        chosenFormat = candidate
                        chosenStreamUrl = candidateUrl
                        break
                    } else {
                        rejectedByCdn = true
                    }
                }
            }

            if (chosenFormat != null && chosenStreamUrl != null) {
                successfulResponse = playerRes
                chosenExpiresInSeconds = playerRes.streamingData?.expiresInSeconds?.takeIf { it > 0 } ?: 21600
                chosenClientName = clientKey
                Timber.tag(logTag).i("Successfully obtained valid stream using client: $chosenClientName")
                break
            } else if (rejectedByCdn) {
                markClientFailed(videoId, clientKey)
                Timber.tag(logTag).w("All stream URLs from client $clientKey failed CDN probe, trying next client...")
            }
        }

        if (successfulResponse == null || chosenFormat == null || chosenStreamUrl == null) {
            if (!saavnAttempted && !detectedLivestream) {
                saavnAttempted = true
                Timber.tag(logTag).d("Attempting final JioSaavn fallback for videoId: $videoId")
                resolveJioSaavnPlayback(
                    videoId = videoId,
                    context = context,
                    saavnQuality = saavnQuality,
                    saavnEnabled = saavnEnabled,
                    preFetchedDetails = cachedMetadataFallback,
                )?.let { return@runCatching it }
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

        PlaybackData(
            audioConfig = successfulResponse.playerConfig?.audioConfig,
            videoDetails = successfulResponse.videoDetails,
            playbackTracking = successfulResponse.playbackTracking,
            format = chosenFormat,
            streamUrl = chosenStreamUrl,
            streamExpiresInSeconds = chosenExpiresInSeconds ?: 21600,
            clientName = chosenClientName,
            musicVideoType = successfulResponse.videoDetails?.musicVideoType,
            isLive = chosenIsLive,
        )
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
        val poToken = PoTokenGenerator.getWebClientPoToken(videoId, sessionId ?: "")?.playerRequestPoToken
        return YouTube.player(videoId, playlistId, client = YouTubeClient.WEB_REMIX, poToken = poToken)
    }

    suspend fun getAudioStreamsForExport(
        videoId: String,
        playlistId: String? = null
    ): Result<List<Pair<PlayerResponse.StreamingData.Format, String>>> = runCatching {
        val isLoggedIn = YouTube.cookie != null
        val sessionId = if (isLoggedIn) YouTube.dataSyncId else YouTube.visitorData
        var cachedSignatureTimestamp: Int? = null
        var sigFetched = false
        var cachedWebPoToken: String? = null
        var poTokenFetched = false

        val validStreams = mutableListOf<Pair<PlayerResponse.StreamingData.Format, String>>()
        val clientChain = getClientFallbackChain()

        for ((clientKey, client) in clientChain) {
            if (client.loginRequired && !isLoggedIn) continue
            val isWebOrTvClient = clientKey.startsWith("WEB") ||
                clientKey == "MWEB" ||
                clientKey.startsWith("TV")

            val signatureTimestamp = if (isWebOrTvClient) {
                if (!sigFetched) {
                    sigFetched = true
                    cachedSignatureTimestamp = getSignatureTimestampOrNull(videoId)
                }
                cachedSignatureTimestamp
            } else {
                null
            }

            val clientPoToken = if (clientKey == "WEB_REMIX" || clientKey == "WEB") {
                if (!poTokenFetched) {
                    poTokenFetched = true
                    cachedWebPoToken = PoTokenGenerator.getWebClientPoToken(videoId, sessionId ?: "")?.playerRequestPoToken
                }
                cachedWebPoToken
            } else {
                null
            }

            val response = YouTube.player(videoId, playlistId, client, signatureTimestamp, clientPoToken).getOrNull()

            if (response?.playabilityStatus?.status == "OK") {
                if (response.isActiveLiveStream) {
                    throw IllegalStateException("Livestreams cannot be exported")
                }
                val audioFormats = response.streamingData?.adaptiveFormats
                    ?.filter { it.isAudio } ?: emptyList()

                for (format in audioFormats) {
                    val url = findUrlOrNull(format, videoId) ?: continue
                    if (validStreams.none { it.first.itag == format.itag }) {
                        validStreams.add(format to url)
                    }
                }

                if (validStreams.isNotEmpty()) break
            }
        }

        if (validStreams.isEmpty()) {
            throw Exception("No valid audio streams found across all clients")
        }

        validStreams
    }

    private fun findCandidateFormats(
        playerResponse: PlayerResponse,
        audioQuality: AudioQuality,
        connectivityManager: ConnectivityManager?,
    ): List<PlayerResponse.StreamingData.Format> {
        val formats = (playerResponse.streamingData?.adaptiveFormats.orEmpty() +
            playerResponse.streamingData?.formats.orEmpty())
            .filter { it.isAudio || it.audioSampleRate != null || (it.bitrate > 0 && it.width == null) }
            .ifEmpty { return emptyList() }

        val isMetered = connectivityManager?.isActiveNetworkMetered ?: false

        return formats.sortedByDescending { format ->
            // Prefer streams with a direct URL first since NewPipe cipher extraction is not configured.
            val directUrlBonus = if (!format.url.isNullOrBlank()) 5_000_000 else 0
            val webmBonus = if (format.mimeType.startsWith("audio/webm")) 10_240 else 0
            directUrlBonus + when (audioQuality) {
                AudioQuality.AUTO -> {
                    val mult = if (isMetered) -1 else 1
                    (format.bitrate * mult) + webmBonus
                }
                AudioQuality.HIGH -> format.bitrate + webmBonus
                AudioQuality.MEDIUM -> {
                    val inTargetRange = format.bitrate in 61_000..120_000
                    val rangeBonus = if (inTargetRange) 1_000_000 else 0
                    val distancePenalty = abs(format.bitrate - 96_000)
                    rangeBonus - distancePenalty + webmBonus
                }
                AudioQuality.LOW -> -format.bitrate + webmBonus
            }
        }
    }

    private fun getSignatureTimestampOrNull(videoId: String): Int? {
        return NewPipeUtils.getSignatureTimestamp(videoId).getOrNull()
    }

    private fun findUrlOrNull(
        format: PlayerResponse.StreamingData.Format,
        videoId: String
    ): String? {
        if (!format.url.isNullOrBlank()) {
            return format.url
        }
        return NewPipeUtils.getStreamUrl(format, videoId).getOrNull()
    }
}