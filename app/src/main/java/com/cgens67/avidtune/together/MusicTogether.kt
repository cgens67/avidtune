@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.cgens67.avidtune.together

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import timber.log.Timber
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.datastore.preferences.core.*
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.offline.Download
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.request.ImageRequest
import com.cgens67.avidtune.App
import com.cgens67.avidtune.LocalDatabase
import com.cgens67.avidtune.LocalDownloadUtil
import com.cgens67.avidtune.LocalPlayerAwareWindowInsets
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.CrossfadeCurve
import com.cgens67.avidtune.constants.CrossfadeCustomCurve
import com.cgens67.avidtune.db.entities.Song
import com.cgens67.avidtune.extensions.toEnum
import com.cgens67.avidtune.playback.MusicService
import com.cgens67.avidtune.ui.component.AvatarPreferenceManager
import com.cgens67.avidtune.ui.component.AvatarSelection
import com.cgens67.avidtune.ui.component.AvatarUtils
import com.cgens67.avidtune.ui.component.CrossfadeCurvePreview
import com.cgens67.avidtune.ui.component.IconButton as AtIconButton
import com.cgens67.avidtune.ui.utils.backToMain
import com.cgens67.avidtune.utils.makeTimeString
import com.cgens67.avidtune.utils.rememberPreference
import com.cgens67.innertube.YouTube
import com.cgens67.innertube.models.SongItem
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.timeout
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.cio.CIOApplicationEngine
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.routing.routing
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.CloseReason
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readReason
import io.ktor.websocket.readText
import io.ktor.websocket.send
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.*
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import org.json.JSONObject
import android.os.SystemClock
import java.io.EOFException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

// --- PREFERENCES ---
val TogetherAllowGuestsToAddTracksKey = booleanPreferencesKey("TogetherAllowGuestsToAddTracks")
val TogetherAllowGuestsToControlPlaybackKey = booleanPreferencesKey("TogetherAllowGuestsToControlPlayback")
val TogetherDefaultPortKey = intPreferencesKey("TogetherDefaultPort")
val TogetherDisplayNameKey = stringPreferencesKey("TogetherDisplayName")
val TogetherLastJoinLinkKey = stringPreferencesKey("TogetherLastJoinLink")
val TogetherRequireHostApprovalToJoinKey = booleanPreferencesKey("TogetherRequireHostApprovalToJoin")
val TogetherAutoEnqueueRequestsKey = booleanPreferencesKey("TogetherAutoEnqueueRequests")
val TogetherAllowReactionsKey = booleanPreferencesKey("TogetherAllowReactions")
val TogetherWelcomeShownKey = booleanPreferencesKey("TogetherWelcomeShown")
val TogetherNetworkModeKey = stringPreferencesKey("TogetherNetworkMode")
val TogetherRelayServerKey = stringPreferencesKey("TogetherRelayServer")
val TogetherAllowChatKey = booleanPreferencesKey("TogetherAllowChat")
val TogetherCrossfadeEnabledKey = booleanPreferencesKey("TogetherCrossfadeEnabled")
val TogetherCrossfadeDurationKey = floatPreferencesKey("TogetherCrossfadeDuration")
val TogetherCrossfadeGaplessKey = booleanPreferencesKey("TogetherCrossfadeGapless")
val TogetherCrossfadeCurveKey = stringPreferencesKey("TogetherCrossfadeCurve")
val TogetherCrossfadeCustomCurveKey = stringPreferencesKey("TogetherCrossfadeCustomCurve")

const val DEFAULT_RELAY_SERVER = "https://avidtune-relay.onrender.com"
private const val MAX_RELAY_PAYLOAD_BYTES = 900_000
private const val MAX_SYNCED_QUEUE_ITEMS = 200

private fun normalizeRelayWsBase(rawUrl: String): String {
    val clean = rawUrl.trim().trimEnd('/').ifBlank { DEFAULT_RELAY_SERVER }
    return when {
        clean.startsWith("https://", ignoreCase = true) -> "wss://" + clean.substring(8)
        clean.startsWith("http://", ignoreCase = true) -> "ws://" + clean.substring(7)
        clean.startsWith("wss://", ignoreCase = true) || clean.startsWith("ws://", ignoreCase = true) -> clean
        else -> "wss://$clean"
    }
}

private fun encodeQueryValue(value: String): String =
    URLEncoder.encode(value, "UTF-8").replace("+", "%20")

val TOGETHER_EMOJIS = listOf("😭", "🥀", "💅", "💩", "🙂‍↔️", "🙏", "🐐", "🙄", "🫪", "😴", "🤡")

// --- MODELS & MESSAGES ---
@Serializable data class TogetherTrack(val id: String, val title: String, val artists: List<String> = emptyList(), val durationSec: Int = -1, val thumbnailUrl: String? = null)
@Serializable data class TogetherParticipant(
    val id: String, 
    val name: String, 
    val isHost: Boolean = false, 
    val isPending: Boolean = false, 
    val isConnected: Boolean = true, 
    val avatar: String? = null,
    val joinedAt: Long = 0L,
    val latencyMs: Int? = null
)
@Serializable
data class TogetherRoomSettings(
    val allowGuestsToAddTracks: Boolean = true,
    val allowGuestsToControlPlayback: Boolean = false,
    val requireHostApprovalToJoin: Boolean = false,
    val autoEnqueueRequests: Boolean = true,
    val allowReactions: Boolean = true,
    val allowChat: Boolean = true,
    val crossfadeEnabled: Boolean = false,
    val crossfadeDurationSeconds: Float = 6f,
    val crossfadeGapless: Boolean = true,
    val crossfadeCurve: String = "EASE_OUT_QUAD",
    val crossfadeCustomCurveEncoded: String = "",
)

@Serializable
data class TogetherChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val senderId: String,
    val senderName: String,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val isSystem: Boolean = false
)

@Serializable
data class TogetherRequestedTrack(
    val track: TogetherTrack,
    val requesterId: String,
    val requesterName: String,
    val upvotes: List<String> = emptyList()
)

@Serializable
data class TogetherRoomState(
    val sessionId: String,
    val hostId: String,
    val participants: List<TogetherParticipant> = emptyList(),
    val settings: TogetherRoomSettings = TogetherRoomSettings(),
    val queue: List<TogetherTrack> = emptyList(),
    val requestedQueue: List<TogetherRequestedTrack> = emptyList(),
    val queueHash: String = "",
    val currentIndex: Int = 0,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val repeatMode: Int = 0,
    val shuffleEnabled: Boolean = false,
    val speed: Float = 1.0f,
    val pitch: Float = 1.0f,
    val sentAtMs: Long = 0L,
    val skipVoterIds: List<String> = emptyList(),
    val chatHistory: List<TogetherChatMessage> = emptyList()
)

@Serializable data class DiscoveredSession(val pin: String, val hostName: String, val joinInfo: TogetherJoinInfo)

data class FloatingReaction(
    val id: String = UUID.randomUUID().toString(),
    val emoji: String,
    val senderName: String,
    val randomXFactor: Float = Random.nextFloat()
)

@Serializable sealed class TogetherRole { @Serializable data object Host : TogetherRole(); @Serializable data object Guest : TogetherRole() }
sealed class TogetherSessionState {
    data object Idle : TogetherSessionState()
    data class Hosting(
        val sessionId: String,
        val joinLink: String,
        val pin: String,
        val localAddressHint: String?,
        val port: Int,
        val settings: TogetherRoomSettings,
        val roomState: TogetherRoomState?,
        val isOnline: Boolean = true
    ) : TogetherSessionState()
    data class Joining(val joinLink: String) : TogetherSessionState()
    data class Reconnecting(val attempt: Int, val maxAttempts: Int, val isHost: Boolean, val joinLink: String = "") : TogetherSessionState()
    data class Joined(val role: TogetherRole, val sessionId: String, val selfParticipantId: String, val roomState: TogetherRoomState, val isOnline: Boolean = false) : TogetherSessionState()
    data class Error(val message: String, val recoverable: Boolean = true) : TogetherSessionState()
}

const val TogetherProtocolVersion: Int = 1
@Serializable sealed interface TogetherMessage
@Serializable @SerialName("client_hello") data class ClientHello(val protocolVersion: Int, val sessionId: String, val sessionKey: String, val clientId: String, val displayName: String, val avatar: String? = null) : TogetherMessage
@Serializable @SerialName("server_welcome") data class ServerWelcome(val protocolVersion: Int, val sessionId: String, val participantId: String, val role: ServerRole, val isPending: Boolean, val settings: TogetherRoomSettings) : TogetherMessage
@Serializable @SerialName("room_state") data class RoomStateMessage(val state: TogetherRoomState) : TogetherMessage
@Serializable @SerialName("join_decision") data class JoinDecision(val sessionId: String, val participantId: String, val approved: Boolean) : TogetherMessage
@Serializable @SerialName("update_playback") data class UpdatePlayback(val positionMs: Long, val isPlaying: Boolean, val speed: Float = 1.0f, val pitch: Float = 1.0f) : TogetherMessage
@Serializable @SerialName("update_track") data class UpdateTrack(val track: TogetherTrack) : TogetherMessage
@Serializable @SerialName("host_command") data class HostCommand(val command: String, val args: String = "") : TogetherMessage
@Serializable @SerialName("send_reaction") data class SendReaction(val emoji: String, val senderName: String, val id: String = UUID.randomUUID().toString()) : TogetherMessage
@Serializable @SerialName("request_track") data class RequestTrack(val track: TogetherTrack, val requesterId: String, val requesterName: String) : TogetherMessage
@Serializable @SerialName("upvote_track") data class UpvoteTrack(val trackId: String, val voterId: String) : TogetherMessage
@Serializable @SerialName("remove_request") data class RemoveRequestTrack(val trackId: String) : TogetherMessage
@Serializable @SerialName("chat_message") data class ChatMessagePacket(val message: TogetherChatMessage) : TogetherMessage
@Serializable @SerialName("vote_skip") data class VoteSkipPacket(val voterId: String) : TogetherMessage
@Serializable @SerialName("ping_probe") data class PingProbe(val probeId: String, val sentAtElapsedMs: Long) : TogetherMessage
@Serializable @SerialName("ping_pong") data class PingPong(val probeId: String, val sentAtElapsedMs: Long) : TogetherMessage
@Serializable @SerialName("report_latency") data class ReportLatency(val latencyMs: Int) : TogetherMessage

@Serializable enum class ServerRole { HOST, GUEST }

// --- LINK & JSON ---
object TogetherJson { val json = Json { ignoreUnknownKeys = true; explicitNulls = false; encodeDefaults = true; classDiscriminator = "type" } }

@Serializable
data class TogetherJoinInfo(
    val host: String = "",
    val port: Int = 0,
    val sessionId: String,
    val sessionKey: String,
    val isOnline: Boolean = false,
    val serverUrl: String? = null
) {
    fun toWebSocketUrl(): String {
        return if (isOnline && !serverUrl.isNullOrBlank()) {
            val wsBase = normalizeRelayWsBase(serverUrl)
            "$wsBase/together/relay?sessionId=${encodeQueryValue(sessionId)}&role=guest"
        } else {
            "ws://$host:$port/together"
        }
    }

    fun toDeepLink(): String {
        return if (isOnline && !serverUrl.isNullOrBlank()) {
            val encServer = URLEncoder.encode(serverUrl, "UTF-8")
            "AvidTune://together?server=$encServer&sid=$sessionId&key=$sessionKey&online=true"
        } else {
            "AvidTune://together?host=$host&port=$port&sid=$sessionId&key=$sessionKey"
        }
    }
}

object TogetherLink {
    fun encode(info: TogetherJoinInfo) = info.toDeepLink()

    fun buildPublicInviteUrl(relayServerUrl: String, pin: String): String {
        val cleanUrl = relayServerUrl.trim().trimEnd('/').ifBlank { DEFAULT_RELAY_SERVER }
        val httpBase = when {
            cleanUrl.startsWith("wss://") -> "https://" + cleanUrl.removePrefix("wss://")
            cleanUrl.startsWith("ws://") -> "http://" + cleanUrl.removePrefix("ws://")
            cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://") -> cleanUrl
            else -> "https://$cleanUrl"
        }
        return "$httpBase/join/${pin.filter(Char::isDigit)}"
    }

    fun extractPinFromInput(raw: String): String? {
        val trimmed = raw.trim()
        val compactDigits = trimmed.replace("\\s+".toRegex(), "")
        if (compactDigits.length == 6 && compactDigits.all { it.isDigit() }) {
            return compactDigits
        }
        runCatching { URI(compactDigits) }.getOrNull()?.let { uri ->
            val scheme = uri.scheme?.lowercase()
            if (scheme == "avidtune" && uri.authority?.lowercase() == "together") {
                val queryPin = uri.rawQuery?.split("&")
                    ?.mapNotNull { entry ->
                        val idx = entry.indexOf('=')
                        if (idx <= 0) null
                        else entry.substring(0, idx) to URLDecoder.decode(entry.substring(idx + 1), "UTF-8")
                    }
                    ?.toMap()
                    ?.get("pin")
                    ?.filter(Char::isDigit)
                if (queryPin != null && queryPin.length == 6) return queryPin
            }
            if (scheme == "http" || scheme == "https") {
                val pathMatch = Regex("/join/(\\d{6})(?:[/?#]|$)").find(uri.path.orEmpty())
                if (pathMatch != null) return pathMatch.groupValues[1]
            }
        }
        return null
    }

    fun decode(raw: String): TogetherJoinInfo? {
        val trimmed = raw.trim().replace("\\s+".toRegex(), "")
        runCatching { URI(trimmed) }.getOrNull()?.let { uri ->
            if (uri.scheme?.lowercase() == "avidtune" && uri.authority?.lowercase() == "together") {
                val params = uri.rawQuery?.split("&")?.mapNotNull {
                    val idx = it.indexOf('=')
                    if (idx <= 0) null
                    else it.substring(0, idx) to URLDecoder.decode(it.substring(idx + 1), "UTF-8")
                }?.toMap() ?: emptyMap()

                val isOnline = params["online"]?.toBooleanStrictOrNull() ?: false
                val server = params["server"]
                if (isOnline && !server.isNullOrBlank()) {
                    return TogetherJoinInfo(
                        host = "",
                        port = 0,
                        sessionId = params["sid"] ?: return null,
                        sessionKey = params["key"] ?: return null,
                        isOnline = true,
                        serverUrl = server
                    )
                }
                return TogetherJoinInfo(
                    host = params["host"] ?: return null,
                    port = params["port"]?.toIntOrNull() ?: return null,
                    sessionId = params["sid"] ?: return null,
                    sessionKey = params["key"] ?: return null,
                    isOnline = false
                )
            }
        }
        val p = trimmed.split("|")
        if (p.size == 4) return TogetherJoinInfo(p[0], p[1].toIntOrNull() ?: return null, p[2], p[3], isOnline = false)
        return null
    }
}

interface TogetherClientChannel {
    suspend fun send(message: String)
    suspend fun close()
}

private val knownTogetherMessageTypes = setOf(
    "client_hello",
    "server_welcome",
    "room_state",
    "join_decision",
    "update_playback",
    "update_track",
    "host_command",
    "send_reaction",
    "request_track",
    "upvote_track",
    "remove_request",
    "chat_message",
    "vote_skip",
    "ping_probe",
    "ping_pong",
    "report_latency"
)

