package com.cgens67.avidtune.ui.component

import android.view.TextureView
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.cgens67.avidtune.LocalDatabase
import com.cgens67.avidtune.local.isLocalMediaId
import com.cgens67.avidtune.models.MediaMetadata
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.head
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.coroutineContext
import kotlin.math.roundToInt

/**
 * Resolves community-driven looping animated album artworks (.mp4) from:
 * https://github.com/cgens67/avidtune-artworks
 *
 * Hierarchy:
 * 1. albums/artists/{artist_slug}/{playlistId}.mp4  (OLAK5uy_... only, case-sensitive)
 * 2. albums/artists/{artist_slug}/{album_title_slug}.mp4
 * 3. albums/artists/{artist_slug}/{albumId}.mp4     (case-sensitive)
 * 4. albums/artists/{artist_slug}/{track_title_slug}.mp4 (for singles/EPs)
 * 5. albums/{playlistId}.mp4
 * 6. albums/{album_title_slug}.mp4
 * 7. albums/{albumId}.mp4
 * 8. albums/{track_title_slug}.mp4
 */
object AnimatedArtworkHelper {
    private const val RAW_BASE_URL =
        "https://raw.githubusercontent.com/cgens67/avidtune-artworks/main/"

    private const val MISS_SENTINEL = ""

    private val urlCache = ConcurrentHashMap<String, String>()

    private val client by lazy {
        HttpClient(OkHttp) {
            install(HttpTimeout) {
                requestTimeoutMillis = 5000
                connectTimeoutMillis = 4000
            }
            expectSuccess = false
        }
    }

