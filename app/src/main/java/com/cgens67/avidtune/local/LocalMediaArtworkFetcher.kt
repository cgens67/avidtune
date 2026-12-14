package com.cgens67.avidtune.local

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Point
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.util.Size
import androidx.core.graphics.drawable.toDrawable
import coil.ImageLoader
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.request.Options
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LocalMediaArtworkFetcher(
    private val context: Context,
    private val uri: Uri,
) : Fetcher {

    override suspend fun fetch(): FetchResult? = withContext(Dispatchers.IO) {
        val bitmap = decodeLocalBitmap(context, uri) ?: return@withContext null
        DrawableResult(
            drawable = bitmap.toDrawable(context.resources),
            isSampled = true,
            dataSource = DataSource.DISK,
        )
    }

    class Factory(private val context: Context) : Fetcher.Factory<Uri> {
        override fun create(
            data: Uri,
            options: Options,
            imageLoader: ImageLoader,
        ): Fetcher? {
            return if (shouldHandleUri(context, data)) {
                LocalMediaArtworkFetcher(context.applicationContext, data)
            } else {
                null
            }
        }
    }

    companion object {
        private val AUDIO_OR_VIDEO_EXTENSIONS = setOf(
            "mp3", "m4a", "aac", "flac", "ogg", "opus", "wav", "wma", "alac", "aiff", "amr",
            "mp4", "mkv", "webm", "mov", "avi", "m4v", "3gp", "ts",
        )

        fun shouldHandleUri(context: Context, uri: Uri): Boolean {
            val scheme = uri.scheme?.lowercase() ?: return false
            if (scheme != "content" && scheme != "file") return false

            if (isMediaStoreAlbumArtUri(uri)) return true

            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty()
            if (mime.startsWith("audio/", ignoreCase = true) || mime.startsWith("video/", ignoreCase = true)) {
                return true
            }

            if (uri.authority == "media") {
                val path = uri.path.orEmpty()
                if (path.contains("/audio/") || path.contains("/video/")) {
                    return true
                }
            }

            val ext = uri.lastPathSegment
                ?.substringAfterLast('.', "")
                ?.lowercase()
                .orEmpty()
            return ext in AUDIO_OR_VIDEO_EXTENSIONS
        }

        private fun isMediaStoreAlbumArtUri(uri: Uri): Boolean =
            uri.scheme == "content" &&
                uri.authority == "media" &&
                uri.path?.contains("/audio/albumart") == true

        fun decodeLocalBitmap(context: Context, uri: Uri): Bitmap? {
            if (isMediaStoreAlbumArtUri(uri)) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }.getOrNull()?.let { return it }

                val albumId = uri.lastPathSegment?.toLongOrNull()
                if (albumId != null && albumId > 0L) {
                    findTrackUriForAlbum(context, albumId)?.let { trackUri ->
                        extractFromMediaUri(context, trackUri, isVideoHint = false)?.let { return it }
                    }
                }
                return null
            }

            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty()
            val ext = uri.lastPathSegment?.substringAfterLast('.', "")?.lowercase().orEmpty()
            val isVideoHint = mime.startsWith("video/", ignoreCase = true) ||
                uri.path.orEmpty().contains("/video/") ||
                ext in setOf("mp4", "mkv", "webm", "mov", "avi", "m4v", "3gp", "ts")

            return extractFromMediaUri(context, uri, isVideoHint)
        }

        private fun findTrackUriForAlbum(context: Context, albumId: Long): Uri? {
            return runCatching {
                context.contentResolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    arrayOf(MediaStore.Audio.Media._ID),
                    "${MediaStore.Audio.Media.ALBUM_ID} = ?",
                    arrayOf(albumId.toString()),
                    null,
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID))
                        ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    } else {
                        null
                    }
                }
            }.getOrNull()
        }

        private fun extractFromMediaUri(
            context: Context,
            uri: Uri,
            isVideoHint: Boolean,
        ): Bitmap? {
            val retriever = MediaMetadataRetriever()
            try {
                if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                    retriever.setDataSource(uri.path)
                } else {
                    retriever.setDataSource(context, uri)
                }

                retriever.embeddedPicture?.let { artBytes ->
                    decodeSampledBitmap(artBytes, 512, 512)?.let { return it }
                }

                val hasVideo = isVideoHint ||
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes"
                if (hasVideo) {
                    (retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: retriever.getFrameAtTime(0L))
                        ?.let { return it }
                }
            } catch (_: Exception) {
            } finally {
                runCatching { retriever.release() }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runCatching {
                    context.contentResolver.loadThumbnail(uri, Size(512, 512), null)
                }.getOrNull()?.let { return it }
            }

            if (runCatching { DocumentsContract.isDocumentUri(context, uri) }.getOrDefault(false)) {
                runCatching {
                    DocumentsContract.getDocumentThumbnail(
                        context.contentResolver,
                        uri,
                        Point(512, 512),
                        null,
                    )
                }.getOrNull()?.let { return it }
            }

            return null
        }

        private fun decodeSampledBitmap(bytes: ByteArray, reqWidth: Int, reqHeight: Int): Bitmap? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var inSampleSize = 1
            if (bounds.outHeight > reqHeight || bounds.outWidth > reqWidth) {
                val halfHeight = bounds.outHeight / 2
                val halfWidth = bounds.outWidth / 2
                while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                    inSampleSize *= 2
                }
            }
            val opts = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        }
    }
}