// --- MANAGER ---
class TogetherManager(
    private val parentScope: CoroutineScope,
    initialPlayer: ExoPlayer,
    private val context: Context = App.instance
) {
    private var _player: ExoPlayer = initialPlayer
    var player: ExoPlayer
        get() = _player
        set(value) {
            if (_player !== value) {
                runCatching { _player.removeListener(playerListener) }
                _player = value
                _player.addListener(playerListener)
            }
        }

    private var fallbackScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    val scope: CoroutineScope
        get() = if (parentScope.isActive) {
            parentScope
        } else {
            if (!fallbackScope.isActive) {
                fallbackScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
            }
            fallbackScope
        }

    val sessionState = MutableStateFlow<TogetherSessionState>(TogetherSessionState.Idle)
    val reactionsFlow = MutableSharedFlow<FloatingReaction>(extraBufferCapacity = 64)
    val chatMessages = MutableStateFlow<List<TogetherChatMessage>>(emptyList())
    val selfLatencyMs = MutableStateFlow<Int?>(null)

    private var serverEngine: EmbeddedServer<CIOApplicationEngine, CIOApplicationEngine.Configuration>? = null
    @Volatile private var clientSession: DefaultClientWebSocketSession? = null
    @Volatile private var hostRelaySession: DefaultClientWebSocketSession? = null
    private val hostSendMutex = Mutex()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(45, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .pingInterval(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val httpClient = HttpClient(OkHttp) {
        engine {
            preconfigured = okHttpClient
        }
        install(HttpTimeout) {
            connectTimeoutMillis = 45_000L
            requestTimeoutMillis = Long.MAX_VALUE
            socketTimeoutMillis = Long.MAX_VALUE
        }
        install(WebSockets)
    }
    private var roomSettings = TogetherRoomSettings()

    private val hostChannels = ConcurrentHashMap<String, TogetherClientChannel>()
    private val hostParticipants = ConcurrentHashMap<String, TogetherParticipant>()
    private val hostRequestedQueue = ConcurrentHashMap<String, TogetherRequestedTrack>()
    private val bannedClientIds = ConcurrentHashMap.newKeySet<String>()
    private val hostClientIdToParticipantId = ConcurrentHashMap<String, String>()
    private val hostDisconnectGraceJobs = ConcurrentHashMap<String, Job>()
    private val hostSkipVoterIds = ConcurrentHashMap.newKeySet<String>()
    private val hostChatHistory = mutableListOf<TogetherChatMessage>()
    private val stableClientId: String = UUID.randomUUID().toString()

    private var isHost = false
    private var isHostOnline = false
    private var broadcastJob: Job? = null
    private var latencyProbeJob: Job? = null
    private var sessionJob: Job? = null
    @Volatile private var intentionalLeave = false

    private var discoverySocket: DatagramSocket? = null
    private var discoveryJob: Job? = null
    private var currentPin: String = ""
    private var currentHostName: String = ""
    private var currentJoinInfo: TogetherJoinInfo? = null

    @Volatile private var lastRelayPrewarmElapsedMs = 0L
    @Volatile private var lastRelayPrewarmUrl = ""
    @Volatile private var isSyncing = false
    @Volatile private var lastSyncCompletedElapsedMs = 0L
    @Volatile private var lastSyncedRoomTrackId: String? = null
    @Volatile private var lastSyncedQueueIds: Set<String> = emptySet()
    @Volatile private var lastBroadcastElapsedMs = 0L
    @Volatile private var lastLatencyPushElapsedMs = 0L

    val isGuestActiveOrJoining: Boolean
        get() = !isHost && when (val state = sessionState.value) {
            is TogetherSessionState.Joined -> state.role is TogetherRole.Guest
            is TogetherSessionState.Joining -> true
            is TogetherSessionState.Reconnecting -> !state.isHost
            else -> false
        }

    val isGuestPlaybackRestricted: Boolean
        get() {
            val state = sessionState.value
            return if (state is TogetherSessionState.Joined && state.role is TogetherRole.Guest) {
                !state.roomState.settings.allowGuestsToControlPlayback
            } else {
                false
            }
        }

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            if (isSyncing) return
            if (isHost) broadcastRoomState()
        }
        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (isSyncing) return
            if (isHost) {
                broadcastRoomState()
            } else if (!isGuestPlaybackRestricted && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST) {
                sendGuestUpdate()
            }
        }
        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            if (isSyncing) return
            if (isHost) broadcastRoomState()
            else if (!isGuestPlaybackRestricted) sendGuestUpdate()
        }
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (isSyncing) return
            if (isHost) {
                hostSkipVoterIds.clear()
                checkAndRemovePlayedRequest(mediaItem?.mediaId)
                broadcastRoomState()
            } else {
                val recentlySynced = (SystemClock.elapsedRealtime() - lastSyncCompletedElapsedMs) < 1500L
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED && recentlySynced) {
                    return
                }
                if (!isGuestPlaybackRestricted) {
                    val newId = mediaItem?.mediaId
                    if (newId != null && newId != lastSyncedRoomTrackId) {
                        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO &&
                            lastSyncedQueueIds.isNotEmpty() &&
                            newId !in lastSyncedQueueIds
                        ) {
                            val curr = (sessionState.value as? TogetherSessionState.Joined)?.roomState
                            if (curr != null) {
                                scope.launch { syncPlayerToState(curr) }
                            }
                        } else {
                            sendGuestTrackUpdate(mediaItem)
                        }
                    }
                } else {
                    val curr = (sessionState.value as? TogetherSessionState.Joined)?.roomState
                    if (curr != null) {
                        scope.launch { syncPlayerToState(curr) }
                    }
                }
            }
        }
        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            if (isSyncing) return
            if (isHost && reason == Player.DISCONTINUITY_REASON_SEEK) {
                broadcastRoomState()
            } else if (!isHost && reason == Player.DISCONTINUITY_REASON_SEEK) {
                if (!isGuestPlaybackRestricted) {
                    sendGuestUpdate()
                } else {
                    val curr = (sessionState.value as? TogetherSessionState.Joined)?.roomState
                    if (curr != null) {
                        scope.launch { syncPlayerToState(curr) }
                    }
                }
            }
        }
    }

    init {
        _player.addListener(playerListener)
    }

    private fun checkAndRemovePlayedRequest(mediaId: String?) {
        if (mediaId == null) return
        if (hostRequestedQueue.containsKey(mediaId)) {
            hostRequestedQueue.remove(mediaId)
        }
    }

    private fun getBroadcastAddresses(): List<InetAddress> {
        val addresses = mutableListOf<InetAddress>()
        try {
            addresses.add(InetAddress.getByName("255.255.255.255"))
            val interfaces = java.net.NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val networkInterface = interfaces.nextElement()
                if (networkInterface.isLoopback || !networkInterface.isUp) continue
                for (address in networkInterface.interfaceAddresses) {
                    address.broadcast?.let { addresses.add(it) }
                }
            }
        } catch (e: Exception) { e.printStackTrace() }
        return addresses
    }

    private fun startUdpDiscoveryServer() {
        discoveryJob?.cancel()
        discoverySocket?.close()
        discoveryJob = scope.launch(Dispatchers.IO) {
            try {
                discoverySocket = DatagramSocket(42118).apply { broadcast = true }
                val buffer = ByteArray(1024)
                while (isActive) {
                    val packet = DatagramPacket(buffer, buffer.size)
                    discoverySocket?.receive(packet)
                    val msg = String(packet.data, 0, packet.length, Charsets.UTF_8)
                    if (msg == "AVIDTUNE_DISCOVER_ALL" || msg == "AVIDTUNE_DISCOVER_PIN:$currentPin") {
                        val info = currentJoinInfo ?: continue
                        val replyInfo = DiscoveredSession(currentPin, currentHostName, info)
                        val replyStr = TogetherJson.json.encodeToString(DiscoveredSession.serializer(), replyInfo)
                        val replyData = replyStr.toByteArray(Charsets.UTF_8)
                        val replyPacket = DatagramPacket(replyData, replyData.size, packet.address, packet.port)
                        discoverySocket?.send(replyPacket)
                    }
                }
            } catch (e: Exception) { }
        }
    }

    suspend fun discoverSessions(): List<DiscoveredSession> = withContext(Dispatchers.IO) {
        val results = mutableListOf<DiscoveredSession>()
        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket().apply {
                broadcast = true
                soTimeout = 1500
            }
            val msg = "AVIDTUNE_DISCOVER_ALL".toByteArray(Charsets.UTF_8)
            for (address in getBroadcastAddresses()) {
                try { socket.send(DatagramPacket(msg, msg.size, address, 42118)) } catch (e: Exception) {}
            }
            val buffer = ByteArray(2048)
            val end = System.currentTimeMillis() + 1500
            while (System.currentTimeMillis() < end) {
                try {
                    val packet = DatagramPacket(buffer, buffer.size)
                    socket.receive(packet)
                    val replyStr = String(packet.data, 0, packet.length, Charsets.UTF_8)
                    val session = TogetherJson.json.decodeFromString(DiscoveredSession.serializer(), replyStr)
                    if (results.none { it.pin == session.pin }) {
                        results.add(session)
                    }
                } catch (e: SocketTimeoutException) {
                    break
                } catch (e: Exception) {}
            }
        } catch (e: Exception) {
        } finally {
            socket?.close()
        }
        results
    }

    suspend fun resolvePin(pin: String, onlineRelayUrl: String = DEFAULT_RELAY_SERVER): DiscoveredSession? = withContext(Dispatchers.IO) {
        if (onlineRelayUrl.isNotBlank()) {
            try {
                val cleanUrl = onlineRelayUrl.trimEnd('/')
                val httpUrl = when {
                    cleanUrl.startsWith("wss://") -> "https://" + cleanUrl.removePrefix("wss://")
                    cleanUrl.startsWith("ws://") -> "http://" + cleanUrl.removePrefix("ws://")
                    cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://") -> cleanUrl
                    else -> "https://$cleanUrl"
                }
                val res = httpClient.get("$httpUrl/pin/${pin.filter(Char::isDigit)}") {
                    timeout {
                        requestTimeoutMillis = 12_000L
                        socketTimeoutMillis = 12_000L
                    }
                }
                if (res.status.isSuccess()) {
                    val jsonStr = res.bodyAsText()
                    val obj = JSONObject(jsonStr)
                    val sid = obj.getString("sessionId")
                    val skey = obj.optString("sessionKey", "")
                    val hName = obj.optString("hostName", context.getString(R.string.together_role_host))
                    val sUrl = obj.optString("serverUrl", cleanUrl)
                    return@withContext DiscoveredSession(
                        pin = pin,
                        hostName = hName,
                        joinInfo = TogetherJoinInfo(
                            sessionId = sid,
                            sessionKey = skey,
                            isOnline = true,
                            serverUrl = sUrl
                        )
                    )
                }
            } catch (e: Exception) { }
        }

        var result: DiscoveredSession? = null
        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket().apply {
                broadcast = true
                soTimeout = 1500
            }
            val msg = "AVIDTUNE_DISCOVER_PIN:$pin".toByteArray(Charsets.UTF_8)
            for (address in getBroadcastAddresses()) {
                try { socket.send(DatagramPacket(msg, msg.size, address, 42118)) } catch (e: Exception) {}
            }
            val buffer = ByteArray(2048)
            try {
                val packet = DatagramPacket(buffer, buffer.size)
                socket.receive(packet)
                val replyStr = String(packet.data, 0, packet.length, Charsets.UTF_8)
                result = TogetherJson.json.decodeFromString(DiscoveredSession.serializer(), replyStr)
            } catch (e: Exception) {}
        } finally {
            socket?.close()
        }
        result
    }

    private fun sendGuestUpdate() {
        if (isHost || clientSession == null) return
        scope.launch(Dispatchers.Main) {
            val currentState = sessionState.value as? TogetherSessionState.Joined ?: return@launch
            if (!currentState.roomState.settings.allowGuestsToControlPlayback) return@launch

            val msg = TogetherJson.json.encodeToString(
                TogetherMessage.serializer(),
                UpdatePlayback(
                    positionMs = player.currentPosition,
                    isPlaying = player.isPlaying,
                    speed = player.playbackParameters.speed,
                    pitch = player.playbackParameters.pitch
                )
            )
            withContext(Dispatchers.IO) {
                try { clientSession?.send(msg) } catch (e: Exception) {}
            }
        }
    }

    private fun sendGuestTrackUpdate(mediaItem: MediaItem?) {
        if (isHost || clientSession == null || mediaItem == null) return
        scope.launch(Dispatchers.Main) {
            val currentState = sessionState.value as? TogetherSessionState.Joined ?: return@launch
            if (!currentState.roomState.settings.allowGuestsToControlPlayback) return@launch

            val customMeta = mediaItem.localConfiguration?.tag as? com.cgens67.avidtune.models.MediaMetadata
            val trackId = mediaItem.mediaId
            val trackTitle = customMeta?.title ?: mediaItem.mediaMetadata.title?.toString() ?: ""
            val trackArtists = customMeta?.artists?.map { it.name } ?: listOf(mediaItem.mediaMetadata.artist?.toString() ?: "")
            val trackArt = customMeta?.thumbnailUrl ?: mediaItem.mediaMetadata.artworkUri?.toString()
            val durationSec = customMeta?.duration ?: -1

            val track = TogetherTrack(trackId, trackTitle, trackArtists, durationSec, trackArt)
            val msg = TogetherJson.json.encodeToString(TogetherMessage.serializer(), UpdateTrack(track))
            withContext(Dispatchers.IO) {
                try { clientSession?.send(msg) } catch (e: Exception) {}
            }
        }
    }

    private suspend fun sendHostRelayWrap(wrap: String) {
        val ws = hostRelaySession ?: return
        val payloadBytes = wrap.toByteArray(Charsets.UTF_8).size
        if (payloadBytes > MAX_RELAY_PAYLOAD_BYTES) {
            Timber.tag("TogetherManager").w("Dropping oversized host relay payload: $payloadBytes bytes")
            return
        }
        hostSendMutex.withLock {
            val activeWs = hostRelaySession
            if (activeWs === null || activeWs !== ws) return
            try {
                activeWs.send(wrap)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                if (e is EOFException || e is SocketException || e is SocketTimeoutException) {
                    Timber.tag("TogetherManager").d(e, "Host relay send interrupted ($payloadBytes bytes)")
                } else {
                    Timber.tag("TogetherManager").w(e, "Failed sending host relay frame ($payloadBytes bytes)")
                }
            }
        }
    }

    private suspend fun sendHostRelayBroadcast(rawMessage: String) {
        if (!isHostOnline || hostRelaySession == null) return
        val wrap = JSONObject().apply {
            put("type", "broadcast")
            put("message", rawMessage)
        }.toString()
        sendHostRelayWrap(wrap)
    }

    private fun encodeBoundedRoomStateWrap(roomState: TogetherRoomState): String {
        var candidate = roomState
        fun wrapOf(rs: TogetherRoomState): String {
            val raw = TogetherJson.json.encodeToString(TogetherMessage.serializer(), RoomStateMessage(rs))
            return JSONObject().apply {
                put("type", "broadcast")
                put("message", raw)
            }.toString()
        }

        var wrap = wrapOf(candidate)
        if (wrap.toByteArray(Charsets.UTF_8).size <= MAX_RELAY_PAYLOAD_BYTES) return wrap

        // Progressively trim older chat messages and distant queue entries to stay under relay 1 MB limit.
        candidate = candidate.copy(chatHistory = candidate.chatHistory.takeLast(25))
        wrap = wrapOf(candidate)
        if (wrap.toByteArray(Charsets.UTF_8).size <= MAX_RELAY_PAYLOAD_BYTES) return wrap

        val activeTrack = candidate.queue.getOrNull(candidate.currentIndex)
        candidate = candidate.copy(
            queue = listOfNotNull(activeTrack),
            currentIndex = 0,
            chatHistory = emptyList()
        )
        wrap = wrapOf(candidate)
        if (wrap.toByteArray(Charsets.UTF_8).size <= MAX_RELAY_PAYLOAD_BYTES) return wrap

        return wrapOf(candidate.copy(requestedQueue = candidate.requestedQueue.take(10)))
    }

    private fun getCurrentRoomState(sId: String): TogetherRoomState {
        val totalItems = player.mediaItemCount
        val rawCurrentIndex = player.currentMediaItemIndex.coerceIn(0, (totalItems - 1).coerceAtLeast(0))
        val windowStart = if (totalItems > MAX_SYNCED_QUEUE_ITEMS) {
            (rawCurrentIndex - MAX_SYNCED_QUEUE_ITEMS / 2)
                .coerceIn(0, totalItems - MAX_SYNCED_QUEUE_ITEMS)
        } else {
            0
        }
        val windowEnd = (windowStart + MAX_SYNCED_QUEUE_ITEMS).coerceAtMost(totalItems)
        val queueTracks = mutableListOf<TogetherTrack>()
        for (i in windowStart until windowEnd) {
            val item = player.getMediaItemAt(i)
            val customMeta = item.localConfiguration?.tag as? com.cgens67.avidtune.models.MediaMetadata
            queueTracks.add(
                TogetherTrack(
                    id = item.mediaId,
                    title = customMeta?.title ?: item.mediaMetadata.title?.toString() ?: "",
                    artists = customMeta?.artists?.map { it.name } ?: listOf(item.mediaMetadata.artist?.toString() ?: ""),
                    durationSec = customMeta?.duration ?: -1,
                    thumbnailUrl = customMeta?.thumbnailUrl ?: item.mediaMetadata.artworkUri?.toString()
                )
            )
        }
        val adjustedCurrentIndex = if (queueTracks.isEmpty()) 0 else (rawCurrentIndex - windowStart).coerceIn(0, queueTracks.lastIndex)

        val reqList = hostRequestedQueue.values.sortedByDescending { it.upvotes.size }.toList()

        return TogetherRoomState(
            sessionId = sId,
            hostId = hostParticipants.values.firstOrNull { it.isHost }?.id ?: "host",
            participants = hostParticipants.values.sortedBy { it.joinedAt }.toList(),
            settings = roomSettings,
            queue = queueTracks,
            requestedQueue = reqList,
            queueHash = "",
            currentIndex = adjustedCurrentIndex,
            isPlaying = player.isPlaying,
            positionMs = player.currentPosition,
            repeatMode = player.repeatMode,
            shuffleEnabled = player.shuffleModeEnabled,
            speed = player.playbackParameters.speed,
            pitch = player.playbackParameters.pitch,
            sentAtMs = System.currentTimeMillis(),
            skipVoterIds = hostSkipVoterIds.toList(),
            chatHistory = synchronized(hostChatHistory) { hostChatHistory.takeLast(100) }
        )
    }

    private fun broadcastRoomState() {
        val currentState = sessionState.value
        if (currentState is TogetherSessionState.Hosting && isHost && !intentionalLeave) {
            if (isHostOnline && hostRelaySession == null) return
            lastBroadcastElapsedMs = SystemClock.elapsedRealtime()
            scope.launch(Dispatchers.Main) {
                try {
                    if (!isHost || intentionalLeave) return@launch
                    val latestState = sessionState.value as? TogetherSessionState.Hosting ?: return@launch
                    if (isHostOnline && hostRelaySession == null && latestState.roomState == null) return@launch
                    val roomState = getCurrentRoomState(latestState.sessionId)
                    sessionState.value = latestState.copy(settings = roomSettings, roomState = roomState)

                    withContext(Dispatchers.IO) {
                        if (isHostOnline && hostRelaySession != null) {
                            val wrap = encodeBoundedRoomStateWrap(roomState)
                            sendHostRelayWrap(wrap)
                        } else if (!isHostOnline) {
                            val rawStateMsg = TogetherJson.json.encodeToString(TogetherMessage.serializer(), RoomStateMessage(roomState))
                            hostChannels.values.forEach { channel ->
                                try { channel.send(rawStateMsg) } catch (e: Exception) {}
                            }
                        }
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    Timber.tag("TogetherManager").w(e, "Failed to broadcast room state")
                }
            }
        }
    }

    private fun normalizeRelayHttpBase(rawUrl: String): String {
        val clean = rawUrl.trim().trimEnd('/').ifBlank { DEFAULT_RELAY_SERVER }
        return when {
            clean.startsWith("wss://", ignoreCase = true) -> "https://" + clean.substring(6)
            clean.startsWith("ws://", ignoreCase = true) -> "http://" + clean.substring(5)
            clean.startsWith("https://", ignoreCase = true) || clean.startsWith("http://", ignoreCase = true) -> clean
            else -> "https://$clean"
        }
    }

    private fun updateParticipantLatencyAsHost(pId: String, newLatency: Int) {
        val existing = hostParticipants[pId] ?: return
        val prev = existing.latencyMs
        if (prev == newLatency) return
        hostParticipants[pId] = existing.copy(latencyMs = newLatency)
        val now = SystemClock.elapsedRealtime()
        val significantChange = prev == null || kotlin.math.abs(prev - newLatency) >= 10
        if (significantChange && (now - lastLatencyPushElapsedMs) >= 4_000L) {
            lastLatencyPushElapsedMs = now
            broadcastRoomState()
        }
    }

    fun prewarmRelayServer(relayServerUrl: String) {
        val effectiveUrl = relayServerUrl.trim().trimEnd('/').ifBlank { DEFAULT_RELAY_SERVER }
        val httpBase = normalizeRelayHttpBase(effectiveUrl)
        val now = SystemClock.elapsedRealtime()
        if (httpBase == lastRelayPrewarmUrl && (now - lastRelayPrewarmElapsedMs) < 30_000L) {
            return
        }
        lastRelayPrewarmUrl = httpBase
        lastRelayPrewarmElapsedMs = now
        scope.launch(Dispatchers.IO) {
            runCatching {
                httpClient.get("$httpBase/health") {
                    timeout {
                        connectTimeoutMillis = 20_000L
                        requestTimeoutMillis = 20_000L
                        socketTimeoutMillis = 20_000L
                    }
                }
            }
        }
    }

    private fun startHostLatencyLoop() {
        latencyProbeJob?.cancel()
        latencyProbeJob = scope.launch(Dispatchers.IO) {
            delay(3_000)
            var nextOnlineProbeAtMs = 0L
            while (isActive && isHost && !intentionalLeave) {
                val hostEntry = hostParticipants.entries.firstOrNull { it.value.isHost }
                val now = SystemClock.elapsedRealtime()
                if (isHostOnline) {
                    if (now >= nextOnlineProbeAtMs) {
                        val relayUrl = currentJoinInfo?.serverUrl?.takeIf { it.isNotBlank() } ?: DEFAULT_RELAY_SERVER
                        val httpBase = normalizeRelayHttpBase(relayUrl)
                        val t0 = SystemClock.elapsedRealtime()
                        val res = runCatching {
                            httpClient.get("$httpBase/health") {
                                timeout {
                                    requestTimeoutMillis = 10_000L
                                    socketTimeoutMillis = 10_000L
                                }
                            }
                        }.getOrNull()
                        if (res != null && res.status.isSuccess() && isHost) {
                            val rtt = (SystemClock.elapsedRealtime() - t0).toInt().coerceIn(1, 9999)
                            selfLatencyMs.value = rtt
                            if (hostEntry != null) {
                                updateParticipantLatencyAsHost(hostEntry.key, rtt)
                            }
                            nextOnlineProbeAtMs = SystemClock.elapsedRealtime() + 15_000L
                        } else {
                            // Back off longer if Render/proxy is rate-limiting (429) or waking up
                            nextOnlineProbeAtMs = SystemClock.elapsedRealtime() + 30_000L
                        }
                    }
                } else {
                    selfLatencyMs.value = 0
                    if (hostEntry != null) {
                        updateParticipantLatencyAsHost(hostEntry.key, 0)
                    }
                }

                hostChannels.forEach { (guestId, channel) ->
                    val participant = hostParticipants[guestId]
                    if (participant != null && participant.isConnected && !participant.isPending) {
                        val probe = TogetherJson.json.encodeToString(
                            TogetherMessage.serializer(),
                            PingProbe(
                                probeId = UUID.randomUUID().toString(),
                                sentAtElapsedMs = SystemClock.elapsedRealtime()
                            )
                        )
                        try {
                            channel.send(probe)
                        } catch (_: Exception) {
                        }
                    }
                }
                delay(4000)
            }
        }
    }

    private fun startPeriodicBroadcast() {
        broadcastJob?.cancel()
        broadcastJob = scope.launch {
            while (isActive) {
                delay(3000)
                if (!isHost) continue
                val now = SystemClock.elapsedRealtime()
                val needsRelayKeepalive = isHostOnline && hostRelaySession != null && (now - lastBroadcastElapsedMs) >= 20_000L
                if (player.isPlaying || needsRelayKeepalive) {
                    broadcastRoomState()
                }
            }
        }
        startHostLatencyLoop()
    }

    private fun trackToMediaItem(track: TogetherTrack): MediaItem {
        val customMetadata = com.cgens67.avidtune.models.MediaMetadata(
            id = track.id,
            title = track.title,
            artists = track.artists.map { com.cgens67.avidtune.models.MediaMetadata.Artist(id = null, name = it) },
            duration = track.durationSec,
            thumbnailUrl = track.thumbnailUrl,
            album = null,
            explicit = false,
            liked = false
        )

        return MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(track.id)
            .setCustomCacheKey(track.id)
            .setTag(customMetadata)
            .setMediaMetadata(
                androidx.media3.common.MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.artists.joinToString(", "))
                    .setArtworkUri(track.thumbnailUrl?.let { android.net.Uri.parse(it) })
                    .setMediaType(androidx.media3.common.MediaMetadata.MEDIA_TYPE_MUSIC)
                    .build()
            )
            .build()
    }

    private fun enqueueTrackAsHost(track: TogetherTrack) {
        (context as? MusicService)?.let {
            it.queueTitle = context.getString(R.string.music_together)
        }
        val mediaItem = trackToMediaItem(track)
        if (player.currentMediaItem == null || player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
            player.setMediaItem(mediaItem)
            player.prepare()
            player.play()
        } else {
            player.addMediaItem(mediaItem)
        }
    }

    private fun removeTrackFromQueueAsHost(trackId: String) {
        scope.launch(Dispatchers.Main) {
            for (i in player.mediaItemCount - 1 downTo 0) {
                if (player.getMediaItemAt(i).mediaId == trackId) {
                    if (i == player.currentMediaItemIndex) {
                        if (player.hasNextMediaItem()) {
                            player.seekToNext()
                        } else {
                            player.pause()
                        }
                    }
                    player.removeMediaItem(i)
                }
            }
            broadcastRoomState()
        }
    }

    private fun handleIncomingMessageAsHost(pId: String, txt: String, sId: String) {
        val msg = try {
            TogetherJson.json.decodeFromString<TogetherMessage>(txt)
        } catch (e: Exception) { null } ?: return

        when (msg) {
            is ClientHello -> {
                if (bannedClientIds.contains(msg.clientId) || bannedClientIds.contains(pId)) {
                    scope.launch {
                        hostChannels[pId]?.send(
                            TogetherJson.json.encodeToString(
                                TogetherMessage.serializer(),
                                JoinDecision(sId, pId, false)
                            )
                        )
                        hostChannels[pId]?.close()
                        hostChannels.remove(pId)
                    }
                    return
                }

                val previousPid = hostClientIdToParticipantId[msg.clientId]
                val existingParticipant = previousPid?.let { hostParticipants[it] }
                val wasPreviouslyApproved = existingParticipant != null && !existingParticipant.isPending
                val isReconnect = existingParticipant != null

                if (previousPid != null && previousPid != pId) {
                    hostDisconnectGraceJobs.remove(previousPid)?.cancel()
                    hostParticipants.remove(previousPid)
                    hostChannels.remove(previousPid)
                } else {
                    hostDisconnectGraceJobs.remove(pId)?.cancel()
                }
                hostClientIdToParticipantId[msg.clientId] = pId

                val isPending = if (wasPreviouslyApproved) false else roomSettings.requireHostApprovalToJoin
                hostParticipants[pId] = TogetherParticipant(
                    id = pId,
                    name = msg.displayName,
                    isHost = false,
                    isConnected = true,
                    isPending = isPending,
                    avatar = msg.avatar,
                    joinedAt = existingParticipant?.joinedAt ?: System.currentTimeMillis()
                )
                appendSystemChatMessage(
                    context.getString(
                        if (isReconnect) R.string.together_chat_reconnected else R.string.together_chat_joined,
                        msg.displayName
                    )
                )
                scope.launch {
                    val welcomeMsg = TogetherJson.json.encodeToString(
                        TogetherMessage.serializer(),
                        ServerWelcome(
                            protocolVersion = TogetherProtocolVersion,
                            sessionId = sId,
                            participantId = pId,
                            role = ServerRole.GUEST,
                            isPending = isPending,
                            settings = roomSettings
                        )
                    )
                    hostChannels[pId]?.send(welcomeMsg)
                    broadcastRoomState()
                }
            }
            is UpdatePlayback -> {
                if (roomSettings.allowGuestsToControlPlayback) {
                    val p = hostParticipants[pId]
                    if (p != null && !p.isPending) {
                        scope.launch(Dispatchers.Main) {
                            isSyncing = true
                            if (msg.isPlaying && !player.isPlaying) player.play()
                            else if (!msg.isPlaying && player.isPlaying) player.pause()

                            if (kotlin.math.abs(player.currentPosition - msg.positionMs) > 1000L) {
                                player.seekTo(msg.positionMs)
                            }

                            if (kotlin.math.abs(player.playbackParameters.speed - msg.speed) > 0.01f ||
                                kotlin.math.abs(player.playbackParameters.pitch - msg.pitch) > 0.01f) {
                                player.playbackParameters = PlaybackParameters(msg.speed, msg.pitch)
                            }
                            isSyncing = false
                            broadcastRoomState()
                        }
                    }
                }
            }
            is UpdateTrack -> {
                val p = hostParticipants[pId]
                if (p != null && !p.isPending) {
                    if (roomSettings.allowGuestsToControlPlayback) {
                        scope.launch(Dispatchers.Main) {
                            isSyncing = true
                            try {
                                playOrSeekToTrackPreservingQueue(msg.track)
                            } finally {
                                isSyncing = false
                            }
                            broadcastRoomState()
                        }
                    } else if (roomSettings.allowGuestsToAddTracks) {
                        requestTrack(msg.track, pId, p.name)
                    }
                }
            }
            is SendReaction -> {
                if (roomSettings.allowReactions) {
                    reactionsFlow.tryEmit(FloatingReaction(id = msg.id, emoji = msg.emoji, senderName = msg.senderName))
                    val resendMsg = TogetherJson.json.encodeToString(TogetherMessage.serializer(), msg)
                    scope.launch(Dispatchers.IO) {
                        if (isHostOnline && hostRelaySession != null) {
                            sendHostRelayBroadcast(resendMsg)
                        } else {
                            hostChannels.values.forEach { channel ->
                                try { channel.send(resendMsg) } catch (e: Exception) {}
                            }
                        }
                    }
                }
            }
            is RequestTrack -> {
                if (roomSettings.allowGuestsToAddTracks) {
                    val existing = hostRequestedQueue[msg.track.id]
                    if (existing == null) {
                        hostRequestedQueue[msg.track.id] = TogetherRequestedTrack(
                            track = msg.track,
                            requesterId = msg.requesterId,
                            requesterName = msg.requesterName,
                            upvotes = listOf(msg.requesterId)
                        )
                        scope.launch(Dispatchers.Main) {
                            if (roomSettings.autoEnqueueRequests) {
                                enqueueTrackAsHost(msg.track)
                            }
                            broadcastRoomState()
                        }
                    }
                }
            }
            is UpvoteTrack -> {
                val existing = hostRequestedQueue[msg.trackId]
                if (existing != null) {
                    val upvotes = existing.upvotes.toMutableList()
                    if (upvotes.contains(msg.voterId)) {
                        upvotes.remove(msg.voterId)
                    } else {
                        upvotes.add(msg.voterId)
                    }
                    hostRequestedQueue[msg.trackId] = existing.copy(upvotes = upvotes)
                    broadcastRoomState()
                }
            }
            is RemoveRequestTrack -> {
                hostRequestedQueue.remove(msg.trackId)
                removeTrackFromQueueAsHost(msg.trackId)
            }
            is ChatMessagePacket -> {
                if (roomSettings.allowChat) {
                    val sender = hostParticipants[pId]
                    if (sender != null && !sender.isPending) {
                        val sanitized = msg.message.copy(
                            senderId = pId,
                            senderName = sender.name,
                            text = msg.message.text.trim().take(300)
                        )
                        if (sanitized.text.isNotEmpty()) {
                            appendAndBroadcastChatMessage(sanitized)
                        }
                    }
                }
            }
            is VoteSkipPacket -> {
                val voter = hostParticipants[pId]
                if (voter != null && !voter.isPending) {
                    toggleSkipVoteAsHost(pId)
                }
            }
            is PingProbe -> {
                val pong = TogetherJson.json.encodeToString(
                    TogetherMessage.serializer(),
                    PingPong(probeId = msg.probeId, sentAtElapsedMs = msg.sentAtElapsedMs)
                )
                scope.launch(Dispatchers.IO) {
                    try {
                        hostChannels[pId]?.send(pong)
                    } catch (_: Exception) {}
                }
            }
            is PingPong -> {
                val rtt = (SystemClock.elapsedRealtime() - msg.sentAtElapsedMs).toInt().coerceIn(1, 9999)
                updateParticipantLatencyAsHost(pId, rtt)
            }
            is ReportLatency -> {
                updateParticipantLatencyAsHost(pId, msg.latencyMs.coerceIn(1, 9999))
            }
            else -> {}
        }
    }

    private fun appendSystemChatMessage(text: String) {
        val sysMsg = TogetherChatMessage(
            senderId = "system",
            senderName = "",
            text = text,
            isSystem = true
        )
        appendAndBroadcastChatMessage(sysMsg)
    }

    private fun appendAndBroadcastChatMessage(message: TogetherChatMessage) {
        synchronized(hostChatHistory) {
            if (hostChatHistory.any { it.id == message.id }) return
            hostChatHistory.add(message)
            while (hostChatHistory.size > 100) hostChatHistory.removeAt(0)
            chatMessages.value = hostChatHistory.toList()
        }
        val packetStr = TogetherJson.json.encodeToString(
            TogetherMessage.serializer(),
            ChatMessagePacket(message)
        )
        scope.launch(Dispatchers.IO) {
            if (isHostOnline && hostRelaySession != null) {
                sendHostRelayBroadcast(packetStr)
            } else {
                hostChannels.values.forEach { channel ->
                    try { channel.send(packetStr) } catch (_: Exception) {}
                }
            }
        }
    }

    private fun scheduleParticipantDisconnectGrace(pId: String) {
        val existing = hostParticipants[pId] ?: return
        hostChannels.remove(pId)
        hostParticipants[pId] = existing.copy(isConnected = false, latencyMs = null)
        broadcastRoomState()
        hostDisconnectGraceJobs[pId]?.cancel()
        hostDisconnectGraceJobs[pId] = scope.launch {
            delay(25_000L)
            val latest = hostParticipants[pId]
            if (latest != null && !latest.isConnected) {
                hostParticipants.remove(pId)
                hostSkipVoterIds.remove(pId)
                appendSystemChatMessage(
                    context.getString(R.string.together_chat_left, latest.name)
                )
                broadcastRoomState()
            }
            hostDisconnectGraceJobs.remove(pId)
        }
    }

    private fun toggleSkipVoteAsHost(voterId: String) {
        if (hostSkipVoterIds.contains(voterId)) {
            hostSkipVoterIds.remove(voterId)
        } else {
            hostSkipVoterIds.add(voterId)
        }
        val activeListeners = hostParticipants.values.count { !it.isPending && it.isConnected }.coerceAtLeast(1)
        val requiredVotes = (activeListeners / 2) + 1
        if (hostSkipVoterIds.size >= requiredVotes) {
            hostSkipVoterIds.clear()
            scope.launch(Dispatchers.Main) {
                if (player.hasNextMediaItem()) {
                    player.seekToNextMediaItem()
                    player.play()
                }
                appendSystemChatMessage(context.getString(R.string.together_skip_vote_passed))
                broadcastRoomState()
            }
        } else {
            broadcastRoomState()
        }
    }

    private suspend fun runOnlineHostRelayLoop(
        sId: String,
        link: String,
        hostWsUrl: String,
        initialMaxAttempts: Int = 5
    ) {
        val backoffMs = longArrayOf(500L, 1200L, 2500L, 5000L, 8000L)
        val rateLimitBackoffMs = longArrayOf(2500L, 5000L, 9000L, 15000L, 22000L)
        var attempt = 0
        var wasConnectedAtLeastOnce = false
        var fatalErrorDetail: String? = null
        while (!intentionalLeave && isHost && attempt <= initialMaxAttempts) {
            var lastCloseReason: CloseReason? = null
            var activeWs: DefaultClientWebSocketSession? = null
            var hitRateLimit = false
            try {
                if (attempt > 0) {
                    withContext(Dispatchers.Main) {
                        sessionState.value = if (wasConnectedAtLeastOnce) {
                            TogetherSessionState.Reconnecting(
                                attempt = attempt,
                                maxAttempts = initialMaxAttempts,
                                isHost = true,
                                joinLink = link
                            )
                        } else {
                            TogetherSessionState.Hosting(
                                sessionId = sId,
                                joinLink = link,
                                pin = currentPin,
                                localAddressHint = null,
                                port = 0,
                                settings = roomSettings,
                                roomState = null,
                                isOnline = true
                            )
                        }
                    }
                }

                httpClient.webSocket(hostWsUrl) {
                    activeWs = this
                    hostRelaySession = this
                    wasConnectedAtLeastOnce = true
                    attempt = 0
                    fatalErrorDetail = null
                    lastCloseReason = null
                    val initialRoomState = withContext(Dispatchers.Main) {
                        val rs = getCurrentRoomState(sId)
                        sessionState.value = TogetherSessionState.Hosting(sId, link, currentPin, null, 0, roomSettings, rs, isOnline = true)
                        rs
                    }
                    sendHostRelayWrap(encodeBoundedRoomStateWrap(initialRoomState))
                    startPeriodicBroadcast()

                    for (frame in incoming) {
                        when (frame) {
                            is Frame.Close -> {
                                lastCloseReason = frame.readReason()
                                val closeCode = lastCloseReason?.code
                                if (closeCode == 4000.toShort() || closeCode == 4001.toShort() || closeCode == 4003.toShort()) {
                                    Timber.tag("TogetherManager").w(
                                        "Host relay received close frame: code=$closeCode, reason=${lastCloseReason?.message}"
                                    )
                                } else {
                                    Timber.tag("TogetherManager").d(
                                        "Host relay received close frame: code=$closeCode, reason=${lastCloseReason?.message}"
                                    )
                                }
                            }
                            is Frame.Text -> {
                                try {
                                    val frameText = frame.readText()
                                    val root = runCatching { JSONObject(frameText) }.getOrNull() ?: continue
                                    val type = root.optString("type")
                                    val participantId = root.optString("participantId")

                                    when (type) {
                                        "guest_connected" -> {
                                            hostDisconnectGraceJobs.remove(participantId)?.cancel()
                                            hostParticipants[participantId]?.let { existing ->
                                                hostParticipants[participantId] = existing.copy(isConnected = true)
                                            }
                                            hostChannels[participantId] = object : TogetherClientChannel {
                                                override suspend fun send(message: String) {
                                                    val wrap = JSONObject().apply {
                                                        put("type", "to_guest")
                                                        put("participantId", participantId)
                                                        put("message", message)
                                                    }.toString()
                                                    sendHostRelayWrap(wrap)
                                                }
                                                override suspend fun close() {
                                                    val kickWrap = JSONObject().apply {
                                                        put("type", "to_guest")
                                                        put("participantId", participantId)
                                                        put("message", TogetherJson.json.encodeToString(TogetherMessage.serializer(), HostCommand("KICK")))
                                                    }.toString()
                                                    sendHostRelayWrap(kickWrap)
                                                }
                                            }
                                        }
                                        "from_guest" -> {
                                            val innerMessage = root.optString("message")
                                            handleIncomingMessageAsHost(participantId, innerMessage, sId)
                                        }
                                        "guest_disconnected" -> {
                                            scheduleParticipantDisconnectGrace(participantId)
                                        }
                                    }
                                } catch (ce: CancellationException) {
                                    throw ce
                                } catch (e: Exception) {
                                    Timber.tag("TogetherManager").w(e, "Error handling host relay frame")
                                }
                            }
                            else -> Unit
                        }
                    }

                    if (lastCloseReason == null) {
                        lastCloseReason = runCatching { closeReason.await() }.getOrNull()
                    }
                    val closeCode = lastCloseReason?.code
                    if (closeCode == 4000.toShort() || closeCode == 4001.toShort() || closeCode == 4003.toShort() || attempt >= initialMaxAttempts) {
                        Timber.tag("TogetherManager").w(
                            "Host relay socket closed: code=$closeCode, reason=${lastCloseReason?.message}"
                        )
                    } else {
                        Timber.tag("TogetherManager").d(
                            "Host relay socket closed (will retry): code=$closeCode, reason=${lastCloseReason?.message}"
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                val rawMsg = e.message?.takeIf { it.isNotBlank() } ?: e::class.simpleName.orEmpty()
                hitRateLimit = rawMsg.contains("429") || rawMsg.contains("Too Many Requests", ignoreCase = true)
                fatalErrorDetail = if (hitRateLimit) {
                    "Relay server rate-limited (HTTP 429)"
                } else {
                    rawMsg
                }
                val isTransientDisconnect = hitRateLimit ||
                    rawMsg.contains("502") ||
                    rawMsg.contains("503") ||
                    e is EOFException ||
                    e is SocketException ||
                    e is SocketTimeoutException
                if (isTransientDisconnect && attempt < initialMaxAttempts && !intentionalLeave && isHost) {
                    Timber.tag("TogetherManager").d(e, "Host relay socket transient error on attempt $attempt; reconnecting")
                } else {
                    Timber.tag("TogetherManager").w(e, "Host relay socket error on attempt $attempt")
                }
            } finally {
                broadcastJob?.cancel()
                latencyProbeJob?.cancel()
                if (activeWs != null && hostRelaySession === activeWs) {
                    hostRelaySession = null
                }
            }

            if (intentionalLeave || !isHost) break
            val closeCode = lastCloseReason?.code
            if (closeCode == 4000.toShort() || closeCode == 4003.toShort() || closeCode == 4001.toShort()) {
                fatalErrorDetail = listOfNotNull(
                    closeCode.toString(),
                    lastCloseReason?.message?.takeIf { it.isNotBlank() }
                ).joinToString(": ")
                break
            }
            if (closeCode != null) {
                fatalErrorDetail = listOfNotNull(
                    closeCode.toString(),
                    lastCloseReason?.message?.takeIf { it.isNotBlank() }
                ).joinToString(": ")
            }
            attempt++
            if (attempt <= initialMaxAttempts) {
                val table = if (hitRateLimit) rateLimitBackoffMs else backoffMs
                delay(table[(attempt - 1).coerceIn(0, table.lastIndex)])
            }
        }

        if (!intentionalLeave && isHost && (attempt > initialMaxAttempts || fatalErrorDetail != null)) {
            val detail = fatalErrorDetail
            withContext(Dispatchers.Main) {
                sessionState.value = TogetherSessionState.Error(
                    if (!detail.isNullOrBlank()) {
                        context.getString(R.string.together_error_failed_connect, detail)
                    } else {
                        context.getString(R.string.together_error_connection_closed)
                    }
                )
            }
        }
    }

    fun startTogetherHost(
        port: Int,
        displayName: String,
        settings: TogetherRoomSettings,
        avatar: String? = null,
        isOnline: Boolean = true,
        relayServerUrl: String = DEFAULT_RELAY_SERVER
    ) {
        leaveTogether()
        intentionalLeave = false
        isHost = true
        isHostOnline = isOnline
        roomSettings = settings
        val sId = UUID.randomUUID().toString()
        val sKey = UUID.randomUUID().toString()
        val pin = (100000..999999).random().toString()
        currentPin = pin
        currentHostName = displayName

        val effectiveRelay = relayServerUrl.trim().trimEnd('/').ifBlank { DEFAULT_RELAY_SERVER }
        val previewJoinInfo = if (isOnline) {
            TogetherJoinInfo(
                sessionId = sId,
                sessionKey = sKey,
                isOnline = true,
                serverUrl = effectiveRelay
            )
        } else {
            null
        }
        val previewLink = previewJoinInfo?.let { TogetherLink.encode(it) }.orEmpty()
        // Immediately show loading/hosting state so the Start button responds right away
        sessionState.value = TogetherSessionState.Hosting(
            sessionId = sId,
            joinLink = previewLink,
            pin = pin,
            localAddressHint = null,
            port = if (isOnline) 0 else port,
            settings = settings,
            roomState = null,
            isOnline = isOnline
        )

        (context as? MusicService)?.let {
            it.queueTitle = context.getString(R.string.music_together)
        }
        sessionJob = scope.launch(Dispatchers.IO) {
            try {
                hostParticipants.clear()
                hostChannels.clear()
                hostRequestedQueue.clear()
                hostClientIdToParticipantId.clear()
                hostDisconnectGraceJobs.values.forEach { it.cancel() }
                hostDisconnectGraceJobs.clear()
                hostSkipVoterIds.clear()
                synchronized(hostChatHistory) { hostChatHistory.clear() }
                chatMessages.value = emptyList()

                val myHostId = UUID.randomUUID().toString()
                hostParticipants[myHostId] = TogetherParticipant(
                    id = myHostId,
                    name = displayName,
                    isHost = true,
                    isConnected = true,
                    avatar = avatar,
                    joinedAt = System.currentTimeMillis()
                )

                if (isOnline) {
                    currentJoinInfo = previewJoinInfo
                    val wsBase = normalizeRelayWsBase(effectiveRelay)
                    val hostWsUrl = "$wsBase/together/relay?sessionId=${encodeQueryValue(sId)}&sessionKey=${encodeQueryValue(sKey)}&role=host&pin=${encodeQueryValue(pin)}&name=${encodeQueryValue(displayName)}"

                    runOnlineHostRelayLoop(sId, previewLink, hostWsUrl, initialMaxAttempts = 5)
                } else {
                    val hostIp = getIpAddress() ?: "127.0.0.1"
                    currentJoinInfo = TogetherJoinInfo(
                        host = hostIp,
                        port = port,
                        sessionId = sId,
                        sessionKey = sKey,
                        isOnline = false
                    )

                    val engine = embeddedServer(CIO, port = port, host = "0.0.0.0") {
                        install(io.ktor.server.websocket.WebSockets) {
                            pingPeriodMillis = 15000L
                            timeoutMillis = 15000L
                            maxFrameSize = Long.MAX_VALUE
                            masking = false
                        }
                        routing {
                            webSocket("/together") {
                                var pId: String? = null
                                try {
                                    for (frame in incoming) {
                                        if (frame !is Frame.Text) continue
                                        val txt = frame.readText()
                                        if (pId == null) {
                                            pId = UUID.randomUUID().toString()
                                            hostChannels[pId] = object : TogetherClientChannel {
                                                override suspend fun send(message: String) = this@webSocket.send(message)
                                                override suspend fun close() = this@webSocket.close()
                                            }
                                        }
                                        handleIncomingMessageAsHost(pId, txt, sId)
                                    }
                                } finally {
                                    pId?.let {
                                        scheduleParticipantDisconnectGrace(it)
                                    }
                                }
                            }
                        }
                    }
                    engine.start(wait = false)
                    serverEngine = engine

                    val link = TogetherLink.encode(currentJoinInfo!!)
                    startUdpDiscoveryServer()

                    withContext(Dispatchers.Main) {
                        val rs = getCurrentRoomState(sId)
                        sessionState.value = TogetherSessionState.Hosting(sId, link, pin, hostIp, port, settings, rs, isOnline = false)
                    }
                    startPeriodicBroadcast()
                }
            } catch (_: CancellationException) {
                // Normal leave
            } catch (e: Exception) {
                Timber.tag("TogetherManager").e(e, "Failed to start Together host")
                isHost = false
                withContext(Dispatchers.Main) {
                    sessionState.value = TogetherSessionState.Error(
                        context.getString(R.string.together_error_failed_start_server) +
                            (e.message?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: "")
                    )
                }
            }
        }
    }

    fun joinTogether(
        inputLink: String,
        displayName: String,
        avatar: String? = null,
        relayServerUrl: String = DEFAULT_RELAY_SERVER
    ) {
        leaveTogether()
        intentionalLeave = false
        isHost = false
        chatMessages.value = emptyList()
        val effectiveRelay = relayServerUrl.trim().trimEnd('/').ifBlank { DEFAULT_RELAY_SERVER }
        (context as? MusicService)?.let {
            it.queueTitle = context.getString(R.string.music_together)
        }
        sessionState.value = TogetherSessionState.Joining(inputLink)
        sessionJob = scope.launch(Dispatchers.IO) {
            val input = inputLink.trim()
            val normalizedPin = TogetherLink.extractPinFromInput(input)
            val info = TogetherLink.decode(input) ?: resolvePin(normalizedPin ?: input, effectiveRelay)?.joinInfo
            if (info == null) {
                withContext(Dispatchers.Main) {
                    sessionState.value = TogetherSessionState.Error(context.getString(R.string.together_error_invalid_link_pin))
                }
                return@launch
            }
            currentJoinInfo = info
            withContext(Dispatchers.Main) {
                (context as? MusicService)?.preparePlayerForTogetherGuest()
                sessionState.value = TogetherSessionState.Joining(inputLink)
            }

            val maxAttempts = 5
            val backoffMs = longArrayOf(1500L, 3000L, 5000L, 8000L, 12000L)
            var attempt = 0
            var wasConnectedAtLeastOnce = false
            var kickedOrDenied = false
            var promotedToHost = false

            while (!intentionalLeave && !kickedOrDenied && !promotedToHost && attempt <= maxAttempts) {
                var activeClientWs: DefaultClientWebSocketSession? = null
                try {
                    if (attempt > 0) {
                        withContext(Dispatchers.Main) {
                            sessionState.value = TogetherSessionState.Reconnecting(
                                attempt = attempt,
                                maxAttempts = maxAttempts,
                                isHost = false,
                                joinLink = inputLink
                            )
                        }
                    }

                    httpClient.webSocket(info.toWebSocketUrl()) {
                        activeClientWs = this
                        clientSession = this
                        val helloPacket = TogetherJson.json.encodeToString(
                            TogetherMessage.serializer(),
                            ClientHello(
                                TogetherProtocolVersion,
                                info.sessionId,
                                info.sessionKey,
                                stableClientId,
                                displayName,
                                avatar
                            )
                        )
                        send(helloPacket)

                        var selfPId = "guest"
                        var hasReceivedWelcome = false
                        var lastHelloRetryMs = System.currentTimeMillis()
                        val guestPingJob = launch(Dispatchers.IO) {
                            while (isActive && !hasReceivedWelcome) {
                                delay(150)
                            }
                            while (isActive && !intentionalLeave && !promotedToHost) {
                                val probe = TogetherJson.json.encodeToString(
                                    TogetherMessage.serializer(),
                                    PingProbe(
                                        probeId = UUID.randomUUID().toString(),
                                        sentAtElapsedMs = SystemClock.elapsedRealtime()
                                    )
                                )
                                try {
                                    send(probe)
                                } catch (_: Exception) {
                                    break
                                }
                                delay(4000)
                            }
                        }
                        try {
                            for (frame in incoming) {
                                if (frame !is Frame.Text) continue
                                val msgText = frame.readText()
                                try {
                                    val rootJson = runCatching { JSONObject(msgText) }.getOrNull()
                                    val eventType = rootJson?.optString("type")

                                    if (eventType == "promoted_to_host") {
                                        promotedToHost = true
                                        withContext(Dispatchers.Main) {
                                            promoteGuestToHost(info.sessionId, info.isOnline)
                                        }
                                        return@webSocket
                                    }

                                    if (eventType == "guest_connected" ||
                                        eventType == "guest_disconnected" ||
                                        eventType == "host_connected" ||
                                        eventType == "host_reconnected" ||
                                        eventType == "host_disconnected" ||
                                        eventType == "pong" ||
                                        eventType == "ping" ||
                                        eventType == "ack"
                                    ) {
                                        Timber.tag("TogetherManager").d("Ignoring relay control event on guest socket: $eventType")
                                        continue
                                    }

                                    if (eventType.isNullOrBlank() || eventType !in knownTogetherMessageTypes) {
                                        Timber.tag("TogetherManager").d("Ignoring unrecognized guest socket event: $eventType")
                                        continue
                                    }

                                    when (val msg = TogetherJson.json.decodeFromString<TogetherMessage>(msgText)) {
                                        is ServerWelcome -> {
                                            selfPId = msg.participantId
                                            hasReceivedWelcome = true
                                            roomSettings = msg.settings
                                            wasConnectedAtLeastOnce = true
                                            attempt = 0
                                        }
                                        is RoomStateMessage -> {
                                            val rs = msg.state
                                            wasConnectedAtLeastOnce = true
                                            attempt = 0
                                            roomSettings = rs.settings

                                            if (hasReceivedWelcome && rs.hostId != selfPId && rs.participants.none { it.id == selfPId }) {
                                                val now = System.currentTimeMillis()
                                                if (now - lastHelloRetryMs > 5_000L) {
                                                    lastHelloRetryMs = now
                                                    runCatching { send(helloPacket) }
                                                }
                                            }

                                            val authoritative = rs.chatHistory
                                            val authIds = authoritative.mapTo(HashSet(authoritative.size)) { it.id }
                                            val nowMs = System.currentTimeMillis()
                                            val recentPending = chatMessages.value.filter { local ->
                                                local.id !in authIds && !local.isSystem && (nowMs - local.timestampMs) < 15_000L
                                            }
                                            val mergedChat = (authoritative + recentPending)
                                                .distinctBy { it.id }
                                                .takeLast(100)
                                            if (mergedChat != chatMessages.value) {
                                                chatMessages.value = mergedChat
                                            }

                                            withContext(Dispatchers.Main) {
                                                if (rs.hostId == selfPId && !isHost) {
                                                    promotedToHost = true
                                                    promoteGuestToHost(info.sessionId, info.isOnline)
                                                } else {
                                                    sessionState.value = TogetherSessionState.Joined(
                                                        TogetherRole.Guest,
                                                        info.sessionId,
                                                        selfPId,
                                                        rs,
                                                        isOnline = info.isOnline
                                                    )
                                                    val isPending = rs.participants.find { it.id == selfPId }?.isPending == true
                                                    if (!isPending) {
                                                        syncPlayerToState(rs)
                                                    }
                                                }
                                            }
                                        }
                                        is ChatMessagePacket -> {
                                            val existing = chatMessages.value
                                            if (existing.none { it.id == msg.message.id }) {
                                                chatMessages.value = (existing + msg.message).takeLast(100)
                                            }
                                        }
                                        is SendReaction -> {
                                            if (roomSettings.allowReactions) {
                                                reactionsFlow.tryEmit(
                                                    FloatingReaction(id = msg.id, emoji = msg.emoji, senderName = msg.senderName)
                                                )
                                            }
                                        }
                                        is HostCommand -> {
                                            if (msg.command == "KICK") {
                                                kickedOrDenied = true
                                                withContext(Dispatchers.Main) {
                                                    sessionState.value = TogetherSessionState.Error(context.getString(R.string.together_disconnected_msg))
                                                }
                                                close()
                                                return@webSocket
                                            } else if (msg.command == "TRANSFER_HOST") {
                                                val newHostId = msg.args
                                                if (newHostId == selfPId) {
                                                    promotedToHost = true
                                                    withContext(Dispatchers.Main) {
                                                        promoteGuestToHost(info.sessionId, info.isOnline)
                                                    }
                                                    return@webSocket
                                                }
                                            }
                                        }
                                        is JoinDecision -> {
                                            if (!msg.approved) {
                                                kickedOrDenied = true
                                                withContext(Dispatchers.Main) {
                                                    sessionState.value = TogetherSessionState.Error(context.getString(R.string.together_error_request_denied))
                                                }
                                                close()
                                                return@webSocket
                                            }
                                        }
                                        is PingProbe -> {
                                            val pong = TogetherJson.json.encodeToString(
                                                TogetherMessage.serializer(),
                                                PingPong(probeId = msg.probeId, sentAtElapsedMs = msg.sentAtElapsedMs)
                                            )
                                            runCatching { send(pong) }
                                        }
                                        is PingPong -> {
                                            val rtt = (SystemClock.elapsedRealtime() - msg.sentAtElapsedMs).toInt().coerceIn(1, 9999)
                                            selfLatencyMs.value = rtt
                                            val report = TogetherJson.json.encodeToString(
                                                TogetherMessage.serializer(),
                                                ReportLatency(latencyMs = rtt)
                                            )
                                            runCatching { send(report) }
                                        }
                                        else -> {}
                                    }
                                } catch (e: Exception) {
                                    Timber.tag("TogetherManager").w(e, "Failed parsing guest message")
                                }
                            }
                        } finally {
                            guestPingJob.cancel()
                        }
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    if (!wasConnectedAtLeastOnce && attempt == 0) {
                        Timber.tag("TogetherManager").w(e, "Initial connect attempt failed")
                    }
                } finally {
                    if (!promotedToHost && activeClientWs != null && clientSession === activeClientWs) {
                        clientSession = null
                    }
                }

                if (intentionalLeave || kickedOrDenied || promotedToHost) break
                if (!wasConnectedAtLeastOnce && attempt >= 1) {
                    // Initial link/host unreachable after 2 tries
                    break
                }
                attempt++
                if (attempt <= maxAttempts) {
                    delay(backoffMs[(attempt - 1).coerceIn(0, backoffMs.lastIndex)])
                }
            }

            if (!intentionalLeave && !kickedOrDenied && !promotedToHost) {
                withContext(Dispatchers.Main) {
                    sessionState.value = TogetherSessionState.Error(
                        context.getString(
                            if (wasConnectedAtLeastOnce) R.string.together_error_connection_closed
                            else R.string.together_error_timeout
                        )
                    )
                }
            }
        }
    }

    private suspend fun syncPlayerToState(state: TogetherRoomState) = withContext(Dispatchers.Main) {
        if (state.queue.isEmpty()) return@withContext
        val targetIndex = state.currentIndex.coerceIn(0, state.queue.lastIndex)
        val currentTrack = state.queue[targetIndex]

        (context as? MusicService)?.preparePlayerForTogetherGuest()

        val expectedPosition = if (state.isPlaying && state.sentAtMs > 0) {
            val elapsed = System.currentTimeMillis() - state.sentAtMs
            (state.positionMs + (elapsed * state.speed).toLong()).coerceAtLeast(0L)
        } else {
            state.positionMs.coerceAtLeast(0L)
        }

        lastSyncedRoomTrackId = currentTrack.id
        lastSyncedQueueIds = state.queue.mapTo(HashSet(state.queue.size)) { it.id }

        isSyncing = true
        try {
            if (player.shuffleModeEnabled) {
                player.shuffleModeEnabled = false
            }
            if (player.repeatMode != state.repeatMode) {
                player.repeatMode = state.repeatMode
            }

            val targetQueueIds = state.queue.map { it.id }
            val currentCount = player.mediaItemCount
            val currentQueueIds = List(currentCount) { idx -> player.getMediaItemAt(idx).mediaId }
            val myIndex = player.currentMediaItemIndex
            val myTrackId = if (myIndex in 0 until currentCount) player.getMediaItemAt(myIndex).mediaId else null

            if (currentQueueIds == targetQueueIds) {
                if (myIndex != targetIndex) {
                    player.seekTo(targetIndex, expectedPosition)
                }
                if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
                    player.prepare()
                }
            } else if (myTrackId == currentTrack.id && currentTrack.id.isNotEmpty() && myIndex in 0 until currentCount) {
                if (myIndex > 0) {
                    player.removeMediaItems(0, myIndex)
                }
                if (player.mediaItemCount > 1) {
                    player.removeMediaItems(1, player.mediaItemCount)
                }
                if (targetIndex > 0) {
                    val prefix = state.queue.subList(0, targetIndex).map(::trackToMediaItem)
                    player.addMediaItems(0, prefix)
                }
                if (targetIndex < state.queue.lastIndex) {
                    val suffix = state.queue.subList(targetIndex + 1, state.queue.size).map(::trackToMediaItem)
                    player.addMediaItems(suffix)
                }
                if (player.currentMediaItemIndex != targetIndex) {
                    player.seekTo(targetIndex, player.currentPosition)
                }
                if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
                    player.prepare()
                }
            } else if (currentTrack.id.isNotEmpty()) {
                val items = state.queue.map(::trackToMediaItem)
                player.setMediaItems(items, targetIndex, expectedPosition)
                player.prepare()
            }

            if (state.isPlaying && !player.playWhenReady) {
                player.play()
            } else if (!state.isPlaying && player.playWhenReady) {
                player.pause()
            } else if (state.isPlaying && !player.isPlaying && player.playbackState == Player.STATE_READY) {
                player.play()
            }

            val currentParams = player.playbackParameters
            if (kotlin.math.abs(currentParams.speed - state.speed) > 0.01f ||
                kotlin.math.abs(currentParams.pitch - state.pitch) > 0.01f
            ) {
                player.playbackParameters = PlaybackParameters(state.speed, state.pitch)
            }

            if (kotlin.math.abs(player.currentPosition - expectedPosition) > 2000L) {
                player.seekTo(expectedPosition)
            }
        } finally {
            lastSyncCompletedElapsedMs = SystemClock.elapsedRealtime()
            isSyncing = false
        }
    }

    private fun playOrSeekToTrackPreservingQueue(track: TogetherTrack) {
        (context as? MusicService)?.let {
            it.clearQueueContinuationForTogether()
            it.queueTitle = context.getString(R.string.music_together)
        }
        var foundIndex = -1
        for (i in 0 until player.mediaItemCount) {
            if (player.getMediaItemAt(i).mediaId == track.id) {
                foundIndex = i
                break
            }
        }
        if (foundIndex != -1) {
            player.seekToDefaultPosition(foundIndex)
            if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
                player.prepare()
            }
            player.play()
        } else if (player.mediaItemCount > 0 && player.playbackState != Player.STATE_IDLE) {
            val insertIndex = (player.currentMediaItemIndex + 1).coerceIn(0, player.mediaItemCount)
            player.addMediaItem(insertIndex, trackToMediaItem(track))
            player.seekToDefaultPosition(insertIndex)
            player.play()
        } else {
            playTrackInternal(track)
        }
    }

    private fun playTrackInternal(track: TogetherTrack) {
        (context as? MusicService)?.let {
            it.clearQueueContinuationForTogether()
            it.queueTitle = context.getString(R.string.music_together)
        }
        val mediaItem = trackToMediaItem(track)
        player.setMediaItem(mediaItem)
        player.prepare()
        player.play()
    }

    fun sendReaction(emoji: String, senderName: String) {
        if (!roomSettings.allowReactions) return
        val msg = SendReaction(emoji = emoji, senderName = senderName)
        reactionsFlow.tryEmit(FloatingReaction(id = msg.id, emoji = emoji, senderName = senderName))
        scope.launch(Dispatchers.IO) {
            val jsonStr = TogetherJson.json.encodeToString(TogetherMessage.serializer(), msg)
            if (isHost) {
                if (isHostOnline && hostRelaySession != null) {
                    sendHostRelayBroadcast(jsonStr)
                } else {
                    hostChannels.values.forEach { channel ->
                        try { channel.send(jsonStr) } catch (e: Exception) {}
                    }
                }
            } else {
                try { clientSession?.send(jsonStr) } catch (e: Exception) {}
            }
        }
    }

    fun sendChatMessage(text: String, senderId: String, senderName: String) {
        val clean = text.trim().take(300)
        val activeAllowChat = when (val s = sessionState.value) {
            is TogetherSessionState.Joined -> s.roomState.settings.allowChat
            is TogetherSessionState.Hosting -> s.settings.allowChat
            else -> roomSettings.allowChat
        }
        if (clean.isEmpty() || !activeAllowChat) return
        val resolvedSenderId = if (isHost) {
            hostParticipants.values.firstOrNull { it.isHost }?.id ?: senderId
        } else {
            senderId
        }
        val chatMsg = TogetherChatMessage(
            senderId = resolvedSenderId,
            senderName = senderName,
            text = clean,
            timestampMs = System.currentTimeMillis()
        )
        if (isHost) {
            appendAndBroadcastChatMessage(chatMsg)
        } else {
            val activeClient = clientSession
            if (activeClient == null) {
                Timber.tag("TogetherManager").w("Cannot send chat message: guest clientSession is null")
                scope.launch(Dispatchers.Main) {
                    Toast.makeText(context, R.string.together_error_connection_closed, Toast.LENGTH_SHORT).show()
                }
                return
            }
            val existing = chatMessages.value
            chatMessages.value = (existing + chatMsg).takeLast(100)
            scope.launch(Dispatchers.IO) {
                val packet = TogetherJson.json.encodeToString(
                    TogetherMessage.serializer(),
                    ChatMessagePacket(chatMsg)
                )
                try {
                    activeClient.send(packet)
                } catch (e: Exception) {
                    Timber.tag("TogetherManager").w(e, "Failed to send chat message")
                    chatMessages.value = chatMessages.value.filterNot { it.id == chatMsg.id }
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, R.string.together_error_connection_closed, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    fun voteToSkip(voterId: String) {
        if (isHost) {
            scope.launch(Dispatchers.Main) {
                if (player.hasNextMediaItem()) {
                    player.seekToNextMediaItem()
                    player.play()
                }
                hostSkipVoterIds.clear()
                broadcastRoomState()
            }
        } else {
            scope.launch(Dispatchers.IO) {
                val packet = TogetherJson.json.encodeToString(
                    TogetherMessage.serializer(),
                    VoteSkipPacket(voterId)
                )
                try { clientSession?.send(packet) } catch (_: Exception) {}
            }
        }
    }

    fun requestTrack(track: TogetherTrack, requesterId: String, requesterName: String) {
        val msg = RequestTrack(track, requesterId, requesterName)
        if (isHost) {
            val existing = hostRequestedQueue[track.id]
            if (existing == null) {
                hostRequestedQueue[track.id] = TogetherRequestedTrack(
                    track = track,
                    requesterId = requesterId,
                    requesterName = requesterName,
                    upvotes = listOf(requesterId)
                )
                scope.launch(Dispatchers.Main) {
                    if (roomSettings.autoEnqueueRequests) {
                        enqueueTrackAsHost(track)
                    }
                    broadcastRoomState()
                }
            }
        } else {
            scope.launch(Dispatchers.IO) {
                try {
                    val jsonStr = TogetherJson.json.encodeToString(TogetherMessage.serializer(), msg)
                    clientSession?.send(jsonStr)
                } catch (e: Exception) {}
            }
        }
    }

    fun requestLuckyTrack(requesterId: String, requesterName: String) {
        scope.launch(Dispatchers.IO) {
            try {
                val surpriseQueries = listOf(
                    "top hits", "trending songs", "popular songs", "greatest hits", "viral songs",
                    "chill vibes", "party hits", "feel good music", "classic rock", "pop hits"
                )
                val searchResult = YouTube.search(surpriseQueries.random(), YouTube.SearchFilter.FILTER_SONG).getOrNull()
                val song = searchResult?.items?.filterIsInstance<SongItem>()?.randomOrNull()
                if (song != null) {
                    val track = TogetherTrack(
                        id = song.id,
                        title = song.title,
                        artists = song.artists.map { it.name },
                        durationSec = song.duration ?: -1,
                        thumbnailUrl = song.thumbnail
                    )
                    requestTrack(track, requesterId, requesterName)
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, context.getString(R.string.together_lucky_requested, song.title), Toast.LENGTH_SHORT).show()
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, context.getString(R.string.together_lucky_failed), Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, context.getString(R.string.together_lucky_failed), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun shuffleAndPlayRequestedTrack() {
        if (!isHost || hostRequestedQueue.isEmpty()) return
        val randomTrack = hostRequestedQueue.values.randomOrNull() ?: return
        playRequestedTrack(randomTrack.track.id)
    }

    fun upvoteTrack(trackId: String, voterId: String) {
        if (isHost) {
            val existing = hostRequestedQueue[trackId]
            if (existing != null) {
                val upvotes = existing.upvotes.toMutableList()
                if (upvotes.contains(voterId)) {
                    upvotes.remove(voterId)
                } else {
                    upvotes.add(voterId)
                }
                hostRequestedQueue[trackId] = existing.copy(upvotes = upvotes)
                broadcastRoomState()
            }
        } else {
            scope.launch(Dispatchers.IO) {
                try {
                    val msg = UpvoteTrack(trackId, voterId)
                    val jsonStr = TogetherJson.json.encodeToString(TogetherMessage.serializer(), msg)
                    clientSession?.send(jsonStr)
                } catch (e: Exception) {}
            }
        }
    }

    fun playRequestedTrack(trackId: String) {
        if (!isHost) return
        val reqTrack = hostRequestedQueue.remove(trackId) ?: return
        scope.launch(Dispatchers.Main) {
            isSyncing = true
            try {
                playOrSeekToTrackPreservingQueue(reqTrack.track)
            } finally {
                isSyncing = false
            }
            broadcastRoomState()
        }
    }

    fun removeRequestedTrack(trackId: String) {
        if (isHost) {
            hostRequestedQueue.remove(trackId)
            removeTrackFromQueueAsHost(trackId)
        } else {
            scope.launch(Dispatchers.IO) {
                try {
                    val msg = RemoveRequestTrack(trackId)
                    val jsonStr = TogetherJson.json.encodeToString(TogetherMessage.serializer(), msg)
                    clientSession?.send(jsonStr)
                } catch (e: Exception) {}
            }
        }
    }

    fun transferHost(newHostId: String) {
        if (!isHost) return
        val target = hostParticipants[newHostId] ?: return

        val currentHostId = hostParticipants.values.firstOrNull { it.isHost }?.id
        if (currentHostId != null) {
            hostParticipants[currentHostId] = hostParticipants[currentHostId]!!.copy(isHost = false)
        }
        hostParticipants[newHostId] = target.copy(isHost = true, isPending = false)

        val transferCommand = HostCommand("TRANSFER_HOST", newHostId)
        val jsonMsg = TogetherJson.json.encodeToString(TogetherMessage.serializer(), transferCommand)

        scope.launch(Dispatchers.IO) {
            if (isHostOnline && hostRelaySession != null) {
                sendHostRelayBroadcast(jsonMsg)
            } else {
                hostChannels.values.forEach { channel ->
                    try { channel.send(jsonMsg) } catch (e: Exception) {}
                }
            }
        }

        isHost = false
        broadcastJob?.cancel()
        latencyProbeJob?.cancel()
        selfLatencyMs.value = null

        val hostingState = sessionState.value as? TogetherSessionState.Hosting
        if (hostingState != null) {
            val updatedState = getCurrentRoomState(hostingState.sessionId).copy(
                hostId = newHostId,
                participants = hostParticipants.values.toList()
            )
            sessionState.value = TogetherSessionState.Joined(
                role = TogetherRole.Guest,
                sessionId = hostingState.sessionId,
                selfParticipantId = currentHostId ?: "guest",
                roomState = updatedState,
                isOnline = hostingState.isOnline
            )
        }
    }

    private fun promoteGuestToHost(sessionId: String, isOnline: Boolean) {
        val joinedState = sessionState.value as? TogetherSessionState.Joined ?: return
        isHost = true
        isHostOnline = isOnline
        roomSettings = joinedState.roomState.settings

        val updatedParticipants = joinedState.roomState.participants.map {
            if (it.id == joinedState.selfParticipantId) it.copy(isHost = true, isPending = false, isConnected = true)
            else it.copy(isHost = false)
        }

        val seededHistory = (joinedState.roomState.chatHistory + chatMessages.value)
            .distinctBy { it.id }
            .takeLast(100)
        synchronized(hostChatHistory) {
            hostChatHistory.clear()
            hostChatHistory.addAll(seededHistory)
            chatMessages.value = hostChatHistory.toList()
        }

        val newRoomState = joinedState.roomState.copy(
            hostId = joinedState.selfParticipantId,
            participants = updatedParticipants,
            chatHistory = seededHistory
        )

        hostParticipants.clear()
        updatedParticipants.forEach { hostParticipants[it.id] = it }
        hostRequestedQueue.clear()
        joinedState.roomState.requestedQueue.forEach { hostRequestedQueue[it.track.id] = it }
        clientSession = null

        val info = currentJoinInfo
        val joinLink = info?.let { TogetherLink.encode(it) } ?: ""

        sessionState.value = TogetherSessionState.Hosting(
            sessionId = sessionId,
            joinLink = joinLink,
            pin = currentPin,
            localAddressHint = null,
            port = 0,
            settings = newRoomState.settings,
            roomState = newRoomState,
            isOnline = isOnline
        )

        if (isOnline && info != null && !info.serverUrl.isNullOrBlank()) {
            val wsBase = normalizeRelayWsBase(info.serverUrl)
            val hostName = updatedParticipants.firstOrNull { it.isHost }?.name ?: "Host"
            if (currentPin.isBlank()) {
                currentPin = (100000..999999).random().toString()
            }
            val hostWsUrl = "$wsBase/together/relay?sessionId=${encodeQueryValue(sessionId)}&sessionKey=${encodeQueryValue(info.sessionKey)}&role=host&pin=${encodeQueryValue(currentPin)}&name=${encodeQueryValue(hostName)}"
            sessionJob = scope.launch(Dispatchers.IO) {
                runOnlineHostRelayLoop(sessionId, joinLink, hostWsUrl, initialMaxAttempts = 5)
            }
        } else {
            startPeriodicBroadcast()
        }

        scope.launch(Dispatchers.Main) {
            Toast.makeText(context, R.string.together_promoted_to_host, Toast.LENGTH_LONG).show()
        }
    }

    fun leaveTogether() {
        intentionalLeave = true
        sessionJob?.cancel()
        sessionJob = null
        hostDisconnectGraceJobs.values.forEach { it.cancel() }
        hostDisconnectGraceJobs.clear()

        if (isHost) {
            val secondPerson = hostParticipants.values
                .filter { !it.isHost && !it.isPending && it.isConnected }
                .minByOrNull { it.joinedAt }

            if (secondPerson != null) {
                transferHost(secondPerson.id)
            }
        }

        broadcastJob?.cancel()
        latencyProbeJob?.cancel()
        discoveryJob?.cancel()
        discoverySocket?.close()
        val engineToStop = serverEngine
        serverEngine = null
        val sessionToClose = clientSession
        clientSession = null
        val hostSessionToClose = hostRelaySession
        hostRelaySession = null
        isHost = false
        isHostOnline = false
        lastSyncedRoomTrackId = null
        lastSyncedQueueIds = emptySet()
        lastSyncCompletedElapsedMs = 0L
        lastBroadcastElapsedMs = 0L
        lastLatencyPushElapsedMs = 0L
        selfLatencyMs.value = null
        roomSettings = TogetherRoomSettings()
        chatMessages.value = emptyList()

        sessionState.value = TogetherSessionState.Idle

        runCatching { player.playbackParameters = PlaybackParameters(1.0f, 1.0f) }

        scope.launch(Dispatchers.IO) {
            try { engineToStop?.stop(100, 500) } catch (_: Exception) {}
            try { sessionToClose?.close() } catch (_: Exception) {}
            try { hostSessionToClose?.close() } catch (_: Exception) {}
        }
    }

    fun updateSettings(s: TogetherRoomSettings) {
        roomSettings = s
        if (!s.requireHostApprovalToJoin) {
            hostParticipants.forEach { (pid, participant) ->
                if (participant.isPending) {
                    hostParticipants[pid] = participant.copy(isPending = false)
                }
            }
        }
        broadcastRoomState()
    }

    fun kickParticipant(pId: String) {
        if (!isHost) return
        scope.launch {
            val ch = hostChannels.remove(pId)
            hostParticipants.remove(pId)
            try {
                ch?.close()
            } catch (e: Exception) {}
            broadcastRoomState()
        }
    }

    fun banParticipant(pId: String) {
        if (!isHost) return
        kickParticipant(pId)
    }

    fun approveParticipant(pId: String, approved: Boolean) {
        if (!isHost) return
        scope.launch {
            if (approved) {
                val p = hostParticipants[pId]
                if (p != null) {
                    hostParticipants[pId] = p.copy(isPending = false)
                    val ch = hostChannels[pId]
                    try {
                        val sId = (sessionState.value as? TogetherSessionState.Hosting)?.sessionId ?: ""
                        ch?.send(TogetherJson.json.encodeToString(TogetherMessage.serializer(), JoinDecision(sId, pId, true)))
                    } catch (e: Exception) {}
                    broadcastRoomState()
                }
            } else {
                kickParticipant(pId)
            }
        }
    }

    private fun getIpAddress(): String? = java.net.NetworkInterface.getNetworkInterfaces().toList()
        .flatMap { it.inetAddresses.toList() }
        .firstOrNull { !it.isLoopbackAddress && it is java.net.Inet4Address }?.hostAddress
}

// --- FLOATING REACTIONS OVERLAY ---

@Composable
private fun FloatingReactionItem(
    reaction: FloatingReaction,
    onAnimationEnd: () -> Unit
) {
    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(reaction.id) {
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2800, easing = LinearEasing)
        )
        onAnimationEnd()
    }

    val startY = -120f
    val endY = -550f
    val currentY = startY + (animProgress.value * (endY - startY))

    val alpha = when {
        animProgress.value < 0.15f -> animProgress.value / 0.15f
        animProgress.value > 0.75f -> (1f - animProgress.value) / 0.25f
        else -> 1f
    }
    
    val xOffset = sin(animProgress.value * 3 * PI).toFloat() * 30f + (reaction.randomXFactor * 160f - 80f)

    Box(
        modifier = Modifier
            .offset(x = xOffset.dp, y = currentY.dp)
            .graphicsLayer {
                this.alpha = alpha.coerceIn(0f, 1f)
                scaleX = 0.8f + (animProgress.value * 0.4f)
                scaleY = 0.8f + (animProgress.value * 0.4f)
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = reaction.emoji, fontSize = 38.sp)
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                shadowElevation = 2.dp
            ) {
                Text(
                    text = reaction.senderName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun FloatingReactionsOverlay(
    togetherManager: TogetherManager?,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (togetherManager == null) return
    val activeReactions = remember { mutableStateListOf<FloatingReaction>() }

    LaunchedEffect(enabled) {
        if (!enabled) activeReactions.clear()
    }

    LaunchedEffect(togetherManager, enabled) {
        if (!enabled) return@LaunchedEffect
        togetherManager.reactionsFlow.collect { reaction ->
            if (activeReactions.size > 20) activeReactions.removeAt(0)
            activeReactions.add(reaction)
        }
    }

    if (!enabled) return

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(com.cgens67.avidtune.rememberAppSystemBarsInsets().only(WindowInsetsSides.Bottom)),
        contentAlignment = Alignment.BottomCenter
    ) {
        activeReactions.forEach { reaction ->
            key(reaction.id) {
                FloatingReactionItem(
                    reaction = reaction,
                    onAnimationEnd = { activeReactions.remove(reaction) }
                )
            }
        }
    }
}

// --- UI COMPONENTS ---

@Composable
private fun EmojiReactionsBar(
    onSendReaction: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = stringResource(R.string.together_reactions),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TOGETHER_EMOJIS.forEach { emoji ->
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (isPressed) 0.8f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "emoji_scale"
                    )

                    Surface(
                        onClick = { onSendReaction(emoji) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        interactionSource = interactionSource,
                        modifier = Modifier
                            .size(46.dp)
                            .scale(scale)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Text(text = emoji, fontSize = 24.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParticipantAvatar(
    participant: TogetherParticipant,
    modifier: Modifier = Modifier,
    color: Color,
    textColor: Color,
    textStyle: androidx.compose.ui.text.TextStyle
) {
    if (participant.avatar != null) {
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(participant.avatar)
                .crossfade(true)
                .build(),
            contentDescription = null,
            modifier = modifier.clip(CircleShape),
            contentScale = ContentScale.Crop,
            success = { SubcomposeAsyncImageContent() },
            error = {
                Box(
                    modifier = Modifier.fillMaxSize().background(color),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = participant.name.take(1).uppercase(),
                        style = textStyle,
                        color = textColor
                    )
                }
            },
            loading = {
                Box(
                    modifier = Modifier.fillMaxSize().background(color),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = participant.name.take(1).uppercase(),
                        style = textStyle,
                        color = textColor
                    )
                }
            }
        )
    } else {
        Box(
            modifier = modifier.clip(CircleShape).background(color),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = participant.name.take(1).uppercase(),
                style = textStyle,
                color = textColor
            )
        }
    }
}

// --- MAIN SCREEN ---

@SuppressLint("LocalContextGetResourceValueCall")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicTogetherScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    val handleBack: () -> Unit = onBack

    val (welcomeShown, setWelcomeShown) = rememberPreference(TogetherWelcomeShownKey, false)
    var welcomeDismissedThisSession by rememberSaveable { mutableStateOf(false) }
    val showWelcome = !welcomeShown && !welcomeDismissedThisSession

    if (showWelcome) {
        WelcomeDialog(
            onGotIt = { dontShowAgain ->
                welcomeDismissedThisSession = true
                if (dontShowAgain) setWelcomeShown(true)
            },
            onDismiss = { welcomeDismissedThisSession = true },
        )
    }

    val (displayName, setDisplayName) = rememberPreference(
        TogetherDisplayNameKey,
        defaultValue = Build.MODEL?.takeIf { it.isNotBlank() } ?: context.getString(R.string.app_name),
    )

    val (networkMode, setNetworkMode) = rememberPreference(
        TogetherNetworkModeKey,
        defaultValue = "ONLINE"
    )
    val isOnlineMode = networkMode == "ONLINE"

    val (relayServerUrl, setRelayServerUrl) = rememberPreference(
        TogetherRelayServerKey,
        defaultValue = DEFAULT_RELAY_SERVER
    )
    LaunchedEffect(isOnlineMode, relayServerUrl) {
        if (isOnlineMode) {
            playerConnection.service.togetherManager.prewarmRelayServer(relayServerUrl)
        }
    }

    val avatarManager = remember { AvatarPreferenceManager(context) }
    val currentAvatarSelection by avatarManager.getAvatarSelection.collectAsState(initial = AvatarSelection.Default)
    val currentAvatar = AvatarUtils.getAvatarSource(currentAvatarSelection)

    val (port, setPort) = rememberPreference(TogetherDefaultPortKey, defaultValue = 42117)
    val (allowAddTracks, setAllowAddTracksRaw) = rememberPreference(TogetherAllowGuestsToAddTracksKey, defaultValue = true)
    val (allowControlPlayback, setAllowControlPlaybackRaw) = rememberPreference(TogetherAllowGuestsToControlPlaybackKey, defaultValue = false)
    val (requireApproval, setRequireApprovalRaw) = rememberPreference(TogetherRequireHostApprovalToJoinKey, defaultValue = false)
    val (autoEnqueue, setAutoEnqueueRaw) = rememberPreference(TogetherAutoEnqueueRequestsKey, defaultValue = true)
    val (allowReactions, setAllowReactionsRaw) = rememberPreference(TogetherAllowReactionsKey, defaultValue = true)
    val (allowChat, setAllowChatRaw) = rememberPreference(TogetherAllowChatKey, defaultValue = true)
    val (togetherCrossfadeEnabled, setTogetherCrossfadeEnabledRaw) = rememberPreference(TogetherCrossfadeEnabledKey, defaultValue = false)
    val (togetherCrossfadeDuration, setTogetherCrossfadeDurationRaw) = rememberPreference(TogetherCrossfadeDurationKey, defaultValue = 6f)
    val (togetherCrossfadeGapless, setTogetherCrossfadeGaplessRaw) = rememberPreference(TogetherCrossfadeGaplessKey, defaultValue = true)
    val (togetherCrossfadeCurveRaw, setTogetherCrossfadeCurveRaw) = rememberPreference(TogetherCrossfadeCurveKey, defaultValue = CrossfadeCurve.EASE_OUT_QUAD.name)
    val (togetherCrossfadeCustomCurveRaw, setTogetherCrossfadeCustomCurveRaw) = rememberPreference(TogetherCrossfadeCustomCurveKey, defaultValue = "")
    val togetherCrossfadeCurve = remember(togetherCrossfadeCurveRaw) {
        togetherCrossfadeCurveRaw.toEnum(CrossfadeCurve.EASE_OUT_QUAD)
    }
    val togetherCrossfadeCustomCurve = remember(togetherCrossfadeCustomCurveRaw) {
        CrossfadeCustomCurve.decode(togetherCrossfadeCustomCurveRaw.ifBlank { null })
    }
    val (lastJoinLink, setLastJoinLink) = rememberPreference(TogetherLastJoinLinkKey, defaultValue = "")

    val sessionStateFlow = remember(playerConnection) { playerConnection.service.togetherSessionState }
    val sessionState by sessionStateFlow.collectAsState()
    val chatMessages by playerConnection.service.togetherManager.chatMessages.collectAsState()
    val selfLatencyMs by playerConnection.service.togetherManager.selfLatencyMs.collectAsState()

    val isHosting = sessionState is TogetherSessionState.Hosting
    val isJoining = sessionState is TogetherSessionState.Joining
    val isReconnecting = sessionState is TogetherSessionState.Reconnecting
    val isIdle = sessionState is TogetherSessionState.Idle || sessionState is TogetherSessionState.Error
    val isHostRole = when (val state = sessionState) {
        is TogetherSessionState.Hosting -> true
        is TogetherSessionState.Joined  -> state.role is TogetherRole.Host
        is TogetherSessionState.Reconnecting -> state.isHost
        else -> false
    }
    val isCreatingSessionLoading = (sessionState as? TogetherSessionState.Hosting)?.roomState == null && isHosting
    val isJoinedAsGuest = (sessionState as? TogetherSessionState.Joined)?.role is TogetherRole.Guest
    val isWaitingApproval = run {
        val joined = sessionState as? TogetherSessionState.Joined ?: return@run false
        joined.role is TogetherRole.Guest && joined.roomState.participants.firstOrNull { it.id == joined.selfParticipantId }?.isPending == true
    }
    val isJoinedAsAcceptedGuest = isJoinedAsGuest && !isWaitingApproval
    val disableJoinUi = isHostRole || isCreatingSessionLoading || isJoinedAsGuest || isReconnecting

    val selfParticipantId = remember(sessionState) {
        when (val s = sessionState) {
            is TogetherSessionState.Hosting -> s.roomState?.hostId ?: "host"
            is TogetherSessionState.Joined -> s.selfParticipantId
            else -> "user"
        }
    }

    val requestedQueue = remember(sessionState) {
        when (val s = sessionState) {
            is TogetherSessionState.Hosting -> s.roomState?.requestedQueue.orEmpty()
            is TogetherSessionState.Joined -> s.roomState.requestedQueue
            else -> emptyList()
        }
    }

    var showNameDialog by rememberSaveable { mutableStateOf(false) }
    var showPortDialog by rememberSaveable { mutableStateOf(false) }
    var showRelayServerDialog by rememberSaveable { mutableStateOf(false) }
    var showJoinDialog by rememberSaveable { mutableStateOf(false) }
    var showRequestTrackDialog by rememberSaveable { mutableStateOf(false) }
    var showRoomSettingsSheet by rememberSaveable { mutableStateOf(false) }

    val hostingLan = sessionState as? TogetherSessionState.Hosting
    val lanParticipants = hostingLan?.roomState?.participants.orEmpty()
    var confirmKickParticipantId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmBanParticipantId  by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmTransferHostParticipantId by rememberSaveable { mutableStateOf<String?>(null) }
    val confirmKickName = lanParticipants.firstOrNull { it.id == confirmKickParticipantId }?.name
    val confirmBanName  = lanParticipants.firstOrNull { it.id == confirmBanParticipantId  }?.name
    val confirmTransferHostName = lanParticipants.firstOrNull { it.id == confirmTransferHostParticipantId }?.name

    var discoveredSessions by remember { mutableStateOf<List<DiscoveredSession>>(emptyList()) }

    LaunchedEffect(isIdle, isOnlineMode) {
        if (isIdle && !isOnlineMode) {
            while (isActive) {
                val sessions = playerConnection.service.togetherManager.discoverSessions()
                discoveredSessions = sessions
                delay(5000)
            }
        } else {
            discoveredSessions = emptyList()
        }
    }

    LaunchedEffect(disableJoinUi, isJoining, isHosting) {
        if (disableJoinUi || isJoining || isHosting) showJoinDialog = false
    }

    LaunchedEffect(isHostRole) {
        if (!isHostRole) showRoomSettingsSheet = false
    }

    val activeRoomState = when (val s = sessionState) {
        is TogetherSessionState.Hosting -> s.roomState
        is TogetherSessionState.Joined -> s.roomState
        else -> null
    }
    val activeHostSettings = (sessionState as? TogetherSessionState.Hosting)?.let { it.roomState?.settings ?: it.settings }
    val roomSettingsActive = activeRoomState?.settings ?: activeHostSettings ?: TogetherRoomSettings(
        allowGuestsToAddTracks = allowAddTracks,
        allowGuestsToControlPlayback = allowControlPlayback,
        requireHostApprovalToJoin = requireApproval,
        autoEnqueueRequests = autoEnqueue,
        allowReactions = allowReactions,
        allowChat = allowChat,
        crossfadeEnabled = togetherCrossfadeEnabled,
        crossfadeDurationSeconds = togetherCrossfadeDuration,
        crossfadeGapless = togetherCrossfadeGapless,
        crossfadeCurve = togetherCrossfadeCurveRaw,
        crossfadeCustomCurveEncoded = togetherCrossfadeCustomCurveRaw,
    )

    fun pushSettingsToActiveSession(
        addTracks: Boolean = roomSettingsActive.allowGuestsToAddTracks,
        controlPlayback: Boolean = roomSettingsActive.allowGuestsToControlPlayback,
        approval: Boolean = roomSettingsActive.requireHostApprovalToJoin,
        autoAdd: Boolean = roomSettingsActive.autoEnqueueRequests,
        reactions: Boolean = roomSettingsActive.allowReactions,
        chat: Boolean = roomSettingsActive.allowChat,
        crossfadeEnabled: Boolean = roomSettingsActive.crossfadeEnabled,
        crossfadeDurationSeconds: Float = roomSettingsActive.crossfadeDurationSeconds,
        crossfadeGapless: Boolean = roomSettingsActive.crossfadeGapless,
        crossfadeCurve: String = roomSettingsActive.crossfadeCurve,
        crossfadeCustomCurveEncoded: String = roomSettingsActive.crossfadeCustomCurveEncoded,
    ) {
        if (isHostRole) {
            playerConnection.service.updateTogetherSettings(
                TogetherRoomSettings(
                    allowGuestsToAddTracks = addTracks,
                    allowGuestsToControlPlayback = controlPlayback,
                    requireHostApprovalToJoin = approval,
                    autoEnqueueRequests = autoAdd,
                    allowReactions = reactions,
                    allowChat = chat,
                    crossfadeEnabled = crossfadeEnabled,
                    crossfadeDurationSeconds = crossfadeDurationSeconds,
                    crossfadeGapless = crossfadeGapless,
                    crossfadeCurve = crossfadeCurve,
                    crossfadeCustomCurveEncoded = crossfadeCustomCurveEncoded,
                )
            )
        }
    }

    val setAllowAddTracks: (Boolean) -> Unit = { v -> setAllowAddTracksRaw(v); pushSettingsToActiveSession(addTracks = v) }
    val setAllowControlPlayback: (Boolean) -> Unit = { v -> setAllowControlPlaybackRaw(v); pushSettingsToActiveSession(controlPlayback = v) }
    val setRequireApproval: (Boolean) -> Unit = { v -> setRequireApprovalRaw(v); pushSettingsToActiveSession(approval = v) }
    val setAutoEnqueue: (Boolean) -> Unit = { v -> setAutoEnqueueRaw(v); pushSettingsToActiveSession(autoAdd = v) }
    val setAllowReactions: (Boolean) -> Unit = { v -> setAllowReactionsRaw(v); pushSettingsToActiveSession(reactions = v) }
    val setAllowChat: (Boolean) -> Unit = { v -> setAllowChatRaw(v); pushSettingsToActiveSession(chat = v) }
    val setTogetherCrossfadeEnabled: (Boolean) -> Unit = { v ->
        setTogetherCrossfadeEnabledRaw(v)
        pushSettingsToActiveSession(crossfadeEnabled = v)
    }
    val setTogetherCrossfadeDuration: (Float) -> Unit = { v ->
        setTogetherCrossfadeDurationRaw(v)
        pushSettingsToActiveSession(crossfadeDurationSeconds = v)
    }
    val setTogetherCrossfadeGapless: (Boolean) -> Unit = { v ->
        setTogetherCrossfadeGaplessRaw(v)
        pushSettingsToActiveSession(crossfadeGapless = v)
    }
    val setTogetherCrossfadeCurve: (CrossfadeCurve) -> Unit = { v ->
        setTogetherCrossfadeCurveRaw(v.name)
        pushSettingsToActiveSession(crossfadeCurve = v.name)
    }
    val setTogetherCrossfadeCustomCurve: (CrossfadeCustomCurve) -> Unit = { v ->
        val encoded = v.encode()
        setTogetherCrossfadeCustomCurveRaw(encoded)
        pushSettingsToActiveSession(crossfadeCustomCurveEncoded = encoded)
    }

    if (showNameDialog) {
        com.cgens67.avidtune.ui.component.TextFieldDialog(
            title = { Text(stringResource(R.string.together_display_name)) }, 
            placeholder = { Text(stringResource(R.string.together_display_name_placeholder)) }, 
            isInputValid = { it.trim().isNotBlank() }, 
            onDone = { setDisplayName(it.trim()) }, 
            onDismiss = { showNameDialog = false }
        )
    }

    if (showPortDialog) {
        com.cgens67.avidtune.ui.component.TextFieldDialog(
            title = { Text(stringResource(R.string.together_port)) }, 
            placeholder = { Text("42117") }, 
            isInputValid = { it.trim().toIntOrNull() in 1..65535 }, 
            onDone = { setPort(it.trim().toInt()) }, 
            onDismiss = { showPortDialog = false }
        )
    }

    if (showRelayServerDialog) {
        com.cgens67.avidtune.ui.component.TextFieldDialog(
            title = { Text(stringResource(R.string.together_relay_server_url)) }, 
            placeholder = { Text(DEFAULT_RELAY_SERVER) }, 
            initialTextFieldValue = androidx.compose.ui.text.input.TextFieldValue(relayServerUrl),
            isInputValid = { it.trim().isNotBlank() }, 
            onDone = { setRelayServerUrl(it.trim()) }, 
            onDismiss = { showRelayServerDialog = false }
        )
    }

    var joinInput by rememberSaveable { mutableStateOf(lastJoinLink) }
    val canJoin = remember(joinInput) { joinInput.trim().isNotEmpty() }

    val qrPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val decoded = TogetherQrUtils.decodeQrFromUri(context, uri)
            val parsed = decoded?.let { TogetherLink.decode(it) }
            val pinFromQr = decoded?.let { TogetherLink.extractPinFromInput(it) }
            val targetInput = when {
                parsed != null -> TogetherLink.encode(parsed)
                pinFromQr != null -> pinFromQr
                else -> null
            }
            if (targetInput != null) {
                joinInput = targetInput
                setLastJoinLink(targetInput)
                playerConnection.service.togetherManager.joinTogether(
                    inputLink = targetInput,
                    displayName = displayName,
                    avatar = currentAvatar,
                    relayServerUrl = relayServerUrl
                )
                showJoinDialog = false
            } else {
                Toast.makeText(context, R.string.together_qr_not_found, Toast.LENGTH_SHORT).show()
            }
        }
    }

    if (showJoinDialog) {
        CustomJoinDialog(
            initialValue = joinInput,
            onDismiss = { showJoinDialog = false },
            onScanQrImage = {
                qrPhotoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onJoin = { raw ->
                val trimmed = raw.trim()
                joinInput = trimmed
                setLastJoinLink(trimmed)
                playerConnection.service.togetherManager.joinTogether(
                    inputLink = trimmed,
                    displayName = displayName,
                    avatar = currentAvatar,
                    relayServerUrl = relayServerUrl
                )
                showJoinDialog = false
            }
        )
    }

    if (showRequestTrackDialog) {
        SearchAndRequestTrackDialog(
            onDismiss = { showRequestTrackDialog = false },
            onRequestTrack = { track: TogetherTrack ->
                showRequestTrackDialog = false
                playerConnection.service.togetherManager.requestTrack(track, selfParticipantId, displayName)
            }
        )
    }

    if (confirmTransferHostParticipantId != null) {
        AlertDialog(
            onDismissRequest = { confirmTransferHostParticipantId = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.together_transfer_host)) },
            text = { Text(stringResource(R.string.together_transfer_host_confirm, confirmTransferHostName ?: stringResource(R.string.unknown)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = {
                Button(
                    onClick = {
                        val pid = confirmTransferHostParticipantId ?: return@Button
                        confirmTransferHostParticipantId = null
                        playerConnection.service.togetherManager.transferHost(pid)
                    },
                    shapes = ButtonDefaults.shapes(
                        shape = CircleShape,
                        pressedShape = RoundedCornerShape(12.dp),
                    ),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(stringResource(R.string.together_transfer_host), fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmTransferHostParticipantId = null },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(R.string.dismiss))
                }
            }
        )
    }

    if (confirmKickParticipantId != null) {
        AlertDialog(
            onDismissRequest = { confirmKickParticipantId = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.together_kick)) },
            text = { Text(stringResource(R.string.together_kick_confirm, confirmKickName ?: stringResource(R.string.unknown)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = { Button(onClick = { val pid = confirmKickParticipantId ?: return@Button; confirmKickParticipantId = null; playerConnection.service.kickTogetherParticipant(pid) }, shapes = ButtonDefaults.shapes(shape = CircleShape, pressedShape = RoundedCornerShape(12.dp)), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text(stringResource(R.string.together_kick), fontWeight = FontWeight.SemiBold) } },
            dismissButton = { TextButton(onClick = { confirmKickParticipantId = null }, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.dismiss)) } },
        )
    }

    if (confirmBanParticipantId != null) {
        AlertDialog(
            onDismissRequest = { confirmBanParticipantId = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.together_ban)) },
            text = { Text(stringResource(R.string.together_ban_confirm, confirmBanName ?: stringResource(R.string.unknown)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = { Button(onClick = { val pid = confirmBanParticipantId ?: return@Button; confirmBanParticipantId = null; playerConnection.service.banTogetherParticipant(pid) }, shapes = ButtonDefaults.shapes(shape = CircleShape, pressedShape = RoundedCornerShape(12.dp)), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text(stringResource(R.string.together_ban), fontWeight = FontWeight.SemiBold) } },
            dismissButton = { TextButton(onClick = { confirmBanParticipantId = null }, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.dismiss)) } },
        )
    }

    if (showRoomSettingsSheet && isHostRole) {
        HostRoomSettingsModalSheet(
            settings = roomSettingsActive,
            onAllowAddTracksChange = setAllowAddTracks,
            onAutoEnqueueChange = setAutoEnqueue,
            onAllowControlPlaybackChange = setAllowControlPlayback,
            onRequireApprovalChange = setRequireApproval,
            onAllowReactionsChange = setAllowReactions,
            onAllowChatChange = setAllowChat,
            onCrossfadeEnabledChange = setTogetherCrossfadeEnabled,
            onCrossfadeDurationChange = setTogetherCrossfadeDuration,
            onCrossfadeGaplessChange = setTogetherCrossfadeGapless,
            onCrossfadeCurveChange = setTogetherCrossfadeCurve,
            onCrossfadeCustomCurveChange = setTogetherCrossfadeCustomCurve,
            onDismiss = { showRoomSettingsSheet = false }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
            val showReactionsUi = (isHosting || isJoinedAsAcceptedGuest) && roomSettingsActive.allowReactions
            FloatingReactionsOverlay(
                togetherManager = playerConnection.service.togetherManager,
                enabled = showReactionsUi,
                modifier = Modifier.fillMaxSize().zIndex(150f)
            )

            Column(
                Modifier
                    .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                    .verticalScroll(rememberScrollState()),
            ) {
                Spacer(Modifier.windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top)))

                StatusCard(
                    state = sessionState,
                    hostName = displayName,
                    relayServerUrl = relayServerUrl,
                    selfLatencyMs = selfLatencyMs,
                    onCopyText = { value ->
                        clipboard.setText(AnnotatedString(value))
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
                    },
                    onShareLink = { link ->
                        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, link)
                        }, null))
                    },
                    onLeave = { playerConnection.service.leaveTogether() },
                    modifier = Modifier.padding(horizontal = 16.dp).padding(top = 4.dp, bottom = 12.dp)
                )

                if (isJoinedAsAcceptedGuest && roomSettingsActive.crossfadeEnabled) {
                    GuestCrossfadeStatusCard(
                        settings = roomSettingsActive,
                        modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp)
                    )
                }

                if (isHosting || isJoinedAsAcceptedGuest) {
                    val activeListeners = activeRoomState?.participants?.count { !it.isPending && it.isConnected }?.coerceAtLeast(1) ?: 1
                    val skipVoterIds = activeRoomState?.skipVoterIds.orEmpty()

                    AnimatedVisibility(
                        visible = roomSettingsActive.allowReactions,
                        enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                        exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
                    ) {
                        EmojiReactionsBar(
                            onSendReaction = { emoji ->
                                playerConnection.service.togetherManager.sendReaction(emoji, displayName)
                            },
                            modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp)
                        )
                    }

                    TogetherRoomChatCard(
                        messages = chatMessages,
                        selfParticipantId = selfParticipantId,
                        allowChat = roomSettingsActive.allowChat,
                        onSendMessage = { msg ->
                            playerConnection.service.togetherManager.sendChatMessage(msg, selfParticipantId, displayName)
                        },
                        modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp)
                    )

                    RequestedTracksCard(
                        requestedQueue = requestedQueue,
                        selfParticipantId = selfParticipantId,
                        isHost = isHostRole,
                        skipVoteCount = skipVoterIds.size,
                        requiredSkipVotes = (activeListeners / 2) + 1,
                        hasVotedSkip = skipVoterIds.contains(selfParticipantId),
                        onVoteSkip = {
                            playerConnection.service.togetherManager.voteToSkip(selfParticipantId)
                        },
                        onRequestTrackClick = { showRequestTrackDialog = true },
                        onLuckyTrackClick = {
                            playerConnection.service.togetherManager.requestLuckyTrack(selfParticipantId, displayName)
                        },
                        onShuffleRequestsClick = {
                            playerConnection.service.togetherManager.shuffleAndPlayRequestedTrack()
                        },
                        onUpvoteTrack = { trackId ->
                            playerConnection.service.togetherManager.upvoteTrack(trackId, selfParticipantId)
                        },
                        onPlayTrack = { trackId ->
                            playerConnection.service.togetherManager.playRequestedTrack(trackId)
                        },
                        onRemoveTrack = { trackId ->
                            playerConnection.service.togetherManager.removeRequestedTrack(trackId)
                        },
                        modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp)
                    )
                }

                if (hostingLan?.roomState != null && isHostRole) {
                    OnlineParticipantsCard(
                        participants = hostingLan.roomState.participants,
                        selfParticipantId = selfParticipantId,
                        selfLatencyMs = selfLatencyMs,
                        hostApprovalEnabled = hostingLan.settings.requireHostApprovalToJoin,
                        onApprove = { pid, approved -> playerConnection.service.approveTogetherParticipant(pid, approved) },
                        onKick = { confirmKickParticipantId = it },
                        onBan = { confirmBanParticipantId = it },
                        onTransferHost = { confirmTransferHostParticipantId = it },
                        modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp)
                    )
                }

                if (!isJoinedAsGuest && !isHostRole) {
                    AnimatedVisibility(
                        visible = discoveredSessions.isNotEmpty() && !isOnlineMode,
                        enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                        exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
                    ) {
                        OngoingSessionsCard(
                            sessions = discoveredSessions,
                            onJoin = { session ->
                                val link = TogetherLink.encode(session.joinInfo)
                                joinInput = link
                                setLastJoinLink(link)
                                playerConnection.service.togetherManager.joinTogether(
                                    inputLink = link,
                                    displayName = displayName,
                                    avatar = currentAvatar,
                                    relayServerUrl = relayServerUrl
                                )
                            },
                            modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp)
                        )
                    }

                    HostSectionCard(
                        displayName = displayName,
                        port = port,
                        isOnline = isOnlineMode,
                        relayServerUrl = relayServerUrl,
                        onModeChange = { isOnline -> setNetworkMode(if (isOnline) "ONLINE" else "LAN") },
                        onShowRelayServerDialog = { showRelayServerDialog = true },
                        allowAddTracks = allowAddTracks,
                        allowControlPlayback = allowControlPlayback,
                        requireApproval = requireApproval,
                        autoEnqueue = autoEnqueue,
                        allowReactions = allowReactions,
                        allowChat = allowChat,
                        crossfadeEnabled = togetherCrossfadeEnabled,
                        crossfadeDurationSeconds = togetherCrossfadeDuration,
                        crossfadeGapless = togetherCrossfadeGapless,
                        crossfadeCurve = togetherCrossfadeCurve,
                        crossfadeCustomCurve = togetherCrossfadeCustomCurve,
                        onShowNameDialog = { showNameDialog = true },
                        onShowPortDialog = { showPortDialog = true },
                        onAllowAddTracksChange = setAllowAddTracks,
                        onAllowControlPlaybackChange = setAllowControlPlayback,
                        onRequireApprovalChange = setRequireApproval,
                        onAutoEnqueueChange = setAutoEnqueue,
                        onAllowReactionsChange = setAllowReactions,
                        onAllowChatChange = setAllowChat,
                        onCrossfadeEnabledChange = setTogetherCrossfadeEnabled,
                        onCrossfadeDurationChange = setTogetherCrossfadeDuration,
                        onCrossfadeGaplessChange = setTogetherCrossfadeGapless,
                        onCrossfadeCurveChange = setTogetherCrossfadeCurve,
                        onCrossfadeCustomCurveChange = setTogetherCrossfadeCustomCurve,
                        isStartEnabled = !isCreatingSessionLoading && !isJoining && !isHosting && !isReconnecting && sessionState !is TogetherSessionState.Joined,
                        isLoading = isCreatingSessionLoading,
                        onStartSession = {
                            playerConnection.service.togetherManager.startTogetherHost(
                                port = port,
                                displayName = displayName,
                                settings = TogetherRoomSettings(
                                    allowGuestsToAddTracks = allowAddTracks,
                                    allowGuestsToControlPlayback = allowControlPlayback,
                                    requireHostApprovalToJoin = requireApproval,
                                    autoEnqueueRequests = autoEnqueue,
                                    allowReactions = allowReactions,
                                    allowChat = allowChat,
                                    crossfadeEnabled = togetherCrossfadeEnabled,
                                    crossfadeDurationSeconds = togetherCrossfadeDuration,
                                    crossfadeGapless = togetherCrossfadeGapless,
                                    crossfadeCurve = togetherCrossfadeCurveRaw,
                                    crossfadeCustomCurveEncoded = togetherCrossfadeCustomCurveRaw,
                                ),
                                avatar = currentAvatar,
                                isOnline = isOnlineMode,
                                relayServerUrl = relayServerUrl
                            )
                        },
                        modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp)
                    )
                }

                if (!isHostRole) {
                    JoinSectionCard(
                        joinInput = joinInput,
                        onJoinInputChange = { joinInput = it },
                        canJoin = canJoin,
                        disableJoinUi = disableJoinUi,
                        isJoined = isJoinedAsAcceptedGuest,
                        isWaitingApproval = isWaitingApproval,
                        isJoining = isJoining || isReconnecting,
                        onShowJoinDialog = { showJoinDialog = true },
                        onPasteFromClipboard = {
                            val text = clipboard.getText()?.text?.trim() ?: ""
                            if (text.isNotBlank()) {
                                joinInput = text
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                setLastJoinLink(text)
                                playerConnection.service.togetherManager.joinTogether(
                                    inputLink = text,
                                    displayName = displayName,
                                    avatar = currentAvatar,
                                    relayServerUrl = relayServerUrl
                                )
                            }
                        },
                        onScanQrImage = {
                            qrPhotoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onJoin = {
                            val trimmed = joinInput.trim()
                            setLastJoinLink(trimmed)
                            playerConnection.service.togetherManager.joinTogether(
                                inputLink = trimmed,
                                displayName = displayName,
                                avatar = currentAvatar,
                                relayServerUrl = relayServerUrl
                            )
                        },
                        modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)
                    )
                }
            }

            TopAppBar(
                windowInsets = com.cgens67.avidtune.rememberAppSystemBarsInsets().only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                title = { Text(stringResource(R.string.music_together)) },
                navigationIcon = {
                    AtIconButton(onClick = handleBack, onLongClick = { handleBack(); navController.backToMain() }) {
                        Icon(painterResource(R.drawable.arrow_back), null)
                    }
                },
                actions = {
                    if (isHostRole) {
                        AtIconButton(
                            onClick = { showRoomSettingsSheet = true },
                            onLongClick = { showRoomSettingsSheet = true },
                            modifier = Modifier.testTag("together_room_settings_button")
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.tune),
                                contentDescription = stringResource(R.string.together_room_settings)
                            )
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                )
            )
    }
}

