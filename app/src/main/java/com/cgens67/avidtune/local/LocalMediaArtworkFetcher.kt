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
import android.provider.OpenableColumns
import android.util.Size
import androidx.core.graphics.drawable.toDrawable
import androidx.core.net.toUri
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
        private val AUDIO_EXTENSIONS = setOf(
            "mp3", "m4a", "aac", "flac", "ogg", "opus", "wav", "wma", "alac", "aiff", "amr",
        )

        fun shouldHandleUri(context: Context, uri: Uri): Boolean {
            val scheme = uri.scheme?.lowercase() ?: return false
            if (scheme != "content" && scheme != "file") return false

            val cleanUri = stripArtworkVersion(uri)
            if (isMediaStoreAlbumArtUri(cleanUri)) return true

            val mime = runCatching { context.contentResolver.getType(cleanUri) }.getOrNull().orEmpty()
            if (mime.startsWith("image/", ignoreCase = true) || mime.startsWith("video/", ignoreCase = true)) {
                return false
            }
            if (mime.startsWith("audio/", ignoreCase = true) || mime.equals("application/ogg", ignoreCase = true)) {
                return true
            }

            if (hasArtworkVersionTag(uri)) return true

            if (cleanUri.authority == "media") {
                val path = cleanUri.path.orEmpty()
                if (path.contains("/audio/")) {
                    return true
                }
            }

            val ext = cleanUri.lastPathSegment
                ?.substringAfterLast('.', "")
                ?.lowercase()
                .orEmpty()
            if (ext in AUDIO_EXTENSIONS) return true

            // Handle opaque SAF/Downloads document URIs whose MIME is application/octet-stream or null.
            if (scheme == "content") {
                val displayExt = runCatching {
                    context.contentResolver.query(
                        cleanUri,
                        arrayOf(OpenableColumns.DISPLAY_NAME),
                        null,
                        null,
                        null,
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            cursor.getString(0)?.substringAfterLast('.', "")?.lowercase()
                        } else null
                    }
                }.getOrNull().orEmpty()
                if (displayExt in AUDIO_EXTENSIONS) return true
            }

            return false
        }

        private fun isMediaStoreAlbumArtUri(uri: Uri): Boolean =
            uri.scheme == "content" &&
                uri.authority == "media" &&
                uri.path?.contains("/audio/albumart") == true

        fun decodeLocalBitmap(context: Context, uri: Uri): Bitmap? {
            if (isArtworkRemovedUri(uri)) {
                return null
            }
            val cleanUri = stripArtworkVersion(uri)
            if (isMediaStoreAlbumArtUri(cleanUri)) {
                val albumId = cleanUri.lastPathSegment?.toLongOrNull()
                if (albumId != null && albumId > 0L) {
                    findTrackUrisForAlbum(context, albumId).forEach { trackUri ->
                        extractEmbeddedPictureBitmap(context, trackUri)?.let { return it }
                    }
                }
                runCatching {
                    context.contentResolver.openInputStream(cleanUri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }.getOrNull()?.let { return it }
                return null
            }

            return extractFromAudioUri(context, cleanUri)
        }

        private fun findTrackUrisForAlbum(context: Context, albumId: Long): List<Uri> {
            return runCatching {
                val result = mutableListOf<Uri>()
                context.contentResolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    arrayOf(MediaStore.Audio.Media._ID),
                    "${MediaStore.Audio.Media.ALBUM_ID} = ?",
                    arrayOf(albumId.toString()),
                    null,
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    while (cursor.moveToNext() && result.size < 16) {
                        val id = cursor.getLong(idCol)
                        result += ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    }
                }
                result
            }.getOrDefault(emptyList())
        }

        private fun extractEmbeddedPictureBitmap(
            context: Context,
            uri: Uri,
        ): Bitmap? {
            val retriever = MediaMetadataRetriever()
            try {
                val ready = setDataSourceCompat(retriever, context, uri)
                if (ready) {
                    retriever.embeddedPicture?.let { artBytes ->
                        decodeSampledBitmap(artBytes, 1024, 1024)?.let { return it }
                    }
                }
            } catch (_: Exception) {
            } finally {
                runCatching { retriever.release() }
            }
            return null
        }

        private fun setDataSourceCompat(
            retriever: MediaMetadataRetriever,
            context: Context,
            uri: Uri,
        ): Boolean {
            if (uri.scheme.equals("file", ignoreCase = true) && !uri.path.isNullOrBlank()) {
                if (runCatching { retriever.setDataSource(uri.path) }.isSuccess) {
                    return true
                }
            }
            if (runCatching { retriever.setDataSource(context, uri) }.isSuccess) {
                return true
            }
            return runCatching {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    if (afd.declaredLength >= 0L) {
                        retriever.setDataSource(afd.fileDescriptor, afd.startOffset, afd.declaredLength)
                    } else {
                        retriever.setDataSource(afd.fileDescriptor)
                    }
                    true
                } ?: false
            }.getOrDefault(false)
        }

        private fun extractFromAudioUri(
            context: Context,
            uri: Uri,
        ): Bitmap? {
            extractEmbeddedPictureBitmap(context, uri)?.let { return it }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runCatching {
                    context.contentResolver.loadThumbnail(uri, Size(1024, 1024), null)
                }.getOrNull()?.let { return it }
            }

            if (runCatching { DocumentsContract.isDocumentUri(context, uri) }.getOrDefault(false)) {
                runCatching {
                    DocumentsContract.getDocumentThumbnail(
                        context.contentResolver,
                        uri,
                        Point(1024, 1024),
                        null,
                    )
                }.getOrNull()?.let { return it }
            }

            if (uri.authority == "media" && uri.path?.contains("/audio/") == true) {
                val albumId = runCatching {
                    context.contentResolver.query(
                        uri,
                        arrayOf(MediaStore.Audio.Media.ALBUM_ID),
                        null,
                        null,
                        null,
                    )?.use { c ->
                        if (c.moveToFirst()) c.getLong(0) else -1L
                    }
                }.getOrNull() ?: -1L
                if (albumId > 0L) {
                    val albumArtUri = "content://media/external/audio/albumart/$albumId".toUri()
                    runCatching {
                        context.contentResolver.openInputStream(albumArtUri)?.use { stream ->
                            BitmapFactory.decodeStream(stream)
                        }
                    }.getOrNull()?.let { return it }
                }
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
