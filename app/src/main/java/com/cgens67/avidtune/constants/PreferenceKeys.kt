package com.cgens67.avidtune.constants

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlin.math.cos
import kotlin.math.sin

val MinimalPlayerDesignKey = booleanPreferencesKey("minimalPlayerDesign")
val DisableBlurKey = booleanPreferencesKey("disableBlur")
val DisableLiquidGlassKey = booleanPreferencesKey("disableLiquidGlass")

val DynamicThemeKey = booleanPreferencesKey("dynamicTheme")
val CustomThemeColorKey = stringPreferencesKey("customThemeColor")
val DarkModeKey = stringPreferencesKey("darkMode")
val PureBlackKey = booleanPreferencesKey("pureBlack")
val UseSystemFontKey = booleanPreferencesKey("useSystemFont") // Maintained for fallback/migration
val AppFontKey = stringPreferencesKey("appFont") // New key for font selection
val AppTextSizeKey = stringPreferencesKey("appTextSize")
val DefaultOpenTabKey = stringPreferencesKey("defaultOpenTab")
val SlimNavBarKey = booleanPreferencesKey("slimNavBar")
val HideSystemBarsKey = booleanPreferencesKey("hideSystemBars")
val GridItemsSizeKey = stringPreferencesKey("gridItemSize")
val SliderStyleKey = stringPreferencesKey("sliderStyle")
val ColoredPlayerSliderKey = booleanPreferencesKey("coloredPlayerSlider")

val CoverResolutionKey = stringPreferencesKey("coverResolution")

enum class CoverResolution(val size: Int) {
    RES_1200(1200),
    RES_1080(1080),
    RES_800(800),
    RES_500(500),
    RES_300(300),
}

enum class SliderStyle {
    DEFAULT,
    SQUIGGLY,
    SLIM,
    EXPANDING,
}

enum class AppTextSize {
    SMALL, SYSTEM, MEDIUM, LARGE, EXTRA_LARGE
}

enum class AppFont {
    INTER,
    SYSTEM,
    GOOGLE_SANS,
    SPACE_GROTESK,
    ;

    companion object {
        fun fromPreference(storedValue: String?, useSystemFont: Boolean): AppFont {
            if (storedValue.isNullOrBlank()) {
                return if (useSystemFont) SYSTEM else INTER
            }
            return when (storedValue.trim().uppercase()) {
                "SF_PRO", "INTER" -> INTER
                "SYSTEM" -> SYSTEM
                "GOOGLE_SANS" -> GOOGLE_SANS
                "SPACE_GROTESK" -> SPACE_GROTESK
                else -> INTER
            }
        }
    }
}

val PlayerVersionKey = stringPreferencesKey("playerVersion")

enum class PlayerVersion {
    V1,
    V2,
    V3,
    V4,
}

val ShowPlayerThumbnailShadowKey = booleanPreferencesKey("showPlayerThumbnailShadow")
val PlayerThumbnailShadowElevationKey = floatPreferencesKey("playerThumbnailShadowElevation")
val HidePlayerThumbnailKey = booleanPreferencesKey("hidePlayerThumbnail")

const val SYSTEM_DEFAULT = "SYSTEM_DEFAULT"
val ContentLanguageKey = stringPreferencesKey("contentLanguage")
val ContentCountryKey = stringPreferencesKey("contentCountry")
val EnableAvidLyricsKey = booleanPreferencesKey("enableAvidLyrics")
val EnableLyricsPlusKey = booleanPreferencesKey("enableLyricsPlus")
val EnableKugouKey = booleanPreferencesKey("enableKugou")
val EnableLrcLibKey = booleanPreferencesKey("enableLrclib")
val EnableBetterLyricsKey = booleanPreferencesKey("enableBetterLyrics")
val EnableSimpMusicKey = booleanPreferencesKey("enableSimpMusic")
val EnablePaxsenixKey = booleanPreferencesKey("enablePaxsenix")
val EnableBiniLyricsKey = booleanPreferencesKey("enableBiniLyrics")
val EnableLrcRedKey = booleanPreferencesKey("enableLrcRed")
val EnableMusixmatchKey = booleanPreferencesKey("enableMusixmatch")
val EnableUnisonKey = booleanPreferencesKey("enableUnison")
val EnableNetEaseKey = booleanPreferencesKey("enableNetEase")
val EnableGeniusKey = booleanPreferencesKey("enableGenius")
val HideExplicitKey = booleanPreferencesKey("hideExplicit")
val HideMusicVideosKey = booleanPreferencesKey("hideMusicVideos")
val ShowMusicVideosKey = booleanPreferencesKey("showMusicVideos")
val LastNewReleaseCheckKey = longPreferencesKey("last_new_release_check")
val minPlaybackDurKey = intPreferencesKey("minPlaybackDur")
val ProxyEnabledKey = booleanPreferencesKey("proxyEnabled")
val ProxyUrlKey = stringPreferencesKey("proxyUrl")
val ProxyTypeKey = stringPreferencesKey("proxyType")
val YtmSyncKey = booleanPreferencesKey("ytmSync")

