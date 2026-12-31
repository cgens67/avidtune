package com.cgens67.avidtune.ui.component

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.ExportEmbedArtworkKey
import com.cgens67.avidtune.constants.ExportEmbedLyricsKey
import com.cgens67.avidtune.constants.ExportEmbedMetadataKey
import com.cgens67.avidtune.constants.ExportFilenameTemplateKey
import com.cgens67.avidtune.constants.ExportFormatKey
import com.cgens67.avidtune.constants.ExportPitchKey
import com.cgens67.avidtune.constants.ExportQualityKey
import com.cgens67.avidtune.constants.ExportTempoKey
import com.cgens67.avidtune.constants.ExportTempoPitchMergedKey
import com.cgens67.avidtune.db.entities.Song
import com.cgens67.avidtune.playback.AudioExportManager
import com.cgens67.avidtune.playback.PresentedExportSheet
import com.cgens67.avidtune.playback.SingleExportTaskState
import com.cgens67.avidtune.ui.menu.ContinuousValueAdjuster
import com.cgens67.avidtune.utils.AudioEffectsExportProcessor
import com.cgens67.avidtune.utils.AudioExportMetadata
import com.cgens67.avidtune.utils.AudioExportOptions
import com.cgens67.avidtune.utils.AudioTagWriter
import com.cgens67.avidtune.utils.ExportPhase
import com.cgens67.avidtune.utils.rememberPreference
import kotlinx.coroutines.launch
import java.util.Locale

enum class ExportState { IDLE, FETCHING, DOWNLOADING, PAUSED, SUCCESS, ERROR, QUALITY_UNAVAILABLE }

data class StreamInfo(
    val url: String,
    val ext: String,
    val bitrate: Int,
    val itag: Int,
    val source: String,
    var sizeBytes: Long = 0L,
    val frontendUrl: String? = null,
    val headers: Map<String, String> = emptyMap(),
)

fun formatBytes(bytes: Long, unknownLabel: String) =
    if (bytes <= 0) unknownLabel else String.format(Locale.US, "%.2f MB", bytes / 1048576.0)

