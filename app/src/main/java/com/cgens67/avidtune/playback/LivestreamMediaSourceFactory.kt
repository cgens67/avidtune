package com.cgens67.avidtune.playback

import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.exoplayer.drm.DrmSessionManagerProvider
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.CompositeMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaPeriod
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.upstream.Allocator
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import com.cgens67.avidtune.utils.YTPlayerUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.IOException

@UnstableApi
internal sealed interface ResolvedStreamKind {
    data object Progressive : ResolvedStreamKind
    data class HlsLive(val manifestUrl: String) : ResolvedStreamKind
}

@UnstableApi
internal class LivestreamMediaSourceFactory(
    private val progressiveFactory: DefaultMediaSourceFactory,
    private val hlsUpstreamFactory: DataSource.Factory,
    private val resolveStreamKind: suspend (mediaId: String) -> ResolvedStreamKind,
    private val resolveStreamKindFast: ((mediaId: String) -> ResolvedStreamKind?)? = null,
) : MediaSource.Factory {

    private val hlsFactory: HlsMediaSource.Factory = HlsMediaSource.Factory(hlsUpstreamFactory)
        .setAllowChunklessPreparation(true)

    override fun setDrmSessionManagerProvider(
        drmSessionManagerProvider: DrmSessionManagerProvider,
    ): MediaSource.Factory {
        progressiveFactory.setDrmSessionManagerProvider(drmSessionManagerProvider)
        hlsFactory.setDrmSessionManagerProvider(drmSessionManagerProvider)
        return this
    }

    override fun setLoadErrorHandlingPolicy(
        loadErrorHandlingPolicy: LoadErrorHandlingPolicy,
    ): MediaSource.Factory {
        progressiveFactory.setLoadErrorHandlingPolicy(loadErrorHandlingPolicy)
        hlsFactory.setLoadErrorHandlingPolicy(loadErrorHandlingPolicy)
        return this
    }

    override fun getSupportedTypes(): IntArray =
        intArrayOf(C.CONTENT_TYPE_HLS, C.CONTENT_TYPE_OTHER)

    override fun createMediaSource(mediaItem: MediaItem): MediaSource {
        val localUri = mediaItem.localConfiguration?.uri?.toString()
        val mimeType = mediaItem.localConfiguration?.mimeType
        if (mimeType == MimeTypes.APPLICATION_M3U8 || YTPlayerUtils.isHlsUrl(localUri)) {
            val hlsItem = mediaItem.buildUpon()
                .setMimeType(MimeTypes.APPLICATION_M3U8)
                .setCustomCacheKey(null)
                .build()
            return hlsFactory.createMediaSource(hlsItem)
        }
        return DeferredLivestreamMediaSource(
            initialMediaItem = mediaItem,
            progressiveFactory = progressiveFactory,
            hlsFactory = hlsFactory,
            resolveStreamKind = resolveStreamKind,
            resolveStreamKindFast = resolveStreamKindFast,
        )
    }

    private class DeferredLivestreamMediaSource(
        initialMediaItem: MediaItem,
        private val progressiveFactory: DefaultMediaSourceFactory,
        private val hlsFactory: HlsMediaSource.Factory,
        private val resolveStreamKind: suspend (mediaId: String) -> ResolvedStreamKind,
        private val resolveStreamKindFast: ((mediaId: String) -> ResolvedStreamKind?)?,
    ) : CompositeMediaSource<Int>() {

        private val resolverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private var resolveJob: Job? = null
        private var playbackHandler: Handler? = null
        private var prepareGeneration = 0L

        @Volatile
        private var currentMediaItem: MediaItem = initialMediaItem

        @Volatile
        private var isReleased = false

        @Volatile
        private var childSource: MediaSource? = null

        @Volatile
        private var pendingError: IOException? = null

        override fun getMediaItem(): MediaItem = currentMediaItem

        override fun canUpdateMediaItem(mediaItem: MediaItem): Boolean =
            mediaItem.mediaId == currentMediaItem.mediaId &&
                mediaItem.localConfiguration?.uri == currentMediaItem.localConfiguration?.uri &&
                (childSource?.canUpdateMediaItem(mediaItem) ?: true)

        override fun updateMediaItem(mediaItem: MediaItem) {
            currentMediaItem = mediaItem
            childSource?.updateMediaItem(mediaItem)
        }

        private fun buildChildSource(kind: ResolvedStreamKind): MediaSource =
            when (kind) {
                is ResolvedStreamKind.HlsLive -> {
                    val hlsItem = currentMediaItem.buildUpon()
                        .setUri(Uri.parse(kind.manifestUrl))
                        .setMimeType(MimeTypes.APPLICATION_M3U8)
                        .setCustomCacheKey(null)
                        .build()
                    hlsFactory.createMediaSource(hlsItem)
                }
                ResolvedStreamKind.Progressive -> {
                    progressiveFactory.createMediaSource(currentMediaItem)
                }
            }

        override fun prepareSourceInternal(mediaTransferListener: TransferListener?) {
            super.prepareSourceInternal(mediaTransferListener)
            isReleased = false
            pendingError = null
            resolveJob?.cancel()
            playbackHandler?.removeCallbacksAndMessages(null)
            val generation = ++prepareGeneration
            val handler = Handler(Looper.myLooper() ?: Looper.getMainLooper())
            playbackHandler = handler

            val item = currentMediaItem
            val mediaId = item.mediaId
            if (mediaId.isBlank()) {
                attachChild(progressiveFactory.createMediaSource(item))
                return
            }

            // Fast synchronous path for local, downloaded, cached, or pre-warmed tracks.
            val fastKind = runCatching { resolveStreamKindFast?.invoke(mediaId) }.getOrNull()
            if (fastKind != null) {
                attachChild(buildChildSource(fastKind))
                return
            }

            resolveJob = resolverScope.launch {
                val result = try {
                    Result.success(resolveStreamKind(mediaId))
                } catch (ce: CancellationException) {
                    return@launch
                } catch (t: Throwable) {
                    Result.failure(t)
                }
                handler.post {
                    if (isReleased || generation != prepareGeneration) return@post
                    result.onSuccess { kind ->
                        attachChild(buildChildSource(kind))
                    }.onFailure { throwable ->
                        if (throwable is CancellationException) return@post
                        Timber.tag("LivestreamMediaSource").e(
                            throwable,
                            "Failed to resolve media source for mediaId=%s",
                            mediaId,
                        )
                        pendingError = (throwable as? IOException)
                            ?: IOException(throwable.message ?: "Failed to resolve media source", throwable)
                    }
                }
            }
        }

        private fun attachChild(source: MediaSource) {
            if (isReleased || childSource != null) return
            childSource = source
            prepareChildSource(0, source)
        }

        override fun maybeThrowSourceInfoRefreshError() {
            pendingError?.let { throw it }
            super.maybeThrowSourceInfoRefreshError()
        }

        override fun createPeriod(
            id: MediaSource.MediaPeriodId,
            allocator: Allocator,
            startPositionUs: Long,
        ): MediaPeriod {
            val child = childSource
                ?: throw IllegalStateException("Child MediaSource is not prepared yet for ${currentMediaItem.mediaId}")
            return child.createPeriod(id, allocator, startPositionUs)
        }

        override fun releasePeriod(mediaPeriod: MediaPeriod) {
            childSource?.releasePeriod(mediaPeriod)
        }

        override fun onChildSourceInfoRefreshed(
            childSourceId: Int,
            mediaSource: MediaSource,
            newTimeline: Timeline,
        ) {
            refreshSourceInfo(newTimeline)
        }

        override fun releaseSourceInternal() {
            isReleased = true
            prepareGeneration++
            resolveJob?.cancel()
            resolveJob = null
            playbackHandler?.removeCallbacksAndMessages(null)
            playbackHandler = null
            childSource = null
            super.releaseSourceInternal()
        }
    }
}