// Descriptions Preferences Keys
val EnableDescriptionsKey = booleanPreferencesKey("enableDescriptions")
val EnableAvidDescriptionsKey = booleanPreferencesKey("enableAvidDescriptions")
val EnableAppleMusicDescriptionsKey = booleanPreferencesKey("enableAppleMusicDescriptions")
val EnableWikipediaDescriptionsKey = booleanPreferencesKey("enableWikipediaDescriptions")
val EnableYouTubeMusicDescriptionsKey = booleanPreferencesKey("enableYouTubeMusicDescriptions")
val DescriptionProviderOrderKey = stringPreferencesKey("descriptionProviderOrder")

val AudioQualityKey = stringPreferencesKey("audioQuality")

enum class AudioQuality {
    AUTO,
    HIGH,
    MEDIUM,
    LOW,
}

val EnableSaavnStreamingKey = booleanPreferencesKey("enableSaavnStreaming")
val SaavnAudioQualityKey = stringPreferencesKey("saavnAudioQuality")

enum class SaavnAudioQuality(
    val label: String,
    val bitrateBps: Int,
    val bitrateKbps: Int,
) {
    HIGH("320 kbps", 320_000, 320),
    MEDIUM("160 kbps", 160_000, 160),
    LOW("96 kbps", 96_000, 96),
}

val PersistentQueueKey = booleanPreferencesKey("persistentQueue")
val SkipSilenceKey = booleanPreferencesKey("skipSilence")
val SponsorBlockEnabledKey = booleanPreferencesKey("sponsorBlockEnabled")
val SponsorBlockCategoriesKey = stringPreferencesKey("sponsorBlockCategories")
val AbLoopEnabledKey = booleanPreferencesKey("abLoopEnabled")
val AudioNormalizationKey = booleanPreferencesKey("audioNormalization")
val AudioFadingKey = booleanPreferencesKey("audioFading")
val CrossfadeEnabledKey = booleanPreferencesKey("crossfadeEnabled")
val CrossfadeDurationKey = floatPreferencesKey("crossfadeDuration")
val CrossfadeGaplessKey = booleanPreferencesKey("crossfadeGapless")
val CrossfadeManualSkipKey = booleanPreferencesKey("crossfadeManualSkip")
val CrossfadeCurveKey = stringPreferencesKey("crossfadeCurve")
val CrossfadeCustomCurveKey = stringPreferencesKey("crossfadeCustomCurve")

/**
 * User-defined cubic Bézier crossfade curves for outgoing and incoming volume ramps.
 *
 * - Outgoing curve runs from `(0, 1)` to `(1, 0)` with control points `(outX1, outY1)` and `(outX2, outY2)`.
 * - Incoming curve runs from `(0, 0)` to `(1, 1)` with control points `(inX1, inY1)` and `(inX2, inY2)`.
 *
 * All coordinates are normalized to `[0, 1]`.
 */
