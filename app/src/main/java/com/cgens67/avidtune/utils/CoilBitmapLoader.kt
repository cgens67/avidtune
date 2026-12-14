package com.cgens67.avidtune.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.graphics.drawable.toBitmap
import androidx.media3.common.util.BitmapLoader
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ErrorResult
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.cgens67.avidtune.ui.utils.resize
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.guava.future
import java.util.concurrent.ExecutionException

class CoilBitmapLoader(
    private val context: Context,
    private val scope: CoroutineScope,
) : BitmapLoader {
    override fun supportsMimeType(mimeType: String): Boolean = mimeType.startsWith("image/")

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> =
        scope.future(Dispatchers.IO) {
            BitmapFactory.decodeByteArray(data, 0, data.size)
                ?: error("Could not decode image data")
        }

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> =
        scope.future(Dispatchers.IO) {
            val loader = context.imageLoader
            val primaryResult = loader.execute(
                ImageRequest.Builder(context)
                    .data(uri)
                    .allowHardware(false)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .build(),
            )
            if (primaryResult is SuccessResult) {
                return@future try {
                    primaryResult.drawable.toBitmap()
                } catch (e: Exception) {
                    throw ExecutionException(e)
                }
            }

            val scheme = uri.scheme?.lowercase()
            if (scheme == "content" || scheme == "file") {
                val localBitmap = com.cgens67.avidtune.local.LocalMediaArtworkFetcher.decodeLocalBitmap(context, uri)
                if (localBitmap != null) {
                    return@future localBitmap
                }
            }

            // When offline or after a transient fetch failure on cached tracks,
            // probe Coil's cache for UI-resized artwork variants or ytimg presets.
            val fallbackCandidates = buildCachedArtCandidates(uri.toString())
            for (candidate in fallbackCandidates) {
                val cachedResult = loader.execute(
                    ImageRequest.Builder(context)
                        .data(candidate)
                        .allowHardware(false)
                        .memoryCachePolicy(CachePolicy.READ_ONLY)
                        .diskCachePolicy(CachePolicy.READ_ONLY)
                        .networkCachePolicy(CachePolicy.DISABLED)
                        .build(),
                )
                if (cachedResult is SuccessResult) {
                    return@future try {
                        cachedResult.drawable.toBitmap()
                    } catch (e: Exception) {
                        throw ExecutionException(e)
                    }
                }
            }

            val failure = (primaryResult as? ErrorResult)?.throwable
                ?: IllegalStateException("Failed to load artwork bitmap for $uri")
            throw ExecutionException(failure)
        }

    private fun buildCachedArtCandidates(rawUrl: String): List<String> {
        val candidates = LinkedHashSet<String>()
        listOf(1080, 1200, 800, 720, 600, 544, 512, 500, 400, 300, 226, 200, 120).forEach { size ->
            val resized = rawUrl.resize(size, size)
            if (resized != rawUrl) candidates.add(resized)
        }
        val ytimgMatch = Regex("""^(https?://i\d*\.ytimg\.com/vi/[^/]+/)([^/?]+)(\?.*)?$""").find(rawUrl)
        if (ytimgMatch != null) {
            val prefix = ytimgMatch.groupValues[1]
            val query = ytimgMatch.groupValues[3]
            listOf("maxresdefault.jpg", "sddefault.jpg", "hqdefault.jpg", "mqdefault.jpg").forEach { preset ->
                val url = "$prefix$preset$query"
                if (url != rawUrl) candidates.add(url)
            }
        }
        return candidates.toList()
    }
}

