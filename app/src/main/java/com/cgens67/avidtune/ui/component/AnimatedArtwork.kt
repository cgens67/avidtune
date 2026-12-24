package com.cgens67.avidtune.ui.component

import android.content.Context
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
import androidx.compose.runtime.derivedStateOf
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
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.cgens67.avidtune.LocalDatabase
import com.cgens67.avidtune.constants.AnimatedArtworkProviderOrderKey
import com.cgens67.avidtune.constants.EnableAppleMusicMotionArtworkKey
import com.cgens67.avidtune.constants.EnableAvidAnimatedArtworkKey
import com.cgens67.avidtune.constants.EnableTidalMotionArtworkKey
import com.cgens67.avidtune.local.isLocalMediaId
import com.cgens67.avidtune.models.MediaMetadata
import com.cgens67.avidtune.motionartwork.apple.AppleMusicMotionartworkProvider
import com.cgens67.avidtune.motionartwork.tidal.TidalMotionartworkProvider
import com.cgens67.avidtune.utils.dataStore
import com.cgens67.avidtune.utils.rememberPreference
import kotlinx.coroutines.flow.first
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.head
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.File
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.coroutineContext
import kotlin.math.roundToInt

/**
 * Resolves community-driven looping animated album artworks (.m3u8 and .mp4) from:
 * https://github.com/cgens67/avidtune-artworks
 *
 * Hierarchy (checks .m3u8 first, then .mp4 for each candidate):
 * 1. albums/artists/{artist_slug}/{playlistId}  (OLAK5uy_... only, case-sensitive)
 * 2. albums/artists/{artist_slug}/{album_title_slug}
 * 3. albums/artists/{artist_slug}/{albumId}     (case-sensitive)
 * 4. albums/artists/{artist_slug}/{track_title_slug} (for singles/EPs)
 * 5. albums/{playlistId}
 * 6. albums/{album_title_slug}
 * 7. albums/{albumId}
 * 8. albums/{track_title_slug}
 */
@OptIn(UnstableApi::class)
object AnimatedArtworkHelper {
    private const val RAW_BASE_URL =
        "https://raw.githubusercontent.com/cgens67/avidtune-artworks/main/"

    private const val MISS_SENTINEL = ""
    const val MAX_DISK_CACHE_SIZE_BYTES = 150L * 1024L * 1024L
    private const val MAX_DISK_CACHE_BYTES = MAX_DISK_CACHE_SIZE_BYTES
    private const val RELEASE_GRACE_MS = 15_000L

    const val PROVIDER_AVID = "AvidArtwork"
    const val PROVIDER_APPLE_MUSIC = "Apple Music"
    const val PROVIDER_TIDAL = "Tidal"
    val DEFAULT_PROVIDER_ORDER = listOf(PROVIDER_AVID, PROVIDER_APPLE_MUSIC, PROVIDER_TIDAL)

    internal const val RELEASE_DELAY_MS = RELEASE_GRACE_MS

    private val urlCache = ConcurrentHashMap<String, String>()

    @Volatile
    private var artworkDiskCache: SimpleCache? = null

    private val client by lazy {
        HttpClient(OkHttp) {
            install(HttpTimeout) {
                requestTimeoutMillis = 4000
                connectTimeoutMillis = 3000
            }
            expectSuccess = false
        }
    }

