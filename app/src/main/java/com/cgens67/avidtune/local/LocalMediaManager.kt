package com.cgens67.avidtune.local

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.net.toUri
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata.MEDIA_TYPE_MUSIC
import com.cgens67.avidtune.models.MediaMetadata
import com.cgens67.avidtune.utils.dataStore
import com.cgens67.avidtune.utils.get
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber

@Serializable
data class LocalMediaItem(
    val uriString: String,
    val title: String,
    val artist: String = "",
    val album: String = "",
    val durationSec: Int = -1,
    val isVideo: Boolean = false,
    val mimeType: String = "",
    val sizeBytes: Long = 0L,
    val addedAtMs: Long = 0L,
) {
    val uri: Uri get() = uriString.toUri()
    val playbackMediaId: String get() = "local:$uriString"
}

object LocalMediaManager {
    private val LocalMediaItemsKey = stringPreferencesKey("localMediaItemsJson")
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun loadItems(context: Context): List<LocalMediaItem> = withContext(Dispatchers.IO) {
        val raw = context.applicationContext.dataStore[LocalMediaItemsKey].orEmpty()
        if (raw.isBlank()) return@withContext emptyList()
        runCatching {
            json.decodeFromString<List<LocalMediaItem>>(raw)
                .sortedByDescending { it.addedAtMs }
        }.getOrDefault(emptyList())
    }

    private suspend fun saveItems(context: Context, items: List<LocalMediaItem>) {
        val encoded = runCatching { json.encodeToString(items) }.getOrNull() ?: return
        context.applicationContext.dataStore.edit { prefs ->
            prefs[LocalMediaItemsKey] = encoded
        }
    }

    suspend fun addPickedUris(
        context: Context,
        uris: List<Uri>,
        forceVideo: Boolean = false,
    ): List<LocalMediaItem> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val now = System.currentTimeMillis()
        val parsed = uris.mapIndexedNotNull { idx, uri ->
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            extractItemFromUri(
                context = appContext,
                uri = uri,
                forceVideo = forceVideo,
                addedAtMs = now + idx,
            )
        }
        val existing = loadItems(appContext).associateBy { it.uriString }.toMutableMap()
        parsed.forEach { existing[it.uriString] = it }
        val merged = existing.values.sortedByDescending { it.addedAtMs }
        saveItems(appContext, merged)
        merged
    }

    suspend fun scanDeviceAudio(context: Context): List<LocalMediaItem> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val discovered = mutableListOf<LocalMediaItem>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_ADDED,
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.DURATION} >= 5000"
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        runCatching {
            appContext.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id,
                    )
                    val title = cursor.getString(titleCol).orEmpty().ifBlank { "Audio track" }
                    val artist = cursor.getString(artistCol).orEmpty()
                        .takeUnless { it == "<unknown>" }.orEmpty()
                    val album = cursor.getString(albumCol).orEmpty()
                        .takeUnless { it == "<unknown>" }.orEmpty()
                    val durationSec = (cursor.getLong(durationCol) / 1000L).toInt().takeIf { it > 0 } ?: -1
                    val mime = cursor.getString(mimeCol).orEmpty()
                    val size = cursor.getLong(sizeCol)
                    val dateAddedMs = cursor.getLong(dateCol) * 1000L

                    discovered += LocalMediaItem(
                        uriString = contentUri.toString(),
                        title = title,
                        artist = artist,
                        album = album,
                        durationSec = durationSec,
                        isVideo = false,
                        mimeType = mime,
                        sizeBytes = size,
                        addedAtMs = if (dateAddedMs > 0L) dateAddedMs else System.currentTimeMillis(),
                    )
                }
            }
        }.onFailure {
            Timber.w(it, "Failed scanning device audio")
        }

        val existing = loadItems(appContext).associateBy { it.uriString }.toMutableMap()
        discovered.forEach { existing[it.uriString] = it }
        val merged = existing.values.sortedByDescending { it.addedAtMs }
        saveItems(appContext, merged)
        merged
    }

    suspend fun removeItem(context: Context, uriString: String): List<LocalMediaItem> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val updated = loadItems(appContext).filterNot { it.uriString == uriString }
        saveItems(appContext, updated)
        updated
    }

    private fun extractItemFromUri(
        context: Context,
        uri: Uri,
        forceVideo: Boolean,
        addedAtMs: Long,
    ): LocalMediaItem? {
        var displayName = ""
        var sizeBytes = 0L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx).orEmpty()
                    if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
                }
            }
        }

        val resolverMime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty()
        var metaTitle = ""
        var metaArtist = ""
        var metaAlbum = ""
        var durationSec = -1
        var retrieverMime = ""
        var hasVideo = false

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            metaTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE).orEmpty()
            metaArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST).orEmpty()
            metaAlbum = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM).orEmpty()
            retrieverMime = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE).orEmpty()
            hasVideo = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes"
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            if (durationMs > 0L) durationSec = (durationMs / 1000L).toInt().coerceAtLeast(1)
        } catch (e: Exception) {
            Timber.d(e, "MediaMetadataRetriever failed for $uri")
        } finally {
            runCatching { retriever.release() }
        }

        val mime = resolverMime.ifBlank { retrieverMime }
        val isVideo = forceVideo ||
            mime.startsWith("video/", ignoreCase = true) ||
            hasVideo ||
            displayName.substringAfterLast('.', "").lowercase() in setOf("mp4", "mkv", "webm", "mov", "avi", "m4v", "3gp")

        val cleanName = displayName.substringBeforeLast('.').ifBlank { displayName }
        val finalTitle = metaTitle.ifBlank { cleanName }.ifBlank { uri.lastPathSegment ?: "Local media" }

        return LocalMediaItem(
            uriString = uri.toString(),
            title = finalTitle,
            artist = metaArtist,
            album = metaAlbum,
            durationSec = durationSec,
            isVideo = isVideo,
            mimeType = mime,
            sizeBytes = sizeBytes,
            addedAtMs = addedAtMs,
        )
    }

    fun toAudioMediaItem(item: LocalMediaItem): MediaItem {
        val artistName = item.artist.ifBlank { "Local file" }
        val metadata = MediaMetadata(
            id = item.playbackMediaId,
            title = item.title,
            artists = listOf(MediaMetadata.Artist(id = null, name = artistName)),
            duration = item.durationSec,
            thumbnailUrl = null,
            album = item.album.takeIf { it.isNotBlank() }?.let {
                MediaMetadata.Album(id = "", title = it)
            },
            isVideo = false,
        )
        return MediaItem.Builder()
            .setMediaId(item.playbackMediaId)
            .setUri(item.uri)
            .setTag(metadata)
            .setMediaMetadata(
                androidx.media3.common.MediaMetadata.Builder()
                    .setTitle(item.title)
                    .setArtist(artistName)
                    .setSubtitle(artistName)
                    .setAlbumTitle(item.album.takeIf { it.isNotBlank() })
                    .setMediaType(MEDIA_TYPE_MUSIC)
                    .build()
            )
            .build()
    }
}
