@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.cgens67.avidtune.ui.screens.library

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cgens67.avidtune.LocalDatabase
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.local.CoverArtAction
import com.cgens67.avidtune.local.EditableAudioTags
import com.cgens67.avidtune.local.LocalAudioTagReader
import com.cgens67.avidtune.local.LocalAudioTagWriter
import com.cgens67.avidtune.local.LocalMediaItem
import com.cgens67.avidtune.local.LocalMediaManager
import com.cgens67.avidtune.local.TagWriteResult
import com.cgens67.avidtune.local.stripArtworkVersion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

private const val MAX_COVER_BYTES = 2 * 1024 * 1024 // 2 MB target for crisp, fast-loading embedded art
private const val MAX_COVER_DIMENSION_PX = 1400

@Composable
fun LocalTagEditorDialog(
    uri: Uri,
    fallbackTitle: String = "",
    fallbackArtist: String = "",
    fallbackAlbum: String = "",
    onDismiss: () -> Unit,
    onSaved: (List<LocalMediaItem>) -> Unit = {},
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current
    val cleanUri = remember(uri) { stripArtworkVersion(uri) }
    val coroutineScope = rememberCoroutineScope()

    var isLoading by remember(cleanUri) { mutableStateOf(true) }
    var isSaving by remember(cleanUri) { mutableStateOf(false) }
    var formatLabel by remember(cleanUri) { mutableStateOf("") }
    var errorMessage by remember(cleanUri) { mutableStateOf<String?>(null) }

    var title by remember(cleanUri) { mutableStateOf(fallbackTitle) }
    var artist by remember(cleanUri) { mutableStateOf(fallbackArtist) }
    var album by remember(cleanUri) { mutableStateOf(fallbackAlbum) }
    var albumArtist by remember(cleanUri) { mutableStateOf("") }
    var composer by remember(cleanUri) { mutableStateOf("") }
    var genre by remember(cleanUri) { mutableStateOf("") }
    var year by remember(cleanUri) { mutableStateOf("") }
    var trackNumber by remember(cleanUri) { mutableStateOf("") }
    var discNumber by remember(cleanUri) { mutableStateOf("") }
    var lyrics by remember(cleanUri) { mutableStateOf("") }

    var existingCoverBytes by remember(cleanUri) { mutableStateOf<ByteArray?>(null) }
    var coverArtAction by remember(cleanUri) { mutableStateOf<CoverArtAction>(CoverArtAction.Keep) }
    var previewBitmap by remember(cleanUri) { mutableStateOf<ImageBitmap?>(null) }

    var pendingTagsForRetry by remember(cleanUri) { mutableStateOf<EditableAudioTags?>(null) }

    LaunchedEffect(cleanUri) {
        isLoading = true
        errorMessage = null
        val loaded = withContext(Dispatchers.IO) {
            val tags = runCatching { LocalAudioTagReader.extractEmbeddedTags(context, cleanUri) }.getOrNull()
            val art = LocalAudioTagWriter.loadEmbeddedArtwork(context, cleanUri)
            val format = LocalAudioTagWriter.detectFormatLabel(context, cleanUri)
            Triple(tags, art, format)
        }
        val (tags, artBytes, format) = loaded
        title = tags?.title?.ifBlank { null } ?: fallbackTitle
        artist = tags?.artist?.ifBlank { null } ?: fallbackArtist
        album = tags?.album?.ifBlank { null } ?: fallbackAlbum
        albumArtist = tags?.albumArtist.orEmpty()
        composer = tags?.composer.orEmpty()
        genre = tags?.genre.orEmpty()
        year = tags?.year.orEmpty()
        trackNumber = tags?.trackNumber.orEmpty()
        discNumber = tags?.discNumber.orEmpty()
        lyrics = tags?.lyrics.orEmpty()
        existingCoverBytes = artBytes
        formatLabel = format
        previewBitmap = withContext(Dispatchers.Default) {
            artBytes?.let(::decodePreviewBitmap)
        }
        isLoading = false
    }

    LaunchedEffect(coverArtAction, existingCoverBytes) {
        val bytesToShow = when (val action = coverArtAction) {
            CoverArtAction.Keep -> existingCoverBytes
            CoverArtAction.Remove -> null
            is CoverArtAction.Replace -> action.bytes
        }
        previewBitmap = withContext(Dispatchers.Default) {
            bytesToShow?.let(::decodePreviewBitmap)
        }
    }

    val applySavedTagState: suspend (EditableAudioTags) -> List<LocalMediaItem> = { tags ->
        val updatedItems = LocalMediaManager.updateItemTags(context, cleanUri.toString(), tags)
        val savedItem = LocalMediaManager.buildUpdatedItemForUri(context, cleanUri, tags, updatedItems)
        if (playerConnection != null) {
            playerConnection.refreshLocalMediaMetadata(savedItem)
        } else {
            withContext(Dispatchers.IO) {
                val existing = database.getSongById(savedItem.playbackMediaId)
                    ?: database.getSongById(savedItem.uriString)
                if (existing != null) {
                    database.update(
                        existing,
                        LocalMediaManager.toMediaMetadata(savedItem).copy(id = existing.id),
                    )
                }
            }
        }
        updatedItems
    }

    val performWrite: (EditableAudioTags) -> Unit = { tags ->
        coroutineScope.launch {
            isSaving = true
            errorMessage = null
            when (val result = LocalAudioTagWriter.writeTags(context, cleanUri, tags)) {
                TagWriteResult.Success -> {
                    val updatedItems = applySavedTagState(tags)
                    Toast.makeText(context, R.string.tag_editor_saved, Toast.LENGTH_SHORT).show()
                    isSaving = false
                    pendingTagsForRetry = null
                    onSaved(updatedItems)
                }
                is TagWriteResult.PermissionRequired -> {
                    pendingTagsForRetry = tags
                    isSaving = false
                    // Handled by launcher below via callback invocation
                }
                is TagWriteResult.UnsupportedFormat -> {
                    isSaving = false
                    pendingTagsForRetry = null
                    errorMessage = context.getString(R.string.tag_editor_unsupported, result.formatLabel)
                }
                is TagWriteResult.Failure -> {
                    isSaving = false
                    pendingTagsForRetry = null
                    errorMessage = context.getString(R.string.tag_editor_error_generic, result.message)
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val retryTags = pendingTagsForRetry
        pendingTagsForRetry = null
        if (result.resultCode == Activity.RESULT_OK && retryTags != null) {
            performWrite(retryTags)
        } else {
            errorMessage = context.getString(R.string.tag_editor_permission_denied)
        }
    }

    val saveTagsWithPermissionFlow: () -> Unit = {
        val editable = EditableAudioTags(
            title = title.trim(),
            artist = artist.trim(),
            album = album.trim(),
            albumArtist = albumArtist.trim(),
            composer = composer.trim(),
            genre = genre.trim(),
            year = year.trim(),
            trackNumber = trackNumber.trim(),
            discNumber = discNumber.trim(),
            lyrics = lyrics,
            coverArtAction = coverArtAction,
        )
        coroutineScope.launch {
            isSaving = true
            errorMessage = null
            when (val result = LocalAudioTagWriter.writeTags(context, cleanUri, editable)) {
                TagWriteResult.Success -> {
                    val updatedItems = applySavedTagState(editable)
                    Toast.makeText(context, R.string.tag_editor_saved, Toast.LENGTH_SHORT).show()
                    isSaving = false
                    onSaved(updatedItems)
                }
                is TagWriteResult.PermissionRequired -> {
                    pendingTagsForRetry = editable
                    isSaving = false
                    permissionLauncher.launch(IntentSenderRequest.Builder(result.intentSender).build())
                }
                is TagWriteResult.UnsupportedFormat -> {
                    isSaving = false
                    errorMessage = context.getString(R.string.tag_editor_unsupported, result.formatLabel)
                }
                is TagWriteResult.Failure -> {
                    isSaving = false
                    errorMessage = context.getString(R.string.tag_editor_error_generic, result.message)
                }
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { pickedUri ->
        if (pickedUri != null) {
            coroutineScope.launch {
                val packed = withContext(Dispatchers.IO) {
                    readAndOptimizeCoverArt(context, pickedUri)
                }
                if (packed != null) {
                    coverArtAction = CoverArtAction.Replace(packed.first, packed.second)
                    errorMessage = null
                } else {
                    errorMessage = context.getString(R.string.tag_editor_error_generic, "Unable to read image")
                }
            }
        }
    }

    val hasVisibleCover = previewBitmap != null
    val canRemoveCover = when (coverArtAction) {
        CoverArtAction.Keep -> existingCoverBytes != null
        CoverArtAction.Remove -> false
        is CoverArtAction.Replace -> true
    }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .heightIn(max = 760.dp),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.tag_editor_title),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (formatLabel.isNotBlank()) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Text(
                                        text = formatLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { if (!isSaving) onDismiss() },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("tag_editor_close_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.close),
                            )
                        }
                    }

                    if (isLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AnimatedVisibility(visible = errorMessage != null) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = errorMessage.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }

                            // Cover artwork section
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(88.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.secondaryContainer),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        val bmp = previewBitmap
                                        if (hasVisibleCover && bmp != null) {
                                            Image(
                                                bitmap = bmp,
                                                contentDescription = stringResource(R.string.tag_editor_cover_art),
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.MusicNote,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(32.dp),
                                            )
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.tag_editor_cover_art),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        if (coverArtAction is CoverArtAction.Remove) {
                                            Text(
                                                text = stringResource(R.string.tag_editor_cover_removed),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error,
                                            )
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            FilledTonalButton(
                                                onClick = {
                                                    photoPickerLauncher.launch(
                                                        PickVisualMediaRequest(
                                                            ActivityResultContracts.PickVisualMedia.ImageOnly,
                                                        ),
                                                    )
                                                },
                                                enabled = !isSaving,
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("tag_editor_change_cover_button"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Image,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = stringResource(R.string.tag_editor_change_cover),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            if (canRemoveCover) {
                                                OutlinedButton(
                                                    onClick = { coverArtAction = CoverArtAction.Remove },
                                                    enabled = !isSaving,
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("tag_editor_remove_cover_button"),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                        contentDescription = stringResource(R.string.tag_editor_remove_cover),
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Core Metadata fields
                            val fieldShape = RoundedCornerShape(16.dp)
                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it },
                                label = { Text(stringResource(R.string.tag_editor_field_title)) },
                                singleLine = true,
                                enabled = !isSaving,
                                shape = fieldShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tag_editor_title_input"),
                            )
                            OutlinedTextField(
                                value = artist,
                                onValueChange = { artist = it },
                                label = { Text(stringResource(R.string.tag_editor_field_artist)) },
                                singleLine = true,
                                enabled = !isSaving,
                                shape = fieldShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tag_editor_artist_input"),
                            )
                            OutlinedTextField(
                                value = album,
                                onValueChange = { album = it },
                                label = { Text(stringResource(R.string.tag_editor_field_album)) },
                                singleLine = true,
                                enabled = !isSaving,
                                shape = fieldShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tag_editor_album_input"),
                            )
                            OutlinedTextField(
                                value = albumArtist,
                                onValueChange = { albumArtist = it },
                                label = { Text(stringResource(R.string.tag_editor_field_album_artist)) },
                                singleLine = true,
                                enabled = !isSaving,
                                shape = fieldShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tag_editor_album_artist_input"),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedTextField(
                                    value = genre,
                                    onValueChange = { genre = it },
                                    label = { Text(stringResource(R.string.tag_editor_field_genre)) },
                                    singleLine = true,
                                    enabled = !isSaving,
                                    shape = fieldShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("tag_editor_genre_input"),
                                )
                                OutlinedTextField(
                                    value = composer,
                                    onValueChange = { composer = it },
                                    label = { Text(stringResource(R.string.tag_editor_field_composer)) },
                                    singleLine = true,
                                    enabled = !isSaving,
                                    shape = fieldShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("tag_editor_composer_input"),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedTextField(
                                    value = year,
                                    onValueChange = { if (it.length <= 4) year = it.filter(Char::isDigit) },
                                    label = { Text(stringResource(R.string.tag_editor_field_year)) },
                                    singleLine = true,
                                    enabled = !isSaving,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = fieldShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("tag_editor_year_input"),
                                )
                                OutlinedTextField(
                                    value = trackNumber,
                                    onValueChange = { trackNumber = it },
                                    label = { Text(stringResource(R.string.tag_editor_field_track)) },
                                    singleLine = true,
                                    enabled = !isSaving,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                                    shape = fieldShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("tag_editor_track_input"),
                                )
                                OutlinedTextField(
                                    value = discNumber,
                                    onValueChange = { discNumber = it },
                                    label = { Text(stringResource(R.string.tag_editor_field_disc)) },
                                    singleLine = true,
                                    enabled = !isSaving,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                                    shape = fieldShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("tag_editor_disc_input"),
                                )
                            }
                            OutlinedTextField(
                                value = lyrics,
                                onValueChange = { lyrics = it },
                                label = { Text(stringResource(R.string.tag_editor_field_lyrics)) },
                                enabled = !isSaving,
                                minLines = 3,
                                maxLines = 6,
                                shape = fieldShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tag_editor_lyrics_input"),
                            )
                            Spacer(Modifier.height(4.dp))
                        }

                        // Action bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(
                                onClick = onDismiss,
                                enabled = !isSaving,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("tag_editor_cancel_button"),
                            ) {
                                Text(stringResource(android.R.string.cancel))
                            }
                            Button(
                                onClick = saveTagsWithPermissionFlow,
                                enabled = !isSaving,
                                shapes = ButtonDefaults.shapes(
                                    shape = CircleShape,
                                    pressedShape = RoundedCornerShape(14.dp),
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("tag_editor_save_button"),
                            ) {
                                if (isSaving) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.tag_editor_saving))
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Save,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.tag_editor_save))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun decodePreviewBitmap(bytes: ByteArray): ImageBitmap? =
    runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val maxSide = max(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (maxSide / sample > 512) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
    }.getOrNull()

private fun readAndOptimizeCoverArt(context: Context, uri: Uri): Pair<ByteArray, String>? {
    val resolver = context.contentResolver
    val rawBytes = runCatching {
        resolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                total += read
                if (total > 16 * 1024 * 1024) return@use null // 16 MB safety limit
                out.write(buf, 0, read)
            }
            out.toByteArray()
        }
    }.getOrNull() ?: return null

    val mime = resolver.getType(uri)?.lowercase().orEmpty()
    val supportedMime = when {
        mime == "image/png" -> "image/png"
        mime == "image/jpeg" || mime == "image/jpg" -> "image/jpeg"
        else -> null
    }
    if (supportedMime != null && rawBytes.size <= MAX_COVER_BYTES) {
        return rawBytes to supportedMime
    }

    // Downscale / re-encode as JPEG for broad ID3/FLAC/MP4/OGG compatibility & compact size
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        val maxSide = max(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (maxSide / sample > MAX_COVER_DIMENSION_PX * 2) sample *= 2
        val decoded = BitmapFactory.decodeByteArray(
            rawBytes,
            0,
            rawBytes.size,
            BitmapFactory.Options().apply { inSampleSize = sample },
        ) ?: return@runCatching null

        val scaled = if (max(decoded.width, decoded.height) > MAX_COVER_DIMENSION_PX) {
            val scale = MAX_COVER_DIMENSION_PX.toFloat() / max(decoded.width, decoded.height)
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).toInt().coerceAtLeast(1),
                (decoded.height * scale).toInt().coerceAtLeast(1),
                true,
            )
        } else {
            decoded
        }
        val jpegOut = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 90, jpegOut)
        if (scaled !== decoded) scaled.recycle()
        decoded.recycle()
        jpegOut.toByteArray() to "image/jpeg"
    }.getOrNull()
}
