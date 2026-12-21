@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
package com.cgens67.avidtune.ui.menu

import android.content.*
import android.text.format.Formatter
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.animation.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.cgens67.avidtune.LocalDatabase
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.ui.screens.library.LocalTagEditorDialog
import com.cgens67.innertube.YouTube
import com.cgens67.innertube.models.MediaInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale

@Composable
fun MediaInfoBottomSheet(videoId: String, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        ShowMediaInfo(videoId) {
            scope.launch {
                sheetState.hide()
                onDismiss()
            }
        }
    }
}

private enum class Tab(@StringRes val labelRes: Int) {
    Info(R.string.info_title),
    Details(R.string.details),
    Stats(R.string.media_info_numbers)
}

@Composable
fun ColumnScope.ShowMediaInfo(videoId: String, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val db = LocalDatabase.current
    val player = LocalPlayerConnection.current?.player
    val isLocal = remember(videoId) { com.cgens67.avidtune.local.isLocalMediaId(videoId) }
    val localUri = remember(videoId) { com.cgens67.avidtune.local.unwrapLocalMediaUri(videoId) }
    val song by db.song(videoId).collectAsState(null)
    val format by db.format(videoId).collectAsState(null)
    var tab by rememberSaveable { mutableStateOf(Tab.Info) }
    var mediaInfo by remember(videoId) { mutableStateOf<MediaInfo?>(null) }
    var isMediaInfoLoading by remember(videoId) { mutableStateOf(!isLocal) }
    var mediaInfoError by remember(videoId) { mutableStateOf(false) }
    var retryNonce by remember(videoId) { mutableIntStateOf(0) }

    var localDetails by remember(videoId) { mutableStateOf<com.cgens67.avidtune.local.LocalMediaTechnicalDetails?>(null) }
    var localCachedItem by remember(videoId) { mutableStateOf<com.cgens67.avidtune.local.LocalMediaItem?>(null) }
    var isLocalLoading by remember(videoId) { mutableStateOf(isLocal) }
    var showTagEditor by remember(videoId) { mutableStateOf(false) }

    LaunchedEffect(videoId, isLocal, retryNonce) {
        if (isLocal) {
            isLocalLoading = true
            isMediaInfoLoading = false
            mediaInfoError = false
            try {
                withContext(Dispatchers.IO) {
                    val uri = localUri
                    val items = runCatching {
                        com.cgens67.avidtune.local.LocalMediaManager.loadItems(ctx)
                    }.getOrDefault(emptyList())
                    localCachedItem = items.firstOrNull {
                        it.playbackMediaId == videoId || it.uriString == uri?.toString()
                    }
                    if (uri != null) {
                        localDetails = runCatching {
                            com.cgens67.avidtune.local.LocalAudioTagReader.inspectLocalMedia(ctx, uri)
                        }.getOrNull()
                    }
                }
            } finally {
                isLocalLoading = false
            }
            return@LaunchedEffect
        }

        isMediaInfoLoading = true
        mediaInfoError = false
        val result = withContext(Dispatchers.IO) {
            YouTube.getMediaInfo(videoId)
        }
        result.onSuccess { info ->
            mediaInfo = info
            mediaInfoError = false
        }.onFailure {
            mediaInfoError = true
        }
        isMediaInfoLoading = false
    }

    LaunchedEffect(videoId, isLocal) {
        if (!isLocal) return@LaunchedEffect
        com.cgens67.avidtune.local.LocalMediaManager.itemsUpdates.collect { items ->
            val uri = localUri
            items.firstOrNull {
                it.playbackMediaId == videoId || it.uriString == uri?.toString()
            }?.let { updated ->
                localCachedItem = updated
            }
        }
    }

    LaunchedEffect(isLocal, tab) {
        if (isLocal && tab == Tab.Stats) {
            tab = Tab.Info
        }
    }

    val copyToClip = { t: String ->
        (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
            .setPrimaryClip(ClipData.newPlainText("", t))
        Toast.makeText(ctx, R.string.copied, Toast.LENGTH_SHORT).show()
    }

    val displayTitle = localDetails?.title
        ?: localCachedItem?.title
        ?: song?.title
        ?: mediaInfo?.title
        ?: videoId
    val albumTitle = (localDetails?.album
        ?: localCachedItem?.album?.takeIf { it.isNotBlank() }
        ?: song?.album?.title
        ?: song?.song?.albumName)?.trim()
    val albumId = song?.song?.albumId ?: song?.album?.id
    val cleanedSongArtists = song?.artists?.filter { artist ->
        val artistId = artist.id.takeIf { it.isNotBlank() }
        val isPodcastOrAlbumId = artistId != null && (
            artistId.startsWith("MPSP") ||
                artistId.startsWith("MPREb_") ||
                artistId == albumId
            )
        val isUnlinkedAlbumDuplicate = artistId == null &&
            !albumTitle.isNullOrBlank() &&
            artist.name.trim().equals(albumTitle, ignoreCase = true)
        !isPodcastOrAlbumId && !isUnlinkedAlbumDuplicate
    }
    val displayArtists = localDetails?.artist
        ?: localCachedItem?.artist?.takeIf { it.isNotBlank() }
        ?: cleanedSongArtists?.takeIf { it.isNotEmpty() }?.joinToString { it.name }
        ?: mediaInfo?.author?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.unknown)
    val displayThumbnail = when {
        localCachedItem?.coverRemoved == true -> null
        localCachedItem != null -> localCachedItem?.resolvedArtworkUri
        else -> localUri?.toString()
            ?: song?.thumbnailUrl
            ?: mediaInfo?.authorThumbnail
    }
    val integerFormatter = remember { NumberFormat.getIntegerInstance() }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset = Offset(0f, available.y)
        }
    }

    LazyColumn(
        modifier = Modifier
            .weight(1f, fill = false)
            .fillMaxWidth()
            .nestedScroll(nestedScrollConnection),
        state = rememberLazyListState(),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = 0.dp,
            end = 16.dp,
            bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    displayThumbnail?.let {
                        AsyncImage(
                            model = it,
                            contentDescription = displayTitle,
                            modifier = Modifier
                                .size(88.dp)
                                .clip(MaterialTheme.shapes.large),
                            contentScale = ContentScale.Crop
                        )
                    } ?: Surface(
                        modifier = Modifier.size(88.dp),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Box(Modifier.fillMaxSize(), Alignment.Center) {
                            Surface(
                                modifier = Modifier.size(44.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Box(Modifier.fillMaxSize(), Alignment.Center) {
                                    Icon(
                                        painter = painterResource(R.drawable.music_note),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(if (isLocal) R.string.local_files_details else R.string.info_title),
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = displayArtists,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if ((isLocal && isLocalLoading) || (!isLocal && song == null && isMediaInfoLoading)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularWavyProgressIndicator(Modifier.size(20.dp))
                                Text(
                                    text = "${stringResource(R.string.please_wait)}...",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("media_info_close_button")
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.close),
                            contentDescription = stringResource(R.string.close)
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        val copyValue = if (isLocal) {
                            localDetails?.fileName ?: localUri?.toString() ?: videoId
                        } else {
                            videoId
                        }
                        copyToClip(copyValue)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("media_info_copy_id_button")
                ) {
                    Icon(painterResource(R.drawable.content_copy), null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_copy))
                }
                OutlinedButton(
                    onClick = {
                        if (isLocal && localUri != null) {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                val resolvedMime = localDetails?.mimeType
                                    ?: localCachedItem?.mimeType?.takeIf { it.isNotBlank() }
                                    ?: "audio/*"
                                type = resolvedMime
                                putExtra(Intent.EXTRA_STREAM, localUri)
                                putExtra(Intent.EXTRA_TITLE, displayTitle)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            runCatching {
                                ctx.startActivity(Intent.createChooser(shareIntent, null))
                            }.onFailure {
                                ctx.startActivity(
                                    Intent.createChooser(
                                        Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "$displayTitle — $displayArtists")
                                        },
                                        null
                                    )
                                )
                            }
                        } else {
                            ctx.startActivity(
                                Intent.createChooser(
                                    Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "https://music.youtube.com/watch?v=$videoId")
                                    },
                                    null
                                )
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("media_info_share_button")
                ) {
                    Icon(painterResource(R.drawable.share), null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.share))
                }
            }
            if (isLocal && localUri != null) {
                Spacer(Modifier.height(10.dp))
                FilledTonalButton(
                    onClick = { showTagEditor = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("media_info_edit_tags_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.tag_editor_action))
                }
            }
        }

        item {
            val localFacts = if (isLocal) {
                val bitrate = localDetails?.bitrateBps
                val sampleRate = localDetails?.sampleRateHz
                val fileSize = localDetails?.sizeBytes ?: localCachedItem?.sizeBytes?.takeIf { it > 0L }
                val codec = localDetails?.audioCodec ?: localCachedItem?.formatBadge
                listOfNotNull(
                    codec?.takeIf { it.isNotBlank() }?.let { R.drawable.graphic_eq to it },
                    bitrate?.takeIf { it > 0 }?.let { R.drawable.waves to "${it / 1000} Kbps" },
                    sampleRate?.takeIf { it > 0 }?.let { R.drawable.equalizer to "$it Hz" },
                    fileSize?.takeIf { it > 0L }?.let { R.drawable.storage to Formatter.formatShortFileSize(ctx, it) },
                )
            } else {
                listOfNotNull(
                    format?.mimeType?.substringBefore(';')?.takeIf { it.isNotBlank() }?.let { R.drawable.graphic_eq to it },
                    format?.bitrate?.takeIf { it > 0 }?.let { R.drawable.waves to "${it / 1000} Kbps" },
                    format?.contentLength?.takeIf { it > 0 }?.let { R.drawable.storage to Formatter.formatShortFileSize(ctx, it) }
                )
            }
            if (localFacts.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    localFacts.forEach { (i, t) ->
                        AssistChip(
                            onClick = { copyToClip(t) },
                            label = { Text(t, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingIcon = { Icon(painterResource(i), null) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                labelColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                }
            }
        }

        item {
            val visTabs = if (isLocal) listOf(Tab.Info, Tab.Details) else Tab.entries
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(Modifier.fillMaxWidth()) {
                    visTabs.forEach { t ->
                        ToggleButton(
                            checked = tab == t,
                            onCheckedChange = { if (it) tab = t },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("media_info_tab_${t.name.lowercase()}"),
                            colors = ToggleButtonDefaults.colors(
                                containerColor = Color.Transparent,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        ) {
                            Text(
                                text = stringResource(t.labelRes),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        item {
            AnimatedContent(
                targetState = tab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "media_info_tab_content"
            ) { t ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val unk = stringResource(R.string.unknown)
                    val wait = "${stringResource(R.string.please_wait)}..."
                    when (t) {
                        Tab.Info -> {
                            if (isLocal) {
                                val tagItems = listOfNotNull(
                                    stringResource(R.string.song_title) to displayTitle,
                                    stringResource(R.string.artists) to displayArtists,
                                    albumTitle?.takeIf { it.isNotBlank() }?.let {
                                        stringResource(R.string.sort_by_album) to it
                                    },
                                    localDetails?.albumArtist?.takeIf { it.isNotBlank() }?.let {
                                        stringResource(R.string.local_files_album_artist) to it
                                    },
                                    localDetails?.genre?.takeIf { it.isNotBlank() }?.let {
                                        stringResource(R.string.local_files_genre) to it
                                    },
                                    localDetails?.year?.takeIf { it.isNotBlank() }?.let {
                                        stringResource(R.string.sort_by_year) to it
                                    },
                                    localDetails?.composer?.takeIf { it.isNotBlank() }?.let {
                                        stringResource(R.string.local_files_composer) to it
                                    },
                                    localDetails?.trackNumber?.takeIf { it.isNotBlank() }?.let {
                                        stringResource(R.string.local_files_track_number) to it
                                    },
                                    localDetails?.discNumber?.takeIf { it.isNotBlank() }?.let {
                                        stringResource(R.string.local_files_disc_number) to it
                                    },
                                    localCachedItem?.folderPath?.takeIf { it.isNotBlank() }?.let {
                                        stringResource(R.string.local_files_folder_label) to it
                                    },
                                    localDetails?.fileName?.takeIf { it.isNotBlank() }?.let {
                                        stringResource(R.string.local_files_file_name) to it
                                    },
                                )
                                CompactInfoGrid(items = tagItems, onCopy = copyToClip)

                                localDetails?.embeddedLyrics?.takeIf { it.isNotBlank() }?.let { embeddedText ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.local_files_embedded_lyrics),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                OutlinedButton(
                                                    onClick = { copyToClip(embeddedText) },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("media_info_copy_description_button")
                                                ) {
                                                    Icon(painterResource(R.drawable.content_copy), null)
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(stringResource(R.string.action_copy))
                                                }
                                            }
                                            SelectionContainer {
                                                Text(
                                                    text = embeddedText,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                CompactInfoGrid(
                                    items = listOf(
                                        stringResource(R.string.song_title) to (song?.title ?: mediaInfo?.title ?: unk),
                                        stringResource(R.string.artists) to displayArtists,
                                        stringResource(R.string.media_id) to videoId
                                    ),
                                    onCopy = copyToClip
                                )

                                val descriptionText = mediaInfo?.description?.trim()?.takeIf { it.isNotEmpty() }
                                if (isMediaInfoLoading && mediaInfo == null) {
                                    PendingCard(stringResource(R.string.description), wait)
                                } else if (mediaInfoError && mediaInfo == null) {
                                    RetryInfoCard(
                                        title = stringResource(R.string.description),
                                        message = stringResource(R.string.error),
                                        onRetry = { retryNonce++ }
                                    )
                                } else {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.description),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                if (descriptionText != null) {
                                                    OutlinedButton(
                                                        onClick = { copyToClip(descriptionText) },
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("media_info_copy_description_button")
                                                    ) {
                                                        Icon(painterResource(R.drawable.content_copy), null)
                                                        Spacer(Modifier.width(8.dp))
                                                        Text(stringResource(R.string.action_copy))
                                                    }
                                                }
                                            }
                                            if (descriptionText != null) {
                                                SelectionContainer {
                                                    Text(
                                                        text = descriptionText,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            } else {
                                                Text(
                                                    text = unk,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Tab.Details -> {
                            val det = if (isLocal) {
                                val d = localDetails
                                val cached = localCachedItem
                                val durationMs = d?.durationMs
                                    ?: cached?.durationSec?.takeIf { it > 0 }?.times(1000L)
                                val sizeBytes = d?.sizeBytes ?: cached?.sizeBytes?.takeIf { it > 0L }
                                val codecLabel = d?.audioCodec?.takeIf { it.isNotBlank() }
                                    ?: cached?.formatBadge?.takeIf { it.isNotBlank() }
                                listOfNotNull(
                                    (d?.mimeType ?: cached?.mimeType)?.takeIf { it.isNotBlank() }?.let {
                                        stringResource(R.string.mime_type) to it
                                    },
                                    codecLabel?.let {
                                        stringResource(R.string.local_files_audio_codec) to it
                                    },
                                    d?.bitrateBps?.takeIf { it > 0 }?.let {
                                        stringResource(R.string.bitrate) to "${it / 1000} Kbps"
                                    },
                                    d?.sampleRateHz?.takeIf { it > 0 }?.let {
                                        stringResource(R.string.sample_rate) to "$it Hz"
                                    },
                                    d?.channelCount?.takeIf { it > 0 }?.let {
                                        stringResource(R.string.local_files_channels) to it.toString()
                                    },
                                    durationMs?.takeIf { it > 0L }?.let {
                                        stringResource(R.string.local_files_sort_duration) to com.cgens67.avidtune.utils.makeTimeString(it)
                                    },
                                    sizeBytes?.takeIf { it > 0L }?.let {
                                        stringResource(R.string.file_size) to Formatter.formatShortFileSize(ctx, it)
                                    },
                                    player?.volume?.let {
                                        stringResource(R.string.volume) to "${(it * 100).toInt()}%"
                                    },
                                )
                            } else {
                                listOfNotNull(
                                    format?.itag?.let { stringResource(R.string.itag) to it.toString() },
                                    format?.mimeType?.takeIf { it.isNotBlank() }?.let { stringResource(R.string.mime_type) to it },
                                    format?.codecs?.takeIf { it.isNotBlank() }?.let { stringResource(R.string.codecs) to it },
                                    format?.bitrate?.takeIf { it > 0 }?.let { stringResource(R.string.bitrate) to "${it / 1000} Kbps" },
                                    format?.sampleRate?.takeIf { it > 0 }?.let { stringResource(R.string.sample_rate) to "$it Hz" },
                                    format?.loudnessDb?.let {
                                        stringResource(R.string.loudness) to String.format(Locale.US, "%s%.1f dB", if (it > 0) "+" else "", it)
                                    },
                                    player?.volume?.let { stringResource(R.string.volume) to "${(it * 100).toInt()}%" },
                                    format?.contentLength?.takeIf { it > 0 }?.let {
                                        stringResource(R.string.file_size) to Formatter.formatShortFileSize(ctx, it)
                                    }
                                )
                            }
                            if (isLocal && isLocalLoading && det.isEmpty()) {
                                PendingCard(stringResource(R.string.details), wait)
                            } else if (isLocal && det.isEmpty()) {
                                RetryInfoCard(
                                    title = stringResource(R.string.details),
                                    message = unk,
                                    onRetry = { retryNonce++ }
                                )
                            } else if (det.isEmpty()) {
                                PendingCard(stringResource(R.string.details), wait)
                            } else {
                                CompactInfoGrid(det, copyToClip)
                            }
                        }

                        Tab.Stats -> {
                            if (isMediaInfoLoading && mediaInfo == null) {
                                PendingCard(stringResource(R.string.media_info_numbers), wait)
                            } else if (mediaInfoError && mediaInfo == null) {
                                RetryInfoCard(
                                    title = stringResource(R.string.media_info_numbers),
                                    message = stringResource(R.string.error),
                                    onRetry = { retryNonce++ }
                                )
                            } else {
                                val subscribersValue = mediaInfo?.subscribers?.takeIf { it.isNotBlank() } ?: unk
                                val viewsValue = mediaInfo?.viewCount?.let { integerFormatter.format(it) }
                                    ?: mediaInfo?.viewCountText?.takeIf { it.isNotBlank() }
                                    ?: unk
                                val likesValue = mediaInfo?.like?.let { integerFormatter.format(it) } ?: unk
                                val dislikesValue = mediaInfo?.dislike?.let { integerFormatter.format(it) } ?: unk

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    listOf(
                                        Triple("subscribers", stringResource(R.string.subscribers), subscribersValue),
                                        Triple("views", stringResource(R.string.views), viewsValue),
                                        Triple("likes", stringResource(R.string.likes), likesValue),
                                        Triple("dislikes", stringResource(R.string.dislikes), dislikesValue)
                                    ).chunked(2).forEach { row ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            row.forEach { (tagKey, label, value) ->
                                                Card(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(MaterialTheme.shapes.medium)
                                                        .clickable(enabled = value != unk) { copyToClip(value) }
                                                        .testTag("media_info_stat_$tagKey"),
                                                    colors = CardDefaults.cardColors(
                                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                                    ),
                                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                                ) {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(16.dp),
                                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Text(
                                                            text = label,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                        Text(
                                                            text = value,
                                                            style = MaterialTheme.typography.headlineSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                            if (row.size == 1) Spacer(Modifier.weight(1f))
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

    if (showTagEditor && localUri != null) {
        LocalTagEditorDialog(
            uri = localUri,
            fallbackTitle = displayTitle,
            fallbackArtist = displayArtists.takeUnless { it == stringResource(R.string.unknown) }.orEmpty(),
            fallbackAlbum = albumTitle.orEmpty(),
            onDismiss = { showTagEditor = false },
            onSaved = {
                showTagEditor = false
                retryNonce++
            },
        )
    }
}

@Composable
private fun CompactInfoGrid(items: List<Pair<String, String>>, onCopy: (String) -> Unit) =
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items.chunked(2).forEach { r ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    r.forEach { (k, v) ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(MaterialTheme.shapes.small)
                                .clickable { onCopy(v) }
                        ) {
                            Text(
                                text = k,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = v,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (r.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }

@Composable
private fun PendingCard(t: String, m: String) =
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LoadingIndicator(Modifier.size(40.dp))
            Text(t, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(m, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

@Composable
private fun RetryInfoCard(title: String, message: String, onRetry: () -> Unit) =
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FilledTonalButton(
                onClick = onRetry,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("media_info_retry_button")
            ) {
                Text(stringResource(R.string.retry))
            }
        }
    }