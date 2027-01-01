package com.cgens67.innertube.models.response

import com.cgens67.innertube.models.ResponseContext
import com.cgens67.innertube.models.Thumbnails
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PlayerResponse(
    val responseContext: ResponseContext,
    val playabilityStatus: PlayabilityStatus,
    val playerConfig: PlayerConfig? = null,
    val streamingData: StreamingData? = null,
    val videoDetails: VideoDetails? = null,
    @SerialName("playbackTracking")
    val playbackTracking: PlaybackTracking? = null,
    val microformat: Microformat? = null,
) {
    val isLiveMetadata: Boolean
        get() {
            val details = videoDetails ?: return false
            if (details.isLive == true) return true
            val durationSec = details.lengthSeconds.toLongOrNull() ?: 0L
            return details.isLiveContent == true && durationSec <= 0L
        }

    val isActiveLiveStream: Boolean
        get() {
            val details = videoDetails
            if (details?.isLive == true) return true
            if (microformat?.playerMicroformatRenderer?.liveBroadcastDetails?.isLiveNow == true) return true
            if (details?.isLiveContent == true) {
                val durationSec = details.lengthSeconds.toLongOrNull() ?: 0L
                val hasHls = !streamingData?.hlsManifestUrl.isNullOrBlank()
                if (durationSec <= 0L && (hasHls || streamingData?.adaptiveFormats.isNullOrEmpty())) {
                    return true
                }
            }
            return false
        }

    val isUpcomingOrPremiere: Boolean
        get() {
            val status = playabilityStatus.status
            val reason = playabilityStatus.reason.orEmpty()
            if (status.equals("LIVE_STREAM_OFFLINE", ignoreCase = true)) return true
            if (reason.contains("premiere", ignoreCase = true)) return true
            val details = videoDetails
            val durationSec = details?.lengthSeconds?.toLongOrNull() ?: 0L
            return details?.isLiveContent == true && isActiveLiveStream && durationSec > 0L
        }

    @Serializable
    data class Microformat(
        val playerMicroformatRenderer: PlayerMicroformatRenderer? = null,
    ) {
        @Serializable
        data class PlayerMicroformatRenderer(
            val liveBroadcastDetails: LiveBroadcastDetails? = null,
        ) {
            @Serializable
            data class LiveBroadcastDetails(
                val isLiveNow: Boolean? = null,
                val startTimestamp: String? = null,
                val endTimestamp: String? = null,
            )
        }
    }

    @Serializable
    data class PlayabilityStatus(
        val status: String,
        val reason: String? = null,
    )

    @Serializable
    data class PlayerConfig(
        val audioConfig: AudioConfig,
    ) {
        @Serializable
        data class AudioConfig(
            val loudnessDb: Double? = null,
            val perceptualLoudnessDb: Double? = null,
        )
    }

    @Serializable
    data class StreamingData(
        val formats: List<Format>? = null,
        val adaptiveFormats: List<Format> = emptyList(),
        val expiresInSeconds: Int = 0,
        val hlsManifestUrl: String? = null,
        val dashManifestUrl: String? = null,
        val serverAbrStreamingUrl: String? = null,
    ) {
        @Serializable
        data class Format(
            val itag: Int,
            val url: String? = null,
            val mimeType: String,
            val bitrate: Int = 0,
            val width: Int? = null,
            val height: Int? = null,
            val contentLength: Long? = null,
            val quality: String = "",
            val fps: Int? = null,
            val qualityLabel: String? = null,
            val averageBitrate: Int? = null,
            val audioQuality: String? = null,
            val approxDurationMs: String? = null,
            val audioSampleRate: Int? = null,
            val audioChannels: Int? = null,
            val loudnessDb: Double? = null,
            val lastModified: Long? = null,
            val signatureCipher: String? = null,
            val cipher: String? = null,
            val audioTrack: AudioTrack? = null,
        ) {
            val isAudio: Boolean
                get() = width == null
            val isOriginal: Boolean
                get() = audioTrack?.isAutoDubbed == null

            @Serializable
            data class AudioTrack(
                val displayName: String? = null,
                val id: String? = null,
                val isAutoDubbed: Boolean? = null,
            )
        }
    }

    @Serializable
    data class VideoDetails(
        val videoId: String,
        val title: String? = null,
        val author: String? = null,
        val channelId: String = "",
        val lengthSeconds: String = "0",
        val musicVideoType: String? = null,
        val viewCount: String? = null,
        val thumbnail: Thumbnails = Thumbnails(emptyList()),
        val isLive: Boolean? = null,
        val isLiveContent: Boolean? = null,
        val isLiveDvrEnabled: Boolean? = null,
        val isLowLatencyLiveStream: Boolean? = null,
    )

    @Serializable
    data class PlaybackTracking(
        @SerialName("videostatsPlaybackUrl")
        val videostatsPlaybackUrl: VideostatsPlaybackUrl? = null,
        @SerialName("videostatsWatchtimeUrl")
        val videostatsWatchtimeUrl: VideostatsWatchtimeUrl? = null,
        @SerialName("atrUrl")
        val atrUrl: AtrUrl? = null,
    ) {
        @Serializable
        data class VideostatsPlaybackUrl(
            @SerialName("baseUrl")
            val baseUrl: String? = null,
        )
        @Serializable
        data class VideostatsWatchtimeUrl(
            @SerialName("baseUrl")
            val baseUrl: String? = null,
        )
        @Serializable
        data class AtrUrl(
            @SerialName("baseUrl")
            val baseUrl: String? = null,
        )
    }
}