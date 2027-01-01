package com.cgens67.innertube

import com.cgens67.innertube.models.MediaInfo
import com.cgens67.innertube.models.ORIGIN_YOUTUBE
import com.cgens67.innertube.models.REFERER_YOUTUBE
import com.cgens67.innertube.models.ReturnYouTubeDislikeResponse
import com.cgens67.innertube.models.YouTubeLocale
import com.cgens67.innertube.models.body.CreateCommentBody
import com.cgens67.innertube.models.body.CreateCommentReplyBody
import com.cgens67.innertube.models.body.GetLiveChatBody
import com.cgens67.innertube.models.body.PerformCommentActionBody
import com.cgens67.innertube.models.body.SendLiveChatMessageBody
import com.cgens67.innertube.models.body.toCommentContext
import com.cgens67.innertube.models.response.NextResponse
import com.cgens67.innertube.utils.parseCookieString
import com.cgens67.innertube.utils.sha1
import com.metrolist.innertubex.InnerTube as InnerTubeX
import com.metrolist.innertubex.InnerTubeHttpException
import com.metrolist.innertubex.models.YouTubeClient
import com.metrolist.innertubex.models.response.PlayerResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.compression.ContentEncoding
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.headers
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.Url
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.http.userAgent
import io.ktor.serialization.kotlinx.json.json
import io.ktor.utils.io.jvm.javaio.toByteReadChannel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.Proxy
import java.util.concurrent.TimeUnit