data class CrossfadeCustomCurve(
    val outX1: Float = 0.25f,
    val outY1: Float = 0.85f,
    val outX2: Float = 0.60f,
    val outY2: Float = 0.20f,
    val inX1: Float = 0.40f,
    val inY1: Float = 0.20f,
    val inX2: Float = 0.75f,
    val inY2: Float = 0.85f,
) {
    fun fadeOut(t: Float): Float =
        evalCubicBezierY(t.coerceIn(0f, 1f), 1f, outX1, outY1, outX2, outY2, 0f)

    fun fadeIn(t: Float): Float =
        evalCubicBezierY(t.coerceIn(0f, 1f), 0f, inX1, inY1, inX2, inY2, 1f)

    fun withOutgoing(x1: Float, y1: Float, x2: Float, y2: Float): CrossfadeCustomCurve = copy(
        outX1 = x1.coerceIn(0f, 1f),
        outY1 = y1.coerceIn(0f, 1f),
        outX2 = x2.coerceIn(0f, 1f),
        outY2 = y2.coerceIn(0f, 1f),
    )

    fun withIncoming(x1: Float, y1: Float, x2: Float, y2: Float): CrossfadeCustomCurve = copy(
        inX1 = x1.coerceIn(0f, 1f),
        inY1 = y1.coerceIn(0f, 1f),
        inX2 = x2.coerceIn(0f, 1f),
        inY2 = y2.coerceIn(0f, 1f),
    )

    fun withMirroredFromOutgoing(x1: Float, y1: Float, x2: Float, y2: Float): CrossfadeCustomCurve {
        val ox1 = x1.coerceIn(0f, 1f)
        val oy1 = y1.coerceIn(0f, 1f)
        val ox2 = x2.coerceIn(0f, 1f)
        val oy2 = y2.coerceIn(0f, 1f)
        return copy(
            outX1 = ox1, outY1 = oy1, outX2 = ox2, outY2 = oy2,
            inX1 = 1f - ox2, inY1 = oy2, inX2 = 1f - ox1, inY2 = oy1,
        )
    }

    fun withMirroredFromIncoming(x1: Float, y1: Float, x2: Float, y2: Float): CrossfadeCustomCurve {
        val ix1 = x1.coerceIn(0f, 1f)
        val iy1 = y1.coerceIn(0f, 1f)
        val ix2 = x2.coerceIn(0f, 1f)
        val iy2 = y2.coerceIn(0f, 1f)
        return copy(
            outX1 = 1f - ix2, outY1 = iy2, outX2 = 1f - ix1, outY2 = iy1,
            inX1 = ix1, inY1 = iy1, inX2 = ix2, inY2 = iy2,
        )
    }

    fun encode(): String = listOf(outX1, outY1, outX2, outY2, inX1, inY1, inX2, inY2)
        .joinToString(",") { String.format(java.util.Locale.US, "%.4f", it.coerceIn(0f, 1f)) }

    companion object {
        val DEFAULT = CrossfadeCustomCurve()

        fun fromPreset(curve: CrossfadeCurve): CrossfadeCustomCurve = when (curve) {
            CrossfadeCurve.EQUAL_POWER -> CrossfadeCustomCurve(
                outX1 = 0.36f, outY1 = 1.00f, outX2 = 0.64f, outY2 = 0.50f,
                inX1 = 0.36f, inY1 = 0.50f, inX2 = 0.64f, inY2 = 1.00f,
            )
            CrossfadeCurve.EASE_OUT_QUAD -> DEFAULT
            CrossfadeCurve.EASE_OUT_CUBIC -> CrossfadeCustomCurve(
                outX1 = 0.18f, outY1 = 0.70f, outX2 = 0.45f, outY2 = 0.12f,
                inX1 = 0.55f, inY1 = 0.12f, inX2 = 0.82f, inY2 = 0.70f,
            )
            CrossfadeCurve.SMOOTHSTEP -> CrossfadeCustomCurve(
                outX1 = 0.42f, outY1 = 1.00f, outX2 = 0.58f, outY2 = 0.00f,
                inX1 = 0.42f, inY1 = 0.00f, inX2 = 0.58f, inY2 = 1.00f,
            )
            CrossfadeCurve.CUSTOM -> DEFAULT
        }

        fun decode(raw: String?): CrossfadeCustomCurve {
            if (raw.isNullOrBlank()) return DEFAULT
            val parts = raw.split(",").mapNotNull { it.trim().toFloatOrNull() }
            if (parts.size != 8 || parts.any { !it.isFinite() }) return DEFAULT
            return CrossfadeCustomCurve(
                outX1 = parts[0].coerceIn(0f, 1f),
                outY1 = parts[1].coerceIn(0f, 1f),
                outX2 = parts[2].coerceIn(0f, 1f),
                outY2 = parts[3].coerceIn(0f, 1f),
                inX1 = parts[4].coerceIn(0f, 1f),
                inY1 = parts[5].coerceIn(0f, 1f),
                inX2 = parts[6].coerceIn(0f, 1f),
                inY2 = parts[7].coerceIn(0f, 1f),
            )
        }

        private fun cubic(p0: Float, p1: Float, p2: Float, p3: Float, u: Float): Float {
            val inv = 1f - u
            return inv * inv * inv * p0 +
                3f * inv * inv * u * p1 +
                3f * inv * u * u * p2 +
                u * u * u * p3
        }

        private fun evalCubicBezierY(
            targetX: Float,
            y0: Float,
            x1: Float,
            y1: Float,
            x2: Float,
            y2: Float,
            y3: Float,
        ): Float {
            if (targetX <= 0f) return y0.coerceIn(0f, 1f)
            if (targetX >= 1f) return y3.coerceIn(0f, 1f)
            val cx1 = x1.coerceIn(0f, 1f)
            val cx2 = x2.coerceIn(0f, 1f)
            var lo = 0f
            var hi = 1f
            repeat(18) {
                val mid = (lo + hi) * 0.5f
                if (cubic(0f, cx1, cx2, 1f, mid) < targetX) lo = mid else hi = mid
            }
            val u = (lo + hi) * 0.5f
            return cubic(y0, y1.coerceIn(0f, 1f), y2.coerceIn(0f, 1f), y3, u).coerceIn(0f, 1f)
        }
    }
}

/**
 * Shape of the volume ramp used while crossfading between two tracks.
 * [fadeOut] drives the outgoing (currently playing) track and [fadeIn] drives the
 * incoming (next) track, both as a function of normalized progress `t` in `[0, 1]`.
 */
enum class CrossfadeCurve {
    EQUAL_POWER,
    EASE_OUT_QUAD,
    EASE_OUT_CUBIC,
    SMOOTHSTEP,
    CUSTOM;

