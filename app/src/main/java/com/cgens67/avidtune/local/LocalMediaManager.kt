package com.cgens67.avidtune.local

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.datastore.preferences.core.booleanPreferencesKey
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
import java.io.File

@Serializable
enum class LocalMediaSource {
    MEDIASTORE_AUDIO,
    MEDIASTORE_VIDEO,
    SAF_FOLDER,
    PICKED,
}

@Serializable
data class LinkedFolder(
    val uriString: String,
    val displayName: String,
    val addedAtMs: Long = 0L,
)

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
    val albumId: Long = -1L,
    val artworkUriString: String? = null,
    val folderPath: String = "",
    val folderName: String = "",
    val dateModifiedMs: Long = 0L,
    val source: LocalMediaSource = LocalMediaSource.PICKED,
    val treeUriString: String? = null,
    val albumArtist: String = "",
    val genre: String = "",
    val year: String = "",
    val trackNumber: Int = 0,
) {
    val uri: Uri get() = uriString.toUri()
    val playbackMediaId: String get() = "local:$uriString"
    val resolvedArtworkUri: String get() = artworkUriString?.takeIf { it.isNotBlank() } ?: uriString
    val formatBadge: String
        get() = when {
            mimeType.contains("flac", ignoreCase = true) -> "FLAC"
            mimeType.contains("opus", ignoreCase = true) -> "OPUS"
            mimeType.contains("mpeg", ignoreCase = true) || mimeType.contains("mp3", ignoreCase = true) -> "MP3"
            mimeType.contains("mp4", ignoreCase = true) || mimeType.contains("m4a", ignoreCase = true) ||
                mimeType.contains("aac", ignoreCase = true) -> if (isVideo) "MP4" else "M4A"
            mimeType.contains("webm", ignoreCase = true) -> "WEBM"
            mimeType.contains("matroska", ignoreCase = true) || mimeType.contains("mkv", ignoreCase = true) -> "MKV"
            mimeType.contains("ogg", ignoreCase = true) -> "OGG"
            mimeType.contains("wav", ignoreCase = true) -> "WAV"
            mimeType.contains("quicktime", ignoreCase = true) -> "MOV"
            mimeType.contains("/") -> mimeType.substringAfter('/').uppercase().take(6)
            else -> if (isVideo) "VIDEO" else "AUDIO"
        }
}

object LocalMediaManager {
    private val LocalMediaItemsKey = stringPreferencesKey("localMediaItemsJson")
    private val LocalLinkedFoldersKey = stringPreferencesKey("localLinkedFoldersJson")
    private val LocalAutoPermissionPromptedKey = booleanPreferencesKey("localAutoPermissionPrompted")
    private val json = Json { ignoreUnknownKeys = true }