    internal val mediaOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .build()
    }

    private fun cacheDir(context: Context): File =
        File(context.applicationContext.cacheDir, "animated_artwork")

    internal fun getOrCreateDiskCache(context: Context): SimpleCache {
        artworkDiskCache?.let { return it }
        synchronized(this) {
            artworkDiskCache?.let { return it }
            val appContext = context.applicationContext
            val dir = cacheDir(appContext).apply { mkdirs() }
            return SimpleCache(
                dir,
                LeastRecentlyUsedCacheEvictor(MAX_DISK_CACHE_BYTES),
                StandaloneDatabaseProvider(appContext),
            ).also { artworkDiskCache = it }
        }
    }

    fun getDiskCacheSizeBytes(context: Context): Long {
        artworkDiskCache?.let { cache ->
            return runCatching { cache.cacheSpace }.getOrDefault(0L)
        }
        val dir = cacheDir(context)
        if (!dir.exists()) return 0L
        return runCatching {
            dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }.getOrDefault(0L)
    }

    fun getDiskCacheEntryCount(context: Context): Int {
        artworkDiskCache?.let { cache ->
            return runCatching { cache.keys.size }.getOrDefault(0)
        }
        val dir = cacheDir(context)
        if (!dir.exists()) return 0
        val hasFiles = runCatching { dir.listFiles()?.isNotEmpty() == true }.getOrDefault(false)
        if (!hasFiles) return 0
        return runCatching { getOrCreateDiskCache(context).keys.size }.getOrDefault(0)
    }

    data class AnimatedArtworkCacheEntry(
        val cacheKey: String,
        val displayTitle: String,
        val subtitle: String?,
        val formatLabel: String,
        val sizeBytes: Long,
        val relatedKeys: List<String>,
    )

    private fun prettifySlug(raw: String): String =
        raw.replace('_', ' ')
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .joinToString(" ") { word ->
                if (word.startsWith("OLAK5uy_") || word.startsWith("MPREb_")) {
                    word
                } else {
                    word.replaceFirstChar { ch ->
                        if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
                    }
                }
            }

    private fun parseAnimatedArtworkLabel(url: String): Pair<String, String?> {
        val clean = url.substringBefore('?').substringBefore('#')
        val marker = "/albums/"
        val relative = if (clean.contains(marker)) clean.substringAfter(marker) else clean.substringAfterLast('/')
        val parts = relative.split('/').filter { it.isNotBlank() }
        val fileName = parts.lastOrNull().orEmpty().substringBeforeLast('.')
        val title = prettifySlug(fileName).ifBlank { fileName.ifBlank { "Animated artwork" } }
        val artistSubtitle = if (parts.size >= 3 && parts[0] == "artists") {
            prettifySlug(parts[1]).takeIf { it.isNotBlank() }
        } else {
            null
        }
        return title to artistSubtitle
    }

    private fun cachedSizeForKey(cache: SimpleCache, key: String): Long =
        runCatching {
            cache.getCachedSpans(key).sumOf { it.length.coerceAtLeast(0L) }
        }.getOrDefault(0L)

    fun getDiskCacheEntries(context: Context): List<AnimatedArtworkCacheEntry> {
        val dir = cacheDir(context)
        val cache = artworkDiskCache ?: run {
            if (!dir.exists() || dir.listFiles().isNullOrEmpty()) return emptyList()
            runCatching { getOrCreateDiskCache(context) }.getOrNull() ?: return emptyList()
        }

        val allKeys = runCatching { cache.keys.toList() }.getOrDefault(emptyList())
        if (allKeys.isEmpty()) return emptyList()

        val keySizes = allKeys.associateWith { cachedSizeForKey(cache, it) }
        val usedKeys = mutableSetOf<String>()
        val entries = mutableListOf<AnimatedArtworkCacheEntry>()

        // Standalone MP4 artworks
        allKeys.filter {
            it.substringBefore('?').substringBefore('#').endsWith(".mp4", ignoreCase = true)
        }.forEach { key ->
            usedKeys += key
            val (title, subtitle) = parseAnimatedArtworkLabel(key)
            entries += AnimatedArtworkCacheEntry(
                cacheKey = key,
                displayTitle = title,
                subtitle = subtitle,
                formatLabel = "MP4",
                sizeBytes = keySizes[key] ?: 0L,
                relatedKeys = listOf(key),
            )
        }

        // HLS (.m3u8) artworks grouped with their sibling segments
        val playlistKeys = allKeys.filter {
            it !in usedKeys && it.substringBefore('?').substringBefore('#').endsWith(".m3u8", ignoreCase = true)
        }
        val groupedByBase = playlistKeys.groupBy { key ->
            val clean = key.substringBefore('?').substringBefore('#')
            clean.substringBeforeLast('.')
        }
        groupedByBase.forEach { (baseStem, playlists) ->
            val primaryKey = playlists.first()
            val dirPrefix = baseStem.substringBeforeLast('/', "")
            val matchingSegments = if (dirPrefix.isNotEmpty() && !dirPrefix.endsWith("/albums") && !dirPrefix.endsWith("/artists")) {
                val segmentStem = baseStem.substringAfterLast('/')
                allKeys.filter { k ->
                    k !in usedKeys && (
                        k in playlists ||
                            k.substringBefore('?').substringBefore('#').startsWith("$dirPrefix/$segmentStem")
                        )
                }
            } else {
                playlists
            }
            val groupKeys = (playlists + matchingSegments).distinct()
            usedKeys += groupKeys
            val totalSize = groupKeys.sumOf { keySizes[it] ?: 0L }
            val (title, subtitle) = parseAnimatedArtworkLabel(primaryKey)
            entries += AnimatedArtworkCacheEntry(
                cacheKey = primaryKey,
                displayTitle = title,
                subtitle = subtitle,
                formatLabel = "HLS",
                sizeBytes = totalSize,
                relatedKeys = groupKeys,
            )
        }

        return entries.sortedByDescending { it.sizeBytes }
    }

    fun removeDiskCacheEntry(context: Context, keys: List<String>) {
        if (keys.isEmpty()) return
        val keySet = keys.toSet()
        urlCache.entries.removeIf { it.value in keySet }
        val existingCache = artworkDiskCache ?: runCatching { getOrCreateDiskCache(context) }.getOrNull() ?: return
        synchronized(this) {
            keys.forEach { key ->
                runCatching { existingCache.removeResource(key) }
            }
        }
    }

    fun clearDiskCache(context: Context) {
        urlCache.clear()
        AppleMusicMotionartworkProvider.clearCache()
        TidalMotionartworkProvider.clearCache()
        val existingCache = artworkDiskCache
        if (existingCache != null) {
            synchronized(this) {
                existingCache.keys.toList().forEach { key ->
                    runCatching { existingCache.removeResource(key) }
                }
            }
            return
        }
        val dir = cacheDir(context)
        if (dir.exists()) {
            runCatching { dir.deleteRecursively() }
        }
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

    private suspend fun urlExists(url: String): Boolean {
        return try {
            val response = client.head(url)
            response.status == HttpStatusCode.OK
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun getAnimatedArtworkUrl(
        artistName: String?,
        albumId: String?,
        playlistId: String?,
        albumTitle: String?,
        trackTitle: String?,
        context: Context? = null,
    ): String? {
        val validPlaylistId = validAlbumPlaylistId(playlistId)
        val cleanAlbumId = albumId?.trim()?.takeIf { it.isNotBlank() }
        val cleanArtist = artistName?.trim()?.takeIf { it.isNotBlank() }
        val cleanAlbumTitle = albumTitle?.trim()?.takeIf { it.isNotBlank() }
        val cleanTrackTitle = trackTitle?.trim()?.takeIf { it.isNotBlank() }
        val artistSlug = cleanArtist?.let(::toSlug)?.takeIf { it.isNotBlank() }
        val albumSlugs = titleSlugCandidates(cleanAlbumTitle)
        val trackSlugs = titleSlugCandidates(cleanTrackTitle)

        if (validPlaylistId == null && cleanAlbumId == null && albumSlugs.isEmpty() && trackSlugs.isEmpty()) {
            return null
        }

        val prefs = context?.let { runCatching { it.dataStore.data.first() }.getOrNull() }
        val avidEnabled = prefs?.get(EnableAvidAnimatedArtworkKey) ?: true
        val appleEnabled = prefs?.get(EnableAppleMusicMotionArtworkKey) ?: true
        val tidalEnabled = prefs?.get(EnableTidalMotionArtworkKey) ?: true
        val savedOrder = prefs?.get(AnimatedArtworkProviderOrderKey)
            ?.split(",")
            ?.filter { it.isNotBlank() }
            .orEmpty()
        val orderedProviders = (savedOrder.filter { it in DEFAULT_PROVIDER_ORDER } +
            DEFAULT_PROVIDER_ORDER.filter { it !in savedOrder }).distinct()

        val activeProviders = orderedProviders.filter { provider ->
            when (provider) {
                PROVIDER_AVID -> avidEnabled
                PROVIDER_APPLE_MUSIC -> appleEnabled
                PROVIDER_TIDAL -> tidalEnabled
                else -> false
            }
        }
        if (activeProviders.isEmpty()) return null

        val cacheKey = buildString {
            append(activeProviders.joinToString(","))
            append('|')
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

        val storefront = Locale.getDefault().country
            .takeIf { it.length == 2 }
            ?.lowercase(Locale.ROOT)
            ?: "us"

        for (provider in activeProviders) {
            coroutineContext.ensureActive()
            val foundUrl = when (provider) {
                PROVIDER_AVID -> resolveAvidArtworkUrl(
                    artistSlug = artistSlug,
                    validPlaylistId = validPlaylistId,
                    cleanAlbumId = cleanAlbumId,
                    albumSlugs = albumSlugs,
                    trackSlugs = trackSlugs,
                )
                PROVIDER_APPLE_MUSIC -> resolveAppleMusicMotionArtworkUrl(
                    artistName = cleanArtist,
                    albumTitle = cleanAlbumTitle,
                    trackTitle = cleanTrackTitle,
                    storefront = storefront,
                )
                PROVIDER_TIDAL -> resolveTidalMotionArtworkUrl(
                    artistName = cleanArtist,
                    albumTitle = cleanAlbumTitle,
                    trackTitle = cleanTrackTitle,
                )
                else -> null
            }

            if (!foundUrl.isNullOrBlank()) {
                urlCache[cacheKey] = foundUrl
                return foundUrl
            }
        }

        urlCache[cacheKey] = MISS_SENTINEL
        return null
    }

    private suspend fun resolveAvidArtworkUrl(
        artistSlug: String?,
        validPlaylistId: String?,
        cleanAlbumId: String?,
        albumSlugs: List<String>,
        trackSlugs: List<String>,
    ): String? {
        val candidateBases = buildList {
            if (artistSlug != null) {
                validPlaylistId?.let { add("albums/artists/$artistSlug/$it") }
                albumSlugs.forEach { add("albums/artists/$artistSlug/$it") }
                cleanAlbumId?.let { add("albums/artists/$artistSlug/$it") }
                trackSlugs.forEach { add("albums/artists/$artistSlug/$it") }
            }
            validPlaylistId?.let { add("albums/$it") }
            albumSlugs.forEach { add("albums/$it") }
            cleanAlbumId?.let { add("albums/$it") }
            trackSlugs.forEach { add("albums/$it") }
        }.distinct()

        for (base in candidateBases) {
            coroutineContext.ensureActive()
            val m3u8Url = "$RAW_BASE_URL$base.m3u8"
            val mp4Url = "$RAW_BASE_URL$base.mp4"

            val foundUrl = coroutineScope {
                val m3u8Deferred = async { urlExists(m3u8Url) }
                val mp4Deferred = async { urlExists(mp4Url) }
                when {
                    m3u8Deferred.await() -> {
                        mp4Deferred.cancel()
                        m3u8Url
                    }
                    mp4Deferred.await() -> mp4Url
                    else -> null
                }
            }

            if (foundUrl != null) {
                return foundUrl
            }
        }

        return null
    }

    private suspend fun resolveAppleMusicMotionArtworkUrl(
        artistName: String?,
        albumTitle: String?,
        trackTitle: String?,
        storefront: String,
    ): String? {
        if (artistName.isNullOrBlank()) return null
        if (!albumTitle.isNullOrBlank()) {
            val byAlbum = AppleMusicMotionartworkProvider.getByAlbumArtist(
                album = albumTitle,
                artist = artistName,
                storefront = storefront,
            )
            byAlbum?.animated?.takeIf { it.isNotBlank() }?.let { return it }
        }
        if (!trackTitle.isNullOrBlank()) {
            val bySong = AppleMusicMotionartworkProvider.getBySongArtist(
                song = trackTitle,
                artist = artistName,
                album = albumTitle,
                storefront = storefront,
            )
            bySong?.animated?.takeIf { it.isNotBlank() }?.let { return it }
        }
        return null
    }

    private suspend fun resolveTidalMotionArtworkUrl(
        artistName: String?,
        albumTitle: String?,
        trackTitle: String?,
    ): String? {
        if (artistName.isNullOrBlank()) return null
        if (!albumTitle.isNullOrBlank()) {
            val byAlbum = TidalMotionartworkProvider.getByAlbumArtist(
                album = albumTitle,
                artist = artistName,
            )
            byAlbum?.preferredAnimationUrl?.takeIf { it.isNotBlank() }?.let { return it }
        }
        if (!trackTitle.isNullOrBlank()) {
            val bySong = TidalMotionartworkProvider.getBySongArtist(
                song = trackTitle,
                artist = artistName,
                album = albumTitle,
            )
            bySong?.preferredAnimationUrl?.takeIf { it.isNotBlank() }?.let { return it }
        }
        return null
    }
}

@Composable
fun rememberAnimatedArtworkUrl(
    mediaMetadata: MediaMetadata?,
    enabled: Boolean,
): String? {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val enableAvidArtwork by rememberPreference(EnableAvidAnimatedArtworkKey, true)
    val enableAppleMusicArtwork by rememberPreference(EnableAppleMusicMotionArtworkKey, true)
    val enableTidalArtwork by rememberPreference(EnableTidalMotionArtworkKey, true)
    val artworkProviderOrder by rememberPreference(
        AnimatedArtworkProviderOrderKey,
        AnimatedArtworkHelper.DEFAULT_PROVIDER_ORDER.joinToString(","),
    )

    val mediaId = mediaMetadata?.id
    val albumId = mediaMetadata?.album?.id
    val albumTitle = mediaMetadata?.album?.title
    val trackTitle = mediaMetadata?.title
    val primaryArtistName = mediaMetadata?.artists?.firstOrNull()?.name
    val isLocal = mediaId == null || isLocalMediaId(mediaId)

    var artworkUrl by remember(
        mediaId,
        albumId,
        albumTitle,
        enabled,
        enableAvidArtwork,
        enableAppleMusicArtwork,
        enableTidalArtwork,
        artworkProviderOrder,
    ) {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(
        mediaId,
        albumId,
        albumTitle,
        trackTitle,
        primaryArtistName,
        enabled,
        isLocal,
        enableAvidArtwork,
        enableAppleMusicArtwork,
        enableTidalArtwork,
        artworkProviderOrder,
    ) {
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
                context = context,
            )
        }
        artworkUrl = resolved
    }

    return artworkUrl
}

/**
 * Silently streams, caches on disk, and loops an animated cover artwork (.m3u8 or .mp4)
 * on top of the static cover.
 *
 * - Prefers highest quality up to 1080p for HLS (.m3u8) without downscaling MP4s.
 * - Uses a dedicated 150 MB LRU disk cache so loops play locally with minimal battery/data usage.
 * - Tracks visibility reactively via [isActiveProvider] and releases the hardware decoder
 *   after a short grace period when collapsed or backgrounded.
 * - Waits for the first decoded frame before fading in over 500ms.
 * - Does not intercept touch or swipe gestures.
 */
@OptIn(UnstableApi::class)
@Composable
fun AnimatedArtworkVideo(
    videoUrl: String,
    isActive: Boolean = true,
    isActiveProvider: (() -> Boolean)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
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

    val isVisible by remember(isActiveProvider, isActive) {
        derivedStateOf { isActiveProvider?.invoke() ?: isActive }
    }
    val shouldPlay = isLifecycleStarted && isVisible

    var shouldHoldPlayer by remember { mutableStateOf(shouldPlay) }
    LaunchedEffect(shouldPlay) {
        if (shouldPlay) {
            shouldHoldPlayer = true
        } else {
            delay(AnimatedArtworkHelper.RELEASE_DELAY_MS)
            shouldHoldPlayer = false
        }
    }

    if (!shouldHoldPlayer) {
        return
    }

    var isVideoReady by remember(videoUrl) { mutableStateOf(false) }
    var videoAspect by remember(videoUrl) { mutableFloatStateOf(0f) }

    val exoPlayer = remember(context) {
        val httpFactory = OkHttpDataSource.Factory(AnimatedArtworkHelper.mediaOkHttpClient)
        val upstreamFactory = DefaultDataSource.Factory(context, httpFactory)
        val cacheFactory = runCatching {
            CacheDataSource.Factory()
                .setCache(AnimatedArtworkHelper.getOrCreateDiskCache(context))
                .setUpstreamDataSourceFactory(upstreamFactory)
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        }.getOrDefault(upstreamFactory)

        val mediaSourceFactory = DefaultMediaSourceFactory(cacheFactory)

        val trackSelector = DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .setTrackTypeDisabled(C.TRACK_TYPE_METADATA, true)
                    .setMaxVideoSize(1920, 1080)
                    .setForceHighestSupportedBitrate(true)
            )
        }

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                2000,
                8000,
                500,
                1500,
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        ExoPlayer.Builder(context)
            .setMediaSourceFactory(mediaSourceFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setWakeMode(C.WAKE_MODE_NONE)
            .setHandleAudioBecomingNoisy(false)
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
                repeatMode = Player.REPEAT_MODE_ONE
                videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT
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

    LaunchedEffect(exoPlayer, videoUrl) {
        try {
            val normalizedUrl = videoUrl.trim()
            val cleanPath = normalizedUrl.substringBefore('?').substringBefore('#')
            val mimeType = when {
                cleanPath.endsWith(".m3u8", ignoreCase = true) -> MimeTypes.APPLICATION_M3U8
                cleanPath.endsWith(".mp4", ignoreCase = true) -> MimeTypes.VIDEO_MP4
                else -> null
            }

            val mediaItem = MediaItem.Builder()
                .setUri(normalizedUrl)
                .apply {
                    if (mimeType != null) setMimeType(mimeType)
                }
                .build()

            exoPlayer.stop()
            isVideoReady = false
            videoAspect = 0f
            exoPlayer.setMediaItem(mediaItem)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = shouldPlay
        } catch (_: Exception) {
            isVideoReady = false
        }
    }

    LaunchedEffect(exoPlayer, shouldPlay) {
        exoPlayer.playWhenReady = shouldPlay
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
                if (textureView.alpha != videoAlpha) {
                    textureView.alpha = videoAlpha
                }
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