@Composable
fun AudioExportSheetHost(audioExportManager: AudioExportManager) {
    val presented by audioExportManager.presentedSheet.collectAsStateWithLifecycle()
    val batchTask by audioExportManager.batchTask.collectAsStateWithLifecycle()

    when (val sheet = presented) {
        is PresentedExportSheet.Single -> {
            ExportAudioBottomSheet(
                song = sheet.song,
                audioExportManager = audioExportManager,
                onDismiss = { audioExportManager.dismissSheet() },
            )
        }

        is PresentedExportSheet.Batch -> {
            val task = batchTask
            if (task != null) {
                BatchExportBottomSheet(
                    task = task,
                    audioExportManager = audioExportManager,
                    onDismiss = { audioExportManager.dismissSheet() },
                )
            }
        }

        null -> Unit
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportDropdown(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    transform: (String) -> String = { it }
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }, modifier = modifier) {
        OutlinedTextField(
            value = transform(selected),
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .menuAnchor(androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(16.dp),
        ) {
            options.forEach { opt ->
                val isSelected = opt == selected
                DropdownMenuItem(
                    text = {
                        Text(
                            text = transform(opt),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    onClick = { onSelect(opt); expanded = false },
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExportAudioBottomSheet(
    song: Song,
    audioExportManager: AudioExportManager,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val singleTasks by audioExportManager.singleTasks.collectAsStateWithLifecycle()
    val defaultSourceLabel = stringResource(R.string.source_google_innertube)
    val taskState = singleTasks[song.id] ?: SingleExportTaskState(
        song = song,
        source = defaultSourceLabel,
    )
    val state = taskState.state
    val activePhase = taskState.phase
    val progress = taskState.progress
    val downloadedBytes = taskState.downloadedBytes
    val currentTotalSize = taskState.totalSizeBytes
    val currentSource = taskState.source.ifBlank { defaultSourceLabel }
    val tagsEmbedded = taskState.tagsEmbedded
    val errorMessage = taskState.errorMessage
    val availableStreams = taskState.availableStreams

    var isDismissing by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset = Offset(0f, available.y)
        }
    }

    val dismissWithAnimation = {
        if (!isDismissing) {
            isDismissing = true
            coroutineScope.launch {
                runCatching { sheetState.hide() }
                onDismiss()
            }
        }
    }

    var selectedFormat by rememberPreference(ExportFormatKey, "m4a")
    var selectedQuality by rememberPreference(ExportQualityKey, "Default")
    var embedMetadata by rememberPreference(ExportEmbedMetadataKey, true)
    var embedArtwork by rememberPreference(ExportEmbedArtworkKey, true)
    var embedLyrics by rememberPreference(ExportEmbedLyricsKey, true)
    var filenameTemplate by rememberPreference(ExportFilenameTemplateKey, "{title} - {artist}")
    var exportTempo by rememberPreference(ExportTempoKey, 1.0f)
    var exportPitch by rememberPreference(ExportPitchKey, 1.0f)
    var isTempoPitchMerged by rememberPreference(ExportTempoPitchMergedKey, false)
    var showMetadataOptions by rememberSaveable { mutableStateOf(false) }
    var showTempoPitchOptions by rememberSaveable { mutableStateOf(false) }

    val effectivePitch = if (isTempoPitchMerged) exportTempo else exportPitch
    val hasEffects = AudioEffectsExportProcessor.hasEffects(exportTempo, effectivePitch)

    BackHandler(enabled = !isDismissing) {
        dismissWithAnimation()
    }

    val buildOptions = {
        AudioExportOptions(
            format = selectedFormat,
            quality = selectedQuality,
            embedMetadata = embedMetadata,
            embedArtwork = embedArtwork,
            embedLyrics = embedLyrics,
            filenameTemplate = filenameTemplate,
            tempo = if (hasEffects) exportTempo else 1.0f,
            pitch = if (hasEffects) effectivePitch else 1.0f,
        )
    }

    var pendingStreamForExport by remember { mutableStateOf<StreamInfo?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        val specificStream = pendingStreamForExport
        pendingStreamForExport = null
        val options = buildOptions()
        if (specificStream != null) {
            audioExportManager.startSingleWithStream(song, specificStream, options)
        } else {
            audioExportManager.startSingleExport(song, options)
        }
    }

    val launchExport: (StreamInfo?) -> Unit = { specificStream ->
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            pendingStreamForExport = specificStream
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            val options = buildOptions()
            if (specificStream != null) {
                audioExportManager.startSingleWithStream(song, specificStream, options)
            } else {
                audioExportManager.startSingleExport(song, options)
            }
        }
    }

    val previewExt = when {
        selectedFormat.equals("mp3", ignoreCase = true) -> "mp3"
        hasEffects -> "m4a"
        else -> selectedFormat
    }
    val previewFilename = remember(song, filenameTemplate, previewExt) {
        val sampleMeta = AudioExportMetadata(
            title = song.song.title,
            artist = song.artists.joinToString { it.name }.ifBlank { "Artist" },
            album = song.album?.title ?: song.song.albumName,
            year = song.song.year,
            trackNumber = 1
        )
        "${AudioTagWriter.formatExportFilename(filenameTemplate, sampleMeta)}.$previewExt"
    }

    ModalBottomSheet(
        onDismissRequest = { dismissWithAnimation() },
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .nestedScroll(nestedScrollConnection)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                stringResource(R.string.export_to_device),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(20.dp))

            if (state != ExportState.QUALITY_UNAVAILABLE) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = song.song.thumbnailUrl,
                            contentDescription = null,
                            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                song.song.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                song.artists.joinToString { it.name },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }

            AnimatedContent(targetState = state, label = "export_state") { currentState ->
                when (currentState) {
                    ExportState.IDLE -> {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                ExportDropdown(
                                    label = stringResource(R.string.format),
                                    selected = selectedFormat,
                                    options = listOf("m4a", "opus", "mp3"),
                                    onSelect = { selectedFormat = it },
                                    modifier = Modifier.weight(1f),
                                    transform = { it.uppercase() }
                                )
                                ExportDropdown(
                                    label = stringResource(R.string.audio_quality),
                                    selected = selectedQuality,
                                    options = listOf("Default", "Highest", "160 kbps", "128 kbps", "70 kbps", "48 kbps", "Lowest"),
                                    onSelect = { selectedQuality = it },
                                    modifier = Modifier.weight(1f),
                                    transform = { opt ->
                                        when (opt) {
                                            "Default" -> context.getString(R.string.default_)
                                            "Highest" -> context.getString(R.string.quality_highest)
                                            "Lowest" -> context.getString(R.string.quality_lowest)
                                            else -> opt.substringBefore(" ").toIntOrNull()?.let { kbps ->
                                                context.getString(R.string.format_kbps, kbps)
                                            } ?: opt
                                        }
                                    }
                                )
                            }

                            Spacer(Modifier.height(14.dp))

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { showMetadataOptions = !showMetadataOptions }
                                    .testTag("export_metadata_toggle")
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.export_metadata_options_title),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = previewFilename,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(
                                            painter = painterResource(
                                                if (showMetadataOptions) R.drawable.expand_less else R.drawable.expand_more
                                            ),
                                            contentDescription = stringResource(R.string.export_metadata_options_title),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    AnimatedVisibility(visible = showMetadataOptions) {
                                        Column(
                                            modifier = Modifier.padding(top = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            ExportSwitchRow(
                                                label = stringResource(R.string.export_embed_metadata),
                                                subtitle = stringResource(R.string.export_embed_metadata_desc),
                                                checked = embedMetadata,
                                                onCheckedChange = { embedMetadata = it },
                                                testTag = "export_embed_metadata_switch"
                                            )
                                            ExportSwitchRow(
                                                label = stringResource(R.string.export_embed_artwork),
                                                subtitle = stringResource(R.string.export_embed_artwork_desc),
                                                checked = embedArtwork,
                                                onCheckedChange = { embedArtwork = it },
                                                testTag = "export_embed_artwork_switch"
                                            )
                                            ExportSwitchRow(
                                                label = stringResource(R.string.export_embed_lyrics),
                                                subtitle = stringResource(R.string.export_embed_lyrics_desc),
                                                checked = embedLyrics,
                                                onCheckedChange = { embedLyrics = it },
                                                testTag = "export_embed_lyrics_switch"
                                            )

                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = stringResource(R.string.export_filename_template),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            LazyRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                contentPadding = PaddingValues(vertical = 4.dp)
                                            ) {
                                                items(AudioTagWriter.DEFAULT_FILENAME_TEMPLATES) { template ->
                                                    FilterChip(
                                                        selected = filenameTemplate == template,
                                                        onClick = { filenameTemplate = template },
                                                        label = { Text(template, maxLines = 1) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            ExportTempoPitchCard(
                                tempo = exportTempo,
                                pitch = effectivePitch,
                                isMerged = isTempoPitchMerged,
                                expanded = showTempoPitchOptions,
                                onToggleExpanded = { showTempoPitchOptions = !showTempoPitchOptions },
                                onMergedChange = { merged ->
                                    isTempoPitchMerged = merged
                                    if (merged) {
                                        exportPitch = exportTempo
                                    }
                                },
                                onTempoChange = { value ->
                                    exportTempo = value
                                    if (isTempoPitchMerged) {
                                        exportPitch = value
                                    }
                                },
                                onPitchChange = { value ->
                                    exportPitch = value
                                },
                                onReset = {
                                    exportTempo = 1.0f
                                    exportPitch = 1.0f
                                },
                                testTagPrefix = "export",
                            )

                            Spacer(Modifier.height(14.dp))

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.info),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = stringResource(
                                            when {
                                                selectedFormat.equals("mp3", ignoreCase = true) -> R.string.export_audio_mp3_note
                                                hasEffects -> R.string.export_effects_m4a_note
                                                else -> R.string.export_audio_lossless_note
                                            }
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(Modifier.height(24.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { dismissWithAnimation() },
                                    modifier = Modifier.weight(1f).height(50.dp).testTag("export_cancel_button"),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text(stringResource(android.R.string.cancel))
                                }

                                Button(
                                    onClick = { launchExport(null) },
                                    shapes = ButtonDefaults.shapes(
                                        shape = CircleShape,
                                        pressedShape = RoundedCornerShape(10.dp)
                                    ),
                                    modifier = Modifier.weight(1f).height(50.dp).testTag("export_confirm_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(painterResource(R.drawable.download), contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.export), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    ExportState.QUALITY_UNAVAILABLE -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Icon(painterResource(R.drawable.info), null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(48.dp))
                            Spacer(Modifier.height(16.dp))
                            Text(stringResource(R.string.quality_unavailable), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(8.dp))
                            Text(stringResource(R.string.quality_unavailable_desc), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(16.dp))
                            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp)) {
                                items(availableStreams) { stream ->
                                    Card(
                                        onClick = { launchExport(stream) },
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                Text(stringResource(R.string.format_kbps, stream.bitrate), fontWeight = FontWeight.Bold)
                                                Text(stream.ext.uppercase(), color = MaterialTheme.colorScheme.primary)
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(stringResource(R.string.source_format, stream.source), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text(formatBytes(stream.sizeBytes, stringResource(R.string.unknown_size)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                OutlinedButton(onClick = { dismissWithAnimation() }, modifier = Modifier.weight(1f)) {
                                    Text(stringResource(android.R.string.cancel))
                                }
                                Button(onClick = { audioExportManager.resetSingleExport(song.id) }, modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.retry))
                                }
                            }
                        }
                    }

                    ExportState.FETCHING -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text(stringResource(R.string.securing_stream), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                            Text(
                                text = stringResource(R.string.export_running_in_background_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { audioExportManager.cancelSingleExport(song.id) },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_abort_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(stringResource(android.R.string.cancel), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Button(
                                    onClick = { dismissWithAnimation() },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_background_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(stringResource(R.string.export_continue_in_background), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    ExportState.DOWNLOADING -> {
                        val phaseLabel = when (activePhase) {
                            ExportPhase.FETCHING_STREAM -> stringResource(R.string.securing_stream)
                            ExportPhase.DOWNLOADING -> stringResource(R.string.downloading)
                            ExportPhase.PROCESSING_AUDIO -> stringResource(R.string.export_phase_processing)
                            ExportPhase.ENCODING_MP3 -> stringResource(R.string.export_phase_encoding_mp3)
                            ExportPhase.EMBEDDING_METADATA -> stringResource(R.string.export_phase_embedding)
                            ExportPhase.SAVING_TO_MEDIASTORE -> stringResource(R.string.export_phase_saving)
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                        ) {
                            Text(phaseLabel, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            val showDeterminateProgress = (activePhase == ExportPhase.DOWNLOADING && currentTotalSize > 0) ||
                                ((activePhase == ExportPhase.PROCESSING_AUDIO || activePhase == ExportPhase.ENCODING_MP3) && progress > 0f)
                            if (showDeterminateProgress) {
                                LinearProgressIndicator(
                                    progress = { progress.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    stringResource(R.string.fetched_by, currentSource),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f, fill = false),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    if (showDeterminateProgress) "${(progress.coerceIn(0f, 1f) * 100).toInt()}%"
                                    else stringResource(R.string.working),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                            val unknownSizeLabel = stringResource(R.string.unknown_size)
                            if (activePhase == ExportPhase.DOWNLOADING) {
                                Text(
                                    if (currentTotalSize > 0) "${formatBytes((progress * currentTotalSize).toLong(), unknownSizeLabel)} / ${formatBytes(currentTotalSize, unknownSizeLabel)}"
                                    else stringResource(R.string.downloaded_size, formatBytes(downloadedBytes, unknownSizeLabel)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else if (currentTotalSize > 0) {
                                Text(
                                    formatBytes(currentTotalSize, unknownSizeLabel),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = stringResource(R.string.export_running_in_background_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { audioExportManager.cancelSingleExport(song.id) },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_abort_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(stringResource(android.R.string.cancel), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = { audioExportManager.pauseSingleExport(song.id) },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_pause_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(stringResource(R.string.pause_action), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Button(
                                    onClick = { dismissWithAnimation() },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_background_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(stringResource(R.string.export_continue_in_background), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    ExportState.PAUSED -> {
                        val unknownSizeLabel = stringResource(R.string.unknown_size)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.export_paused),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            LinearProgressIndicator(
                                progress = { progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                color = MaterialTheme.colorScheme.secondary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Text(
                                text = if (currentTotalSize > 0) "${formatBytes(downloadedBytes, unknownSizeLabel)} / ${formatBytes(currentTotalSize, unknownSizeLabel)}"
                                else stringResource(R.string.downloaded_size, formatBytes(downloadedBytes, unknownSizeLabel)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { audioExportManager.cancelSingleExport(song.id) },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_paused_cancel_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(stringResource(android.R.string.cancel), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Button(
                                    onClick = { audioExportManager.resumeSingleExport(song.id) },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_paused_resume_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(stringResource(R.string.resume), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    ExportState.SUCCESS -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth().padding(16.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(64.dp).background(Color(0xFF4CAF50).copy(alpha = 0.2f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(painterResource(R.drawable.check), null, tint = Color(0xFF4CAF50), modifier = Modifier.size(32.dp))
                            }
                            Text(stringResource(R.string.success_saved), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                            if (tagsEmbedded) {
                                Text(
                                    stringResource(R.string.export_tags_embedded_badge),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center
                                )
                            }
                            if (currentTotalSize > 0) {
                                Text(
                                    stringResource(R.string.size_format, formatBytes(currentTotalSize, stringResource(R.string.unknown_size))),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                stringResource(R.string.fetched_by, currentSource),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { audioExportManager.resetSingleExport(song.id) },
                                    modifier = Modifier.weight(1f).height(50.dp).testTag("export_again_button")
                                ) {
                                    Text(stringResource(R.string.export_another), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Button(
                                    onClick = {
                                        audioExportManager.resetSingleExport(song.id)
                                        dismissWithAnimation()
                                    },
                                    modifier = Modifier.weight(1f).height(50.dp).testTag("export_done_button")
                                ) {
                                    Text(stringResource(R.string.done))
                                }
                            }
                        }
                    }

                    ExportState.ERROR -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth().padding(16.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(64.dp).background(MaterialTheme.colorScheme.errorContainer, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(painterResource(R.drawable.error), null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(32.dp))
                            }
                            Text(stringResource(R.string.export_failed), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                            Text(errorMessage, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        audioExportManager.resetSingleExport(song.id)
                                        dismissWithAnimation()
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(stringResource(android.R.string.cancel))
                                }
                                Button(onClick = { audioExportManager.resetSingleExport(song.id) }, modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.retry))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ExportSwitchRow(
    label: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ExportTempoPitchCard(
    tempo: Float,
    pitch: Float,
    isMerged: Boolean,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onMergedChange: (Boolean) -> Unit,
    onTempoChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onReset: () -> Unit,
    testTagPrefix: String,
) {
    val hasEffects = AudioEffectsExportProcessor.hasEffects(tempo, pitch)
    val summaryText = if (hasEffects) {
        stringResource(R.string.export_tempo_pitch_summary, tempo, pitch)
    } else {
        stringResource(R.string.export_tempo_pitch_original)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onToggleExpanded)
            .testTag("${testTagPrefix}_tempo_pitch_toggle")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.tempo_and_pitch),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasEffects) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    painter = painterResource(
                        if (expanded) R.drawable.expand_less else R.drawable.expand_more
                    ),
                    contentDescription = stringResource(R.string.tempo_and_pitch),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                    ) {
                        ToggleButton(
                            checked = !isMerged,
                            onCheckedChange = { if (it) onMergedChange(false) },
                            modifier = Modifier
                                .weight(1f)
                                .semantics { role = Role.RadioButton }
                                .testTag("${testTagPrefix}_tempo_pitch_separate"),
                            shapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
                        ) {
                            Text(
                                text = stringResource(R.string.separate),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        ToggleButton(
                            checked = isMerged,
                            onCheckedChange = { if (it) onMergedChange(true) },
                            modifier = Modifier
                                .weight(1f)
                                .semantics { role = Role.RadioButton }
                                .testTag("${testTagPrefix}_tempo_pitch_merged"),
                            shapes = ButtonGroupDefaults.connectedTrailingButtonShapes()
                        ) {
                            Text(
                                text = stringResource(R.string.merged),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = isMerged,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(220)) + expandVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)))
                                .togetherWith(
                                    fadeOut(animationSpec = tween(180)) + shrinkVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow))
                                )
                        },
                        label = "export_tempo_pitch_mode"
                    ) { merged ->
                        if (merged) {
                            ContinuousValueAdjuster(
                                title = stringResource(R.string.tempo_and_pitch),
                                icon = R.drawable.speed,
                                value = tempo,
                                valueRange = 0.25f..3.0f,
                                onValueChange = { value ->
                                    onTempoChange(value)
                                    onPitchChange(value)
                                },
                                valueText = { String.format(Locale.US, "%.2fx", it) },
                                buttonStep = 0.05f
                            )
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                ContinuousValueAdjuster(
                                    title = stringResource(R.string.tempo),
                                    icon = R.drawable.speed,
                                    value = tempo,
                                    valueRange = 0.25f..3.0f,
                                    onValueChange = onTempoChange,
                                    valueText = { String.format(Locale.US, "%.2fx", it) },
                                    buttonStep = 0.05f
                                )
                                ContinuousValueAdjuster(
                                    title = stringResource(R.string.pitch),
                                    icon = R.drawable.discover_tune,
                                    value = pitch,
                                    valueRange = 0.25f..3.0f,
                                    onValueChange = onPitchChange,
                                    valueText = { String.format(Locale.US, "%.2fx", it) },
                                    buttonStep = 0.05f
                                )
                            }
                        }
                    }

                    if (hasEffects) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            OutlinedButton(
                                onClick = onReset,
                                modifier = Modifier.testTag("${testTagPrefix}_tempo_pitch_reset"),
                                shape = CircleShape
                            ) {
                                Text(stringResource(R.string.reset))
                            }
                        }
                    }
                }
            }
        }
    }
}