    private fun phaseFor(t: Float): Double {
        val u = t.coerceIn(0f, 1f)
        val warped = when (this) {
            EQUAL_POWER -> u
            EASE_OUT_QUAD -> 1f - (1f - u) * (1f - u)
            EASE_OUT_CUBIC -> {
                val inv = 1f - u
                1f - inv * inv * inv
            }
            SMOOTHSTEP -> u * u * (3f - 2f * u)
            CUSTOM -> u
        }
        return warped.toDouble() * (Math.PI / 2.0)
    }

    fun fadeOut(t: Float, customCurve: CrossfadeCustomCurve = CrossfadeCustomCurve.DEFAULT): Float =
        if (this == CUSTOM) customCurve.fadeOut(t)
        else cos(phaseFor(t)).toFloat().coerceIn(0f, 1f)

    fun fadeIn(t: Float, customCurve: CrossfadeCustomCurve = CrossfadeCustomCurve.DEFAULT): Float =
        if (this == CUSTOM) customCurve.fadeIn(t)
        else sin(phaseFor(t)).toFloat().coerceIn(0f, 1f)
}

val AutoLoadMoreKey = booleanPreferencesKey("autoLoadMore")
val SimilarContent = booleanPreferencesKey("similarContent")
val AutoSkipNextOnErrorKey = booleanPreferencesKey("autoSkipNextOnError")
val StopMusicOnTaskClearKey = booleanPreferencesKey("stopMusicOnTaskClear")

val MaxImageCacheSizeKey = intPreferencesKey("maxImageCacheSize")
val MaxSongCacheSizeKey = intPreferencesKey("maxSongCacheSize")
val MaxVideoCacheSizeKey = intPreferencesKey("maxVideoCacheSize")
val CacheOnlyOnWifiKey = booleanPreferencesKey("cacheOnlyOnWifi")

val DisableLoadMoreWhenRepeatAllKey = booleanPreferencesKey("disableLoadMoreWhenRepeatAll")
val ScrobbleDelayPercentKey = floatPreferencesKey("scrobbleDelayPercent")
val ScrobbleMinSongDurationKey = intPreferencesKey("scrobbleMinSongDuration")
val ScrobbleDelaySecondsKey = intPreferencesKey("scrobbleDelaySeconds")
val EnableLastFMScrobblingKey = booleanPreferencesKey("enableLastFMScrobbling")
val LastFMUseNowPlaying = booleanPreferencesKey("lastFMUseNowPlaying")
val LastFmApiKeyKey = stringPreferencesKey("lastFmApiKey")
val LastFmSecretKey = stringPreferencesKey("lastFmSecret")
val LastFmSessionKey = stringPreferencesKey("lastFmSessionKey")
val LastFmUsernameKey = stringPreferencesKey("lastFmUsername")
val LastFmEndpointKey = stringPreferencesKey("lastFmEndpoint")
val LastFmAvatarUrlKey = stringPreferencesKey("lastFmAvatarUrl")
val LastFmScrobbleCountKey = stringPreferencesKey("lastFmScrobbleCount")
val LastFMUseSendLikes = booleanPreferencesKey("lastFMUseSendLikes")
val EnableListenBrainzScrobblingKey = booleanPreferencesKey("enableListenBrainzScrobbling")
val ListenBrainzTokenKey = stringPreferencesKey("listenBrainzToken")
val ListenBrainzUsernameKey = stringPreferencesKey("listenBrainzUsername")
val ListenBrainzApiUrlKey = stringPreferencesKey("listenBrainzApiUrl")
val ListenBrainzUseNowPlayingKey = booleanPreferencesKey("listenBrainzUseNowPlaying")
val ListenBrainzUseSendLikesKey = booleanPreferencesKey("listenBrainzUseSendLikes")
val AudioOffload = booleanPreferencesKey("audioOffload")

val PlayerTextAlignmentKey = stringPreferencesKey("playerTextAlignment")
val PlayerTextAlignmentResetDoneKey = booleanPreferencesKey("playerTextAlignmentResetV1")

val SwipeToSongKey = booleanPreferencesKey("SwipeToSong")
val SwipeToRemoveSongKey = booleanPreferencesKey("SwipeToRemoveSong")

val SmallButtonsShapeKey = stringPreferencesKey("small_buttons_shape")
const val DefaultSmallButtonsShape = "Pill"

val PauseListenHistoryKey = booleanPreferencesKey("pauseListenHistory")
val PauseSearchHistoryKey = booleanPreferencesKey("pauseSearchHistory")
val DisableScreenshotKey = booleanPreferencesKey("disableScreenshot")
val LastSeenVersionCodeKey = intPreferencesKey("last_seen_version_code")
val NewsLastReadTimestampKey = longPreferencesKey("news_last_read_timestamp")

