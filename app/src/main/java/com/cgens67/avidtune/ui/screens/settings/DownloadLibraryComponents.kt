@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class,
    androidx.media3.common.util.UnstableApi::class,
)

package com.cgens67.avidtune.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.exoplayer.offline.Download
import coil.compose.AsyncImage
import com.cgens67.avidtune.R
import com.cgens67.avidtune.ui.component.BatchExportState
import com.cgens67.avidtune.ui.component.ExportState
import com.cgens67.avidtune.ui.component.IconButton as AppIconButton
import com.cgens67.avidtune.ui.utils.formatFileSize
import com.cgens67.avidtune.utils.ExportPhase
import com.cgens67.avidtune.utils.makeTimeString

@Composable
internal fun DownloadDefaultTopBar(
    storage: DownloadStorageSummary?,
    queue: DownloadQueueSummary?,
    scrollBehavior: TopAppBarScrollBehavior,
    onBack: () -> Unit,
    onBackToMain: () -> Unit,
    onActivateSearch: () -> Unit,
) {
    val subtitle = when {
        queue != null && queue.activeCount > 0 -> {
            pluralStringResource(R.plurals.n_downloads_active, queue.activeCount, queue.activeCount)
        }
        storage != null && storage.songCount > 0 -> {
            stringResource(R.string.download_storage_used, formatFileSize(storage.bytes))
        }
        else -> null
    }

    MediumFlexibleTopAppBar(
        title = {
            Text(
                text = stringResource(R.string.downloads),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        subtitle = subtitle?.let { text ->
            {
                Text(
                    text = text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        navigationIcon = {
            AppIconButton(
                onClick = onBack,
                onLongClick = onBackToMain,
                modifier = Modifier.testTag("ongoing_downloads_back_button"),
            ) {
                Icon(
                    painter = painterResource(R.drawable.arrow_back),
                    contentDescription = stringResource(R.string.back),
                )
            }
        },
        actions = {
            IconButton(
                onClick = onActivateSearch,
                modifier = Modifier.testTag("downloads_search_button"),
            ) {
                Icon(
                    painter = painterResource(R.drawable.search),
                    contentDescription = stringResource(R.string.search_downloads),
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            scrolledContainerColor = MaterialTheme.colorScheme.surface,
        ),
        scrollBehavior = scrollBehavior,
    )
}

@Composable
internal fun DownloadSelectionTopBar(
    count: Int,
    allSelected: Boolean,
    onClearSelection: () -> Unit,
    onToggleSelectAll: () -> Unit,
) {
    TopAppBar(
        title = {
            Text(
                text = pluralStringResource(R.plurals.n_selected, count, count),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        navigationIcon = {
            IconButton(onClick = onClearSelection) {
                Icon(
                    painter = painterResource(R.drawable.close),
                    contentDescription = stringResource(R.string.clear),
                )
            }
        },
        actions = {
            IconButton(onClick = onToggleSelectAll) {
                Icon(
                    painter = painterResource(if (allSelected) R.drawable.deselect else R.drawable.select_all),
                    contentDescription = stringResource(if (allSelected) R.string.clear else R.string.select),
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    )
}

@Composable
internal fun DownloadSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onClose: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(focusRequester) {
        focusRequester.requestFocus()
    }

    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .focusRequester(focusRequester)
            .testTag("downloads_search_input"),
        placeholder = { Text(stringResource(R.string.search_downloads)) },
        leadingIcon = {
            IconButton(onClick = onClose) {
                Icon(
                    painter = painterResource(R.drawable.arrow_back),
                    contentDescription = stringResource(R.string.back),
                )
            }
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = onClearQuery) {
                    Icon(
                        painter = painterResource(R.drawable.close),
                        contentDescription = stringResource(R.string.clear),
                    )
                }
            }
        } else {
            null
        },
        singleLine = true,
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
    )
}

@Composable
internal fun DownloadViewSwitcher(
    selectedPage: Int,
    activeCount: Int,
    onSelect: (Int) -> Unit,
) {
    val tabs = DownloadLibraryTab.entries
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        tabs.forEachIndexed { index, tab ->
            val checked = selectedPage == index
            ToggleButton(
                checked = checked,
                onCheckedChange = { onSelect(index) },
                shapes = if (index == 0) {
                    ButtonGroupDefaults.connectedLeadingButtonShapes()
                } else {
                    ButtonGroupDefaults.connectedTrailingButtonShapes()
                },
                modifier = Modifier
                    .weight(1f)
                    .semantics { role = Role.RadioButton }
                    .testTag(if (tab == DownloadLibraryTab.DOWNLOADED) "downloads_tab_downloaded" else "downloads_tab_progress"),
            ) {
                Icon(
                    painter = painterResource(if (tab == DownloadLibraryTab.DOWNLOADED) R.drawable.offline else R.drawable.download),
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.IconSize),
                )
                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                Text(
                    text = stringResource(
                        if (tab == DownloadLibraryTab.DOWNLOADED) R.string.filter_downloaded else R.string.download_in_progress
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (tab == DownloadLibraryTab.PROGRESS && activeCount > 0) {
                    Spacer(Modifier.width(6.dp))
                    Badge(
                        containerColor = if (checked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                        contentColor = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary,
                    ) {
                        Text(stringResource(R.string.download_count, activeCount))
                    }
                }
            }
        }
    }
}

@Composable
internal fun DownloadFilterRow(
    sort: DownloadLibrarySort,
    availableCategories: List<DownloadFilterCategory>,
    selectedCategory: DownloadFilterCategory?,
    onSortFieldSelected: (DownloadLibrarySortField) -> Unit,
    onSortOrderSelected: (DownloadLibrarySortOrder) -> Unit,
    onCategorySelected: (DownloadFilterCategory?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DownloadSortChip(
            sort = sort,
            onSortFieldSelected = onSortFieldSelected,
            onSortOrderSelected = onSortOrderSelected,
        )
        VerticalDivider(modifier = Modifier.height(24.dp))
        availableCategories.forEach { category ->
            val selected = selectedCategory == category
            FilterChip(
                selected = selected,
                onClick = { onCategorySelected(if (selected) null else category) },
                label = { Text(stringResource(category.chipLabelRes())) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(if (selected) R.drawable.check else category.iconRes()),
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                },
            )
        }
    }
}

@Composable
private fun DownloadSortChip(
    sort: DownloadLibrarySort,
    onSortFieldSelected: (DownloadLibrarySortField) -> Unit,
    onSortOrderSelected: (DownloadLibrarySortOrder) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val sortLabel = stringResource(R.string.sort_downloads)
    val fieldLabel = stringResource(sort.field.labelRes())
    val orderLabel = stringResource(sort.order.labelRes())

    Box {
        AssistChip(
            onClick = { expanded = true },
            label = { Text(fieldLabel) },
            leadingIcon = {
                Icon(
                    painter = painterResource(sort.order.iconRes()),
                    contentDescription = null,
                    modifier = Modifier.size(AssistChipDefaults.IconSize),
                )
            },
            trailingIcon = {
                Icon(
                    painter = painterResource(R.drawable.expand_more),
                    contentDescription = null,
                    modifier = Modifier.size(AssistChipDefaults.IconSize),
                )
            },
            modifier = Modifier.semantics { contentDescription = "$sortLabel, $fieldLabel, $orderLabel" },
        )
        MaterialTheme(
            shapes = MaterialTheme.shapes.copy(extraSmall = RoundedCornerShape(16.dp))
        ) {
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.widthIn(min = 172.dp),
            ) {
                DownloadLibrarySortField.entries.forEach { field ->
                    DownloadSortMenuItem(
                        label = stringResource(field.labelRes()),
                        selected = sort.field == field,
                        onClick = {
                            onSortFieldSelected(field)
                            expanded = false
                        },
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                DownloadLibrarySortOrder.entries.forEach { order ->
                    DownloadSortMenuItem(
                        label = stringResource(order.labelRes()),
                        selected = sort.order == order,
                        onClick = {
                            onSortOrderSelected(order)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadSortMenuItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = if (selected) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
        },
        onClick = onClick,
        trailingIcon = {
            Icon(
                painter = painterResource(
                    if (selected) R.drawable.radio_button_checked else R.drawable.radio_button_unchecked
                ),
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        },
        modifier = Modifier
            .padding(horizontal = 8.dp, vertical = 3.dp)
            .clip(CircleShape)
            .background(
                if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
            )
            .semantics { this.selected = selected },
    )
}

@Composable
internal fun DownloadedOverview(
    storage: DownloadStorageSummary,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val separator = stringResource(R.string.download_meta_separator)
    val details = buildList {
        add(stringResource(R.string.download_storage_used, formatFileSize(storage.bytes)))
        if (storage.albumCount > 0) {
            add(pluralStringResource(R.plurals.n_album, storage.albumCount, storage.albumCount))
        }
    }.joinToString(separator)
    val badgeShape = MaterialShapes.Cookie6Sided.toShape()
    val buttonHeight = ButtonDefaults.MediumContainerHeight

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(badgeShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.offline),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = pluralStringResource(R.plurals.n_songs_offline, storage.songCount, storage.songCount),
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = details,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onPlayAll,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = buttonHeight),
                    shapes = ButtonDefaults.shapesFor(buttonHeight),
                    contentPadding = ButtonDefaults.contentPaddingFor(buttonHeight, hasStartIcon = true),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.play),
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.iconSizeFor(buttonHeight)),
                    )
                    Spacer(Modifier.size(ButtonDefaults.iconSpacingFor(buttonHeight)))
                    Text(
                        text = stringResource(R.string.play),
                        style = ButtonDefaults.textStyleFor(buttonHeight),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                FilledTonalButton(
                    onClick = onShuffleAll,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = buttonHeight),
                    shapes = ButtonDefaults.shapesFor(buttonHeight),
                    contentPadding = ButtonDefaults.contentPaddingFor(buttonHeight, hasStartIcon = true),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.shuffle),
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.iconSizeFor(buttonHeight)),
                    )
                    Spacer(Modifier.size(ButtonDefaults.iconSpacingFor(buttonHeight)))
                    Text(
                        text = stringResource(R.string.shuffle),
                        style = ButtonDefaults.textStyleFor(buttonHeight),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
internal fun DownloadQueueOverview(
    queue: DownloadQueueSummary,
    onPauseAll: () -> Unit,
    onResumeAll: () -> Unit,
    onRetryFailed: () -> Unit,
    onClearFinished: () -> Unit,
    onCancelAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sizeSummary = when {
        queue.totalBytes > 0L -> "${formatFileSize(queue.bytesDownloaded)} / ${formatFileSize(queue.totalBytes)}"
        queue.bytesDownloaded > 0L -> formatFileSize(queue.bytesDownloaded)
        else -> null
    }
    val separator = stringResource(R.string.download_meta_separator)

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(64.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularWavyProgressIndicator(
                        progress = { queue.progress },
                        modifier = Modifier.fillMaxSize(),
                        amplitude = { if (queue.allPaused || queue.activeCount == 0) 0f else 1f },
                    )
                    Text(
                        text = stringResource(R.string.download_progress_percent, queue.percent),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.n_downloads_active,
                            queue.activeCount,
                            queue.activeCount,
                        ),
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitle = buildList {
                        when {
                            queue.allPaused -> add(stringResource(R.string.download_paused_state))
                            queue.pausedCount > 0 -> add(stringResource(R.string.ongoing_downloads_active_count, queue.activeCount, queue.pausedCount))
                            else -> add(stringResource(R.string.ongoing_downloads_subtitle))
                        }
                        if (sizeSummary != null) add(sizeSummary)
                    }.joinToString(separator)
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (queue.failedCount > 0) {
                        Text(
                            text = pluralStringResource(R.plurals.n_downloads_failed, queue.failedCount, queue.failedCount),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (queue.activeCount > 0 || queue.pausedCount > 0) {
                    FilledTonalButton(
                        onClick = if (queue.allPaused) onResumeAll else onPauseAll,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.testTag(if (queue.allPaused) "ongoing_resume_all_button" else "ongoing_pause_all_button"),
                    ) {
                        Icon(
                            painter = painterResource(if (queue.allPaused) R.drawable.play else R.drawable.pause),
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                        )
                        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                        Text(stringResource(if (queue.allPaused) R.string.resume_all else R.string.pause_all))
                    }
                }
                if (queue.failedCount > 0 && !queue.allPaused) {
                    OutlinedButton(
                        onClick = onRetryFailed,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.replay),
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                        )
                        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                        Text(stringResource(R.string.retry_failed_downloads))
                    }
                }
                if (queue.finishedExportCount > 0) {
                    OutlinedButton(
                        onClick = onClearFinished,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.testTag("ongoing_downloads_clear_finished"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.clear_all),
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                        )
                        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                        Text(stringResource(R.string.clear_finished))
                    }
                }
                if (queue.hasOngoing || queue.failedCount > 0) {
                    TextButton(
                        onClick = onCancelAll,
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("ongoing_cancel_all_button"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.close),
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                        )
                        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                        Text(stringResource(R.string.cancel_all))
                    }
                }
            }
        }
    }
}

@Composable
internal fun DownloadSectionHeader(
    section: DownloadSectionUiModel,
    inProgress: Boolean,
    selectionActive: Boolean,
    hasFinishedInSection: Boolean,
    onPauseSection: () -> Unit,
    onResumeSection: () -> Unit,
    onPlaySection: (Boolean) -> Unit,
    onSelectSection: () -> Unit,
    onClearFinished: () -> Unit,
    onRequestRemoveSection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val separator = stringResource(R.string.download_meta_separator)
    val summary = if (inProgress) {
        val sizePart = if (section.totalBytes > 0L) {
            "${formatFileSize(section.bytesDownloaded)} / ${formatFileSize(section.totalBytes)}"
        } else {
            pluralStringResource(R.plurals.n_song, section.entries.size, section.entries.size)
        }
        if (section.paused) {
            stringResource(R.string.download_paused_progress, section.percent)
        } else {
            stringResource(R.string.download_progress_summary, section.percent, sizePart)
        }
    } else {
        val countText = when (section.category) {
            DownloadFilterCategory.ALBUMS -> pluralStringResource(R.plurals.n_album, section.entries.size, section.entries.size)
            else -> pluralStringResource(R.plurals.n_song, section.entries.size, section.entries.size)
        }
        listOf(countText, formatFileSize(section.entries.sumOf { it.sizeBytes })).joinToString(separator)
    }

    Row(
        modifier = modifier.padding(start = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(section.category.iconRes()),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(section.category.titleRes()),
                style = MaterialTheme.typography.titleMediumEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!selectionActive) {
            var expanded by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { expanded = true }) {
                    Icon(
                        painter = painterResource(R.drawable.more_vert),
                        contentDescription = stringResource(R.string.more_options),
                    )
                }
                MaterialTheme(
                    shapes = MaterialTheme.shapes.copy(extraSmall = RoundedCornerShape(16.dp))
                ) {
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        modifier = Modifier.widthIn(min = 172.dp),
                    ) {
                        if (inProgress) {
                            DownloadMenuAction(
                                icon = if (section.paused) R.drawable.play else R.drawable.pause,
                                label = stringResource(if (section.paused) R.string.resume_all else R.string.pause_all),
                                onClick = {
                                    expanded = false
                                    if (section.paused) onResumeSection() else onPauseSection()
                                },
                            )
                            if (hasFinishedInSection) {
                                DownloadMenuAction(
                                    icon = R.drawable.clear_all,
                                    label = stringResource(R.string.clear_finished),
                                    onClick = {
                                        expanded = false
                                        onClearFinished()
                                    },
                                )
                            }
                        } else {
                            DownloadMenuAction(
                                icon = R.drawable.play,
                                label = stringResource(R.string.play),
                                onClick = {
                                    expanded = false
                                    onPlaySection(false)
                                },
                            )
                            DownloadMenuAction(
                                icon = R.drawable.shuffle,
                                label = stringResource(R.string.shuffle),
                                onClick = {
                                    expanded = false
                                    onPlaySection(true)
                                },
                            )
                        }
                        DownloadMenuAction(
                            icon = R.drawable.select_all,
                            label = stringResource(R.string.select),
                            onClick = {
                                expanded = false
                                onSelectSection()
                            },
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                        DownloadMenuAction(
                            icon = if (inProgress) R.drawable.close else R.drawable.delete,
                            label = stringResource(if (inProgress) R.string.cancel_all else R.string.remove_all_downloads),
                            destructive = true,
                            onClick = {
                                expanded = false
                                onRequestRemoveSection()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadMenuAction(
    icon: Int,
    label: String,
    onClick: () -> Unit,
    destructive: Boolean = false,
) {
    DropdownMenuItem(
        text = { Text(label) },
        onClick = onClick,
        leadingIcon = { Icon(painterResource(icon), contentDescription = null) },
        colors = if (destructive) {
            MenuDefaults.itemColors(
                textColor = MaterialTheme.colorScheme.error,
                leadingIconColor = MaterialTheme.colorScheme.error,
            )
        } else {
            MenuDefaults.itemColors()
        },
        modifier = Modifier
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .clip(CircleShape),
    )
}

@Composable
internal fun DownloadedEntryRow(
    entry: DownloadEntryUiModel,
    index: Int,
    count: Int,
    selected: Boolean,
    selectionActive: Boolean,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onOpen: () -> Unit,
    onPlay: (Boolean) -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleSelection: () -> Unit,
    onRequestRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SegmentedListItem(
        selected = selected,
        onClick = { if (selectionActive) onToggleSelection() else onOpen() },
        onLongClick = onToggleSelection,
        onLongClickLabel = stringResource(R.string.select_download),
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        ),
        leadingContent = {
            DownloadArtwork(
                thumbnailUrl = entry.thumbnailUrl,
                placeholder = entry.placeholderIcon(),
                selected = selected,
                size = 56.dp,
            )
        },
        supportingContent = {
            Text(
                text = entry.downloadedMeta(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = if (selectionActive) {
            null
        } else {
            {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (entry.children.isNotEmpty()) {
                        val rotation by animateFloatAsState(
                            targetValue = if (expanded) 180f else 0f,
                            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                            label = "downloadExpandRotation",
                        )
                        IconButton(onClick = onToggleExpanded) {
                            Icon(
                                painter = painterResource(R.drawable.expand_more),
                                contentDescription = stringResource(
                                    if (expanded) R.string.hide_download_tracks else R.string.show_download_tracks
                                ),
                                modifier = Modifier.graphicsLayer { rotationZ = rotation },
                            )
                        }
                    }
                    var menuExpanded by remember { mutableStateOf(false) }
                    val isCollection = entry.destinationRoute != null
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                painter = painterResource(R.drawable.more_vert),
                                contentDescription = stringResource(R.string.more_options),
                            )
                        }
                        MaterialTheme(
                            shapes = MaterialTheme.shapes.copy(extraSmall = RoundedCornerShape(16.dp))
                        ) {
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                modifier = Modifier.widthIn(min = 172.dp),
                            ) {
                                DownloadMenuAction(
                                    icon = R.drawable.play,
                                    label = stringResource(R.string.play),
                                    onClick = {
                                        menuExpanded = false
                                        onPlay(false)
                                    },
                                )
                                if (isCollection) {
                                    DownloadMenuAction(
                                        icon = R.drawable.shuffle,
                                        label = stringResource(R.string.shuffle),
                                        onClick = {
                                            menuExpanded = false
                                            onPlay(true)
                                        },
                                    )
                                }
                                DownloadMenuAction(
                                    icon = R.drawable.playlist_play,
                                    label = stringResource(R.string.play_next),
                                    onClick = {
                                        menuExpanded = false
                                        onPlayNext()
                                    },
                                )
                                DownloadMenuAction(
                                    icon = R.drawable.queue_music,
                                    label = stringResource(R.string.add_to_queue),
                                    onClick = {
                                        menuExpanded = false
                                        onAddToQueue()
                                    },
                                )
                                DownloadMenuAction(
                                    icon = R.drawable.select_all,
                                    label = stringResource(R.string.select_download),
                                    onClick = {
                                        menuExpanded = false
                                        onToggleSelection()
                                    },
                                )
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                                DownloadMenuAction(
                                    icon = R.drawable.delete,
                                    label = stringResource(R.string.remove_download),
                                    destructive = true,
                                    onClick = {
                                        menuExpanded = false
                                        onRequestRemove()
                                    },
                                )
                            }
                        }
                    }
                }
            }
        },
    ) {
        Text(
            text = entry.title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun DownloadChildRow(
    child: DownloadEntryUiModel,
    index: Int,
    count: Int,
    onPlay: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SegmentedListItem(
        selected = false,
        onClick = onPlay,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        leadingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(16.dp))
                DownloadArtwork(
                    thumbnailUrl = child.thumbnailUrl,
                    placeholder = R.drawable.music_note,
                    selected = false,
                    size = 40.dp,
                )
            }
        },
        supportingContent = {
            Text(
                text = child.downloadedMeta(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            IconButton(onClick = onRemove) {
                Icon(
                    painter = painterResource(R.drawable.delete),
                    contentDescription = stringResource(R.string.remove_download),
                )
            }
        },
    ) {
        Text(
            text = child.title,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun ProgressEntryRow(
    entry: DownloadEntryUiModel,
    index: Int,
    count: Int,
    selected: Boolean,
    selectionActive: Boolean,
    onOpen: () -> Unit,
    onToggleSelection: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val status = entry.progressStatusLabel()
    val indicatorColor = when {
        entry.failed -> MaterialTheme.colorScheme.error
        entry.completed -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }
    val statusTextColor = when {
        entry.failed -> MaterialTheme.colorScheme.error
        entry.completed -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    SegmentedListItem(
        selected = selected,
        onClick = { if (selectionActive) onToggleSelection() else onOpen() },
        onLongClick = onToggleSelection,
        onLongClickLabel = stringResource(R.string.select_download),
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        ),
        leadingContent = {
            DownloadArtwork(
                thumbnailUrl = entry.thumbnailUrl,
                placeholder = entry.placeholderIcon(),
                selected = selected,
                size = 56.dp,
            )
        },
        supportingContent = {
            Column(
                modifier = Modifier.padding(top = 2.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                entry.supportingText?.takeIf { it.isNotBlank() }?.let { supportingText ->
                    Text(
                        text = supportingText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelMedium,
                    color = statusTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!entry.removing && !entry.completed) {
                    if (entry.hasDeterminateProgress || entry.paused || entry.failed) {
                        LinearWavyProgressIndicator(
                            progress = { entry.progress },
                            modifier = Modifier.fillMaxWidth(),
                            color = indicatorColor,
                            amplitude = { if (entry.paused || entry.failed) 0f else 1f },
                        )
                    } else {
                        LinearWavyProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = indicatorColor,
                        )
                    }
                }
            }
        },
        trailingContent = if (selectionActive) {
            null
        } else {
            {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val showActionBtn = !entry.removing && !entry.completed
                    if (showActionBtn) {
                        val halted = entry.paused || entry.failed
                        FilledTonalIconButton(
                            onClick = { if (halted) onResume() else onPause() },
                            shapes = IconButtonDefaults.shapes(),
                        ) {
                            Icon(
                                painter = painterResource(
                                    when {
                                        entry.failed -> R.drawable.replay
                                        entry.paused -> R.drawable.play
                                        else -> R.drawable.pause
                                    }
                                ),
                                contentDescription = stringResource(
                                    when {
                                        entry.failed -> R.string.retry
                                        entry.paused -> R.string.resume_download
                                        else -> R.string.pause_download
                                    }
                                ),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    if (!entry.removing) {
                        IconButton(onClick = onCancel) {
                            Icon(
                                painter = painterResource(R.drawable.close),
                                contentDescription = stringResource(R.string.cancel_download),
                            )
                        }
                    }
                }
            }
        },
    ) {
        Text(
            text = entry.title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun DownloadArtwork(
    thumbnailUrl: String?,
    placeholder: Int,
    selected: Boolean,
    size: Dp,
) {
    val selectedShape = MaterialShapes.Cookie9Sided.toShape()

    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = thumbnailUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            placeholder = painterResource(placeholder),
            error = painterResource(placeholder),
            modifier = Modifier
                .fillMaxSize()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        )
        AnimatedVisibility(
            visible = selected,
            enter = scaleIn(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
            exit = scaleOut(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(selectedShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.check),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(size * 0.45f),
                )
            }
        }
    }
}

@Composable
internal fun DownloadEmptyState(
    icon: Int,
    title: String,
    body: String?,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialShapes.Cookie9Sided.toShape()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(shape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(40.dp),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        body?.let { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (actionLabel != null && onAction != null) {
            FilledTonalButton(
                onClick = onAction,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.padding(top = 4.dp),
            ) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
internal fun DownloadSelectionToolbar(
    inProgress: Boolean,
    onPlaySelection: (Boolean) -> Unit,
    onPlaySelectionNext: () -> Unit,
    onAddSelectionToQueue: () -> Unit,
    onPauseSelection: () -> Unit,
    onResumeSelection: () -> Unit,
    onRequestRemoveSelection: () -> Unit,
) {
    HorizontalFloatingToolbar(
        expanded = true,
        floatingActionButton = {
            FloatingToolbarDefaults.VibrantFloatingActionButton(
                onClick = onRequestRemoveSelection,
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ) {
                Icon(
                    painter = painterResource(if (inProgress) R.drawable.close else R.drawable.delete),
                    contentDescription = stringResource(if (inProgress) R.string.cancel_downloads_action else R.string.remove_download),
                )
            }
        },
        colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
            toolbarContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        if (inProgress) {
            DownloadToolbarAction(R.drawable.pause, stringResource(R.string.pause_download), onPauseSelection)
            DownloadToolbarAction(R.drawable.play, stringResource(R.string.resume_download), onResumeSelection)
        } else {
            DownloadToolbarAction(R.drawable.play, stringResource(R.string.play)) { onPlaySelection(false) }
            DownloadToolbarAction(R.drawable.shuffle, stringResource(R.string.shuffle)) { onPlaySelection(true) }
            DownloadToolbarAction(R.drawable.playlist_play, stringResource(R.string.play_next), onPlaySelectionNext)
            DownloadToolbarAction(R.drawable.queue_music, stringResource(R.string.add_to_queue), onAddSelectionToQueue)
        }
    }
}

@Composable
private fun DownloadToolbarAction(
    icon: Int,
    label: String,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        shapes = IconButtonDefaults.shapes(),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = label,
        )
    }
}

@Composable
internal fun DownloadRemovalDialog(
    confirmation: DownloadRemovalConfirmation,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cancels = confirmation.cancelsActiveDownloads
    val message = when (confirmation) {
        is DownloadRemovalConfirmation.Entry -> {
            if (cancels) {
                stringResource(R.string.cancel_download_confirm_message, confirmation.entry.title)
            } else {
                stringResource(R.string.remove_download_confirm)
            }
        }
        is DownloadRemovalConfirmation.Section -> {
            stringResource(if (cancels) R.string.cancel_download_section_confirm else R.string.remove_download_section_confirm)
        }
        is DownloadRemovalConfirmation.Selection -> {
            val count = confirmation.entries.size
            pluralStringResource(
                if (cancels) R.plurals.cancel_downloads_selection_confirm else R.plurals.remove_downloads_selection_confirm,
                count,
                count,
            )
        }
        is DownloadRemovalConfirmation.Queue -> {
            stringResource(R.string.cancel_all_downloads_confirm)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                painter = painterResource(if (cancels) R.drawable.close else R.drawable.delete),
                contentDescription = null,
            )
        },
        title = {
            Text(stringResource(if (cancels) R.string.cancel_downloads_title else R.string.remove_download))
        },
        text = { Text(message) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text(stringResource(if (cancels) R.string.cancel_downloads_action else R.string.delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(if (cancels) R.string.keep_downloading else android.R.string.cancel))
            }
        },
    )
}

@Composable
private fun DownloadEntryUiModel.downloadedMeta(): String {
    val separator = stringResource(R.string.download_meta_separator)
    return buildList {
        supportingText?.takeIf { it.isNotBlank() }?.let(::add)
        if (destinationRoute != null) add(pluralStringResource(R.plurals.n_song, totalCount, totalCount))
        durationSeconds?.takeIf { it > 0 }?.let { seconds -> add(makeTimeString(seconds * 1_000L)) }
        if (sizeBytes > 0L) add(formatFileSize(sizeBytes))
    }.joinToString(separator)
}

@Composable
private fun DownloadEntryUiModel.progressStatusLabel(): String {
    val separator = stringResource(R.string.download_meta_separator)
    return when (val p = payload) {
        is DownloadEntryPayload.OfflineSong -> {
            val sizeText = when {
                totalBytes > 0L -> "${formatFileSize(sizeBytes)} / ${formatFileSize(totalBytes)}"
                sizeBytes > 0L -> formatFileSize(sizeBytes)
                else -> null
            }
            when (p.download.state) {
                Download.STATE_FAILED -> stringResource(R.string.download_failed_state)
                Download.STATE_STOPPED -> stringResource(R.string.download_paused_progress, percent)
                Download.STATE_REMOVING -> stringResource(R.string.removing)
                Download.STATE_QUEUED -> stringResource(R.string.download_waiting_state)
                else -> {
                    val base = if (hasDeterminateProgress) {
                        stringResource(R.string.download_progress_percent, percent)
                    } else {
                        stringResource(R.string.downloading)
                    }
                    if (sizeText != null) listOf(base, sizeText).joinToString(separator) else base
                }
            }
        }
        is DownloadEntryPayload.SingleExport -> {
            val task = p.task
            val phaseLabel = when (task.state) {
                ExportState.FETCHING -> stringResource(R.string.securing_stream)
                ExportState.PAUSED -> stringResource(R.string.download_paused_progress, percent)
                ExportState.SUCCESS -> stringResource(R.string.success_saved)
                ExportState.ERROR -> task.errorMessage.ifBlank { stringResource(R.string.export_failed) }
                ExportState.QUALITY_UNAVAILABLE -> stringResource(R.string.quality_unavailable)
                ExportState.DOWNLOADING -> when (task.phase) {
                    ExportPhase.FETCHING_STREAM -> stringResource(R.string.securing_stream)
                    ExportPhase.DOWNLOADING -> stringResource(R.string.downloading)
                    ExportPhase.PROCESSING_AUDIO -> stringResource(R.string.export_phase_processing)
                    ExportPhase.ENCODING_MP3 -> stringResource(R.string.export_phase_encoding_mp3)
                    ExportPhase.EMBEDDING_METADATA -> stringResource(R.string.export_phase_embedding)
                    ExportPhase.SAVING_TO_MEDIASTORE -> stringResource(R.string.export_phase_saving)
                }
                ExportState.IDLE -> ""
            }
            val sizeText = when {
                totalBytes > 0L && task.state != ExportState.SUCCESS && task.phase == ExportPhase.DOWNLOADING ->
                    "${formatFileSize(sizeBytes)} / ${formatFileSize(totalBytes)}"
                totalBytes > 0L -> formatFileSize(totalBytes)
                else -> null
            }
            buildList {
                if (phaseLabel.isNotBlank()) add(phaseLabel)
                if (hasDeterminateProgress && task.isActive) add(stringResource(R.string.download_progress_percent, percent))
                if (sizeText != null) add(sizeText)
            }.joinToString(separator)
        }
        is DownloadEntryPayload.BatchExport -> {
            val task = p.task
            val status = when (task.state) {
                BatchExportState.RUNNING -> stringResource(R.string.batch_export_progress_count, task.currentIndex, task.totalToExport)
                BatchExportState.PAUSED -> stringResource(R.string.download_paused_progress, percent)
                BatchExportState.COMPLETE -> when {
                    task.wasCancelled -> stringResource(R.string.batch_export_cancelled_title)
                    task.failedTracks.isEmpty() -> stringResource(R.string.batch_export_complete_title)
                    else -> stringResource(R.string.batch_export_partial_title)
                }
                BatchExportState.CONFIGURE -> ""
            }
            if (task.isActive) {
                listOf(status, stringResource(R.string.download_progress_percent, percent)).joinToString(separator)
            } else {
                status
            }
        }
        is DownloadEntryPayload.OfflineAlbum -> ""
    }
}