    internal val mediaOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .build()
    }

    fun clearCache() {
        urlCache.clear()
    }

    private fun toSlug(raw: String): String {
        val normalized = Normalizer.normalize(raw, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        return normalized.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
    }

    private fun titleSlugCandidates(rawTitle: String?): List<String> {
        if (rawTitle.isNullOrBlank()) return emptyList()
        val trimmed = rawTitle.trim()
        val withoutSuffix = trimmed
            .replace(Regex("\\s*-\\s*(Single|EP)$", RegexOption.IGNORE_CASE), "")
            .trim()
        val withoutParens = withoutSuffix
            .substringBefore("(")
            .substringBefore("[")
            .trim()

        return buildList {
            toSlug(withoutParens).takeIf { it.isNotBlank() }?.let(::add)
            toSlug(withoutSuffix).takeIf { it.isNotBlank() }?.let(::add)
            toSlug(trimmed).takeIf { it.isNotBlank() }?.let(::add)
        }.distinct()
    }

    private fun validAlbumPlaylistId(playlistId: String?): String? {
        val trimmed = playlistId?.trim().orEmpty()
        return trimmed.takeIf { it.startsWith("OLAK5uy_") }
    }

    suspend fun getAnimatedArtworkUrl(
        artistName: String?,
        albumId: String?,
        playlistId: String?,
        albumTitle: String?,
        trackTitle: String?,
    ): String? {
        val validPlaylistId = validAlbumPlaylistId(playlistId)
        val cleanAlbumId = albumId?.trim()?.takeIf { it.isNotBlank() }
        val artistSlug = artistName?.trim()?.takeIf { it.isNotBlank() }?.let(::toSlug)?.takeIf { it.isNotBlank() }
        val albumSlugs = titleSlugCandidates(albumTitle)
        val trackSlugs = titleSlugCandidates(trackTitle)

        if (validPlaylistId == null && cleanAlbumId == null && albumSlugs.isEmpty() && trackSlugs.isEmpty()) {
            return null
        }

        val cacheKey = buildString {
            append(artistSlug.orEmpty())
            append('|')
            append(validPlaylistId.orEmpty())
            append('|')
            append(cleanAlbumId.orEmpty())
            append('|')
            append(albumSlugs.joinToString(","))
            append('|')
            append(trackSlugs.joinToString(","))
        }

        urlCache[cacheKey]?.let { cached ->
            return cached.takeIf { it != MISS_SENTINEL }
        }

        val candidatePaths = buildList {
            if (artistSlug != null) {
                validPlaylistId?.let { add("albums/artists/$artistSlug/$it.mp4") }
                albumSlugs.forEach { add("albums/artists/$artistSlug/$it.mp4") }
                cleanAlbumId?.let { add("albums/artists/$artistSlug/$it.mp4") }
                trackSlugs.forEach { add("albums/artists/$artistSlug/$it.mp4") }
            }
            validPlaylistId?.let { add("albums/$it.mp4") }
            albumSlugs.forEach { add("albums/$it.mp4") }
            cleanAlbumId?.let { add("albums/$it.mp4") }
            trackSlugs.forEach { add("albums/$it.mp4") }
        }.distinct()

        for (path in candidatePaths) {
            coroutineContext.ensureActive()
            val url = "$RAW_BASE_URL$path"
            try {
                val response = client.head(url)
                if (response.status == HttpStatusCode.OK) {
                    urlCache[cacheKey] = url
                    return url
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Ignore transient errors for individual paths and try next candidate.
            }
        }

        urlCache[cacheKey] = MISS_SENTINEL
        return null
    }
}

@Composable
fun rememberAnimatedArtworkUrl(
    mediaMetadata: MediaMetadata?,
    enabled: Boolean,
): String? {
    val database = LocalDatabase.current
    val mediaId = mediaMetadata?.id
    val albumId = mediaMetadata?.album?.id
    val albumTitle = mediaMetadata?.album?.title
    val trackTitle = mediaMetadata?.title
    val primaryArtistName = mediaMetadata?.artists?.firstOrNull()?.name
    val isLocal = mediaId == null || isLocalMediaId(mediaId)

    var artworkUrl by remember(mediaId, albumId, albumTitle, enabled) {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(mediaId, albumId, albumTitle, trackTitle, primaryArtistName, enabled, isLocal) {
        if (!enabled || isLocal) {
            artworkUrl = null
            return@LaunchedEffect
        }

        val resolved = withContext(Dispatchers.IO) {
            val playlistId = albumId?.takeIf { it.isNotBlank() }?.let { id ->
                runCatching { database.album(id).firstOrNull()?.album?.playlistId }.getOrNull()
            }
            AnimatedArtworkHelper.getAnimatedArtworkUrl(
                artistName = primaryArtistName,
                albumId = albumId,
                playlistId = playlistId,
                albumTitle = albumTitle,
                trackTitle = trackTitle,
            )
        }
        artworkUrl = resolved
    }

    return artworkUrl
}

/**
 * Silently streams and loops an animated cover artwork (.mp4) on top of the static cover.
 * Waits for the first decoded video frame before fading in over 500ms.
 * Does not intercept touch or swipe gestures.
 */
@OptIn(UnstableApi::class)
@Composable
fun AnimatedArtworkVideo(
    videoUrl: String,
    isActive: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var isVideoReady by remember(videoUrl) { mutableStateOf(false) }
    var videoAspect by remember(videoUrl) { mutableFloatStateOf(0f) }

    val exoPlayer = remember(context) {
        val dataSourceFactory = DefaultDataSource.Factory(
            context,
            OkHttpDataSource.Factory(AnimatedArtworkHelper.mediaOkHttpClient)
        )
        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(mediaSourceFactory)
            .build()
            .apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                        .build(),
                    false,
                )
                volume = 0f
                trackSelectionParameters = trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                    .build()
                repeatMode = Player.REPEAT_MODE_ONE
                videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT
            }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var isLifecycleStarted by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> isLifecycleStarted = true
                Lifecycle.Event.ON_STOP -> isLifecycleStarted = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                val vs = exoPlayer.videoSize
                val w = vs.width * vs.pixelWidthHeightRatio
                if (w > 0f && vs.height > 0) {
                    videoAspect = w / vs.height
                }
                isVideoReady = true
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                val width = videoSize.width * videoSize.pixelWidthHeightRatio
                if (width > 0f && videoSize.height > 0) {
                    videoAspect = width / videoSize.height
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isVideoReady = false
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(videoUrl) {
        try {
            val mediaItem = MediaItem.Builder()
                .setUri(videoUrl.trim())
                .setMimeType(MimeTypes.VIDEO_MP4)
                .build()

            exoPlayer.stop()
            isVideoReady = false
            videoAspect = 0f
            exoPlayer.setMediaItem(mediaItem)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = isLifecycleStarted && isActive
        } catch (_: Exception) {
            isVideoReady = false
        }
    }

    LaunchedEffect(exoPlayer, isLifecycleStarted, isActive) {
        exoPlayer.playWhenReady = isLifecycleStarted && isActive
    }

    val showVideo = isVideoReady && videoAspect > 0f
    val effectiveAspect = if (videoAspect > 0f) videoAspect else 1f
    val videoAlpha by animateFloatAsState(
        targetValue = if (showVideo) 1f else 0f,
        animationSpec = tween(durationMillis = 500),
        label = "animatedArtworkAlpha"
    )

    Box(
        modifier = modifier.clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            factory = { viewContext ->
                TextureView(viewContext).apply {
                    layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
                    isOpaque = false
                    alpha = 0f
                    exoPlayer.setVideoTextureView(this)
                }
            },
            update = { textureView ->
                textureView.alpha = videoAlpha
            },
            onRelease = { textureView ->
                exoPlayer.clearVideoTextureView(textureView)
            },
            modifier = Modifier.layout { measurable, constraints ->
                val width = if (constraints.hasBoundedWidth) {
                    constraints.maxWidth
                } else if (constraints.hasBoundedHeight) {
                    (constraints.maxHeight * effectiveAspect).roundToInt()
                } else {
                    1
                }
                val height = if (constraints.hasBoundedHeight) {
                    constraints.maxHeight
                } else {
                    (width / effectiveAspect).roundToInt()
                }
                val boundsAspect = width.toFloat() / height.coerceAtLeast(1)
                val (w, h) = if (boundsAspect > effectiveAspect) {
                    width to (width / effectiveAspect).roundToInt()
                } else {
                    (height * effectiveAspect).roundToInt() to height
                }
                val placeable = measurable.measure(
                    Constraints.fixed(w.coerceAtLeast(1), h.coerceAtLeast(1))
                )
                layout(width.coerceAtLeast(1), height.coerceAtLeast(1)) {
                    placeable.place((width - w) / 2, (height - h) / 2)
                }
            },
        )
    }
}