// App Update Preferences
val UpdateChannelKey = stringPreferencesKey("updateChannel")
val EnableUpdateBottomSheetKey = booleanPreferencesKey("enableUpdateBottomSheet")
val EnableUpdateNotificationsKey = booleanPreferencesKey("enableUpdateNotifications")
val LastNotifiedUpdateVersionKey = stringPreferencesKey("lastNotifiedUpdateVersion")
val DismissedUpdateVersionKey = stringPreferencesKey("dismissedUpdateVersion")

enum class UpdateChannel {
    STABLE,
    BETA,
    BOTH,
}

val DiscordTokenKey = stringPreferencesKey("discordToken")
val DiscordInfoDismissedKey = booleanPreferencesKey("discordInfoDismissed")
val DiscordUsernameKey = stringPreferencesKey("discordUsername")
val DiscordNameKey = stringPreferencesKey("discordName")
val EnableDiscordRPCKey = booleanPreferencesKey("discordRPCEnable")

val ChipSortTypeKey = stringPreferencesKey("chipSortType")
val SongSortTypeKey = stringPreferencesKey("songSortType")
val SongSortDescendingKey = booleanPreferencesKey("songSortDescending")
val PlaylistSongSortTypeKey = stringPreferencesKey("playlistSongSortType")
val PlaylistSongSortDescendingKey = booleanPreferencesKey("playlistSongSortDescending")
val AutoPlaylistSongSortTypeKey = stringPreferencesKey("autoPlaylistSongSortType")
val AutoPlaylistSongSortDescendingKey = booleanPreferencesKey("autoPlaylistSongSortDescending")
val ArtistSortTypeKey = stringPreferencesKey("artistSortType")
val ArtistSortDescendingKey = booleanPreferencesKey("artistSortDescending")
val AlbumSortTypeKey = stringPreferencesKey("albumSortType")
val AlbumSortDescendingKey = booleanPreferencesKey("albumSortDescending")
val PlaylistSortTypeKey = stringPreferencesKey("playlistSortType")
val PlaylistSortDescendingKey = booleanPreferencesKey("playlistSortDescending")
val PodcastSortTypeKey = stringPreferencesKey("podcastSortType")
val PodcastSortDescendingKey = booleanPreferencesKey("podcastSortDescending")
val ArtistSongSortTypeKey = stringPreferencesKey("artistSongSortType")
val ArtistSongSortDescendingKey = booleanPreferencesKey("artistSongSortDescending")
val MixSortTypeKey = stringPreferencesKey("mixSortType")
val MixSortDescendingKey = booleanPreferencesKey("albumSortDescending")
val CachedSongSortTypeKey = stringPreferencesKey("cachedSongSortType")
val CachedSongSortDescendingKey = booleanPreferencesKey("cachedSongSortDescending")

val SongFilterKey = stringPreferencesKey("songFilter")
val ArtistFilterKey = stringPreferencesKey("artistFilter")
val AlbumFilterKey = stringPreferencesKey("albumFilter")

val EnableArtistCanvasKey = booleanPreferencesKey("enableArtistCanvas")
val EnableAppleMusicCanvasKey = booleanPreferencesKey("enableAppleMusicCanvas")
val EnableAvidCanvasKey = booleanPreferencesKey("enableAvidCanvas")
val ArtistCanvasProviderOrderKey = stringPreferencesKey("artistCanvasProviderOrder")
val EnableAnimatedArtworkKey = booleanPreferencesKey("enableAnimatedArtwork")
val EnableAvidAnimatedArtworkKey = booleanPreferencesKey("enableAvidAnimatedArtwork")
val EnableAppleMusicMotionArtworkKey = booleanPreferencesKey("enableAppleMusicMotionArtwork")
val EnableTidalMotionArtworkKey = booleanPreferencesKey("enableTidalMotionArtwork")
val AnimatedArtworkProviderOrderKey = stringPreferencesKey("animatedArtworkProviderOrder")

val LyricsScrollKey = booleanPreferencesKey("lyricsScrollKey")

val DiscordUseDetailsKey = booleanPreferencesKey("discordUseDetails")

val AppleMusicLyricsBlurKey = booleanPreferencesKey("apple_music_lyrics_blur")

val ArtistViewTypeKey = stringPreferencesKey("artistViewType")
val AlbumViewTypeKey = stringPreferencesKey("albumViewType")
val PlaylistViewTypeKey = stringPreferencesKey("playlistViewType")
val PodcastViewTypeKey = stringPreferencesKey("podcastViewType")

val PlaylistEditLockKey = booleanPreferencesKey("playlistEditLock")
val QuickPicksKey = stringPreferencesKey("discover")
val PreferredLyricsProviderKey = stringPreferencesKey("lyricsProvider")
val LyricsProviderOrderKey = stringPreferencesKey("lyricsProviderOrder")
val PlaybackClientOrderKey = stringPreferencesKey("playbackClientOrder")
val QueueEditLockKey = booleanPreferencesKey("queueEditLock")

