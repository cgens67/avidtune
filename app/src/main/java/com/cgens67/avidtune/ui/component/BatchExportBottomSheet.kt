package com.cgens67.avidtune.ui.component

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import coil.compose.AsyncImage
import com.cgens67.avidtune.LocalDatabase
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.ExportCreateSubfolderKey
import com.cgens67.avidtune.constants.ExportEmbedArtworkKey
import com.cgens67.avidtune.constants.ExportEmbedLyricsKey
import com.cgens67.avidtune.constants.ExportEmbedMetadataKey
import com.cgens67.avidtune.constants.ExportFilenameTemplateKey
import com.cgens67.avidtune.constants.ExportFormatKey
import com.cgens67.avidtune.constants.ExportQualityKey
import com.cgens67.avidtune.db.entities.Song
import com.cgens67.avidtune.di.LyricsHelperEntryPoint
import com.cgens67.avidtune.utils.AudioExportHelper
import com.cgens67.avidtune.utils.AudioExportOptions
import com.cgens67.avidtune.utils.AudioTagWriter
import com.cgens67.avidtune.utils.ExportPhase
import com.cgens67.avidtune.utils.rememberPreference
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class BatchExportState { CONFIGURE, RUNNING, COMPLETE }

enum class TrackBatchStatus { PENDING, COMPLETED, FAILED }

