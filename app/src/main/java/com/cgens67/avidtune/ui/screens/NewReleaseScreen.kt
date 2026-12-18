package com.cgens67.avidtune.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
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

    val appSystemBars = com.cgens67.avidtune.rememberAppSystemBarsInsets()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = appSystemBars,
        topBar = {
            TopAppBar(
                windowInsets = appSystemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                title = {
                    Text(
                        text = stringResource(R.string.new_releases),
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
                            selectedTypes = selectedTypes,
                            typeCounts = typeCounts,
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
    selectedTypes: Set<AlbumType>,
    typeCounts: Map<AlbumType, Int>,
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
                    val countTitle = when {
                        totalCount == 0 -> stringResource(R.string.new_releases)
                        selectedTypes.size == 1 -> when (selectedTypes.first()) {
                            AlbumType.EP -> pluralStringResource(R.plurals.n_ep, visibleCount, visibleCount)
                            AlbumType.SINGLE -> pluralStringResource(R.plurals.n_single, visibleCount, visibleCount)
                            AlbumType.ALBUM -> pluralStringResource(R.plurals.n_album, visibleCount, visibleCount)
                        }
                        else -> {
                            val nonZeroTypes = AlbumType.entries.filter { (typeCounts[it] ?: 0) > 0 }
                            if (nonZeroTypes.size == 1 && selectedTypes.isEmpty()) {
                                when (nonZeroTypes.first()) {
                                    AlbumType.EP -> pluralStringResource(R.plurals.n_ep, visibleCount, visibleCount)
                                    AlbumType.SINGLE -> pluralStringResource(R.plurals.n_single, visibleCount, visibleCount)
                                    AlbumType.ALBUM -> pluralStringResource(R.plurals.n_album, visibleCount, visibleCount)
                                }
                            } else {
                                pluralStringResource(R.plurals.n_release, visibleCount, visibleCount)
                            }
                        }
                    }
                    AnimatedContent(
                        targetState = countTitle,
                        transitionSpec = {
                            (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 3 })
                                .togetherWith(fadeOut(tween(150)) + slideOutVertically(tween(150)) { -it / 3 })
                                .using(SizeTransform(clip = false))
                        },
                        label = "new_releases_hero_count",
                    ) { titleText ->
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = stringResource(R.string.new_releases_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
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
        AnimatedContent(
            targetState = count,
            transitionSpec = {
                (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 3 })
                    .togetherWith(fadeOut(tween(150)) + slideOutVertically(tween(150)) { -it / 3 })
                    .using(SizeTransform(clip = false))
            },
            label = "count_pill_anim",
        ) { animatedCount ->
            Text(
                text = "$label · $animatedCount",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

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
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedReleaseFilterChip(
            label = stringResource(R.string.filter_all),
            checked = allSelected,
            testTag = "new_release_filter_all",
            onClick = onSelectAll,
        )
        AnimatedReleaseFilterChip(
            label = stringResource(R.string.filter_albums),
            checked = AlbumType.ALBUM in selectedTypes,
            testTag = "new_release_filter_albums",
            enabled = (typeCounts[AlbumType.ALBUM] ?: 0) > 0 || AlbumType.ALBUM in selectedTypes,
            onClick = { onToggleType(AlbumType.ALBUM) },
        )
        AnimatedReleaseFilterChip(
            label = stringResource(R.string.filter_eps),
            checked = AlbumType.EP in selectedTypes,
            testTag = "new_release_filter_eps",
            enabled = (typeCounts[AlbumType.EP] ?: 0) > 0 || AlbumType.EP in selectedTypes,
            onClick = { onToggleType(AlbumType.EP) },
        )
        AnimatedReleaseFilterChip(
            label = stringResource(R.string.filter_singles),
            checked = AlbumType.SINGLE in selectedTypes,
            testTag = "new_release_filter_singles",
            enabled = (typeCounts[AlbumType.SINGLE] ?: 0) > 0 || AlbumType.SINGLE in selectedTypes,
            onClick = { onToggleType(AlbumType.SINGLE) },
        )
    }
}

@Composable
private fun AnimatedReleaseFilterChip(
    label: String,
    checked: Boolean,
    testTag: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val containerColor by animateColorAsState(
        targetValue = when {
            !enabled -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.5f)
            checked -> MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = tween(220),
        label = "release_chip_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
            checked -> MaterialTheme.colorScheme.onSecondaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(220),
        label = "release_chip_fg",
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (checked) 12.dp else 20.dp,
        animationSpec = tween(220),
        label = "release_chip_radius",
    )

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        contentColor = contentColor,
        modifier = Modifier
            .testTag(testTag)
            .semantics { role = Role.Checkbox },
    ) {
        Row(
            modifier = Modifier
                .animateContentSize(animationSpec = tween(220, easing = FastOutSlowInEasing))
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedVisibility(
                visible = checked,
                enter = fadeIn(tween(180)) + expandHorizontally(tween(220)),
                exit = fadeOut(tween(140)) + shrinkHorizontally(tween(180)),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(R.drawable.check),
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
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