val LyricFontSizeKey = intPreferencesKey("lyricFontSize")
val fullScreenLyricsKey = booleanPreferencesKey("fullScreenLyrics")
val AnimateLyricsKey = booleanPreferencesKey("animate_lyrics")

val AiContentFilterEnabledKey = booleanPreferencesKey("aiContentFilterEnabled")
val AiContentFilterIncludeModerateKey = booleanPreferencesKey("aiContentFilterIncludeModerate")
val AiContentFilterLastUpdatedKey = longPreferencesKey("aiContentFilterLastUpdated")

val PlayPauseButtonShapeKey = stringPreferencesKey("playPauseButtonShape")
const val DefaultPlayPauseButtonShape = "Cookie9Sided"

val MiniPlayerThumbnailShapeKey = stringPreferencesKey("miniPlayerThumbnailShape")
const val DefaultMiniPlayerThumbnailShape = "Circle"

val SeekIncrementKey = intPreferencesKey("seekIncrement")

val MiniPlayerStyleKey = stringPreferencesKey("miniPlayerStyle")
enum class MiniPlayerStyle {
    DEFAULT, APPLE, MODERN, VINYL_DISC, DOCKED_BAR, COMPACT_CAPSULE
}

// Share Link Format settings
val ShareLinkFormatKey = stringPreferencesKey("shareLinkFormat")

enum class ShareLinkFormat {
    AVIDTUNE,
    YOUTUBE_MUSIC,
    ASK
}

// Audio Export Preferences
val ExportEmbedMetadataKey = booleanPreferencesKey("exportEmbedMetadata")
val ExportEmbedArtworkKey = booleanPreferencesKey("exportEmbedArtwork")
val ExportEmbedLyricsKey = booleanPreferencesKey("exportEmbedLyrics")
val ExportFilenameTemplateKey = stringPreferencesKey("exportFilenameTemplate")
val ExportFormatKey = stringPreferencesKey("exportFormat")
val ExportQualityKey = stringPreferencesKey("exportQuality")
val ExportCreateSubfolderKey = booleanPreferencesKey("exportCreateSubfolder")
val ExportTempoKey = floatPreferencesKey("exportTempo")
val ExportPitchKey = floatPreferencesKey("exportPitch")
val ExportTempoPitchMergedKey = booleanPreferencesKey("exportTempoPitchMerged")

// Multi-Device Ecosystem Preferences
val EnableCastSupportKey = booleanPreferencesKey("enableCastSupport")
val AutoResumeOnCarConnectKey = booleanPreferencesKey("autoResumeOnCarConnect")
val ShowWatchQuickActionsKey = booleanPreferencesKey("showWatchQuickActions")

enum class LibraryViewType {
    LIST,
    GRID,
    ;

    fun toggle() =
        when (this) {
            LIST -> GRID
            GRID -> LIST
        }
}

enum class SongFilter {
    LIBRARY,
    LIKED,
    DOWNLOADED
}

enum class ArtistFilter {
    LIBRARY,
    LIKED
}

enum class AlbumFilter {
    LIBRARY,
    LIKED
}

enum class SongSortType {
    CREATE_DATE,
    NAME,
    ARTIST,
    PLAY_TIME,
}

enum class PlaylistSongSortType {
    CUSTOM,
    CREATE_DATE,
    NAME,
    ARTIST,
    PLAY_TIME,
}

enum class AutoPlaylistSongSortType {
    CREATE_DATE,
    NAME,
    ARTIST,
    PLAY_TIME,
}

enum class CachedSongSortType {
    TIME_ENTERED,
    NAME,
    ARTIST,
    ALBUM,
}

enum class ArtistSortType {
    CREATE_DATE,
    NAME,
    SONG_COUNT,
    PLAY_TIME,
}

enum class ArtistSongSortType {
    CREATE_DATE,
    NAME,
    PLAY_TIME,
}

enum class AlbumSortType {
    CREATE_DATE,
    NAME,
    ARTIST,
    YEAR,
    SONG_COUNT,
    LENGTH,
    PLAY_TIME,
}

enum class PlaylistSortType {
    CREATE_DATE,
    NAME,
    SONG_COUNT,
    LAST_UPDATED,
}

enum class MixSortType {
    CREATE_DATE,
    NAME,
    LAST_UPDATED,
}

enum class GridItemSize {
    SMALL,
    BIG,
}

enum class MyTopFilter {
    ALL_TIME,
    DAY,
    WEEK,
    MONTH,
    YEAR,
    ;

    fun toTimeMillis(): Long =
        when (this) {
            DAY ->
                LocalDateTime
                    .now()
                    .minusDays(1)
                    .toInstant(ZoneOffset.UTC)
                    .toEpochMilli()

            WEEK ->
                LocalDateTime
                    .now()
                    .minusWeeks(1)
                    .toInstant(ZoneOffset.UTC)
                    .toEpochMilli()

            MONTH ->
                LocalDateTime
                    .now()
                    .minusMonths(1)
                    .toInstant(ZoneOffset.UTC)
                    .toEpochMilli()

            YEAR ->
                LocalDateTime
                    .now()
                    .minusMonths(12)
                    .toInstant(ZoneOffset.UTC)
                    .toEpochMilli()

            ALL_TIME -> 0
        }
}