// --- HOST SECTION CARD ---

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HostSectionCard(
    displayName: String,
    port: Int,
    isOnline: Boolean,
    relayServerUrl: String,
    onModeChange: (Boolean) -> Unit,
    onShowRelayServerDialog: () -> Unit,
    allowAddTracks: Boolean,
    allowControlPlayback: Boolean,
    requireApproval: Boolean,
    autoEnqueue: Boolean,
    allowReactions: Boolean,
    allowChat: Boolean,
    crossfadeEnabled: Boolean,
    crossfadeDurationSeconds: Float,
    crossfadeGapless: Boolean,
    crossfadeCurve: CrossfadeCurve,
    crossfadeCustomCurve: CrossfadeCustomCurve,
    onShowNameDialog: () -> Unit,
    onShowPortDialog: () -> Unit,
    onAllowAddTracksChange: (Boolean) -> Unit,
    onAllowControlPlaybackChange: (Boolean) -> Unit,
    onRequireApprovalChange: (Boolean) -> Unit,
    onAutoEnqueueChange: (Boolean) -> Unit,
    onAllowReactionsChange: (Boolean) -> Unit,
    onAllowChatChange: (Boolean) -> Unit,
    onCrossfadeEnabledChange: (Boolean) -> Unit,
    onCrossfadeDurationChange: (Float) -> Unit,
    onCrossfadeGaplessChange: (Boolean) -> Unit,
    onCrossfadeCurveChange: (CrossfadeCurve) -> Unit,
    onCrossfadeCustomCurveChange: (CrossfadeCustomCurve) -> Unit,
    isStartEnabled: Boolean,
    isLoading: Boolean,
    onStartSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth().animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)), 
        shape = RoundedCornerShape(28.dp), 
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), 
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), 
                verticalAlignment = Alignment.CenterVertically, 
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(
                        Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f), MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)))
                    ), 
                    contentAlignment = Alignment.Center
                ) { 
                    Icon(painterResource(R.drawable.auto_awesome), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp)) 
                }
                Column(modifier = Modifier.weight(1f)) { 
                    Text(stringResource(R.string.together_host_section), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        stringResource(if (isOnline) R.string.together_desc_worldwide else R.string.together_lan), 
                        style = MaterialTheme.typography.bodySmall, 
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    ) 
                }
                Surface(shape = RoundedCornerShape(50.dp), color = MaterialTheme.colorScheme.primaryContainer) { 
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) { 
                        Icon(painterResource(if (isOnline) R.drawable.language else R.drawable.wifi_proxy), contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(stringResource(if (isOnline) R.string.together_badge_worldwide else R.string.together_badge_lan), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer) 
                    } 
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
            ) {
                ToggleButton(
                    checked = isOnline,
                    onCheckedChange = { if (it) onModeChange(true) },
                    modifier = Modifier
                        .weight(1f)
                        .semantics { role = Role.RadioButton },
                    shapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
                ) {
                    Icon(
                        painter = painterResource(R.drawable.language),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.together_mode_worldwide),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                ToggleButton(
                    checked = !isOnline,
                    onCheckedChange = { if (it) onModeChange(false) },
                    modifier = Modifier
                        .weight(1f)
                        .semantics { role = Role.RadioButton },
                    shapes = ButtonGroupDefaults.connectedTrailingButtonShapes()
                ) {
                    Icon(
                        painter = painterResource(R.drawable.wifi_proxy),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.together_mode_lan),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            SettingsDivider()

            SettingsItemRow(icon = R.drawable.person, title = stringResource(R.string.together_display_name), subtitle = displayName, onClick = onShowNameDialog)
            SettingsDivider()

            if (isOnline) {
                val shortRelay = relayServerUrl.removePrefix("https://").removePrefix("http://").removePrefix("wss://").removePrefix("ws://")
                SettingsItemRow(
                    icon = R.drawable.language, 
                    title = stringResource(R.string.together_relay_server), 
                    subtitle = shortRelay.ifBlank { stringResource(R.string.together_default_cloud_server) }, 
                    onClick = onShowRelayServerDialog
                )
            } else {
                SettingsItemRow(icon = R.drawable.link, title = stringResource(R.string.together_port), subtitle = port.toString(), onClick = onShowPortDialog)
            }

            SettingsDivider()
            ToggleRow(icon = R.drawable.playlist_add, title = stringResource(R.string.together_allow_guests_add), checked = allowAddTracks, onCheckedChange = onAllowAddTracksChange)
            SettingsDivider()
            ToggleRow(icon = R.drawable.playlist_play, title = stringResource(R.string.together_auto_enqueue_requests), checked = autoEnqueue, onCheckedChange = onAutoEnqueueChange)
            SettingsDivider()
            ToggleRow(icon = R.drawable.play, title = stringResource(R.string.together_allow_guests_control), checked = allowControlPlayback, onCheckedChange = onAllowControlPlaybackChange)
            SettingsDivider()
            ToggleRow(icon = R.drawable.lock, title = stringResource(R.string.together_require_approval), checked = requireApproval, onCheckedChange = onRequireApprovalChange)
            SettingsDivider()
            ToggleRow(icon = R.drawable.auto_awesome, title = stringResource(R.string.together_allow_reactions), checked = allowReactions, onCheckedChange = onAllowReactionsChange)
            SettingsDivider()
            ToggleRow(icon = R.drawable.lyrics, title = stringResource(R.string.together_allow_chat), checked = allowChat, onCheckedChange = onAllowChatChange)
            SettingsDivider()
            TogetherCrossfadeControlsSection(
                enabled = crossfadeEnabled,
                durationSeconds = crossfadeDurationSeconds,
                gapless = crossfadeGapless,
                curve = crossfadeCurve,
                customCurve = crossfadeCustomCurve,
                onEnabledChange = onCrossfadeEnabledChange,
                onDurationChange = onCrossfadeDurationChange,
                onGaplessChange = onCrossfadeGaplessChange,
                onCurveChange = onCrossfadeCurveChange,
                onCustomCurveChange = onCrossfadeCustomCurveChange,
            )
            Spacer(Modifier.height(8.dp))

            Button(
                enabled = isStartEnabled,
                onClick = onStartSession,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 10.dp)
                    .heightIn(min = 50.dp),
                shapes = ButtonDefaults.shapes(
                    shape = CircleShape,
                    pressedShape = RoundedCornerShape(14.dp),
                ),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.loading), fontWeight = FontWeight.SemiBold)
                } else {
                    Icon(painterResource(R.drawable.auto_awesome), null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(if (isOnline) R.string.together_start_worldwide_session else R.string.start_session), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HostRoomSettingsModalSheet(
    settings: TogetherRoomSettings,
    onAllowAddTracksChange: (Boolean) -> Unit,
    onAutoEnqueueChange: (Boolean) -> Unit,
    onAllowControlPlaybackChange: (Boolean) -> Unit,
    onRequireApprovalChange: (Boolean) -> Unit,
    onAllowReactionsChange: (Boolean) -> Unit,
    onAllowChatChange: (Boolean) -> Unit,
    onCrossfadeEnabledChange: (Boolean) -> Unit,
    onCrossfadeDurationChange: (Float) -> Unit,
    onCrossfadeGaplessChange: (Boolean) -> Unit,
    onCrossfadeCurveChange: (CrossfadeCurve) -> Unit,
    onCrossfadeCustomCurveChange: (CrossfadeCustomCurve) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState()
    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset = Offset(0f, available.y)
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .nestedScroll(nestedScrollConnection)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.tune),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.together_room_settings),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.together_room_settings_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            SettingsDivider()
            ToggleRow(icon = R.drawable.playlist_add, title = stringResource(R.string.together_allow_guests_add), checked = settings.allowGuestsToAddTracks, onCheckedChange = onAllowAddTracksChange)
            SettingsDivider()
            ToggleRow(icon = R.drawable.playlist_play, title = stringResource(R.string.together_auto_enqueue_requests), checked = settings.autoEnqueueRequests, onCheckedChange = onAutoEnqueueChange)
            SettingsDivider()
            ToggleRow(icon = R.drawable.play, title = stringResource(R.string.together_allow_guests_control), checked = settings.allowGuestsToControlPlayback, onCheckedChange = onAllowControlPlaybackChange)
            SettingsDivider()
            ToggleRow(icon = R.drawable.lock, title = stringResource(R.string.together_require_approval), checked = settings.requireHostApprovalToJoin, onCheckedChange = onRequireApprovalChange)
            SettingsDivider()
            ToggleRow(icon = R.drawable.auto_awesome, title = stringResource(R.string.together_allow_reactions), checked = settings.allowReactions, onCheckedChange = onAllowReactionsChange)
            SettingsDivider()
            ToggleRow(icon = R.drawable.lyrics, title = stringResource(R.string.together_allow_chat), checked = settings.allowChat, onCheckedChange = onAllowChatChange)
            SettingsDivider()
            TogetherCrossfadeControlsSection(
                enabled = settings.crossfadeEnabled,
                durationSeconds = settings.crossfadeDurationSeconds,
                gapless = settings.crossfadeGapless,
                curve = settings.crossfadeCurve.toEnum(CrossfadeCurve.EASE_OUT_QUAD),
                customCurve = CrossfadeCustomCurve.decode(settings.crossfadeCustomCurveEncoded.ifBlank { null }),
                onEnabledChange = onCrossfadeEnabledChange,
                onDurationChange = onCrossfadeDurationChange,
                onGaplessChange = onCrossfadeGaplessChange,
                onCurveChange = onCrossfadeCurveChange,
                onCustomCurveChange = onCrossfadeCustomCurveChange,
            )
        }
    }
}