    private val AUDIO_EXTENSIONS = setOf("mp3", "m4a", "aac", "flac", "ogg", "opus", "wav", "wma", "alac", "aiff", "amr")
    private val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "webm", "mov", "avi", "m4v", "3gp", "ts")

    fun requiredAudioPermission(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    fun hasAudioReadPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context.applicationContext,
            requiredAudioPermission(),
        ) == PackageManager.PERMISSION_GRANTED

    suspend fun wasPermissionPrompted(context: Context): Boolean = withContext(Dispatchers.IO) {
        context.applicationContext.dataStore[LocalAutoPermissionPromptedKey] ?: false
    }

    suspend fun markPermissionPrompted(context: Context) {
        withContext(Dispatchers.IO) {
            context.applicationContext.dataStore.edit { prefs ->
                prefs[LocalAutoPermissionPromptedKey] = true
            }
        }
    }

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

    suspend fun loadLinkedFolders(context: Context): List<LinkedFolder> = withContext(Dispatchers.IO) {
        val raw = context.applicationContext.dataStore[LocalLinkedFoldersKey].orEmpty()
        if (raw.isBlank()) return@withContext emptyList()
        runCatching {
            json.decodeFromString<List<LinkedFolder>>(raw)
                .sortedBy { it.displayName.lowercase() }
        }.getOrDefault(emptyList())
    }

    private suspend fun saveLinkedFolders(context: Context, folders: List<LinkedFolder>) {
        val encoded = runCatching { json.encodeToString(folders) }.getOrNull() ?: return
        context.applicationContext.dataStore.edit { prefs ->
            prefs[LocalLinkedFoldersKey] = encoded
        }
    }

    suspend fun addLinkedFolder(context: Context, treeUri: Uri): List<LocalMediaItem> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        runCatching {
            appContext.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        val rawFolderName = docId.substringAfter(':', docId).substringAfterLast('/').ifBlank { "Folder" }
        val existing = loadLinkedFolders(appContext).associateBy { it.uriString }.toMutableMap()
        existing[treeUri.toString()] = LinkedFolder(
            uriString = treeUri.toString(),
            displayName = rawFolderName,
            addedAtMs = System.currentTimeMillis(),
        )
        saveLinkedFolders(appContext, existing.values.toList())
        scanAllLocalMedia(appContext)
    }

    suspend fun removeLinkedFolder(context: Context, treeUriString: String): List<LocalMediaItem> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val updatedFolders = loadLinkedFolders(appContext).filterNot { it.uriString == treeUriString }
        saveLinkedFolders(appContext, updatedFolders)
        val updatedItems = loadItems(appContext).filterNot { it.treeUriString == treeUriString }
        saveItems(appContext, updatedItems)
        updatedItems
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
                folderPath = "Imported",
                folderName = "Imported",
                source = LocalMediaSource.PICKED,
            )
        }
        val existing = loadItems(appContext).associateBy { it.uriString }.toMutableMap()
        parsed.forEach { existing[it.uriString] = it }
        val merged = existing.values.sortedByDescending { it.addedAtMs }
        saveItems(appContext, merged)
        merged
    }

    suspend fun scanDeviceAudio(context: Context): List<LocalMediaItem> = scanAllLocalMedia(context)

    suspend fun scanAllLocalMedia(context: Context): List<LocalMediaItem> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val scannedMap = LinkedHashMap<String, LocalMediaItem>()

        if (hasAudioReadPermission(appContext)) {
            queryMediaStoreAudio(appContext).forEach { scannedMap[it.uriString] = it }
        }
        queryAccessibleMediaStoreVideos(appContext).forEach { scannedMap[it.uriString] = it }

        val linkedFolders = loadLinkedFolders(appContext)
        for (folder in linkedFolders) {
            scanSafTreeFolder(appContext, folder).forEach { item ->
                scannedMap.putIfAbsent(item.uriString, item)
            }
        }

        val previous = loadItems(appContext)
        for (item in previous) {
            if (item.source == LocalMediaSource.PICKED) {
                val stillReadable = try {
                    appContext.contentResolver.openAssetFileDescriptor(item.uri, "r")?.use { true } ?: false
                } catch (_: SecurityException) {
                    false
                } catch (_: Exception) {
                    true
                }
                if (stillReadable) {
                    scannedMap.putIfAbsent(item.uriString, item)
                }
            }
        }

        val merged = scannedMap.values.sortedByDescending { it.addedAtMs }
        saveItems(appContext, merged)
        merged
    }

    fun createInitialFolderUri(folderName: String): Uri? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                DocumentsContract.buildDocumentUri(
                    "com.android.externalstorage.documents",
                    "primary:$folderName",
                )
            }.getOrNull()
        } else {
            null
        }

    private fun queryMediaStoreAudio(context: Context): List<LocalMediaItem> {
        val discovered = mutableListOf<LocalMediaItem>()
        val pathColName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.RELATIVE_PATH
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Audio.Media.DATA
        }
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DATE_MODIFIED,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.TRACK,
            pathColName,
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.DURATION} >= 5000"
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        runCatching {
            context.contentResolver.query(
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
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val dateModCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
                val yearCol = cursor.getColumnIndex(MediaStore.Audio.Media.YEAR)
                val trackCol = cursor.getColumnIndex(MediaStore.Audio.Media.TRACK)
                val pathCol = cursor.getColumnIndex(pathColName)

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
                    val albumId = cursor.getLong(albumIdCol)
                    val durationSec = (cursor.getLong(durationCol) / 1000L).toInt().takeIf { it > 0 } ?: -1
                    val mime = cursor.getString(mimeCol).orEmpty()
                    val size = cursor.getLong(sizeCol)
                    val dateAddedMs = cursor.getLong(dateAddedCol) * 1000L
                    val dateModMs = cursor.getLong(dateModCol) * 1000L
                    val yearVal = if (yearCol >= 0) cursor.getInt(yearCol).takeIf { it > 0 }?.toString().orEmpty() else ""
                    val rawTrack = if (trackCol >= 0) cursor.getInt(trackCol) else 0
                    val trackNum = if (rawTrack > 0) rawTrack % 1000 else 0
                    val rawPath = if (pathCol >= 0) cursor.getString(pathCol).orEmpty() else ""
                    val (folderPath, folderName) = normalizeMediaFolder(rawPath, fallback = "Audio")
                    val artworkUri = if (albumId > 0L) {
                        "content://media/external/audio/albumart/$albumId"
                    } else {
                        contentUri.toString()
                    }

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
                        albumId = albumId,
                        artworkUriString = artworkUri,
                        folderPath = folderPath,
                        folderName = folderName,
                        dateModifiedMs = dateModMs,
                        source = LocalMediaSource.MEDIASTORE_AUDIO,
                        year = yearVal,
                        trackNumber = trackNum,
                    )
                }
            }
        }.onFailure {
            Timber.w(it, "Failed scanning device audio")
        }
        return discovered
    }

    private fun queryAccessibleMediaStoreVideos(context: Context): List<LocalMediaItem> {
        val discovered = mutableListOf<LocalMediaItem>()
        val pathColName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.RELATIVE_PATH
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Video.Media.DATA
        }
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.DATE_MODIFIED,
            pathColName,
        )
        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"

        runCatching {
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                sortOrder,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
                val nameCol = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val dateModCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)
                val pathCol = cursor.getColumnIndex(pathColName)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        id,
                    )
                    val displayName = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                    val rawTitle = cursor.getString(titleCol).orEmpty()
                    val title = rawTitle.ifBlank { displayName.substringBeforeLast('.') }.ifBlank { "Video" }
                    val durationSec = (cursor.getLong(durationCol) / 1000L).toInt().takeIf { it > 0 } ?: -1
                    val mime = cursor.getString(mimeCol).orEmpty()
                    val size = cursor.getLong(sizeCol)
                    val dateAddedMs = cursor.getLong(dateAddedCol) * 1000L
                    val dateModMs = cursor.getLong(dateModCol) * 1000L
                    val rawPath = if (pathCol >= 0) cursor.getString(pathCol).orEmpty() else ""
                    val (folderPath, folderName) = normalizeMediaFolder(rawPath, fallback = "Movies")

                    discovered += LocalMediaItem(
                        uriString = contentUri.toString(),
                        title = title,
                        artist = folderName,
                        album = "",
                        durationSec = durationSec,
                        isVideo = true,
                        mimeType = mime,
                        sizeBytes = size,
                        addedAtMs = if (dateAddedMs > 0L) dateAddedMs else System.currentTimeMillis(),
                        albumId = -1L,
                        artworkUriString = contentUri.toString(),
                        folderPath = folderPath,
                        folderName = folderName,
                        dateModifiedMs = dateModMs,
                        source = LocalMediaSource.MEDIASTORE_VIDEO,
                    )
                }
            }
        }.onFailure {
            Timber.d(it, "Accessible video query returned none or denied")
        }
        return discovered
    }

    private fun scanSafTreeFolder(context: Context, folder: LinkedFolder): List<LocalMediaItem> {
        val treeUri = folder.uriString.toUri()
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return emptyList()
        val discovered = mutableListOf<LocalMediaItem>()
        val queue = ArrayDeque<Triple<String, String, Int>>()
        queue.add(Triple(rootDocId, folder.displayName, 0))
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )

        val maxFiles = 1500
        while (queue.isNotEmpty() && discovered.size < maxFiles) {
            val (parentDocId, currentPath, depth) = queue.removeFirst()
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
            runCatching {
                context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val docIdCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val sizeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                    val modCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                    while (cursor.moveToNext() && discovered.size < maxFiles) {
                        val docId = cursor.getString(docIdCol) ?: continue
                        val name = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                        val mime = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty() else ""
                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            if (depth < 5 && !name.startsWith(".")) {
                                val nextPath = if (currentPath.isBlank()) name else "$currentPath/$name"
                                queue.add(Triple(docId, nextPath, depth + 1))
                            }
                            continue
                        }
                        val ext = name.substringAfterLast('.', "").lowercase()
                        val isVideo = mime.startsWith("video/", ignoreCase = true) || ext in VIDEO_EXTENSIONS
                        val isAudio = mime.startsWith("audio/", ignoreCase = true) || ext in AUDIO_EXTENSIONS
                        if (!isAudio && !isVideo) continue

                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        val size = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L
                        val modMs = if (modCol >= 0) cursor.getLong(modCol) else System.currentTimeMillis()
                        val folderName = currentPath.substringAfterLast('/', folder.displayName).ifBlank { folder.displayName }

                        discovered += extractItemFromUri(
                            context = context,
                            uri = docUri,
                            forceVideo = isVideo,
                            addedAtMs = modMs.takeIf { it > 0L } ?: System.currentTimeMillis(),
                            folderPath = currentPath,
                            folderName = folderName,
                            source = LocalMediaSource.SAF_FOLDER,
                            treeUriString = folder.uriString,
                            knownDisplayName = name,
                            knownMimeType = mime,
                            knownSizeBytes = size,
                        ) ?: LocalMediaItem(
                            uriString = docUri.toString(),
                            title = name.substringBeforeLast('.').ifBlank { name },
                            isVideo = isVideo,
                            mimeType = mime,
                            sizeBytes = size,
                            addedAtMs = modMs,
                            artworkUriString = docUri.toString(),
                            folderPath = currentPath,
                            folderName = folderName,
                            dateModifiedMs = modMs,
                            source = LocalMediaSource.SAF_FOLDER,
                            treeUriString = folder.uriString,
                        )
                    }
                }
            }.onFailure {
                Timber.d(it, "Failed scanning SAF folder ${folder.displayName}")
            }
        }
        return discovered
    }

    private fun normalizeMediaFolder(rawPath: String, fallback: String): Pair<String, String> {
        if (rawPath.isBlank()) return fallback to fallback
        val clean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            rawPath.trim().trim('/')
        } else {
            val externalRoot = Environment.getExternalStorageDirectory()?.absolutePath.orEmpty().trimEnd('/')
            val parent = File(rawPath).parent.orEmpty()
            if (externalRoot.isNotEmpty() && parent.startsWith(externalRoot)) {
                parent.removePrefix(externalRoot).trim('/')
            } else {
                parent.trim('/')
            }
        }
        if (clean.isBlank()) return "Internal Storage" to "Internal Storage"
        val folderName = clean.substringAfterLast('/').ifBlank { clean }
        return clean to folderName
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
        folderPath: String = "",
        folderName: String = "",
        source: LocalMediaSource = LocalMediaSource.PICKED,
        treeUriString: String? = null,
        knownDisplayName: String = "",
        knownMimeType: String = "",
        knownSizeBytes: Long = 0L,
    ): LocalMediaItem? {
        var displayName = knownDisplayName
        var sizeBytes = knownSizeBytes
        if (displayName.isBlank() || sizeBytes <= 0L) {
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
                        if (displayName.isBlank() && nameIdx >= 0) displayName = cursor.getString(nameIdx).orEmpty()
                        if (sizeBytes <= 0L && sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
                    }
                }
            }
        }

        val resolverMime = knownMimeType.ifBlank {
            runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty()
        }
        var metaTitle = ""
        var metaArtist = ""
        var metaAlbum = ""
        var metaAlbumArtist = ""
        var metaGenre = ""
        var metaYear = ""
        var metaTrackNumber = 0
        var durationSec = -1
        var retrieverMime = ""
        var hasVideo = false

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            metaTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE).orEmpty()
            metaArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST).orEmpty()
            metaAlbum = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM).orEmpty()
            metaAlbumArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST).orEmpty()
            metaGenre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE).orEmpty()
            metaYear = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR).orEmpty()
            metaTrackNumber = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
                ?.substringBefore('/')?.trim()?.toIntOrNull()?.coerceAtLeast(0) ?: 0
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
        val ext = displayName.substringAfterLast('.', "").lowercase()
        val isVideo = forceVideo ||
            mime.startsWith("video/", ignoreCase = true) ||
            hasVideo ||
            ext in VIDEO_EXTENSIONS

        val cleanName = displayName.substringBeforeLast('.').ifBlank { displayName }
        val finalTitle = metaTitle.ifBlank { cleanName }.ifBlank { uri.lastPathSegment ?: "Local media" }
        val finalFolderName = folderName.ifBlank { if (isVideo) "Videos" else "Audio" }
        val finalFolderPath = folderPath.ifBlank { finalFolderName }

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
            albumId = -1L,
            artworkUriString = uri.toString(),
            folderPath = finalFolderPath,
            folderName = finalFolderName,
            dateModifiedMs = addedAtMs,
            source = source,
            treeUriString = treeUriString,
            albumArtist = metaAlbumArtist,
            genre = metaGenre,
            year = metaYear,
            trackNumber = metaTrackNumber,
        )
    }

    fun toMediaMetadata(item: LocalMediaItem): MediaMetadata {
        val artistNames = if (item.artist.isBlank()) {
            listOf("Local file")
        } else {
            com.cgens67.innertube.pages.PageHelper.splitArtistNames(item.artist)
                .ifEmpty { listOf(item.artist) }
        }
        val artworkUriString = item.resolvedArtworkUri
        return MediaMetadata(
            id = item.playbackMediaId,
            title = item.title,
            artists = artistNames.map { MediaMetadata.Artist(id = null, name = it) },
            duration = item.durationSec,
            thumbnailUrl = artworkUriString,
            album = item.album.takeIf { it.isNotBlank() }?.let {
                MediaMetadata.Album(id = "", title = it)
            },
            isVideo = false,
        )
    }

    fun toAudioMediaItem(item: LocalMediaItem): MediaItem {
        val metadata = toMediaMetadata(item)
        val artistDisplay = metadata.artists.joinToString(", ") { it.name }.ifBlank { "Local file" }
        val artworkUriString = item.resolvedArtworkUri
        return MediaItem.Builder()
            .setMediaId(item.playbackMediaId)
            .setCustomCacheKey(item.playbackMediaId)
            .setUri(item.uri)
            .setTag(metadata)
            .setMediaMetadata(
                androidx.media3.common.MediaMetadata.Builder()
                    .setTitle(item.title)
                    .setArtist(artistDisplay)
                    .setSubtitle(artistDisplay)
                    .setAlbumTitle(item.album.takeIf { it.isNotBlank() })
                    .setArtworkUri(artworkUriString.toUri())
                    .setMediaType(MEDIA_TYPE_MUSIC)
                    .build()
            )
            .build()
    }
}