enum class QuickPicks {
    QUICK_PICKS,
    LAST_LISTEN,
}

enum class PreferredLyricsProvider {
    LRCLIB,
    KUGOU,
}

enum class PlayerBackgroundStyle {
    DEFAULT,
    GRADIENT,
    BLUR,
    APPLE_MUSIC,
    IMMERSIVE_ARTWORK,
    LIVE_MESH,
}

enum class PlayerButtonsStyle {
    DEFAULT,
    PRIMARY,
    TERTIARY
}

val TopSize = stringPreferencesKey("topSize")
val HistoryDuration = floatPreferencesKey("historyDuration")

val PlayerBackgroundStyleKey = stringPreferencesKey("playerBackgroundStyle")
val ShowLyricsKey = booleanPreferencesKey("showLyrics")
val LyricsTextPositionKey = stringPreferencesKey("lyricsTextPosition")
val LyricsClickKey = booleanPreferencesKey("lyricsClick")
val ShowLyricsTranslatePromptKey = booleanPreferencesKey("showLyricsTranslatePrompt")
val TranslateLyricsKey = booleanPreferencesKey("translateLyrics")
val EnableLyricsRomanizationKey = booleanPreferencesKey("enableLyricsRomanization")
val LyricsRomanizeCyrillicByLineKey = booleanPreferencesKey("lyricsRomanizeCyrillicByLine")
val LyricsRomanizeLanguagesKey = stringPreferencesKey("lyricsRomanizeLanguages")
val EnableInstrumentalIndicatorKey = booleanPreferencesKey("enableInstrumentalIndicator")
val InstrumentalIndicatorDelaySecondsKey = intPreferencesKey("instrumentalIndicatorDelaySeconds")

val PlayerVolumeKey = floatPreferencesKey("playerVolume")
val RepeatModeKey = intPreferencesKey("repeatMode")
val PlayerButtonsStyleKey = stringPreferencesKey("player_buttons_style")

val SearchSourceKey = stringPreferencesKey("searchSource")
val SwipeThumbnailKey = booleanPreferencesKey("swipeThumbnail")

enum class SearchSource {
    LOCAL,
    ONLINE,
    ;

    fun toggle() =
        when (this) {
            LOCAL -> ONLINE
            ONLINE -> LOCAL
        }
}

val VisitorDataKey = stringPreferencesKey("visitorData")
val DataSyncIdKey = stringPreferencesKey("dataSyncId")
val InnerTubeCookieKey = stringPreferencesKey("innerTubeCookie")
val AccountNameKey = stringPreferencesKey("accountName")
val AccountEmailKey = stringPreferencesKey("accountEmail")
val AccountChannelHandleKey = stringPreferencesKey("accountChannelHandle")
val UseLoginForBrowse = booleanPreferencesKey("useLoginForBrowse")

val LanguageCodeToName =
    mapOf(
        "af" to "Afrikaans",
        "az" to "Azərbaycan",
        "id" to "Bahasa Indonesia",
        "ms" to "Bahasa Malaysia",
        "ca" to "Català",
        "cs" to "Čeština",
        "da" to "Dansk",
        "de" to "Deutsch",
        "et" to "Eesti",
        "en-GB" to "English (UK)",
        "en" to "English (US)",
        "es" to "Español (España)",
        "es-419" to "Español (Latinoamérica)",
        "eu" to "Euskara",
        "fil" to "Filipino",
        "fr" to "Français",
        "fr-CA" to "Français (Canada)",
        "gl" to "Galego",
        "hr" to "Hrvatski",
        "zu" to "IsiZulu",
        "is" to "Íslenska",
        "it" to "Italiano",
        "sw" to "Kiswahili",
        "lt" to "Lietuvių",
        "hu" to "Magyar",
        "nl" to "Nederlands",
        "no" to "Norsk",
        "or" to "Odia",
        "uz" to "O‘zbe",
        "pl" to "Polski",
        "pt-PT" to "Português",
        "pt" to "Português (Brasil)",
        "ro" to "Română",
        "sq" to "Shqip",
        "sk" to "Slovenčina",
        "sl" to "Slovenščina",
        "fi" to "Suomi",
        "sv" to "Svenska",
        "bo" to "Tibetan བོད་སྐད།",
        "vi" to "Tiếng Việt",
        "tr" to "Türkçe",
        "bg" to "Български",
        "ky" to "Кыргызча",
        "kk" to "Қазақ Тілі",
        "mk" to "Македонски",
        "mn" to "Монгол",
        "ru" to "Русский",
        "sr" to "Српски",
        "uk" to "Українська",
        "el" to "Ελληνικά",
        "hy" to "Հայերեն",
        "iw" to "עברית",
        "ur" to "اردو",
        "ar" to "العربية",
        "fa" to "فارسی",
        "ne" to "नेपाली",
        "mr" to "मराठी",
        "hi" to "हिन्दी",
        "bn" to "বাংলা",
        "pa" to "ਪੰਜਾਬੀ",
        "gu" to "ગુજરાતી",
        "ta" to "தமிழ்",
        "te" to "తెలుగు",
        "kn" to "ಕನ್ನಡ",
        "ml" to "മലയാളം",
        "si" to "සිංහල",
        "th" to "ภาษาไทย",
        "lo" to "ລາວ",
        "my" to "ဗမာ",
        "ka" to "ქართული",
        "am" to "አማርኛ",
        "km" to "ខ្មែរ",
        "zh-CN" to "中文 (简体)",
        "zh-TW" to "中文 (繁體)",
        "zh-HK" to "中文 (香港)",
        "ja" to "日本語",
        "ko" to "한국어",
    )