class InnerTube(
    client: HttpClient? = null,
) {
    private var configuredProxy: Proxy? = null
    private var configuredProxyAuth: String? = null
    private var httpClient = client ?: createClient()
    private var innerTubeX = InnerTubeX(httpClient)
    private var transportGeneration = 0L

    @OptIn(ExperimentalSerializationApi::class)
    private val decodeJson = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
        coerceInputValues = true
    }

    class ExtractionTransport internal constructor(
        val innerTube: InnerTubeX,
        val httpClient: HttpClient,
        val generation: Long,
    )

    var locale: YouTubeLocale
        get() = innerTubeX.locale
        set(value) {
            innerTubeX.locale = value
        }

    var visitorData: String?
        get() = innerTubeX.visitorData
        set(value) {
            innerTubeX.visitorData = value
        }

    var dataSyncId: String?
        get() = innerTubeX.dataSyncId
        set(value) {
            innerTubeX.dataSyncId = value
        }

    var authUser: String
        get() = innerTubeX.authUser
        set(value) {
            innerTubeX.authUser = value
        }

    var cookie: String?
        get() = innerTubeX.cookie
        set(value) {
            innerTubeX.cookie = value
        }

    var proxy: Proxy?
        get() = configuredProxy
        set(value) {
            if (configuredProxy == value) return
            configuredProxy = value
            recreateTransport()
        }

    var proxyAuth: String?
        get() = configuredProxyAuth
        set(value) {
            if (configuredProxyAuth == value) return
            configuredProxyAuth = value
            if (configuredProxy != null) recreateTransport()
        }

    var useLoginForBrowse: Boolean
        get() = innerTubeX.useLoginForBrowse
        set(value) {
            innerTubeX.useLoginForBrowse = value
        }

    @Synchronized
    private fun recreateTransport() {
        val session = innerTubeX.sessionSnapshot()
        innerTubeX.close()
        httpClient.close()
        httpClient = createClient()
        innerTubeX =
            InnerTubeX(httpClient).also { replacement ->
                replacement.locale = session.locale
                replacement.replaceSession(
                    cookie = session.cookie,
                    visitorData = session.visitorData,
                    dataSyncId = session.dataSyncId,
                    authUser = session.authUser,
                    useLoginForBrowse = session.useLoginForBrowse,
                )
                replacement.regionOverrideActive = session.regionOverrideActive
            }
        transportGeneration++
    }

    @Synchronized
    fun extractionTransport(): ExtractionTransport =
        ExtractionTransport(
            innerTube = innerTubeX,
            httpClient = httpClient,
            generation = transportGeneration,
        )

    @OptIn(ExperimentalSerializationApi::class)
    private fun createClient() =
        HttpClient(OkHttp) {
            expectSuccess = false

            install(ContentNegotiation) {
                json(
                    Json {
                        ignoreUnknownKeys = true
                        explicitNulls = false
                        encodeDefaults = true
                    },
                )
            }

            install(ContentEncoding) {
                gzip(0.9F)
                deflate(0.8F)
            }

            engine {
                config {
                    connectionPool(okhttp3.ConnectionPool(10, 5, TimeUnit.MINUTES))
                    connectTimeout(30, TimeUnit.SECONDS)
                    readTimeout(60, TimeUnit.SECONDS)
                    writeTimeout(60, TimeUnit.SECONDS)
                    protocols(listOf(okhttp3.Protocol.HTTP_2, okhttp3.Protocol.HTTP_1_1))
                    retryOnConnectionFailure(true)
                    cache(okhttp3.Cache(File(System.getProperty("java.io.tmpdir"), "http_cache"), 50L * 1024L * 1024L))
                    configuredProxy?.let(::proxy)
                    configuredProxyAuth?.let { auth ->
                        proxyAuthenticator { _, response ->
                            response.request
                                .newBuilder()
                                .header("Proxy-Authorization", auth)
                                .build()
                        }
                    }
                }
            }

            install(HttpTimeout) {
                requestTimeoutMillis = 60_000
                connectTimeoutMillis = 30_000
                socketTimeoutMillis = 60_000
            }

            defaultRequest {
                url("https://music.youtube.com/youtubei/v1/")
                header("Accept", "application/json")
                header("Cache-Control", "no-cache")
            }
        }

    suspend fun search(
        client: YouTubeClient,
        query: String? = null,
        params: String? = null,
        continuation: String? = null,
        setLogin: Boolean = false,
    ) = innerTubeX.search(client, query, params, continuation, setLogin = setLogin)

    suspend fun player(
        client: YouTubeClient,
        videoId: String,
        playlistId: String?,
        signatureTimestamp: Int?,
        poToken: String? = null,
    ) = innerTubeX.player(client, videoId, playlistId, signatureTimestamp, poToken)

    suspend fun registerPlayback(
        videoId: String,
        cpn: String,
        isHistoryEnabled: () -> Boolean = { true },
    ): Boolean {
        val transport = innerTubeX
        val session = transport.sessionSnapshot()
        if (videoId.isBlank() || session.cookie.isNullOrBlank() || !isHistoryEnabled()) return false

        val candidateClients = listOf(
            YouTubeClient.WEB_REMIX,
            YouTubeClient.WEB,
        )

        for (candidateClient in candidateClients) {
            if (transport !== innerTubeX || transport.sessionSnapshot() != session || !isHistoryEnabled()) {
                return false
            }

            val playerHttpResponse = try {
                transport.playerWithSessionBound(
                    client = candidateClient,
                    videoId = videoId,
                    playlistId = null,
                    signatureTimestamp = null,
                    poToken = null,
                    requestVisitorData = null,
                    requestSession = session,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (candidateClient == YouTubeClient.WEB_REMIX) throw e
                continue
            }

            if (!playerHttpResponse.status.isSuccess()) {
                if (candidateClient == YouTubeClient.WEB_REMIX) {
                    playerHttpResponse.requireSuccess("playbackTracking")
                } else {
                    playerHttpResponse.bodyAsChannel().cancel(null)
                    continue
                }
            }

            val response = playerHttpResponse.body<PlayerResponse>()
            val trackingUrl = response.playbackTracking?.videostatsPlaybackUrl?.baseUrl?.takeIf { it.isNotBlank() }
                ?: continue

            require(Url(trackingUrl).encodedPath == "/api/stats/playback") { "Invalid playback tracking URL" }
            if (transport !== innerTubeX || transport.sessionSnapshot() != session || !isHistoryEnabled()) return false

            transport.registerPlaybackWithSession(
                client = candidateClient,
                url = trackingUrl,
                cpn = cpn,
                playlistId = null,
                requestSession = session,
            ).requireSuccess("registerPlayback")
            return true
        }

        return false
    }

    suspend fun browse(
        client: YouTubeClient,
        browseId: String? = null,
        params: String? = null,
        continuation: String? = null,
        setLogin: Boolean = false,
    ) = innerTubeX.browse(client, browseId, params, continuation, setLogin)

    suspend fun next(
        client: YouTubeClient,
        videoId: String?,
        playlistId: String?,
        playlistSetVideoId: String?,
        index: Int?,
        params: String?,
        continuation: String? = null,
    ) = innerTubeX.next(client, videoId, playlistId, playlistSetVideoId, index, params, continuation)

    suspend fun feedback(
        client: YouTubeClient,
        tokens: List<String>,
    ) = innerTubeX.feedback(client, tokens).requireSuccess("feedback")

    suspend fun getSearchSuggestions(
        client: YouTubeClient,
        input: String,
    ) = innerTubeX.getSearchSuggestions(client, input, setLogin = false)

    suspend fun getQueue(
        client: YouTubeClient,
        videoIds: List<String>?,
        playlistId: String?,
    ) = innerTubeX.getQueue(client, videoIds, playlistId)

    suspend fun getTranscript(
        client: YouTubeClient,
        videoId: String,
    ) = innerTubeX.getTranscript(client, videoId)

    suspend fun fetchFreshVisitorData() = innerTubeX.fetchFreshVisitorData()

    suspend fun accountMenu(client: YouTubeClient) = innerTubeX.accountMenu(client).requireSuccess("accountMenu")

    suspend fun accountsList() = innerTubeX.accountsList(YouTubeClient.WEB).requireSuccess("accountsList")

    suspend fun likeVideo(
        client: YouTubeClient,
        videoId: String,
    ) = innerTubeX.likeVideo(client, videoId).requireSuccess("likeVideo")

    suspend fun unlikeVideo(
        client: YouTubeClient,
        videoId: String,
    ) = innerTubeX.unlikeVideo(client, videoId).requireSuccess("unlikeVideo")

    suspend fun subscribeChannel(
        client: YouTubeClient,
        channelId: String,
        params: String? = null,
    ) = innerTubeX.subscribeChannel(client, channelId, params).requireSuccess("subscribeChannel")

    suspend fun unsubscribeChannel(
        client: YouTubeClient,
        channelId: String,
        params: String? = null,
    ) = innerTubeX.unsubscribeChannel(client, channelId, params).requireSuccess("unsubscribeChannel")

    suspend fun likePlaylist(
        client: YouTubeClient,
        playlistId: String,
    ) = innerTubeX.likePlaylist(client, playlistId).requireSuccess("likePlaylist")

    suspend fun unlikePlaylist(
        client: YouTubeClient,
        playlistId: String,
    ) = innerTubeX.unlikePlaylist(client, playlistId).requireSuccess("unlikePlaylist")

    suspend fun addToPlaylist(
        client: YouTubeClient,
        playlistId: String,
        videoId: String,
    ) = innerTubeX.addToPlaylist(client, playlistId, videoId).requireSuccess("addToPlaylist")

    suspend fun addPlaylistToPlaylist(
        client: YouTubeClient,
        playlistId: String,
        addedPlaylistId: String,
    ) = innerTubeX.addPlaylistToPlaylist(client, playlistId, addedPlaylistId).requireSuccess("addPlaylistToPlaylist")

    suspend fun removeFromPlaylist(
        client: YouTubeClient,
        playlistId: String,
        videoId: String,
        setVideoId: String,
    ) = innerTubeX.removePlaylistSong(client, playlistId, setVideoId, videoId).requireSuccess("removeFromPlaylist")

    suspend fun moveSongPlaylist(
        client: YouTubeClient,
        playlistId: String,
        setVideoId: String,
        successorSetVideoId: String?,
    ) = innerTubeX.movePlaylistSong(client, playlistId, setVideoId, successorSetVideoId).requireSuccess("moveSongPlaylist")

    suspend fun createPlaylist(
        client: YouTubeClient,
        title: String,
    ) = innerTubeX.createPlaylist(client, title).requireSuccess("createPlaylist")

    suspend fun renamePlaylist(
        client: YouTubeClient,
        playlistId: String,
        name: String,
    ) = innerTubeX.renamePlaylist(client, playlistId, name).requireSuccess("renamePlaylist")

    suspend fun setPlaylistThumbnail(
        client: YouTubeClient,
        playlistId: String,
        image: ByteArray,
    ) = innerTubeX.setPlaylistThumbnail(client, playlistId, image).requireSuccess("setPlaylistThumbnail")

    suspend fun removePlaylistThumbnail(
        client: YouTubeClient,
        playlistId: String,
    ) = innerTubeX.removePlaylistThumbnail(client, playlistId).requireSuccess("removePlaylistThumbnail")

    suspend fun deletePlaylist(
        client: YouTubeClient,
        playlistId: String,
    ) = innerTubeX.deletePlaylist(client, playlistId).requireSuccess("deletePlaylist")

    suspend fun uploadSong(
        filename: String,
        contentLength: Long,
        content: () -> InputStream,
    ) = withContext(Dispatchers.IO) {
        innerTubeX
            .uploadSong(filename, contentLength) {
                content().toByteReadChannel(Dispatchers.IO)
            }.requireSuccess("uploadSong")
    }

    suspend fun deletePrivatelyOwnedEntity(entityId: String) =
        innerTubeX
            .deletePrivatelyOwnedEntity(YouTubeClient.WEB_REMIX, entityId)
            .requireSuccess("deletePrivatelyOwnedEntity")

    private fun HttpRequestBuilder.ytClientHeaders(
        client: YouTubeClient,
        setLogin: Boolean = false,
    ) {
        contentType(ContentType.Application.Json)
        headers {
            append("X-Goog-Api-Format-Version", "1")
            append("X-YouTube-Client-Name", client.clientId)
            append("X-YouTube-Client-Version", client.clientVersion)
            append("X-Origin", YouTubeClient.ORIGIN_YOUTUBE_MUSIC)
            append("Referer", YouTubeClient.REFERER_YOUTUBE_MUSIC)
            visitorData?.let { append("X-Goog-Visitor-Id", it) }
            val activeCookie = cookie
            if (setLogin && client.loginSupported && !activeCookie.isNullOrBlank()) {
                append("cookie", activeCookie)
                if (authUser.isNotBlank()) {
                    append("X-Goog-AuthUser", authUser)
                }
                val cookieMap = parseCookieString(activeCookie)
                val sapisid = cookieMap["SAPISID"] ?: cookieMap["__Secure-3PAPISID"] ?: cookieMap["__Secure-1PAPISID"]
                if (sapisid != null) {
                    val currentTime = System.currentTimeMillis() / 1000
                    val sapisidHash = sha1("$currentTime $sapisid ${YouTubeClient.ORIGIN_YOUTUBE_MUSIC}")
                    append("Authorization", "SAPISIDHASH ${currentTime}_$sapisidHash")
                }
            }
        }
        userAgent(client.userAgent)
        parameter("prettyPrint", false)
    }

    suspend fun createComment(
        client: YouTubeClient = YouTubeClient.WEB_REMIX,
        commentText: String,
        createCommentParams: String,
    ) = withRetry {
        httpClient.post("comment/create_comment") {
            ytClientHeaders(client, setLogin = true)
            setBody(
                CreateCommentBody(
                    context = client.toCommentContext(locale, visitorData, dataSyncId),
                    commentText = commentText,
                    createCommentParams = createCommentParams,
                )
            )
        }
    }

    suspend fun createCommentReply(
        client: YouTubeClient = YouTubeClient.WEB_REMIX,
        commentText: String,
        createReplyParams: String,
    ) = withRetry {
        httpClient.post("comment/create_comment_reply") {
            ytClientHeaders(client, setLogin = true)
            setBody(
                CreateCommentReplyBody(
                    context = client.toCommentContext(locale, visitorData, dataSyncId),
                    commentText = commentText,
                    createReplyParams = createReplyParams,
                )
            )
        }
    }

    suspend fun performCommentAction(
        client: YouTubeClient = YouTubeClient.WEB,
        action: String,
    ) = withRetry {
        httpClient.post("comment/perform_comment_action") {
            ytClientHeaders(client, setLogin = true)
            setBody(
                PerformCommentActionBody(
                    context = client.toCommentContext(locale, visitorData, dataSyncId),
                    actions = listOf(action),
                )
            )
        }
    }

    private fun HttpRequestBuilder.ytWebLiveChatHeaders(
        setLogin: Boolean = false,
    ) {
        val client = YouTubeClient.WEB
        contentType(ContentType.Application.Json)
        headers {
            append("X-Goog-Api-Format-Version", "1")
            append("X-YouTube-Client-Name", client.clientId)
            append("X-YouTube-Client-Version", client.clientVersion)
            append("X-Origin", YouTubeClient.ORIGIN_YOUTUBE)
            append("Origin", YouTubeClient.ORIGIN_YOUTUBE)
            append("Referer", YouTubeClient.REFERER_YOUTUBE)
            visitorData?.let { append("X-Goog-Visitor-Id", it) }
            val activeCookie = cookie
            if (setLogin && client.loginSupported && !activeCookie.isNullOrBlank()) {
                append("cookie", activeCookie)
                if (authUser.isNotBlank()) {
                    append("X-Goog-AuthUser", authUser)
                }
                val cookieMap = parseCookieString(activeCookie)
                val sapisid = cookieMap["SAPISID"] ?: cookieMap["__Secure-3PAPISID"] ?: cookieMap["__Secure-1PAPISID"]
                if (sapisid != null) {
                    val currentTime = System.currentTimeMillis() / 1000
                    val sapisidHash = sha1("$currentTime $sapisid ${YouTubeClient.ORIGIN_YOUTUBE}")
                    append("Authorization", "SAPISIDHASH ${currentTime}_$sapisidHash")
                }
            }
        }
        userAgent(client.userAgent)
        parameter("prettyPrint", false)
    }

    suspend fun getLiveChat(
        continuation: String,
        setLogin: Boolean = !cookie.isNullOrBlank(),
        isReplay: Boolean = false,
        playerOffsetMs: Long? = null,
    ) = withRetry {
        val endpoint = if (isReplay) {
            "https://www.youtube.com/youtubei/v1/live_chat/get_live_chat_replay"
        } else {
            "https://www.youtube.com/youtubei/v1/live_chat/get_live_chat"
        }
        httpClient.post(endpoint) {
            ytWebLiveChatHeaders(setLogin = setLogin)
            setBody(
                GetLiveChatBody(
                    context = YouTubeClient.WEB.toCommentContext(locale, visitorData, dataSyncId),
                    continuation = continuation,
                    currentPlayerState = if (isReplay && playerOffsetMs != null && playerOffsetMs >= 0L) {
                        GetLiveChatBody.CurrentPlayerState(playerOffsetMs = playerOffsetMs.toString())
                    } else {
                        null
                    },
                )
            )
        }
    }

    suspend fun sendLiveChatMessage(
        params: String,
        message: String,
        clientMessageId: String,
    ) = withRetry {
        httpClient.post("https://www.youtube.com/youtubei/v1/live_chat/send_message") {
            ytWebLiveChatHeaders(setLogin = true)
            setBody(
                SendLiveChatMessageBody(
                    context = YouTubeClient.WEB.toCommentContext(locale, visitorData, dataSyncId),
                    params = params,
                    clientMessageId = clientMessageId,
                    richMessage = SendLiveChatMessageBody.RichMessage(
                        textSegments = listOf(SendLiveChatMessageBody.TextSegment(text = message))
                    ),
                )
            )
        }
    }

    private suspend fun HttpResponse.requireSuccess(operation: String): HttpResponse {
        if (!status.isSuccess()) {
            bodyAsChannel().cancel(null)
            throw InnerTubeHttpException(operation, status)
        }
        return this
    }

    private suspend fun returnYouTubeDislike(videoId: String) =
        withRetry {
            httpClient.get("https://returnyoutubedislikeapi.com/Votes?videoId=$videoId") {
                contentType(ContentType.Application.Json)
            }
        }

    private suspend fun <T> withRetry(
        maxAttempts: Int = 3,
        initialDelay: Long = 500L,
        factor: Double = 2.0,
        block: suspend () -> T,
    ): T {
        var currentDelay = initialDelay
        var attempt = 0
        while (true) {
            try {
                return block()
            } catch (exception: IOException) {
                attempt++
                if (attempt >= maxAttempts) throw exception
                delay(currentDelay)
                currentDelay = (currentDelay * factor).toLong()
            }
        }
    }

    suspend fun getMediaInfo(videoId: String): Result<MediaInfo> =
        runCatching {
            coroutineScope {
                val nextDeferred = async {
                    runCatching {
                        next(
                            client = YouTubeClient.WEB,
                            videoId = videoId,
                            playlistId = null,
                            playlistSetVideoId = null,
                            index = null,
                            params = null,
                            continuation = null,
                        ).takeIf { it.status.isSuccess() }?.let { res ->
                            decodeJson.decodeFromString<NextResponse>(res.bodyAsText())
                        }
                    }.getOrNull()
                }
                val rydDeferred = async {
                    runCatching {
                        returnYouTubeDislike(videoId)
                            .takeIf { it.status.isSuccess() }
                            ?.let { res ->
                                decodeJson.decodeFromString<ReturnYouTubeDislikeResponse>(res.bodyAsText())
                            }
                    }.getOrNull()
                }

                val response = nextDeferred.await()
                val returnYouTubeDislikeResponse = rydDeferred.await()

                if (response == null && returnYouTubeDislikeResponse == null) {
                    error("Failed to fetch media info for $videoId")
                }

                val contents = response?.contents?.twoColumnWatchNextResults
                    ?.results
                    ?.results
                    ?.content

                val baseForInfo = contents
                    ?.firstNotNullOfOrNull { it?.videoSecondaryInfoRenderer }

                val baseForTitle = contents
                    ?.firstNotNullOfOrNull { it?.videoPrimaryInfoRenderer }

                val descriptionText = baseForInfo?.attributedDescription?.content
                    ?: baseForInfo?.description?.runs?.joinToString(separator = "") { it.text.orEmpty() }?.takeIf { it.isNotBlank() }

                val rawSubscribers = baseForInfo?.owner?.videoOwnerRenderer?.subscriberCountText?.simpleText?.trim()
                val formattedSubscribers = rawSubscribers?.let { text ->
                    val parts = text.split(Regex("\\s+")).filter { it.isNotBlank() }
                    when {
                        parts.isEmpty() -> null
                        parts[0].any { it.isDigit() } && parts.size >= 3 && parts[1].length <= 5 -> "${parts[0]} ${parts[1]}"
                        parts[0].any { it.isDigit() } -> parts[0]
                        else -> text
                    }
                }

                val rawViewText = baseForTitle?.viewCount?.videoViewCountRenderer?.viewCount?.simpleText?.trim()
                val parsedViews = rawViewText?.let { text ->
                    val digitsOnly = text.filter { it.isDigit() }
                    if (digitsOnly.isNotEmpty() && !text.contains('.')) digitsOnly.toLongOrNull() else null
                }

                MediaInfo(
                    videoId = videoId,
                    title = baseForTitle?.title?.runs?.firstOrNull()?.text,
                    author = baseForInfo?.owner?.videoOwnerRenderer?.title?.runs?.firstOrNull()?.text,
                    authorId = baseForInfo?.owner?.videoOwnerRenderer?.navigationEndpoint?.browseEndpoint?.browseId,
                    authorThumbnail =
                        baseForInfo
                            ?.owner
                            ?.videoOwnerRenderer
                            ?.thumbnail
                            ?.thumbnails
                            ?.find { it.height == 48 }
                            ?.url
                            ?.replace("s48", "s960"),
                    description = descriptionText,
                    subscribers = formattedSubscribers,
                    uploadDate = baseForTitle?.dateText?.simpleText,
                    viewCount = returnYouTubeDislikeResponse?.viewCount ?: parsedViews,
                    viewCountText = rawViewText,
                    like = returnYouTubeDislikeResponse?.likes,
                    dislike = returnYouTubeDislikeResponse?.dislikes,
                )
            }
        }
}