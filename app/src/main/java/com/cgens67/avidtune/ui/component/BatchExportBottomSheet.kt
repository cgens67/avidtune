package com.cgens67.avidtune.ui.component

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.ExportCreateSubfolderKey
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
import com.cgens67.avidtune.playback.BatchExportTaskState
import com.cgens67.avidtune.utils.AudioEffectsExportProcessor
import com.cgens67.avidtune.utils.AudioExportOptions
import com.cgens67.avidtune.utils.AudioTagWriter
import com.cgens67.avidtune.utils.ExportPhase
import com.cgens67.avidtune.utils.rememberPreference
import kotlinx.coroutines.launch

enum class BatchExportState { CONFIGURE, RUNNING, PAUSED, COMPLETE }

enum class TrackBatchStatus { PENDING, COMPLETED, FAILED }

data class BatchTrackFailure(
    val song: Song,
    val reason: String,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BatchExportBottomSheet(
    task: BatchExportTaskState,
    audioExportManager: AudioExportManager,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val songs = task.allSongs
    val title = task.title
    val subfolderDefault = task.subfolderDefault
    val batchState = task.state
    val currentIndex = task.currentIndex
    val totalToExport = task.totalToExport
    val currentSongTitle = task.currentSongTitle
    val currentPhase = task.currentPhase
    val currentTrackProgress = task.currentTrackProgress
    val succeededCount = task.succeededCount
    val failedTracks = task.failedTracks
    val wasCancelled = task.wasCancelled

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
    var createSubfolder by rememberPreference(ExportCreateSubfolderKey, true)
    var exportTempo by rememberPreference(ExportTempoKey, 1.0f)
    var exportPitch by rememberPreference(ExportPitchKey, 1.0f)
    var isTempoPitchMerged by rememberPreference(ExportTempoPitchMergedKey, false)

    var showMetadataOptions by rememberSaveable { mutableStateOf(false) }
    var showTempoPitchOptions by rememberSaveable { mutableStateOf(false) }
    var showTrackSelection by rememberSaveable { mutableStateOf(false) }
    var selectedSongIds by rememberSaveable(task.batchKey, songs.size) {
        mutableStateOf(songs.map { it.id }.toSet())
    }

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
            createSubfolder = createSubfolder,
            subfolderName = subfolderDefault,
            tempo = if (hasEffects) exportTempo else 1.0f,
            pitch = if (hasEffects) effectivePitch else 1.0f,
        )
    }

    var pendingTargetSongs by remember { mutableStateOf<List<Song>?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        val pending = pendingTargetSongs
        pendingTargetSongs = null
        if (!pending.isNullOrEmpty()) {
            audioExportManager.startBatchExport(pending, buildOptions())
        }
    }

    val startBatch: (List<Song>) -> Unit = { targetSongs ->
        if (targetSongs.isNotEmpty()) {
            val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            if (needsPermission) {
                pendingTargetSongs = targetSongs
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                audioExportManager.startBatchExport(targetSongs, buildOptions())
            }
        }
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
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.batch_export_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (songs.isNotEmpty()) {
                Text(
                    text = pluralStringResource(R.plurals.n_song, songs.size, songs.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(18.dp))

            when {
                task.isLoadingTracks -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = stringResource(R.string.export_fetching_tracks),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(onClick = { dismissWithAnimation() }) {
                            Text(stringResource(android.R.string.cancel))
                        }
                    }
                }

                task.loadError != null -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.error),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = task.loadError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(onClick = { dismissWithAnimation() }) {
                            Text(stringResource(android.R.string.ok))
                        }
                    }
                }

                else -> {
                    AnimatedContent(targetState = batchState, label = "batch_export_state") { state ->
                        when (state) {
                            BatchExportState.CONFIGURE -> {
                                val selectedSongs = songs.filter { it.id in selectedSongIds }
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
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

                                    Spacer(Modifier.height(12.dp))

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { showMetadataOptions = !showMetadataOptions }
                                            .testTag("batch_metadata_toggle")
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.export_metadata_options_title),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Icon(
                                                    painter = painterResource(
                                                        if (showMetadataOptions) R.drawable.expand_less else R.drawable.expand_more
                                                    ),
                                                    contentDescription = null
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
                                                        testTag = "batch_embed_metadata_switch"
                                                    )
                                                    ExportSwitchRow(
                                                        label = stringResource(R.string.export_embed_artwork),
                                                        subtitle = stringResource(R.string.export_embed_artwork_desc),
                                                        checked = embedArtwork,
                                                        onCheckedChange = { embedArtwork = it },
                                                        testTag = "batch_embed_artwork_switch"
                                                    )
                                                    ExportSwitchRow(
                                                        label = stringResource(R.string.export_embed_lyrics),
                                                        subtitle = stringResource(R.string.export_embed_lyrics_desc),
                                                        checked = embedLyrics,
                                                        onCheckedChange = { embedLyrics = it },
                                                        testTag = "batch_embed_lyrics_switch"
                                                    )
                                                    if (!subfolderDefault.isNullOrBlank()) {
                                                        ExportSwitchRow(
                                                            label = stringResource(R.string.batch_export_subfolder),
                                                            subtitle = stringResource(
                                                                R.string.batch_export_subfolder_desc,
                                                                subfolderDefault
                                                            ),
                                                            checked = createSubfolder,
                                                            onCheckedChange = { createSubfolder = it },
                                                            testTag = "batch_subfolder_switch"
                                                        )
                                                    }
                                                    Spacer(Modifier.height(2.dp))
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

                                    Spacer(Modifier.height(10.dp))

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
                                        testTagPrefix = "batch",
                                    )

                                    Spacer(Modifier.height(10.dp))

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { showTrackSelection = !showTrackSelection }
                                            .testTag("batch_tracks_toggle")
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = stringResource(
                                                        R.string.batch_export_selected_tracks,
                                                        selectedSongs.size,
                                                        songs.size
                                                    ),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    TextButton(
                                                        onClick = {
                                                            selectedSongIds = if (selectedSongs.size < songs.size) {
                                                                songs.map { it.id }.toSet()
                                                            } else {
                                                                emptySet()
                                                            }
                                                        }
                                                    ) {
                                                        Text(
                                                            stringResource(
                                                                if (selectedSongs.size < songs.size) R.string.select_all
                                                                else R.string.batch_export_deselect_all
                                                            )
                                                        )
                                                    }
                                                    Icon(
                                                        painter = painterResource(
                                                            if (showTrackSelection) R.drawable.expand_less else R.drawable.expand_more
                                                        ),
                                                        contentDescription = null
                                                    )
                                                }
                                            }

                                            AnimatedVisibility(visible = showTrackSelection) {
                                                LazyColumn(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(max = 200.dp)
                                                        .padding(top = 6.dp)
                                                ) {
                                                    itemsIndexed(songs, key = { index, song -> "${song.id}_$index" }) { _, song ->
                                                        val checked = song.id in selectedSongIds
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .clip(RoundedCornerShape(10.dp))
                                                                .clickable {
                                                                    selectedSongIds = if (checked) {
                                                                        selectedSongIds - song.id
                                                                    } else {
                                                                        selectedSongIds + song.id
                                                                    }
                                                                }
                                                                .padding(vertical = 4.dp, horizontal = 4.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Checkbox(
                                                                checked = checked,
                                                                onCheckedChange = { isChecked ->
                                                                    selectedSongIds = if (isChecked) {
                                                                        selectedSongIds + song.id
                                                                    } else {
                                                                        selectedSongIds - song.id
                                                                    }
                                                                }
                                                            )
                                                            AsyncImage(
                                                                model = song.song.thumbnailUrl,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(6.dp)),
                                                                contentScale = ContentScale.Crop
                                                            )
                                                            Spacer(Modifier.width(10.dp))
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = song.song.title,
                                                                    style = MaterialTheme.typography.bodyMedium,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                Text(
                                                                    text = song.artists.joinToString { it.name },
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    AnimatedVisibility(
                                        visible = selectedFormat.equals("mp3", ignoreCase = true) ||
                                            AudioEffectsExportProcessor.hasEffects(exportTempo, effectivePitch)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 12.dp)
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
                                                        if (selectedFormat.equals("mp3", ignoreCase = true)) {
                                                            R.string.export_audio_mp3_note
                                                        } else {
                                                            R.string.export_effects_m4a_note
                                                        }
                                                    ),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(20.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { dismissWithAnimation() },
                                            modifier = Modifier.weight(1f).height(50.dp).testTag("batch_export_cancel"),
                                            shape = RoundedCornerShape(16.dp)
                                        ) {
                                            Text(stringResource(android.R.string.cancel))
                                        }
                                        Button(
                                            onClick = { startBatch(selectedSongs) },
                                            enabled = selectedSongs.isNotEmpty(),
                                            shapes = ButtonDefaults.shapes(
                                                shape = CircleShape,
                                                pressedShape = RoundedCornerShape(10.dp)
                                            ),
                                            modifier = Modifier.weight(1f).height(50.dp).testTag("batch_export_start")
                                        ) {
                                            Icon(painterResource(R.drawable.download), contentDescription = null)
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                stringResource(R.string.batch_export_action, selectedSongs.size),
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            BatchExportState.RUNNING -> {
                                val overallProgress = if (totalToExport > 0) {
                                    ((currentIndex - 1).coerceAtLeast(0) + currentTrackProgress) / totalToExport.toFloat()
                                } else 0f

                                val phaseLabel = when (currentPhase) {
                                    ExportPhase.FETCHING_STREAM -> stringResource(R.string.securing_stream)
                                    ExportPhase.DOWNLOADING -> stringResource(R.string.downloading)
                                    ExportPhase.PROCESSING_AUDIO -> stringResource(R.string.export_phase_processing)
                                    ExportPhase.ENCODING_MP3 -> stringResource(R.string.export_phase_encoding_mp3)
                                    ExportPhase.EMBEDDING_METADATA -> stringResource(R.string.export_phase_embedding)
                                    ExportPhase.SAVING_TO_MEDIASTORE -> stringResource(R.string.export_phase_saving)
                                }

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = stringResource(
                                                        R.string.batch_export_progress_count,
                                                        currentIndex,
                                                        totalToExport
                                                    ),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${(overallProgress * 100).toInt().coerceIn(0, 100)}%",
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Spacer(Modifier.height(10.dp))
                                            LinearProgressIndicator(
                                                progress = { overallProgress.coerceIn(0f, 1f) },
                                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                                            )
                                            Spacer(Modifier.height(12.dp))
                                            Text(
                                                text = currentSongTitle,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = phaseLabel,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = stringResource(R.string.export_running_in_background_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(Modifier.height(16.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { audioExportManager.cancelBatchExport() },
                                            modifier = Modifier.weight(1f).height(48.dp).testTag("batch_export_stop"),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.batch_export_stop),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { audioExportManager.pauseBatchExport() },
                                            modifier = Modifier.weight(1f).height(48.dp).testTag("batch_export_pause"),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.pause_action),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Button(
                                            onClick = { dismissWithAnimation() },
                                            modifier = Modifier.weight(1f).height(48.dp).testTag("batch_export_background"),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.export_continue_in_background),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            BatchExportState.PAUSED -> {
                                val overallProgress = if (totalToExport > 0) {
                                    ((currentIndex - 1).coerceAtLeast(0) + currentTrackProgress) / totalToExport.toFloat()
                                } else 0f

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.batch_export_paused),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${(overallProgress * 100).toInt().coerceIn(0, 100)}%",
                                                    color = MaterialTheme.colorScheme.secondary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Spacer(Modifier.height(10.dp))
                                            LinearProgressIndicator(
                                                progress = { overallProgress.coerceIn(0f, 1f) },
                                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            Spacer(Modifier.height(12.dp))
                                            Text(
                                                text = currentSongTitle,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = stringResource(
                                                    R.string.batch_export_progress_count,
                                                    currentIndex,
                                                    totalToExport
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(16.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { audioExportManager.cancelBatchExport() },
                                            modifier = Modifier.weight(1f).height(48.dp).testTag("batch_export_paused_stop"),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.batch_export_stop),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Button(
                                            onClick = { audioExportManager.resumeBatchExport() },
                                            modifier = Modifier.weight(1f).height(48.dp).testTag("batch_export_resume"),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.resume),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            BatchExportState.COMPLETE -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    val hasFailures = failedTracks.isNotEmpty()
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .background(
                                                if (hasFailures && succeededCount == 0) MaterialTheme.colorScheme.errorContainer
                                                else Color(0xFF4CAF50).copy(alpha = 0.2f),
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(
                                                if (hasFailures && succeededCount == 0) R.drawable.error else R.drawable.check
                                            ),
                                            contentDescription = null,
                                            tint = if (hasFailures && succeededCount == 0) MaterialTheme.colorScheme.onErrorContainer else Color(0xFF4CAF50),
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = when {
                                            wasCancelled -> stringResource(R.string.batch_export_cancelled_title)
                                            failedTracks.isEmpty() -> stringResource(R.string.batch_export_complete_title)
                                            else -> stringResource(R.string.batch_export_partial_title)
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = stringResource(
                                            R.string.batch_export_summary,
                                            succeededCount,
                                            failedTracks.size
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )

                                    if (failedTracks.isNotEmpty()) {
                                        Spacer(Modifier.height(12.dp))
                                        LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 150.dp)) {
                                            items(failedTracks, key = { it.song.id }) { failure ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        painter = painterResource(R.drawable.error),
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = failure.song.song.title,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            fontWeight = FontWeight.Medium,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = failure.reason,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.error,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(18.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        if (failedTracks.isNotEmpty()) {
                                            OutlinedButton(
                                                onClick = { startBatch(failedTracks.map { it.song }) },
                                                modifier = Modifier.weight(1f).height(50.dp).testTag("batch_export_retry_failed")
                                            ) {
                                                Text(stringResource(R.string.batch_export_retry_failed))
                                            }
                                        } else {
                                            OutlinedButton(
                                                onClick = { audioExportManager.resetBatchToConfigure() },
                                                modifier = Modifier.weight(1f).height(50.dp).testTag("batch_export_again")
                                            ) {
                                                Text(stringResource(R.string.export_another))
                                            }
                                        }
                                        Button(
                                            onClick = {
                                                audioExportManager.resetBatchToConfigure()
                                                dismissWithAnimation()
                                            },
                                            modifier = Modifier.weight(1f).height(50.dp).testTag("batch_export_done")
                                        ) {
                                            Text(stringResource(R.string.done))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