val CountryCodeToName =
    mapOf(
        "DZ" to "Algeria",
        "AR" to "Argentina",
        "AU" to "Australia",
        "AT" to "Austria",
        "AZ" to "Azerbaijan",
        "BH" to "Bahrain",
        "BD" to "Bangladesh",
        "BY" to "Belarus",
        "BE" to "Belgium",
        "BO" to "Bolivia",
        "BA" to "Bosnia and Herzegovina",
        "BR" to "Brazil",
        "BG" to "Bulgaria",
        "KH" to "Cambodia",
        "CA" to "Canada",
        "CL" to "Chile",
        "HK" to "Hong Kong",
        "CO" to "Colombia",
        "CR" to "Costa Rica",
        "HR" to "Croatia",
        "CY" to "Cyprus",
        "CZ" to "Czech Republic",
        "DK" to "Denmark",
        "DO" to "Dominican Republic",
        "EC" to "Ecuador",
        "EG" to "Egypt",
        "SV" to "El Salvador",
        "EE" to "Estonia",
        "FI" to "Finland",
        "FR" to "France",
        "GE" to "Georgia",
        "DE" to "Germany",
        "GH" to "Ghana",
        "GR" to "Greece",
        "GT" to "Guatemala",
        "HN" to "Honduras",
        "HU" to "Hungary",
        "IS" to "Iceland",
        "IN" to "India",
        "ID" to "Indonesia",
        "IQ" to "Iraq",
        "IE" to "Ireland",
        "IL" to "Israel",
        "IT" to "Italy",
        "JM" to "Jamaica",
        "JP" to "Japan",
        "JO" to "Jordan",
        "KZ" to "Kazakhstan",
        "KE" to "Kenya",
        "KR" to "South Korea",
        "KW" to "Kuwait",
        "LA" to "Lao",
        "LV" to "Latvia",
        "LB" to "Lebanon",
        "LY" to "Libya",
        "LI" to "Liechtenstein",
        "LT" to "Lithuania",
        "LU" to "Luxembourg",
        "MK" to "Macedonia",
        "MY" to "Malaysia",
        "MT" to "Malta",
        "MX" to "Mexico",
        "ME" to "Montenegro",
        "MA" to "Morocco",
        "NP" to "Nepal",
        "NL" to "Netherlands",
        "NZ" to "New Zealand",
        "NI" to "Nicaragua",
        "NG" to "Nigeria",
        "NO" to "Norway",
        "OM" to "Oman",
        "PK" to "Pakistan",
        "PA" to "Panama",
        "PG" to "Papua New Guinea",
        "PY" to "Paraguay",
        "PE" to "Peru",
        "PH" to "Philippines",
        "PL" to "Poland",
        "PT" to "Portugal",
        "PR" to "Puerto Rico",
        "QA" to "Qatar",
        "RO" to "Romania",
        "RU" to "Russian Federation",
        "SA" to "Saudi Arabia",
        "SN" to "Senegal",
        "RS" to "Serbia",
        "SG" to "Singapore",
        "SK" to "Slovakia",
        "SI" to "Slovenia",
        "ZA" to "South Africa",
        "ES" to "Spain",
        "LK" to "Sri Lanka",
        "SE" to "Sweden",
        "CH" to "Switzerland",
        "TW" to "Taiwan",
        "TZ" to "Tanzania",
        "TH" to "Thailand",
        "TN" to "Tunisia",
        "TR" to "Turkey",
        "UG" to "Uganda",
        "UA" to "Ukraine",
        "AE" to "United Arab Emirates",
        "GB" to "United Kingdom",
        "US" to "United States",
        "UY" to "Uruguay",
        "VE" to "Venezuela (Bolivarian Republic)",
        "VN" to "Vietnam",
        "YE" to "Yemen",
        "ZW" to "Zimbabwe",
    )