data class BatchTrackFailure(
    val song: Song,
    val reason: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchExportBottomSheet(
    title: String,
    songs: List<Song>,
    subfolderDefault: String? = title,
    preserveTrackNumbers: Boolean = false,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val lyricsHelper = remember(context) {
        runCatching {
            EntryPointAccessors.fromApplication(
                context.applicationContext,
                LyricsHelperEntryPoint::class.java
            ).lyricsHelper()
        }.getOrNull()
    }
    val coroutineScope = rememberCoroutineScope()

    var isDismissing by remember { mutableStateOf(false) }
    var batchState by remember { mutableStateOf(BatchExportState.CONFIGURE) }

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { newState ->
            if (newState == SheetValue.Hidden) isDismissing else true
        }
    )

    val dismissWithAnimation = {
        isDismissing = true
        coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
            onDismiss()
        }
    }

    var selectedFormat by rememberPreference(ExportFormatKey, "m4a")
    var selectedQuality by rememberPreference(ExportQualityKey, "Default")
    var embedMetadata by rememberPreference(ExportEmbedMetadataKey, true)
    var embedArtwork by rememberPreference(ExportEmbedArtworkKey, true)
    var embedLyrics by rememberPreference(ExportEmbedLyricsKey, true)
    var filenameTemplate by rememberPreference(ExportFilenameTemplateKey, "{title} - {artist}")
    var createSubfolder by rememberPreference(ExportCreateSubfolderKey, true)

    var showMetadataOptions by remember { mutableStateOf(false) }
    var showTrackSelection by remember { mutableStateOf(false) }
    val selectedSongIds = remember(songs) {
        mutableStateMapOf<String, Boolean>().apply {
            songs.forEach { put(it.id, true) }
        }
    }

    var exportJob by remember { mutableStateOf<Job?>(null) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var totalToExport by remember { mutableIntStateOf(0) }
    var currentSongTitle by remember { mutableStateOf("") }
    var currentPhase by remember { mutableStateOf(ExportPhase.FETCHING_STREAM) }
    var currentTrackProgress by remember { mutableFloatStateOf(0f) }
    var succeededCount by remember { mutableIntStateOf(0) }
    var failedTracks by remember { mutableStateOf<List<BatchTrackFailure>>(emptyList()) }
    var trackStatuses by remember { mutableStateOf<Map<String, TrackBatchStatus>>(emptyMap()) }
    var wasCancelled by remember { mutableStateOf(false) }

    BackHandler(enabled = !isDismissing && batchState != BatchExportState.RUNNING) {
        dismissWithAnimation()
    }

    fun startBatch(targetSongs: List<Song>) {
        if (targetSongs.isEmpty()) return
        batchState = BatchExportState.RUNNING
        totalToExport = targetSongs.size
        currentIndex = 0
        succeededCount = 0
        failedTracks = emptyList()
        wasCancelled = false
        trackStatuses = targetSongs.associate { it.id to TrackBatchStatus.PENDING }

        val options = AudioExportOptions(
            format = selectedFormat,
            quality = selectedQuality,
            embedMetadata = embedMetadata,
            embedArtwork = embedArtwork,
            embedLyrics = embedLyrics,
            filenameTemplate = filenameTemplate,
            createSubfolder = createSubfolder,
            subfolderName = subfolderDefault
        )

        exportJob = coroutineScope.launch(Dispatchers.IO) {
            val failures = mutableListOf<BatchTrackFailure>()
            try {
                targetSongs.forEachIndexed { idx, song ->
                    coroutineContext.ensureActive()
                    withContext(Dispatchers.Main) {
                        currentIndex = idx + 1
                        currentSongTitle = song.song.title
                        currentPhase = ExportPhase.FETCHING_STREAM
                        currentTrackProgress = 0f
                    }

                    val trackNum = if (preserveTrackNumbers) {
                        (songs.indexOfFirst { it.id == song.id }.takeIf { it >= 0 } ?: idx) + 1
                    } else null
                    val totalTrackNum = if (preserveTrackNumbers) songs.size else null

                    try {
                        val streams = AudioExportHelper.fetchCandidateStreams(
                            context = context,
                            database = database,
                            songId = song.song.id
                        )
                        val match = AudioExportHelper.selectBestStream(
                            streams = streams,
                            preferredFormat = selectedFormat,
                            preferredQuality = selectedQuality
                        ) ?: throw IllegalStateException(
                            context.getString(R.string.export_error_extraction_failed)
                        )

                        AudioExportHelper.exportSongWithStream(
                            context = context,
                            database = database,
                            lyricsHelper = lyricsHelper,
                            song = song,
                            stream = match,
                            options = options,
                            trackNumber = trackNum,
                            totalTracks = totalTrackNum,
                            onPhase = { phase ->
                                currentPhase = phase
                            },
                            onProgress = { _, _, fraction ->
                                currentTrackProgress = fraction
                            }
                        )

                        withContext(Dispatchers.Main) {
                            succeededCount++
                            trackStatuses = trackStatuses + (song.id to TrackBatchStatus.COMPLETED)
                        }
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (e: Exception) {
                        val msg = e.message ?: context.getString(R.string.export_error_network)
                        failures.add(BatchTrackFailure(song, msg))
                        withContext(Dispatchers.Main) {
                            failedTracks = failures.toList()
                            trackStatuses = trackStatuses + (song.id to TrackBatchStatus.FAILED)
                        }
                    }
                }
            } catch (_: CancellationException) {
                wasCancelled = true
            } finally {
                withContext(Dispatchers.Main) {
                    failedTracks = failures.toList()
                    batchState = BatchExportState.COMPLETE
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = {},
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
            Text(
                text = pluralStringResource(R.plurals.n_song, songs.size, songs.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(18.dp))

            AnimatedContent(targetState = batchState, label = "batch_export_state") { state ->
                when (state) {
                    BatchExportState.CONFIGURE -> {
                        val selectedSongs = songs.filter { selectedSongIds[it.id] == true }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ExportDropdown(
                                    label = stringResource(R.string.format),
                                    selected = selectedFormat,
                                    options = listOf("m4a", "opus"),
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
                                                    val selectAll = selectedSongs.size < songs.size
                                                    songs.forEach { selectedSongIds[it.id] = selectAll }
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
                                                val checked = selectedSongIds[song.id] == true
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable { selectedSongIds[song.id] = !checked }
                                                        .padding(vertical = 4.dp, horizontal = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Checkbox(
                                                        checked = checked,
                                                        onCheckedChange = { selectedSongIds[song.id] = it }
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
                                    modifier = Modifier.weight(1f).height(50.dp).testTag("batch_export_start"),
                                    shape = RoundedCornerShape(16.dp)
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

                            Spacer(Modifier.height(16.dp))
                            OutlinedButton(
                                onClick = { exportJob?.cancel() },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("batch_export_stop"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(stringResource(R.string.batch_export_stop))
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
                                }
                                Button(
                                    onClick = { dismissWithAnimation() },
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