@Composable
private fun TogetherCrossfadeControlsSection(
    enabled: Boolean,
    durationSeconds: Float,
    gapless: Boolean,
    curve: CrossfadeCurve,
    customCurve: CrossfadeCustomCurve,
    onEnabledChange: (Boolean) -> Unit,
    onDurationChange: (Float) -> Unit,
    onGaplessChange: (Boolean) -> Unit,
    onCurveChange: (CrossfadeCurve) -> Unit,
    onCustomCurveChange: (CrossfadeCustomCurve) -> Unit,
) {
    var sliderValue by remember(durationSeconds) { mutableFloatStateOf(durationSeconds.coerceIn(0.5f, 12f)) }
    Column(modifier = Modifier.fillMaxWidth()) {
        ToggleRow(
            icon = R.drawable.graphic_eq,
            title = stringResource(R.string.together_host_crossfade),
            checked = enabled,
            onCheckedChange = onEnabledChange,
        )
        AnimatedVisibility(
            visible = enabled,
            enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
            exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.crossfade_duration),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = String.format(Locale.US, "%.1fs", sliderValue),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Slider(
                    value = sliderValue,
                    onValueChange = { raw ->
                        sliderValue = ((raw * 2f).roundToInt() / 2f).coerceIn(0.5f, 12f)
                    },
                    onValueChangeFinished = {
                        onDurationChange(sliderValue.coerceIn(0.5f, 12f))
                    },
                    valueRange = 0.5f..12f,
                    steps = 22,
                    modifier = Modifier.testTag("together_crossfade_duration_slider"),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CrossfadeCurve.entries.forEach { preset ->
                        val label = when (preset) {
                            CrossfadeCurve.EQUAL_POWER -> stringResource(R.string.crossfade_curve_entry_equal_power)
                            CrossfadeCurve.EASE_OUT_QUAD -> stringResource(R.string.crossfade_curve_entry_ease_out_quad)
                            CrossfadeCurve.EASE_OUT_CUBIC -> stringResource(R.string.crossfade_curve_entry_ease_out_cubic)
                            CrossfadeCurve.SMOOTHSTEP -> stringResource(R.string.crossfade_curve_entry_smoothstep)
                            CrossfadeCurve.CUSTOM -> stringResource(R.string.crossfade_curve_entry_custom)
                        }
                        FilterChip(
                            selected = curve == preset,
                            onClick = {
                                if (preset == CrossfadeCurve.CUSTOM && curve != CrossfadeCurve.CUSTOM) {
                                    onCustomCurveChange(CrossfadeCustomCurve.fromPreset(curve))
                                }
                                onCurveChange(preset)
                            },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("together_crossfade_curve_${preset.name.lowercase()}"),
                        )
                    }
                }
                CrossfadeCurvePreview(
                    curve = curve,
                    durationSeconds = sliderValue,
                    customCurve = customCurve,
                    onCustomCurveChange = onCustomCurveChange,
                    onCustomizeClick = {
                        onCustomCurveChange(CrossfadeCustomCurve.fromPreset(curve))
                        onCurveChange(CrossfadeCurve.CUSTOM)
                    },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.crossfade_gapless),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = gapless,
                        onCheckedChange = onGaplessChange,
                    )
                }
            }
        }
    }
}

