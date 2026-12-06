package com.cgens67.avidtune.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.sp
import com.cgens67.avidtune.LocalPlayerAwareWindowInsets
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.GridThumbnailHeight
import com.cgens67.avidtune.ui.component.IconButton
import com.cgens67.avidtune.ui.component.LocalMenuState
import com.cgens67.avidtune.ui.component.SortHeader
import com.cgens67.avidtune.ui.component.YouTubeGridItem
import com.cgens67.avidtune.ui.component.shimmer.GridItemPlaceHolder
import com.cgens67.avidtune.ui.component.shimmer.ShimmerHost
import com.cgens67.avidtune.ui.menu.YouTubeAlbumMenu
import com.cgens67.avidtune.ui.utils.backToMain
import com.cgens67.avidtune.viewmodels.NewReleaseSort
import com.cgens67.avidtune.viewmodels.NewReleaseViewModel
import com.cgens67.innertube.models.AlbumType

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun NewReleaseScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    viewModel: NewReleaseViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val allReleases by viewModel.newReleaseAlbums.collectAsState()
    val filteredAlbums by viewModel.filteredAlbums.collectAsState()
    val selectedTypes by viewModel.selectedTypes.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()
    val typeCounts by viewModel.typeCounts.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val hasError by viewModel.hasError.collectAsState()

    val coroutineScope = rememberCoroutineScope()
    val pullRefreshState = rememberPullToRefreshState()
    var showSortMenu by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.new_release_albums),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain,
                        modifier = Modifier.testTag("new_releases_back_button"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.arrow_back),
                            contentDescription = stringResource(R.string.back),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                },
                actions = {
                    Box {
                        androidx.compose.material3.IconButton(
                            onClick = { showSortMenu = true },
                            modifier = Modifier.testTag("new_releases_sort_button"),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.tune),
                                contentDescription = stringResource(R.string.sort_recommended),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        MaterialTheme(
                            shapes = MaterialTheme.shapes.copy(extraSmall = RoundedCornerShape(16.dp))
                        ) {
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false },
                                modifier = Modifier.widthIn(min = 172.dp),
                            ) {
                                SortOptionRow(
                                    label = stringResource(R.string.sort_recommended),
                                    selected = sortOption == NewReleaseSort.RECOMMENDED,
                                    testTag = "sort_option_recommended",
                                    onClick = {
                                        viewModel.setSortOption(NewReleaseSort.RECOMMENDED)
                                        showSortMenu = false
                                    },
                                )
                                SortOptionRow(
                                    label = stringResource(R.string.sort_title),
                                    selected = sortOption == NewReleaseSort.TITLE_ASC,
                                    testTag = "sort_option_title",
                                    onClick = {
                                        viewModel.setSortOption(NewReleaseSort.TITLE_ASC)
                                        showSortMenu = false
                                    },
                                )
                                SortOptionRow(
                                    label = stringResource(R.string.sort_artist),
                                    selected = sortOption == NewReleaseSort.ARTIST_ASC,
                                    testTag = "sort_option_artist",
                                    onClick = {
                                        viewModel.setSortOption(NewReleaseSort.ARTIST_ASC)
                                        showSortMenu = false
                                    },
                                )
                                SortOptionRow(
                                    label = stringResource(R.string.sort_year),
                                    selected = sortOption == NewReleaseSort.YEAR_DESC,
                                    testTag = "sort_option_year",
                                    onClick = {
                                        viewModel.setSortOption(NewReleaseSort.YEAR_DESC)
                                        showSortMenu = false
                                    },
                                )
                            }
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { paddingValues ->
        val bottomPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues()
            .calculateBottomPadding() + 16.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pullToRefresh(
                    isRefreshing = isLoading && allReleases.isNotEmpty(),
                    state = pullRefreshState,
                    onRefresh = { viewModel.refresh() },
                ),
        ) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = GridThumbnailHeight + 24.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = paddingValues.calculateTopPadding() + 8.dp,
                    bottom = bottomPadding,
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(
                    key = "expressive_header",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        NewReleasesHeroCard(
                            totalCount = allReleases.size,
                            visibleCount = filteredAlbums.size,
                            typeCounts = typeCounts,
                            sortOption = sortOption,
                            onSortClick = { showSortMenu = true },
                        )

                        ReleaseTypeFilterBar(
                            selectedTypes = selectedTypes,
                            typeCounts = typeCounts,
                            onSelectAll = viewModel::clearTypeFilters,
                            onToggleType = viewModel::toggleType,
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SortHeader(
                                sortType = sortOption,
                                sortDescending = false,
                                onSortTypeChange = { viewModel.setSortOption(it) },
                                onSortDescendingChange = {},
                                sortTypeText = { sort ->
                                    when (sort) {
                                        NewReleaseSort.RECOMMENDED -> R.string.sort_recommended
                                        NewReleaseSort.TITLE_ASC -> R.string.sort_title
                                        NewReleaseSort.ARTIST_ASC -> R.string.sort_artist
                                        NewReleaseSort.YEAR_DESC -> R.string.sort_year
                                    }
                                },
                                showDescending = false,
                                modifier = Modifier.testTag("new_releases_sort_header"),
                            )
                        }
                    }
                }

                when {
                    isLoading && allReleases.isEmpty() -> {
                        items(8, key = { "shimmer_$it" }) {
                            ShimmerHost {
                                GridItemPlaceHolder(fillMaxWidth = true)
                            }
                        }
                    }

                    hasError && allReleases.isEmpty() -> {
                        item(
                            key = "error_state",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            ExpressiveEmptyOrErrorCard(
                                iconRes = R.drawable.error,
                                iconTint = MaterialTheme.colorScheme.error,
                                containerTint = MaterialTheme.colorScheme.errorContainer,
                                title = stringResource(R.string.load_failed_retry),
                                actionLabel = stringResource(R.string.retry),
                                testTag = "new_releases_retry_button",
                                onAction = { viewModel.refresh() },
                            )
                        }
                    }

                    filteredAlbums.isEmpty() -> {
                        item(
                            key = "empty_filter_state",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            ExpressiveEmptyOrErrorCard(
                                iconRes = R.drawable.album,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                containerTint = MaterialTheme.colorScheme.secondaryContainer,
                                title = stringResource(R.string.new_releases_empty_filter),
                                actionLabel = stringResource(R.string.reset_filters),
                                testTag = "new_releases_reset_filters_button",
                                onAction = { viewModel.clearTypeFilters() },
                            )
                        }
                    }

                    else -> {
                        items(
                            items = filteredAlbums,
                            key = { it.id },
                        ) { album ->
                            val resolvedType = album.type ?: AlbumType.ALBUM
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem(),
                            ) {
                                YouTubeGridItem(
                                    item = album,
                                    isActive = mediaMetadata?.album?.id == album.id,
                                    isPlaying = isPlaying,
                                    fillMaxWidth = true,
                                    coroutineScope = coroutineScope,
                                    modifier = Modifier
                                        .testTag("new_release_item_${album.id}")
                                        .combinedClickable(
                                            onClick = {
                                                navController.navigate("album/${album.id}")
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                menuState.show {
                                                    YouTubeAlbumMenu(
                                                        albumItem = album,
                                                        navController = navController,
                                                        onDismiss = menuState::dismiss,
                                                    )
                                                }
                                            },
                                        ),
                                )

                                Surface(
                                    shape = CircleShape,
                                    color = when (resolvedType) {
                                        AlbumType.SINGLE -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.92f)
                                        AlbumType.EP -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f)
                                        AlbumType.ALBUM -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.90f)
                                    },
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp),
                                ) {
                                    Text(
                                        text = when (resolvedType) {
                                            AlbumType.SINGLE -> stringResource(R.string.single_text)
                                            AlbumType.EP -> stringResource(R.string.ep_text)
                                            AlbumType.ALBUM -> stringResource(R.string.album_text)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = when (resolvedType) {
                                            AlbumType.SINGLE -> MaterialTheme.colorScheme.onTertiaryContainer
                                            AlbumType.EP -> MaterialTheme.colorScheme.onSecondaryContainer
                                            AlbumType.ALBUM -> MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            PullToRefreshDefaults.LoadingIndicator(
                state = pullRefreshState,
                isRefreshing = isLoading && allReleases.isNotEmpty(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = paddingValues.calculateTopPadding() + 4.dp),
            )
        }
    }
}

@Composable
private fun NewReleasesHeroCard(
    totalCount: Int,
    visibleCount: Int,
    typeCounts: Map<AlbumType, Int>,
    sortOption: NewReleaseSort,
    onSortClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.auto_awesome),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (totalCount > 0) {
                            pluralStringResource(R.plurals.n_album, visibleCount, visibleCount)
                        } else {
                            stringResource(R.string.new_release_albums)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.new_releases_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onSortClick)
                        .testTag("new_releases_hero_sort_badge"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = when (sortOption) {
                                NewReleaseSort.RECOMMENDED -> stringResource(R.string.sort_recommended)
                                NewReleaseSort.TITLE_ASC -> stringResource(R.string.sort_title)
                                NewReleaseSort.ARTIST_ASC -> stringResource(R.string.sort_artist)
                                NewReleaseSort.YEAR_DESC -> stringResource(R.string.sort_year)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            painter = painterResource(R.drawable.expand_more),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            if (totalCount > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CountPill(
                        label = stringResource(R.string.filter_albums),
                        count = typeCounts[AlbumType.ALBUM] ?: 0,
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    CountPill(
                        label = stringResource(R.string.filter_eps),
                        count = typeCounts[AlbumType.EP] ?: 0,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    CountPill(
                        label = stringResource(R.string.filter_singles),
                        count = typeCounts[AlbumType.SINGLE] ?: 0,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }
        }
    }
}

@Composable
private fun CountPill(
    label: String,
    count: Int,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
    ) {
        Text(
            text = "$label · $count",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ReleaseTypeFilterBar(
    selectedTypes: Set<AlbumType>,
    typeCounts: Map<AlbumType, Int>,
    onSelectAll: () -> Unit,
    onToggleType: (AlbumType) -> Unit,
) {
    val allSelected = selectedTypes.isEmpty()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        FilterSegmentButton(
            label = stringResource(R.string.filter_all),
            checked = allSelected,
            shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
            testTag = "new_release_filter_all",
            onClick = onSelectAll,
        )
        FilterSegmentButton(
            label = stringResource(R.string.filter_albums),
            checked = AlbumType.ALBUM in selectedTypes,
            shapes = ButtonGroupDefaults.connectedMiddleButtonShapes(),
            testTag = "new_release_filter_albums",
            enabled = (typeCounts[AlbumType.ALBUM] ?: 0) > 0 || AlbumType.ALBUM in selectedTypes,
            onClick = { onToggleType(AlbumType.ALBUM) },
        )
        FilterSegmentButton(
            label = stringResource(R.string.filter_eps),
            checked = AlbumType.EP in selectedTypes,
            shapes = ButtonGroupDefaults.connectedMiddleButtonShapes(),
            testTag = "new_release_filter_eps",
            enabled = (typeCounts[AlbumType.EP] ?: 0) > 0 || AlbumType.EP in selectedTypes,
            onClick = { onToggleType(AlbumType.EP) },
        )
        FilterSegmentButton(
            label = stringResource(R.string.filter_singles),
            checked = AlbumType.SINGLE in selectedTypes,
            shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
            testTag = "new_release_filter_singles",
            enabled = (typeCounts[AlbumType.SINGLE] ?: 0) > 0 || AlbumType.SINGLE in selectedTypes,
            onClick = { onToggleType(AlbumType.SINGLE) },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FilterSegmentButton(
    label: String,
    checked: Boolean,
    shapes: androidx.compose.material3.ToggleButtonShapes,
    testTag: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    ToggleButton(
        checked = checked,
        onCheckedChange = { onClick() },
        enabled = enabled,
        shapes = shapes,
        colors = ToggleButtonDefaults.toggleButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = Modifier
            .testTag(testTag)
            .semantics { role = Role.Checkbox },
    ) {
        AnimatedVisibility(
            visible = checked,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.check),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
        }
        Text(
            text = label,
            maxLines = 1,
            fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@Composable
private fun SortOptionRow(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                fontSize = 16.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
            )
        },
        trailingIcon = {
            Icon(
                painter = painterResource(
                    if (selected) R.drawable.radio_button_checked
                    else R.drawable.radio_button_unchecked
                ),
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        onClick = onClick,
        modifier = Modifier
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(CircleShape)
            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
            .testTag(testTag),
    )
}

@Composable
private fun ExpressiveEmptyOrErrorCard(
    iconRes: Int,
    iconTint: Color,
    containerTint: Color,
    title: String,
    actionLabel: String,
    testTag: String,
    onAction: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(containerTint),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
            )
            FilledTonalButton(
                onClick = onAction,
                shape = CircleShape,
                modifier = Modifier.testTag(testTag),
            ) {
                Text(actionLabel)
            }
        }
    }
}