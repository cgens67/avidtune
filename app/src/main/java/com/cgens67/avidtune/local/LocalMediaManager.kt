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
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File

@Serializable
enum class LocalMediaSource {
    MEDIASTORE_AUDIO,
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
    val coverRemoved: Boolean = false,
) {
    val uri: Uri get() = uriString.toUri()
    val playbackMediaId: String get() = "local:$uriString"
    val resolvedArtworkUri: String
        get() {
            val base = artworkUriString
                ?.takeIf { it.isNotBlank() && !it.contains("/audio/albumart") }
                ?: uriString
            val version = dateModifiedMs.takeIf { it > 0L } ?: addedAtMs.takeIf { it > 0L } ?: 0L
            return withArtworkVersion(base, version, removed = coverRemoved)
        }
    val formatBadge: String
        get() = when {
            mimeType.contains("flac", ignoreCase = true) -> "FLAC"
            mimeType.contains("opus", ignoreCase = true) -> "OPUS"
            mimeType.contains("mpeg", ignoreCase = true) || mimeType.contains("mp3", ignoreCase = true) -> "MP3"
            mimeType.contains("mp4", ignoreCase = true) || mimeType.contains("m4a", ignoreCase = true) ||
                mimeType.contains("aac", ignoreCase = true) -> "M4A"
            mimeType.contains("webm", ignoreCase = true) -> "WEBM"
            mimeType.contains("ogg", ignoreCase = true) -> "OGG"
            mimeType.contains("wav", ignoreCase = true) -> "WAV"
            mimeType.contains("amr", ignoreCase = true) -> "AMR"
            mimeType.contains("/") -> mimeType.substringAfter('/').uppercase().take(6)
            else -> "AUDIO"
        }
}

object LocalMediaManager {
    private val LocalMediaItemsKey = stringPreferencesKey("localMediaItemsJson")
    private val LocalLinkedFoldersKey = stringPreferencesKey("localLinkedFoldersJson")
    private val LocalAutoPermissionPromptedKey = booleanPreferencesKey("localAutoPermissionPrompted")
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    private val scanMutex = Mutex()
    private val AUDIO_EXTENSIONS = setOf("mp3", "m4a", "aac", "flac", "ogg", "opus", "wav", "wma", "alac", "aiff", "amr")

    private fun isUriReadable(context: Context, uri: Uri): Boolean {
        return try {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                afd.length != 0L
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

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
                .filter { !it.isVideo && !it.mimeType.startsWith("video/", ignoreCase = true) }
                .sortedByDescending { it.addedAtMs }
        }.getOrDefault(emptyList())
    }