@Composable
private fun GuestCrossfadeStatusCard(
    settings: TogetherRoomSettings,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val curve = remember(settings.crossfadeCurve) {
        settings.crossfadeCurve.toEnum(CrossfadeCurve.EASE_OUT_QUAD)
    }
    val customCurve = remember(settings.crossfadeCustomCurveEncoded) {
        CrossfadeCustomCurve.decode(settings.crossfadeCustomCurveEncoded.ifBlank { null })
    }
    val curveLabel = when (curve) {
        CrossfadeCurve.EQUAL_POWER -> stringResource(R.string.crossfade_curve_entry_equal_power)
        CrossfadeCurve.EASE_OUT_QUAD -> stringResource(R.string.crossfade_curve_entry_ease_out_quad)
        CrossfadeCurve.EASE_OUT_CUBIC -> stringResource(R.string.crossfade_curve_entry_ease_out_cubic)
        CrossfadeCurve.SMOOTHSTEP -> stringResource(R.string.crossfade_curve_entry_smoothstep)
        CrossfadeCurve.CUSTOM -> stringResource(R.string.crossfade_curve_entry_custom)
    }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.graphic_eq),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.together_host_crossfade_active),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = String.format(Locale.US, "%.1fs · %s", settings.crossfadeDurationSeconds, curveLabel),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    painter = painterResource(if (expanded) R.drawable.expand_less else R.drawable.expand_more),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedVisibility(visible = expanded) {
                CrossfadeCurvePreview(
                    curve = curve,
                    durationSeconds = settings.crossfadeDurationSeconds,
                    customCurve = customCurve,
                    onCustomCurveChange = null,
                    onCustomizeClick = null,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun PingBadge(
    latencyMs: Int?,
    modifier: Modifier = Modifier,
) {
    if (latencyMs == null) return
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val (bgColor, fgColor) = when {
        latencyMs < 80 -> if (isLight) {
            Color(0xFF1B8E3E).copy(alpha = 0.14f) to Color(0xFF137333)
        } else {
            Color(0xFF81C995).copy(alpha = 0.18f) to Color(0xFF81C995)
        }
        latencyMs < 200 -> if (isLight) {
            Color(0xFFE37400).copy(alpha = 0.15f) to Color(0xFFB06000)
        } else {
            Color(0xFFFDD663).copy(alpha = 0.18f) to Color(0xFFFDD663)
        }
        else -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f) to MaterialTheme.colorScheme.onErrorContainer
    }
    Surface(
        shape = CircleShape,
        color = bgColor,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(fgColor)
            )
            Text(
                text = "${latencyMs}ms",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontFeatureSettings = "tnum",
                    fontSize = 10.sp,
                ),
                fontWeight = FontWeight.Bold,
                color = fgColor,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun StatusCard(
    state: TogetherSessionState,
    hostName: String,
    relayServerUrl: String,
    selfLatencyMs: Int?,
    onCopyText: (String) -> Unit,
    onShareLink: (String) -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isActive = state !is TogetherSessionState.Idle
    val isError  = state is TogetherSessionState.Error
    val isWaitingApproval = run { val joined = state as? TogetherSessionState.Joined ?: return@run false; joined.role is TogetherRole.Guest && joined.roomState.participants.firstOrNull { it.id == joined.selfParticipantId }?.isPending == true }
    val statusColor = when { isError  -> MaterialTheme.colorScheme.error; isActive -> MaterialTheme.colorScheme.primary; else -> MaterialTheme.colorScheme.onSurfaceVariant }
    
    Card(modifier = modifier.fillMaxWidth().animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)), shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)) {
        Box(modifier = Modifier.fillMaxWidth().background(Brush.horizontalGradient(if (isActive && !isError) listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), MaterialTheme.colorScheme.surfaceContainerLow) else if (isError) listOf(MaterialTheme.colorScheme.error.copy(alpha = 0.14f), MaterialTheme.colorScheme.surfaceContainerLow) else listOf(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.colorScheme.surfaceContainerLow))).padding(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(modifier = Modifier.size(44.dp).clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(listOf(statusColor.copy(alpha = 0.18f), statusColor.copy(alpha = 0.08f)))), contentAlignment = Alignment.Center) { Icon(painterResource(if (isError) R.drawable.error else R.drawable.auto_awesome), contentDescription = null, tint = statusColor, modifier = Modifier.size(24.dp)) }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { 
                            Text(
                                text = when (state) {
                                    is TogetherSessionState.Hosting -> stringResource(if (state.isOnline) R.string.together_status_worldwide_host else R.string.together_status_lan_host)
                                    is TogetherSessionState.Joined -> stringResource(if (state.isOnline) R.string.together_status_worldwide_guest else R.string.together_status_lan_guest)
                                    else -> stringResource(R.string.together_status)
                                }, 
                                style = MaterialTheme.typography.labelLarge, 
                                color = statusColor
                            )
                            if (isActive && !isError) { Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary)) }
                            if ((state is TogetherSessionState.Hosting || state is TogetherSessionState.Joined) && !isWaitingApproval) {
                                PingBadge(latencyMs = selfLatencyMs)
                            }
                        }
                        Text(
                            text = when (state) {
                                TogetherSessionState.Idle -> stringResource(R.string.together_idle)
                                is TogetherSessionState.Hosting -> stringResource(
                                    if (state.isOnline && state.roomState == null) R.string.loading else R.string.together_hosting
                                )
                                is TogetherSessionState.Joining -> stringResource(R.string.together_joining)
                                is TogetherSessionState.Reconnecting -> stringResource(R.string.together_reconnecting_attempt, state.attempt, state.maxAttempts)
                                is TogetherSessionState.Joined -> if (isWaitingApproval) stringResource(R.string.together_waiting_approval) else stringResource(R.string.together_connected)
                                is TogetherSessionState.Error -> stringResource(R.string.together_error_state)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        if (isActive && !isError && !isWaitingApproval && state !is TogetherSessionState.Reconnecting) {
                            val trackTitle = when (state) {
                                is TogetherSessionState.Hosting -> state.roomState?.queue?.getOrNull(state.roomState.currentIndex)?.title
                                is TogetherSessionState.Joined -> state.roomState.queue.getOrNull(state.roomState.currentIndex)?.title
                                else -> null
                            }
                            if (!trackTitle.isNullOrBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(painterResource(R.drawable.music_note), null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.width(4.dp))
                                    Text(trackTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    if (isActive) {
                        FilledTonalButton(
                            onClick = onLeave,
                            shapes = ButtonDefaults.shapes(
                                shape = CircleShape,
                                pressedShape = RoundedCornerShape(12.dp),
                            ),
                        ) {
                            Icon(painterResource(R.drawable.arrow_back), null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.leave), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                when (state) {
                    is TogetherSessionState.Hosting -> {
                        if (state.isOnline && state.roomState == null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Text(
                                        text = stringResource(R.string.loading),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        } else {
                            SessionLinkCard(
                                link = state.joinLink,
                                pin = state.pin,
                                hostName = hostName,
                                relayServerUrl = relayServerUrl,
                                localAddressHint = state.localAddressHint,
                                port = state.port,
                                isOnline = state.isOnline,
                                onCopyText = onCopyText,
                                onShare = onShareLink
                            )
                        }
                    }
                    is TogetherSessionState.Reconnecting -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text(
                                    text = stringResource(R.string.together_reconnecting_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    is TogetherSessionState.Joined -> {
                        if (!isWaitingApproval) {
                            ParticipantsCard(
                                participants = state.roomState.participants,
                                selfParticipantId = state.selfParticipantId,
                                selfLatencyMs = selfLatencyMs,
                            )
                        }
                    }
                    is TogetherSessionState.Error -> { Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)), elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)) { Text(text = state.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(14.dp)) } }
                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun SessionLinkCard(
    link: String,
    pin: String,
    hostName: String,
    relayServerUrl: String,
    localAddressHint: String?,
    port: Int,
    isOnline: Boolean,
    onCopyText: (String) -> Unit,
    onShare: (String) -> Unit
) {
    val qrContext = LocalContext.current
    val publicInviteUrl = remember(isOnline, relayServerUrl, pin) {
        if (isOnline && pin.isNotBlank()) TogetherLink.buildPublicInviteUrl(relayServerUrl, pin) else null
    }
    val qrPayload = publicInviteUrl ?: link
    val shareTarget = publicInviteUrl ?: link
    val formattedPin = remember(pin) { TogetherQrUtils.formatTogetherPin(pin) }
    val shareMessage = stringResource(R.string.together_share_invite_message, formattedPin, shareTarget)

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                stringResource(if (isOnline) R.string.together_share_pin_worldwide else R.string.together_join_with_pin),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                onClick = { onCopyText(pin) },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.testTag("together_copy_pin_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = formattedPin,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 5.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        painter = painterResource(R.drawable.content_copy),
                        contentDescription = stringResource(R.string.copy),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (!isOnline && localAddressHint != null) {
                Surface(shape = RoundedCornerShape(50.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(painterResource(R.drawable.wifi_proxy), contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(13.dp))
                        Text(text = "$localAddressHint:$port", style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
            } else if (publicInviteUrl != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = publicInviteUrl.removePrefix("https://").removePrefix("http://"),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }

            TogetherQrInviteSection(
                qrContent = qrPayload,
                pin = pin,
                hostName = hostName,
                isOnline = isOnline,
                onShareQr = { bmp ->
                    TogetherQrUtils.shareQrInvite(
                        context = qrContext,
                        bitmap = bmp,
                        inviteLink = shareTarget,
                        shareText = shareMessage
                    )
                }
            )

            val linkButtonShapes = ButtonDefaults.shapes(
                shape = CircleShape,
                pressedShape = RoundedCornerShape(12.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { onCopyText(shareTarget) },
                    shapes = linkButtonShapes,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(painterResource(R.drawable.content_copy), contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.copy_link), fontWeight = FontWeight.SemiBold)
                }
                FilledTonalButton(
                    onClick = { onShare(shareMessage) },
                    shapes = linkButtonShapes,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(painterResource(R.drawable.share), contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.share), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun OnlineParticipantsCard(
    participants: List<TogetherParticipant>,
    selfParticipantId: String,
    selfLatencyMs: Int?,
    hostApprovalEnabled: Boolean,
    onApprove: (String, Boolean) -> Unit,
    onKick: (String) -> Unit,
    onBan: (String) -> Unit,
    onTransferHost: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(vertical = 12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f),
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.05f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.person),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.together_participants),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        stringResource(R.string.together_connected_count, participants.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            participants.forEachIndexed { _, participant ->
                key(participant.id) {
                    val accent = if (participant.isHost) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary

                    Surface(
                        color = Color.Transparent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            ParticipantAvatar(
                                participant = participant,
                                modifier = Modifier.size(48.dp),
                                color = accent.copy(alpha = 0.15f),
                                textColor = accent,
                                textStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    participant.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val effectiveLatency = if (participant.id == selfParticipantId) {
                                    selfLatencyMs ?: participant.latencyMs
                                } else {
                                    participant.latencyMs
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = when {
                                            participant.isHost -> stringResource(R.string.together_role_host)
                                            participant.isPending -> stringResource(R.string.together_pending_approval)
                                            else -> stringResource(R.string.together_role_guest)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (!participant.isPending && participant.isConnected) {
                                        PingBadge(latencyMs = effectiveLatency)
                                    }
                                }
                            }

                            if (!participant.isHost) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (participant.isPending) {
                                        FilledTonalIconButton(
                                            onClick = { onApprove(participant.id, true) },
                                            shapes = IconButtonDefaults.shapes(),
                                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            ),
                                        ) {
                                            Icon(painterResource(R.drawable.check), contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                        FilledTonalIconButton(
                                            onClick = { onApprove(participant.id, false) },
                                            shapes = IconButtonDefaults.shapes(),
                                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                            ),
                                        ) {
                                            Icon(painterResource(R.drawable.close), contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                    } else {
                                        FilledTonalIconButton(
                                            onClick = { onTransferHost(participant.id) },
                                            shapes = IconButtonDefaults.shapes(),
                                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            ),
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.auto_awesome),
                                                contentDescription = stringResource(R.string.together_transfer_host),
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }

                                        FilledTonalIconButton(
                                            onClick = { onKick(participant.id) },
                                            shapes = IconButtonDefaults.shapes(),
                                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            ),
                                        ) {
                                            Icon(painterResource(R.drawable.remove), contentDescription = stringResource(R.string.together_kick), modifier = Modifier.size(18.dp))
                                        }
                                        FilledTonalIconButton(
                                            onClick = { onBan(participant.id) },
                                            shapes = IconButtonDefaults.shapes(),
                                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                            ),
                                        ) {
                                            Icon(painterResource(R.drawable.close), contentDescription = stringResource(R.string.together_ban), modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ParticipantsCard(
    participants: List<TogetherParticipant>,
    selfParticipantId: String,
    selfLatencyMs: Int?,
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.person),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    stringResource(R.string.together_participants),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                participants.forEach { participant ->
                    val isHost = participant.isHost
                    val bgColor = if (isHost) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                    val contentColor = if (isHost) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                    val effectiveLatency = if (participant.id == selfParticipantId) {
                        selfLatencyMs ?: participant.latencyMs
                    } else {
                        participant.latencyMs
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = bgColor,
                        contentColor = contentColor
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ParticipantAvatar(
                                participant = participant,
                                modifier = Modifier.size(24.dp),
                                color = contentColor.copy(alpha = 0.2f),
                                textColor = contentColor,
                                textStyle = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = participant.name,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (isHost) {
                                Icon(
                                    painterResource(R.drawable.auto_awesome),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = contentColor
                                )
                            }
                            if (!participant.isPending && participant.isConnected) {
                                PingBadge(latencyMs = effectiveLatency)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeDialog(onGotIt: (Boolean) -> Unit, onDismiss: () -> Unit) {
    var dontShowAgain by rememberSaveable { mutableStateOf(true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f), MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)))), contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.auto_awesome), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                }
                Text(stringResource(R.string.together_welcome_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.together_welcome_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), elevation = CardDefaults.cardElevation(defaultElevation = 0.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        InstructionRow(R.drawable.auto_awesome, MaterialTheme.colorScheme.primary, stringResource(R.string.together_welcome_host_title), stringResource(R.string.together_welcome_host_body))
                        InstructionRow(R.drawable.link, MaterialTheme.colorScheme.tertiary, stringResource(R.string.together_welcome_join_title), stringResource(R.string.together_welcome_join_body))
                        InstructionRow(R.drawable.lock, MaterialTheme.colorScheme.secondary, stringResource(R.string.together_welcome_permissions_title), stringResource(R.string.together_welcome_permissions_body))
                    }
                }
                CheckboxRow(checked = dontShowAgain, onCheckedChange = { dontShowAgain = it }, label = stringResource(R.string.together_dont_show_again))
            }
        },
        confirmButton = {
            Button(
                onClick = { onGotIt(dontShowAgain) },
                shapes = ButtonDefaults.shapes(
                    shape = CircleShape,
                    pressedShape = RoundedCornerShape(14.dp),
                ),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) {
                Icon(painterResource(R.drawable.check), null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.got_it), fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun SettingsItemRow(
    icon: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            painter = painterResource(id = icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 18.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    )
}

@Composable
private fun ToggleRow(
    icon: Int,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            painter = painterResource(id = icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun InstructionRow(
    icon: Int,
    tint: Color,
    title: String,
    body: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
        }
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CheckboxRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun OngoingSessionsCard(
    sessions: List<DiscoveredSession>,
    onJoin: (DiscoveredSession) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth().animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f), MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f)))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.wifi_proxy), contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(22.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.together_ongoing_sessions_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.together_ongoing_sessions_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            sessions.forEach { session ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).clickable { onJoin(session) }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                            Text(session.hostName.take(1).uppercase(), color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(session.hostName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                            Text(stringResource(R.string.together_local_network), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FilledTonalButton(
                            onClick = { onJoin(session) },
                            shapes = ButtonDefaults.shapes(
                                shape = CircleShape,
                                pressedShape = RoundedCornerShape(12.dp),
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                        ) {
                            Text(stringResource(R.string.join), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun JoinSectionCard(
    joinInput: String,
    onJoinInputChange: (String) -> Unit,
    canJoin: Boolean,
    disableJoinUi: Boolean,
    isJoined: Boolean,
    isWaitingApproval: Boolean,
    isJoining: Boolean,
    onShowJoinDialog: () -> Unit,
    onPasteFromClipboard: () -> Unit,
    onScanQrImage: () -> Unit,
    onJoin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val parsedLink = remember(joinInput) { TogetherLink.decode(joinInput.trim()) }
    Card(modifier = modifier.fillMaxWidth().animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)), shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f), MaterialTheme.colorScheme.tertiary.copy(alpha = 0.08f)))), contentAlignment = Alignment.Center) { Icon(painterResource(R.drawable.person), contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(22.dp)) }
                Column(modifier = Modifier.weight(1f)) { Text(stringResource(R.string.together_join_section), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold); Text(stringResource(R.string.join_session), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable(enabled = !disableJoinUi && !isJoining && !isJoined && !isWaitingApproval, onClick = onShowJoinDialog)) {
                    Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(painterResource(R.drawable.link), contentDescription = null, tint = if (canJoin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.size(18.dp))
                        Text(text = if (joinInput.isBlank()) stringResource(R.string.together_enter_pin_or_link) else joinInput.trim(), style = MaterialTheme.typography.bodySmall.copy(fontFamily = if (joinInput.isNotBlank()) FontFamily.Monospace else FontFamily.Default), color = if (joinInput.isNotBlank()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        if (joinInput.isNotBlank() && !disableJoinUi) { Icon(painterResource(R.drawable.close), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.size(16.dp).clip(CircleShape).clickable { onJoinInputChange("") }) }
                    }
                }
                if (!disableJoinUi && !isJoining && !isJoined && !isWaitingApproval) {
                    FilledTonalButton(
                        onClick = onPasteFromClipboard,
                        shapes = ButtonDefaults.shapes(
                            shape = CircleShape,
                            pressedShape = RoundedCornerShape(12.dp),
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    ) { Icon(painterResource(R.drawable.content_copy), contentDescription = null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.paste), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold) }
                    FilledTonalIconButton(
                        onClick = onScanQrImage,
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.image),
                            contentDescription = stringResource(R.string.together_scan_qr_image),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            AnimatedVisibility(visible = parsedLink != null && !isJoined && !isWaitingApproval, enter = fadeIn(tween(200)) + expandVertically(tween(250)), exit = fadeOut(tween(150)) + shrinkVertically(tween(200))) {
                if (parsedLink != null) { Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f), modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(top = 4.dp)) { Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)) { Text(text = if (parsedLink.isOnline) stringResource(R.string.together_badge_worldwide) else "${parsedLink.host}:${parsedLink.port}", style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) }; Text(text = stringResource(R.string.together_session_id_format, parsedLink.sessionId.take(8)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.weight(1f)); Icon(painterResource(R.drawable.check), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp)) } } }
            }
            Spacer(Modifier.height(10.dp))
            FilledTonalButton(
                enabled = canJoin && !disableJoinUi && !isJoining && !isJoined && !isWaitingApproval,
                onClick = onJoin,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 10.dp)
                    .heightIn(min = 50.dp),
                shapes = ButtonDefaults.shapes(
                    shape = CircleShape,
                    pressedShape = RoundedCornerShape(14.dp),
                ),
            ) {
                when {
                    isJoining -> { CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onSecondaryContainer); Spacer(Modifier.width(10.dp)); Text(stringResource(R.string.connecting), fontWeight = FontWeight.SemiBold) }
                    isWaitingApproval -> { CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onSecondaryContainer); Spacer(Modifier.width(10.dp)); Text(stringResource(R.string.together_waiting_approval), fontWeight = FontWeight.SemiBold) }
                    isJoined -> { Icon(painterResource(R.drawable.check), null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.joined), fontWeight = FontWeight.SemiBold) }
                    else -> { Icon(painterResource(R.drawable.play), null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.join), fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

@Composable
private fun CustomJoinDialog(
    initialValue: String,
    onDismiss: () -> Unit,
    onScanQrImage: () -> Unit,
    onJoin: (String) -> Unit
) {
    var isPinMode by remember { mutableStateOf(initialValue.length <= 6 && initialValue.all { it.isDigit() }) }
    var pinInput by remember { mutableStateOf(if (isPinMode) initialValue else "") }
    var linkInput by remember { mutableStateOf(if (!isPinMode) initialValue else "") }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = stringResource(if (isPinMode) R.string.together_join_via_pin else R.string.together_join_via_link),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                TabRow(
                    selectedTabIndex = if (isPinMode) 0 else 1,
                    containerColor = Color.Transparent,
                    divider = { },
                    indicator = { },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    val pinBg = if (isPinMode) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                    val linkBg = if (!isPinMode) MaterialTheme.colorScheme.primaryContainer else Color.Transparent

                    Tab(
                        selected = isPinMode,
                        onClick = { isPinMode = true },
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(pinBg),
                        text = { Text(stringResource(R.string.together_pin), color = if (isPinMode) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant) }
                    )
                    Tab(
                        selected = !isPinMode,
                        onClick = { isPinMode = false },
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(linkBg),
                        text = { Text(stringResource(R.string.together_link), color = if (!isPinMode) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant) }
                    )
                }

                if (isPinMode) {
                    BasicTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) pinInput = it },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { if (pinInput.length == 6) onJoin(pinInput) }),
                        modifier = Modifier.focusRequester(focusRequester).fillMaxWidth(),
                        decorationBox = {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), modifier = Modifier.fillMaxWidth()) {
                                repeat(6) { index ->
                                    val char = pinInput.getOrNull(index)?.toString() ?: ""
                                    val isFocused = pinInput.length == index || (pinInput.length == 6 && index == 5)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(0.8f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .border(
                                                width = 2.dp,
                                                color = if (isFocused) MaterialTheme.colorScheme.primary else Color.Transparent,
                                                shape = RoundedCornerShape(8.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = char,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    )
                } else {
                    OutlinedTextField(
                        value = linkInput,
                        onValueChange = { linkInput = it },
                        placeholder = { Text(stringResource(R.string.together_paste_link_placeholder)) },
                        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                        singleLine = false,
                        minLines = 3,
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { if (linkInput.isNotBlank()) onJoin(linkInput) }),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onScanQrImage,
                        shapes = ButtonDefaults.shapes(
                            shape = CircleShape,
                            pressedShape = RoundedCornerShape(12.dp),
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(painterResource(R.drawable.image), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.together_scan_qr_image))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onJoin(if (isPinMode) pinInput else linkInput) },
                enabled = if (isPinMode) pinInput.length == 6 else linkInput.isNotBlank(),
                shapes = ButtonDefaults.shapes(
                    shape = CircleShape,
                    pressedShape = RoundedCornerShape(12.dp),
                ),
            ) {
                Text(stringResource(R.string.join))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )

    LaunchedEffect(isPinMode) {
        delay(100)
        focusRequester.requestFocus()
        keyboardController?.show()
    }
}

@Composable
private fun RequestedTracksCard(
    requestedQueue: List<TogetherRequestedTrack>,
    selfParticipantId: String,
    isHost: Boolean,
    skipVoteCount: Int,
    requiredSkipVotes: Int,
    hasVotedSkip: Boolean,
    onVoteSkip: () -> Unit,
    onRequestTrackClick: () -> Unit,
    onLuckyTrackClick: () -> Unit,
    onShuffleRequestsClick: () -> Unit,
    onUpvoteTrack: (String) -> Unit,
    onPlayTrack: (String) -> Unit,
    onRemoveTrack: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth().animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row: Icon + Title on the left, Request Track Button on the right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.playlist_add),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.together_requests_count, requestedQueue.size),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onRequestTrackClick,
                    shapes = ButtonDefaults.shapes(
                        shape = CircleShape,
                        pressedShape = RoundedCornerShape(10.dp),
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.add),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.together_request_track),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Action Pills Row: Lucky Pick & Shuffle without cramped wrapping
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onLuckyTrackClick,
                    shapes = ButtonDefaults.shapes(
                        shape = CircleShape,
                        pressedShape = RoundedCornerShape(10.dp),
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.auto_awesome),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.together_lucky_request),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                if (isHost && requestedQueue.isNotEmpty()) {
                    FilledTonalButton(
                        onClick = onShuffleRequestsClick,
                        shapes = ButtonDefaults.shapes(
                            shape = CircleShape,
                            pressedShape = RoundedCornerShape(10.dp),
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.shuffle),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.shuffle),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                TogetherSkipVoteChip(
                    skipVoteCount = skipVoteCount,
                    requiredVotes = requiredSkipVotes,
                    hasVotedSkip = hasVotedSkip,
                    isHost = isHost,
                    onVoteSkip = onVoteSkip
                )
            }

            Spacer(Modifier.height(12.dp))

            if (requestedQueue.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.together_no_requests_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    requestedQueue.forEach { item ->
                        val hasUpvoted = item.upvotes.contains(selfParticipantId)

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = item.track.thumbnailUrl,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                    contentScale = ContentScale.Crop
                                )

                                Spacer(Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.track.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.track.artists.joinToString(", ")} • ${stringResource(R.string.by_text)} ${item.requesterName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(Modifier.width(8.dp))

                                FilledTonalButton(
                                    onClick = { onUpvoteTrack(item.track.id) },
                                    shapes = ButtonDefaults.shapes(
                                        shape = CircleShape,
                                        pressedShape = RoundedCornerShape(10.dp),
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    colors = if (hasUpvoted) {
                                        ButtonDefaults.filledTonalButtonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    } else {
                                        ButtonDefaults.filledTonalButtonColors()
                                    }
                                ) {
                                    Icon(
                                        painter = painterResource(if (hasUpvoted) R.drawable.favorite else R.drawable.favorite_border),
                                        contentDescription = stringResource(R.string.together_upvote),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "${item.upvotes.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (isHost) {
                                    IconButton(
                                        onClick = { onPlayTrack(item.track.id) },
                                        shapes = IconButtonDefaults.shapes(),
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.play),
                                            contentDescription = stringResource(R.string.play),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onRemoveTrack(item.track.id) },
                                        shapes = IconButtonDefaults.shapes(),
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.close),
                                            contentDescription = stringResource(R.string.together_remove),
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else if (item.requesterId == selfParticipantId) {
                                    IconButton(
                                        onClick = { onRemoveTrack(item.track.id) },
                                        shapes = IconButtonDefaults.shapes(),
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.close),
                                            contentDescription = stringResource(R.string.together_remove),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class RequestTrackTabContentState {
    LOADING, EMPTY, RESULTS
}

@Composable
private fun RequestTrackEmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.search),
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SearchAndRequestTrackDialog(
    onDismiss: () -> Unit,
    onRequestTrack: (TogetherTrack) -> Unit
) {
    val database = LocalDatabase.current
    val downloadUtil = LocalDownloadUtil.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset = Offset(0f, available.y)
        }
    }
    val coroutineScope = rememberCoroutineScope()
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current

    var selectedTab by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<SongItem>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    val allLibrarySongsState by database.allSongs().collectAsState(initial = null)
    val downloads by downloadUtil.downloads.collectAsState()

    val filteredLibrarySongs = remember(allLibrarySongsState, downloads, query) {
        val allSongs = allLibrarySongsState ?: return@remember emptyList()
        val q = query.trim()
        val base = allSongs.sortedByDescending { downloads[it.id]?.state == Download.STATE_COMPLETED }
        if (q.isBlank()) base else base.filter { song ->
            song.song.title.contains(q, ignoreCase = true) ||
                song.artists.any { it.name.contains(q, ignoreCase = true) }
        }
    }

    LaunchedEffect(query, selectedTab) {
        if (selectedTab != 1) return@LaunchedEffect
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            searchResults = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        isSearching = true
        delay(450L)
        val result = withContext(Dispatchers.IO) {
            YouTube.search(trimmed, YouTube.SearchFilter.FILTER_SONG).getOrNull()
        }
        searchResults = result?.items?.filterIsInstance<SongItem>().orEmpty()
        isSearching = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .nestedScroll(nestedScrollConnection)
                .imePadding()
                .windowInsetsPadding(com.cgens67.avidtune.rememberAppSystemBarsInsets().only(WindowInsetsSides.Bottom))
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.playlist_add),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.together_request_track_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.together_search_ytm_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = {
                        coroutineScope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
                    },
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.testTag("together_request_close_button")
                ) {
                    Icon(
                        painter = painterResource(R.drawable.close),
                        contentDescription = stringResource(R.string.close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            TabRow(selectedTabIndex = selectedTab, containerColor = Color.Transparent) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(stringResource(R.string.filter_library)) },
                    modifier = Modifier.testTag("together_request_tab_library")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(stringResource(R.string.search)) },
                    modifier = Modifier.testTag("together_request_tab_search")
                )
            }

            Spacer(Modifier.height(12.dp))

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.search),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )

                    BasicTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            if (selectedTab == 1) {
                                isSearching = it.trim().isNotBlank()
                            }
                        },
                        singleLine = true,
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester)
                            .testTag("together_request_search_input"),
                        decorationBox = { innerTextField ->
                            if (query.isEmpty()) {
                                Text(
                                    stringResource(R.string.together_search_placeholder),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }
                            innerTextField()
                        }
                    )

                    if (query.isNotEmpty()) {
                        Icon(
                            painter = painterResource(R.drawable.close),
                            contentDescription = stringResource(R.string.together_clear),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .clickable {
                                    query = ""
                                    searchResults = emptyList()
                                    isSearching = false
                                }
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            if (selectedTab == 0) {
                val libraryState = when {
                    allLibrarySongsState == null -> RequestTrackTabContentState.LOADING
                    filteredLibrarySongs.isEmpty() -> RequestTrackTabContentState.EMPTY
                    else -> RequestTrackTabContentState.RESULTS
                }

                AnimatedContent(
                    targetState = libraryState,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                    label = "together_library_tab_state",
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { state ->
                    when (state) {
                        RequestTrackTabContentState.LOADING -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                ContainedLoadingIndicator()
                            }
                        }

                        RequestTrackTabContentState.EMPTY -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                RequestTrackEmptyState(
                                    title = stringResource(R.string.no_results_found),
                                    subtitle = stringResource(R.string.try_another_term)
                                )
                            }
                        }

                        RequestTrackTabContentState.RESULTS -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(filteredLibrarySongs, key = { it.id }) { song ->
                                    val isDownloaded = downloads[song.id]?.state == Download.STATE_COMPLETED
                                    TogetherLocalSongRow(
                                        song = song,
                                        isDownloaded = isDownloaded,
                                        onClick = {
                                            val track = TogetherTrack(
                                                id = song.id,
                                                title = song.song.title,
                                                artists = song.artists.map { it.name },
                                                durationSec = song.song.duration,
                                                thumbnailUrl = song.song.thumbnailUrl
                                            )
                                            coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
                                                onRequestTrack(track)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val searchTabState = when {
                    isSearching -> RequestTrackTabContentState.LOADING
                    searchResults.isEmpty() -> RequestTrackTabContentState.EMPTY
                    else -> RequestTrackTabContentState.RESULTS
                }

                AnimatedContent(
                    targetState = searchTabState,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                    label = "together_search_tab_state",
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { state ->
                    when (state) {
                        RequestTrackTabContentState.LOADING -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ContainedLoadingIndicator()
                                    Text(
                                        text = "${stringResource(R.string.search)}...",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        RequestTrackTabContentState.EMPTY -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                if (query.isBlank()) {
                                    RequestTrackEmptyState(
                                        title = stringResource(R.string.together_search_empty_prompt),
                                        subtitle = stringResource(R.string.together_search_ytm_desc)
                                    )
                                } else {
                                    RequestTrackEmptyState(
                                        title = stringResource(R.string.no_results_found),
                                        subtitle = stringResource(R.string.together_no_songs_found, query)
                                    )
                                }
                            }
                        }

                        RequestTrackTabContentState.RESULTS -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(searchResults, key = { it.id }) { song ->
                                    Surface(
                                        onClick = {
                                            val track = TogetherTrack(
                                                id = song.id,
                                                title = song.title,
                                                artists = song.artists.map { it.name },
                                                durationSec = song.duration ?: -1,
                                                thumbnailUrl = song.thumbnail
                                            )
                                            coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
                                                onRequestTrack(track)
                                            }
                                        },
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AsyncImage(
                                                model = song.thumbnail,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .size(52.dp)
                                                    .clip(RoundedCornerShape(14.dp)),
                                                contentScale = ContentScale.Crop
                                            )

                                            Spacer(Modifier.width(12.dp))

                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = song.title,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(Modifier.height(2.dp))
                                                Text(
                                                    text = song.artists.joinToString(", ") { it.name },
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Spacer(Modifier.width(8.dp))

                                            val durationText = song.duration?.let { makeTimeString(it * 1000L) } ?: ""
                                            if (durationText.isNotEmpty()) {
                                                Text(
                                                    text = durationText,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TogetherLocalSongRow(
    song: Song,
    isDownloaded: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = song.song.thumbnailUrl,
                contentDescription = null,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.song.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = song.artists.joinToString(", ") { it.name },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isDownloaded) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    painter = painterResource(R.drawable.offline),
                    contentDescription = stringResource(R.string.downloaded_songs),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            val durationText = song.song.duration.takeIf { it > 0 }?.let { makeTimeString(it * 1000L) } ?: ""
            if (durationText.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = durationText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
