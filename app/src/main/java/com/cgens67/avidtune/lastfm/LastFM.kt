package com.cgens67.avidtune.lastfm

import com.cgens67.avidtune.lastfm.models.Authentication
import com.cgens67.avidtune.lastfm.models.LastFmError
import com.cgens67.avidtune.lastfm.models.PendingScrobble
import com.cgens67.avidtune.lastfm.models.TokenResponse
import com.cgens67.avidtune.lastfm.models.UserInfoResponse
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.Parameters
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import java.net.URI
import java.security.MessageDigest

object LastFM {
    const val DEFAULT_API_ENDPOINT = "https://ws.audioscrobbler.com/2.0/"
    const val LIBREFM_API_ENDPOINT = "https://libre.fm/2.0/"

    enum class MobileSessionAuthMode {
        PASSWORD,
        LEGACY_AUTH_TOKEN,
    }

    data class RuntimeConfig(
        val endpoint: String,
        val apiKey: String,
        val secret: String,
        val sessionKey: String?,
    )

    @Volatile
    private var runtimeConfig = RuntimeConfig(
        endpoint = DEFAULT_API_ENDPOINT,
        apiKey = "",
        secret = "",
        sessionKey = null,
    )

    var sessionKey: String?
        get() = runtimeConfig.sessionKey
        set(value) {
            runtimeConfig = runtimeConfig.copy(sessionKey = value)
        }

    private val json = Json {
        isLenient = true
        ignoreUnknownKeys = true
    }

    private val client by lazy {
        HttpClient(OkHttp) {
            install(ContentNegotiation) {
                json(json)
            }
            expectSuccess = false
        }
    }