    private val _itemsUpdates = MutableSharedFlow<List<LocalMediaItem>>(
        replay = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val itemsUpdates: SharedFlow<List<LocalMediaItem>> = _itemsUpdates.asSharedFlow()

    private suspend fun saveItems(context: Context, items: List<LocalMediaItem>) {
        _itemsUpdates.tryEmit(items)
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
        scanMutex.withLock {
            val appContext = context.applicationContext
            val scannedMap = LinkedHashMap<String, LocalMediaItem>()

        if (hasAudioReadPermission(appContext)) {
            queryMediaStoreAudio(appContext).forEach { scannedMap[it.uriString] = it }
        }

        val linkedFolders = loadLinkedFolders(appContext)
        for (folder in linkedFolders) {
            scanSafTreeFolder(appContext, folder).forEach { item ->
                scannedMap.putIfAbsent(item.uriString, item)
            }
        }

        val previous = loadItems(appContext)
        val prevByUri = previous.associateBy { it.uriString }
        for (key in scannedMap.keys.toList()) {
            val scanned = scannedMap[key] ?: continue
            val prev = prevByUri[key] ?: continue
            val sameFileSize = scanned.sizeBytes <= 0L || prev.sizeBytes <= 0L || scanned.sizeBytes == prev.sizeBytes
            val externalModified = !sameFileSize || scanned.dateModifiedMs > prev.dateModifiedMs + 2_000L
            val keepRecentLocalEdits = !externalModified && prev.dateModifiedMs > scanned.dateModifiedMs + 2_000L
            val mergedModifiedMs = when {
                !sameFileSize -> maxOf(scanned.dateModifiedMs, System.currentTimeMillis())
                else -> maxOf(scanned.dateModifiedMs, prev.dateModifiedMs)
            }
            val mergedCoverRemoved = if (externalModified) false else prev.coverRemoved
            scannedMap[key] = if (keepRecentLocalEdits) {
                scanned.copy(
                    title = prev.title,
                    artist = prev.artist,
                    album = prev.album,
                    albumArtist = prev.albumArtist,
                    genre = prev.genre,
                    year = prev.year,
                    trackNumber = prev.trackNumber,
                    dateModifiedMs = mergedModifiedMs,
                    coverRemoved = mergedCoverRemoved,
                    artworkUriString = if (mergedCoverRemoved) null else scanned.uriString,
                )
            } else {
                scanned.copy(
                    dateModifiedMs = mergedModifiedMs,
                    coverRemoved = mergedCoverRemoved,
                    artworkUriString = if (mergedCoverRemoved) null else scanned.uriString,
                )
            }
        }

        for (item in previous) {
            if (item.source == LocalMediaSource.PICKED && !item.isVideo) {
                if (isUriReadable(appContext, item.uri)) {
                    scannedMap.putIfAbsent(item.uriString, item)
                }
            }
        }

            val merged = scannedMap.values.sortedByDescending { it.addedAtMs }
            saveItems(appContext, merged)
            merged
        }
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
        val selectionParts = mutableListOf(
            "(${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.DURATION} >= 5000)",
            "${MediaStore.Audio.Media.SIZE} > 0",
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            selectionParts += "${MediaStore.MediaColumns.IS_PENDING} = 0"
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            selectionParts += "${MediaStore.MediaColumns.IS_TRASHED} = 0"
        }
        val selection = selectionParts.joinToString(" AND ")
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
                    if (!isUriReadable(context, contentUri)) continue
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
                    val artworkUri = contentUri.toString()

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
                        val isAudio = mime.startsWith("audio/", ignoreCase = true) || ext in AUDIO_EXTENSIONS
                        if (!isAudio) continue

                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        val size = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L
                        val modMs = if (modCol >= 0) cursor.getLong(modCol) else System.currentTimeMillis()
                        val folderName = currentPath.substringAfterLast('/', folder.displayName).ifBlank { folder.displayName }

                        val extracted = extractItemFromUri(
                            context = context,
                            uri = docUri,
                            addedAtMs = modMs.takeIf { it > 0L } ?: System.currentTimeMillis(),
                            folderPath = currentPath,
                            folderName = folderName,
                            source = LocalMediaSource.SAF_FOLDER,
                            treeUriString = folder.uriString,
                            knownDisplayName = name,
                            knownMimeType = mime,
                            knownSizeBytes = size,
                        )
                        if (extracted != null) {
                            discovered += extracted
                        } else if (!mime.startsWith("video/", ignoreCase = true) && isUriReadable(context, docUri)) {
                            discovered += LocalMediaItem(
                                uriString = docUri.toString(),
                                title = name.substringBeforeLast('.').ifBlank { name },
                                isVideo = false,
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

    suspend fun updateItemTags(
        context: Context,
        uriString: String,
        tags: EditableAudioTags,
    ): List<LocalMediaItem> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val cleanTargetUri = stripArtworkVersion(uriString)
        val now = System.currentTimeMillis()
        val updated = loadItems(appContext).map { item ->
            if (item.uriString == cleanTargetUri) {
                applyTagEditsToItem(item, tags, now)
            } else {
                item
            }
        }
        saveItems(appContext, updated)
        updated
    }

    suspend fun buildUpdatedItemForUri(
        context: Context,
        uri: Uri,
        tags: EditableAudioTags,
        existingItems: List<LocalMediaItem>? = null,
    ): LocalMediaItem = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val cleanUri = stripArtworkVersion(uri)
        val cleanUriString = cleanUri.toString()
        val now = System.currentTimeMillis()
        val existing = (existingItems ?: loadItems(appContext))
            .firstOrNull { it.uriString == cleanUriString }
        if (existing != null) {
            return@withContext applyTagEditsToItem(existing, tags, maxOf(now, existing.dateModifiedMs + 1L))
        }
        val extracted = extractItemFromUri(
            context = appContext,
            uri = cleanUri,
            addedAtMs = now,
        )
        if (extracted != null) {
            return@withContext applyTagEditsToItem(extracted, tags, now)
        }
        val nextCoverRemoved = tags.coverArtAction is CoverArtAction.Remove
        LocalMediaItem(
            uriString = cleanUriString,
            title = tags.title.trim().ifBlank { cleanUri.lastPathSegment ?: "Audio track" },
            artist = tags.artist.trim(),
            album = tags.album.trim(),
            albumArtist = tags.albumArtist.trim(),
            genre = tags.genre.trim(),
            year = tags.year.trim().take(4),
            trackNumber = tags.trackNumber.substringBefore('/').trim().toIntOrNull()?.coerceAtLeast(0) ?: 0,
            dateModifiedMs = now,
            coverRemoved = nextCoverRemoved,
            artworkUriString = if (nextCoverRemoved) null else cleanUriString,
        )
    }

    private fun applyTagEditsToItem(
        item: LocalMediaItem,
        tags: EditableAudioTags,
        now: Long,
    ): LocalMediaItem {
        val nextVersion = maxOf(now, item.dateModifiedMs + 1L)
        val nextCoverRemoved = when (tags.coverArtAction) {
            CoverArtAction.Keep -> item.coverRemoved
            CoverArtAction.Remove -> true
            is CoverArtAction.Replace -> false
        }
        return item.copy(
            title = tags.title.trim().ifBlank { item.title },
            artist = tags.artist.trim(),
            album = tags.album.trim(),
            albumArtist = tags.albumArtist.trim(),
            genre = tags.genre.trim(),
            year = tags.year.trim().take(4),
            trackNumber = tags.trackNumber.substringBefore('/').trim().toIntOrNull()?.coerceAtLeast(0)
                ?: item.trackNumber,
            dateModifiedMs = nextVersion,
            coverRemoved = nextCoverRemoved,
            artworkUriString = if (nextCoverRemoved) null else item.uriString,
        )
    }

    private fun extractItemFromUri(
        context: Context,
        uri: Uri,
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
        if (resolverMime.startsWith("video/", ignoreCase = true)) {
            return null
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
        if (mime.startsWith("video/", ignoreCase = true) || hasVideo) {
            return null
        }

        val cleanName = displayName.substringBeforeLast('.').ifBlank { displayName }
        val finalTitle = metaTitle.ifBlank { cleanName }.ifBlank { uri.lastPathSegment ?: "Audio track" }
        val finalFolderName = folderName.ifBlank { "Audio" }
        val finalFolderPath = folderPath.ifBlank { finalFolderName }

        return LocalMediaItem(
            uriString = uri.toString(),
            title = finalTitle,
            artist = metaArtist,
            album = metaAlbum,
            durationSec = durationSec,
            isVideo = false,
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
        val artworkUriString = if (item.coverRemoved) null else item.resolvedArtworkUri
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
        val artworkUriString = if (item.coverRemoved) null else item.resolvedArtworkUri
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
                    .setArtworkUri(artworkUriString?.toUri())
                    .setMediaType(MEDIA_TYPE_MUSIC)
                    .build()
            )
            .build()
    }
}