    private fun String.md5(): String {
        val digest = MessageDigest.getInstance("MD5").digest(toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun Map<String, String>.apiSig(secret: String): String {
        val sorted = toSortedMap()
        val toHash = sorted.entries.joinToString("") { it.key + it.value } + secret
        return toHash.md5()
    }

    private fun HttpRequestBuilder.lastfmParams(
        method: String,
        apiKey: String,
        secret: String,
        sessionKey: String? = null,
        extra: Map<String, String> = emptyMap(),
        format: String = "json",
    ) {
        headers.append(HttpHeaders.UserAgent, "AvidTune (https://github.com/cgens67/AvidTune)")
        val paramsForSig = mutableMapOf(
            "method" to method,
            "api_key" to apiKey,
        ).apply {
            sessionKey?.let { put("sk", it) }
            putAll(extra)
        }
        val apiSig = paramsForSig.apiSig(secret)

        setBody(
            FormDataContent(
                Parameters.build {
                    paramsForSig.forEach { (key, value) -> append(key, value) }
                    append("api_sig", apiSig)
                    append("format", format)
                },
            ),
        )
    }

    suspend fun getToken() = runCatching {
        postAndDecode<TokenResponse>(method = "auth.getToken")
    }

    suspend fun getSession(token: String) = runCatching {
        postAndDecode<Authentication>(
            method = "auth.getSession",
            extra = mapOf("token" to token),
        )
    }

    fun getAuthUrl(token: String): String {
        val config = runtimeConfig
        return if (config.endpoint == LIBREFM_API_ENDPOINT) {
            "https://libre.fm/api/auth?api_key=${config.apiKey}&token=$token"
        } else {
            "https://www.last.fm/api/auth/?api_key=${config.apiKey}&token=$token"
        }
    }

    suspend fun getMobileSession(
        username: String,
        password: String,
        authMode: MobileSessionAuthMode = MobileSessionAuthMode.PASSWORD,
    ) = runCatching {
        val credentials = when (authMode) {
            MobileSessionAuthMode.PASSWORD -> mapOf("password" to password)
            MobileSessionAuthMode.LEGACY_AUTH_TOKEN -> {
                val authToken = (username.lowercase() + password.md5()).md5()
                mapOf("authToken" to authToken)
            }
        }
        postAndDecode<Authentication>(
            method = "auth.getMobileSession",
            extra = mapOf("username" to username) + credentials,
        )
    }

    class LastFmException(
        val code: Int,
        override val message: String,
    ) : Exception(message) {
        override fun toString(): String = "LastFmException(code=$code, message=$message)"
    }

    suspend fun updateNowPlaying(
        artist: String,
        track: String,
        album: String? = null,
        trackNumber: Int? = null,
        duration: Int? = null,
    ) = runCatching {
        postAndRead(
            method = "track.updateNowPlaying",
            sessionKey = requireSessionKey(),
            extra = buildMap {
                put("artist", artist)
                put("track", track)
                album?.takeIf { it.isNotBlank() }?.let { put("album", it) }
                trackNumber?.takeIf { it > 0 }?.let { put("trackNumber", it.toString()) }
                duration?.takeIf { it > 0 }?.let { put("duration", it.toString()) }
            },
        )
    }

    suspend fun getUserInfo(username: String) = runCatching {
        val config = runtimeConfig
        if (config.apiKey.isBlank()) {
            throw LastFmException(10, "API key missing")
        }
        val response = client.get(config.endpoint) {
            parameter("method", "user.getinfo")
            parameter("user", username)
            parameter("api_key", config.apiKey)
            parameter("format", "json")
        }
        val responseText = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw LastFmException(response.status.value, response.status.description)
        }
        if (responseText.contains("\"error\"")) {
            val error = json.decodeFromString<LastFmError>(responseText)
            throw LastFmException(error.error, error.message)
        }
        json.decodeFromString<UserInfoResponse>(responseText)
    }

    suspend fun scrobble(
        artist: String,
        track: String,
        timestamp: Long,
        album: String? = null,
        trackNumber: Int? = null,
        duration: Int? = null,
    ) = scrobble(listOf(PendingScrobble(artist, track, timestamp, album, trackNumber, duration)))

    suspend fun scrobble(tracks: List<PendingScrobble>) = runCatching {
        if (tracks.isEmpty()) return@runCatching
        val sk = requireSessionKey()
        tracks.chunked(50).forEach { chunk ->
            postAndRead(
                method = "track.scrobble",
                sessionKey = sk,
                extra = buildMap {
                    chunk.forEachIndexed { index, track ->
                        put("artist[$index]", track.artist)
                        put("track[$index]", track.track)
                        put("timestamp[$index]", track.timestamp.toString())
                        track.album?.takeIf { it.isNotBlank() }?.let { put("album[$index]", it) }
                        track.trackNumber?.takeIf { it > 0 }?.let { put("trackNumber[$index]", it.toString()) }
                        track.duration?.takeIf { it > 0 }?.let { put("duration[$index]", it.toString()) }
                    }
                },
            )
        }
    }

    suspend fun setLoveStatus(
        artist: String,
        track: String,
        love: Boolean,
    ) = runCatching {
        val method = if (love) "track.love" else "track.unlove"
        postAndRead(
            method = method,
            sessionKey = requireSessionKey(),
            extra = buildMap {
                put("artist", artist)
                put("track", track)
            },
        )
    }

    fun initialize(
        apiKey: String,
        secret: String,
    ) {
        configure(
            endpoint = runtimeConfig.endpoint,
            apiKey = apiKey,
            secret = secret,
            sessionKey = runtimeConfig.sessionKey,
        )
    }

    fun configure(
        endpoint: String,
        apiKey: String,
        secret: String,
        sessionKey: String? = runtimeConfig.sessionKey,
    ) {
        val normalized = runCatching { normalizeEndpoint(endpoint) }
            .getOrDefault(DEFAULT_API_ENDPOINT)
        runtimeConfig = RuntimeConfig(
            endpoint = normalized,
            apiKey = apiKey.trim(),
            secret = secret.trim(),
            sessionKey = sessionKey?.takeIf { it.isNotBlank() },
        )
    }

    fun currentConfig(): RuntimeConfig = runtimeConfig

    fun isInitialized(): Boolean = runtimeConfig.apiKey.isNotEmpty() && runtimeConfig.secret.isNotEmpty()

    fun isSignedIn(): Boolean = isInitialized() && !runtimeConfig.sessionKey.isNullOrBlank()

    fun normalizeEndpoint(endpoint: String): String {
        val uri = URI(endpoint.trim())
        val scheme = uri.scheme?.lowercase()
        require(scheme == "http" || scheme == "https")
        require(!uri.host.isNullOrBlank())
        require(uri.query == null && uri.fragment == null)

        val path = uri.path
            ?.takeIf { it.isNotBlank() && it != "/" }
            ?.trimEnd('/')
            ?: "/2.0"

        return URI(
            scheme,
            uri.userInfo,
            uri.host,
            uri.port,
            "$path/",
            null,
            null,
        ).toString()
    }

    private fun requireSessionKey(): String =
        runtimeConfig.sessionKey ?: throw LastFmException(9, "Session key missing")

    private suspend inline fun <reified T> postAndDecode(
        method: String,
        sessionKey: String? = null,
        extra: Map<String, String> = emptyMap(),
    ): T = json.decodeFromString(
        postAndRead(
            method = method,
            sessionKey = sessionKey,
            extra = extra,
        ),
    )

    private suspend fun postAndRead(
        method: String,
        sessionKey: String? = null,
        extra: Map<String, String> = emptyMap(),
    ): String {
        val config = runtimeConfig
        if (config.apiKey.isBlank() || config.secret.isBlank()) {
            throw LastFmException(10, "API key or secret missing")
        }
        val response = client.post(config.endpoint) {
            lastfmParams(
                method = method,
                apiKey = config.apiKey,
                secret = config.secret,
                sessionKey = sessionKey,
                extra = extra,
            )
        }

        val responseText = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw LastFmException(response.status.value, response.status.description)
        }
        if (responseText.contains("\"error\"")) {
            val error = json.decodeFromString<LastFmError>(responseText)
            throw LastFmException(error.error, error.message)
        }
        return responseText
    }

    const val DEFAULT_SCROBBLE_DELAY_PERCENT = 0.5f
    const val DEFAULT_SCROBBLE_MIN_SONG_DURATION = 30
    const val DEFAULT_SCROBBLE_DELAY_SECONDS = 180
}
