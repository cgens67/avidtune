package com.cgens67.avidtune.ui.screens.search.suggestions

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.cgens67.avidtune.R
import com.cgens67.avidtune.rememberAppSystemBarsInsets

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun TrendingLandscapeContent(
    listState: LazyListState,
    resolvedRegionName: String,
    resolvedRegionCode: String,
    playerBottom: Dp,
    selectedFilter: TrendingCategoryFilter,
    onSelectFilter: (TrendingCategoryFilter) -> Unit,
    isLoading: Boolean,
    isTracksLoading: Boolean,
    isAlbumsLoading: Boolean,
    isVideosLoading: Boolean,
    hasAnyContent: Boolean,
    suggestionTracks: List<SuggestionTrack>?,
    suggestionArtists: List<SuggestionArtist>?,
    suggestionAlbums: List<SuggestionAlbum>?,
    suggestionVideos: List<SuggestionTrack>?,
    onTrackClick: (SuggestionTrack) -> Unit,
    onShuffleClick: () -> Unit,
    onMoreSongsClick: () -> Unit,
    onArtistClick: (SuggestionArtist) -> Unit,
    onAlbumClick: (SuggestionAlbum) -> Unit,
    onMoreAlbumsClick: () -> Unit,
    onVideoClick: (SuggestionTrack) -> Unit,
    onMoreVideosClick: () -> Unit,
    onRefreshClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(rememberAppSystemBarsInsets().only(WindowInsetsSides.Horizontal))
            .padding(horizontal = 20.dp)
    ) {
        val availableHeight = maxHeight
        val isCompactHeight = availableHeight < 480.dp
        val railWeight = if (maxWidth >= 900.dp) 0.32f else 0.36f
        val contentWeight = 1f - railWeight

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Left editorial rail: #1 hero card, category navigation rail, shuffle action
            Column(
                modifier = Modifier
                    .weight(railWeight)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 8.dp, bottom = playerBottom + 20.dp),
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 10.dp else 14.dp)
            ) {
                val heroHeight = if (isCompactHeight) {
                    (availableHeight * 0.42f).coerceIn(118.dp, 184.dp)
                } else {
                    (availableHeight * 0.44f).coerceIn(200.dp, 310.dp)
                }

                suggestionTracks?.firstOrNull()?.let { topTrack ->
                    TrendingLandscapeHeroCard(
                        regionName = resolvedRegionName,
                        topTrack = topTrack,
                        compact = isCompactHeight,
                        cardHeight = heroHeight,
                        onClick = { onTrackClick(topTrack) }
                    )
                }

                TrendingLandscapeFilterRail(
                    selected = selectedFilter,
                    onSelect = onSelectFilter,
                    compact = isCompactHeight,
                    songsCount = suggestionTracks?.size,
                    albumsCount = suggestionAlbums?.size,
                    videosCount = suggestionVideos?.size,
                )

                if (!suggestionTracks.isNullOrEmpty()) {
                    FilledTonalButton(
                        onClick = onShuffleClick,
                        shapes = ButtonDefaults.shapes(
                            shape = RoundedCornerShape(16.dp),
                            pressedShape = CircleShape
                        ),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("trending_landscape_shuffle_button")
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.shuffle),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.shuffle),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Right adaptive multi-column charts pane
            BoxWithConstraints(
                modifier = Modifier
                    .weight(contentWeight)
                    .fillMaxHeight()
            ) {
                val albumColumns = when {
                    maxWidth >= 700.dp -> 4
                    maxWidth >= 420.dp -> 3
                    else -> 2
                }
                val videoColumns = if (maxWidth >= 400.dp) 2 else 1

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("trending_landscape_list"),
                    contentPadding = PaddingValues(top = 8.dp, bottom = playerBottom + 32.dp)
                ) {
                    trendingLandscapeItems(
                        isLoading = isLoading,
                        isTracksLoading = isTracksLoading,
                        isAlbumsLoading = isAlbumsLoading,
                        isVideosLoading = isVideosLoading,
                        hasAnyContent = hasAnyContent,
                        selectedFilter = selectedFilter,
                        resolvedRegionCode = resolvedRegionCode,
                        albumColumns = albumColumns,
                        videoColumns = videoColumns,
                        suggestionTracks = suggestionTracks,
                        suggestionArtists = suggestionArtists,
                        suggestionAlbums = suggestionAlbums,
                        suggestionVideos = suggestionVideos,
                        onTrackClick = onTrackClick,
                        onMoreSongsClick = onMoreSongsClick,
                        onArtistClick = onArtistClick,
                        onAlbumClick = onAlbumClick,
                        onMoreAlbumsClick = onMoreAlbumsClick,
                        onVideoClick = onVideoClick,
                        onMoreVideosClick = onMoreVideosClick,
                        onRefreshClick = onRefreshClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun TrendingLandscapeHeroCard(
    regionName: String,
    topTrack: SuggestionTrack,
    compact: Boolean,
    cardHeight: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryGlow = MaterialTheme.colorScheme.primary
    val containerColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(cardHeight)
            .testTag("trending_landscape_spotlight")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!topTrack.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = topTrack.thumbnailUrl,
                    contentDescription = topTrack.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.tertiaryContainer,
                                )
                            )
                        )
                ) {
                    Icon(
                        painter = painterResource(R.drawable.trending_up),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.size(56.dp)
                    )
                }
            }

            // Atmospheric scrim + subtle corner primary tint
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.28f),
                            0.42f to Color.Black.copy(alpha = 0.14f),
                            0.74f to Color.Black.copy(alpha = 0.62f),
                            1f to Color.Black.copy(alpha = 0.88f),
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(primaryGlow.copy(alpha = 0.24f), Color.Transparent),
                            radius = 520f
                        )
                    )
            )

            // Top badges: #1 + region pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Text(
                        text = "#1",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.45f),
                    contentColor = Color.White,
                    modifier = Modifier.border(
                        width = 0.75.dp,
                        color = Color.White.copy(alpha = 0.18f),
                        shape = CircleShape
                    )
                ) {
                    Text(
                        text = regionName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // Bottom title / artist + 48dp Play action button
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = topTrack.title,
                        style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = if (compact) 1 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = topTrack.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.play),
                        contentDescription = stringResource(R.string.play),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TrendingLandscapeFilterRail(
    selected: TrendingCategoryFilter,
    onSelect: (TrendingCategoryFilter) -> Unit,
    compact: Boolean,
    songsCount: Int?,
    albumsCount: Int?,
    videosCount: Int?,
) {
    val entries = listOf(
        FilterRailEntry(
            filter = TrendingCategoryFilter.ALL,
            label = stringResource(R.string.filter_all),
            iconRes = R.drawable.grid_view,
            count = null
        ),
        FilterRailEntry(
            filter = TrendingCategoryFilter.SONGS,
            label = stringResource(R.string.songs),
            iconRes = R.drawable.music_note,
            count = songsCount
        ),
        FilterRailEntry(
            filter = TrendingCategoryFilter.ALBUMS,
            label = stringResource(R.string.albums),
            iconRes = R.drawable.album,
            count = albumsCount
        ),
        FilterRailEntry(
            filter = TrendingCategoryFilter.VIDEOS,
            label = stringResource(R.string.videos),
            iconRes = R.drawable.slow_motion_video,
            count = videosCount
        ),
    )

    if (compact) {
        // 2x2 grid keeps every category completely visible without scrolling on short phones.
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            entries.chunked(2).forEach { rowEntries ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowEntries.forEach { entry ->
                        FilterRailPill(
                            entry = entry,
                            isSelected = selected == entry.filter,
                            compact = true,
                            onClick = { onSelect(entry.filter) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                entries.forEach { entry ->
                    FilterRailPill(
                        entry = entry,
                        isSelected = selected == entry.filter,
                        compact = false,
                        onClick = { onSelect(entry.filter) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

private data class FilterRailEntry(
    val filter: TrendingCategoryFilter,
    val label: String,
    val iconRes: Int,
    val count: Int?,
)

@Composable
private fun FilterRailPill(
    entry: FilterRailEntry,
    isSelected: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor by animateColorAsState(
        targetValue = when {
            isSelected -> MaterialTheme.colorScheme.secondaryContainer
            compact -> MaterialTheme.colorScheme.surfaceContainerLow
            else -> Color.Transparent
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "rail_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "rail_fg"
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (isSelected) 16.dp else 12.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "rail_corner"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(cornerRadius))
            .background(bgColor)
            .clickable(onClick = onClick)
            .semantics {
                role = Role.RadioButton
                this.selected = isSelected
            }
            .testTag("trending_filter_${entry.filter.name.lowercase()}")
            .padding(horizontal = if (compact) 10.dp else 14.dp, vertical = 10.dp)
    ) {
        Icon(
            painter = painterResource(entry.iconRes),
            contentDescription = null,
            tint = if (isSelected) MaterialTheme.colorScheme.primary else contentColor,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = entry.label,
            style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!compact && entry.count != null && entry.count > 0) {
            Surface(
                shape = CircleShape,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                }
            ) {
                Text(
                    text = entry.count.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun LazyListScope.trendingLandscapeItems(
    isLoading: Boolean,
    isTracksLoading: Boolean,
    isAlbumsLoading: Boolean,
    isVideosLoading: Boolean,
    hasAnyContent: Boolean,
    selectedFilter: TrendingCategoryFilter,
    resolvedRegionCode: String,
    albumColumns: Int,
    videoColumns: Int,
    suggestionTracks: List<SuggestionTrack>?,
    suggestionArtists: List<SuggestionArtist>?,
    suggestionAlbums: List<SuggestionAlbum>?,
    suggestionVideos: List<SuggestionTrack>?,
    onTrackClick: (SuggestionTrack) -> Unit,
    onMoreSongsClick: () -> Unit,
    onArtistClick: (SuggestionArtist) -> Unit,
    onAlbumClick: (SuggestionAlbum) -> Unit,
    onMoreAlbumsClick: () -> Unit,
    onVideoClick: (SuggestionTrack) -> Unit,
    onMoreVideosClick: () -> Unit,
    onRefreshClick: () -> Unit,
) {
    when (selectedFilter) {
        TrendingCategoryFilter.ALL -> {
            if (isLoading && !hasAnyContent) {
                item(key = "land_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ContainedLoadingIndicator()
                    }
                }
                return
            }

            if (!hasAnyContent && !isLoading) {
                item(key = "land_empty") {
                    TrendingEmptyStateCard(
                        onRefreshClick = onRefreshClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp)
                    )
                }
                return
            }

            when {
                isTracksLoading && suggestionTracks.isNullOrEmpty() -> {
                    item(key = "land_songs_loading") {
                        TrendingSongsSectionHeader(trackCount = 0, horizontalInset = 0.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ContainedLoadingIndicator()
                        }
                    }
                }
                !suggestionTracks.isNullOrEmpty() -> {
                    item(key = "land_songs_pager") {
                        TrendingLandscapeSongsGridPager(
                            tracks = suggestionTracks,
                            onTrackClick = onTrackClick,
                            onMoreClick = onMoreSongsClick
                        )
                    }
                }
                else -> {
                    item(key = "land_songs_empty") {
                        TrendingSongsSectionHeader(trackCount = 0, horizontalInset = 0.dp)
                        TrendingSectionEmptyCard(
                            onRefreshClick = onRefreshClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp)
                        )
                    }
                }
            }

            suggestionArtists?.takeIf { it.isNotEmpty() }?.let { artists ->
                item(key = "land_artists") {
                    TopArtistsSection(
                        artists = artists,
                        horizontalInset = 0.dp,
                        onArtistClick = onArtistClick
                    )
                }
            }

            when {
                isAlbumsLoading && suggestionAlbums.isNullOrEmpty() -> {
                    item(key = "land_albums_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ContainedLoadingIndicator()
                        }
                    }
                }
                !suggestionAlbums.isNullOrEmpty() -> {
                    item(key = "land_albums_header") {
                        LandscapeSectionHeader(
                            title = stringResource(R.string.trending_albums),
                            onMoreClick = onMoreAlbumsClick
                        )
                    }
                    items(
                        items = suggestionAlbums.take(albumColumns * 2).chunked(albumColumns),
                        key = { row -> "land_album_row_${row.first().rank}" }
                    ) { rowAlbums ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowAlbums.forEach { album ->
                                TrendingAlbumGridCard(
                                    album = album,
                                    onClick = { onAlbumClick(album) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(albumColumns - rowAlbums.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                    item(key = "land_albums_more") {
                        Box(modifier = Modifier.padding(bottom = 14.dp)) {
                            ViewMoreAppleMusicCard(
                                shape = RoundedCornerShape(20.dp),
                                onClick = onMoreAlbumsClick
                            )
                        }
                    }
                }
            }

            when {
                isVideosLoading && suggestionVideos.isNullOrEmpty() -> {
                    item(key = "land_videos_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ContainedLoadingIndicator()
                        }
                    }
                }
                !suggestionVideos.isNullOrEmpty() -> {
                    item(key = "land_videos_header") {
                        LandscapeSectionHeader(
                            title = stringResource(R.string.trending_music_videos),
                            onMoreClick = onMoreVideosClick
                        )
                    }
                    items(
                        items = suggestionVideos.take(videoColumns * 2).chunked(videoColumns),
                        key = { row -> "land_video_row_${row.first().rank}" }
                    ) { rowVideos ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowVideos.forEach { video ->
                                TrendingVideoCard(
                                    video = video,
                                    onClick = { onVideoClick(video) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(16f / 9f)
                                )
                            }
                            repeat(videoColumns - rowVideos.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        TrendingCategoryFilter.SONGS -> {
            if (isTracksLoading && suggestionTracks.isNullOrEmpty()) {
                item(key = "land_songs_tab_loading") {
                    Box(Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) {
                        ContainedLoadingIndicator()
                    }
                }
                return
            }
            if (suggestionTracks.isNullOrEmpty()) {
                item(key = "land_songs_tab_empty") {
                    TrendingEmptyStateCard(
                        onRefreshClick = onRefreshClick,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                    )
                }
                return
            }
            item(key = "land_songs_tab_header") {
                TrendingSongsSectionHeader(trackCount = suggestionTracks.size, horizontalInset = 0.dp)
            }
            val songRows = suggestionTracks.chunked(2)
            items(
                items = songRows,
                key = { row -> "land_song_row_${row.first().rank}_${row.first().title}" }
            ) { rowTracks ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowTracks.forEach { track ->
                        Box(modifier = Modifier.weight(1f)) {
                            TrendingSongRow(
                                track = track,
                                shape = RoundedCornerShape(16.dp),
                                onClick = { onTrackClick(track) }
                            )
                        }
                    }
                    if (rowTracks.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
            item(key = "land_songs_tab_more") {
                Box(modifier = Modifier.padding(top = 6.dp, bottom = 14.dp)) {
                    ViewMoreAppleMusicCard(shape = RoundedCornerShape(20.dp), onClick = onMoreSongsClick)
                }
            }
        }

        TrendingCategoryFilter.ALBUMS -> {
            if (isAlbumsLoading && suggestionAlbums.isNullOrEmpty()) {
                item(key = "land_albums_tab_loading") {
                    Box(Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) {
                        ContainedLoadingIndicator()
                    }
                }
                return
            }
            if (suggestionAlbums.isNullOrEmpty()) {
                item(key = "land_albums_tab_empty") {
                    TrendingEmptyStateCard(
                        onRefreshClick = onRefreshClick,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                    )
                }
                return
            }
            item(key = "land_albums_tab_header") {
                LandscapeSectionHeader(
                    title = stringResource(R.string.trending_albums),
                    onMoreClick = onMoreAlbumsClick
                )
            }
            items(
                items = suggestionAlbums.chunked(albumColumns),
                key = { row -> "land_albums_tab_row_${row.first().rank}" }
            ) { rowAlbums ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowAlbums.forEach { album ->
                        TrendingAlbumGridCard(
                            album = album,
                            onClick = { onAlbumClick(album) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(albumColumns - rowAlbums.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
            item(key = "land_albums_tab_more") {
                Box(modifier = Modifier.padding(bottom = 14.dp)) {
                    ViewMoreAppleMusicCard(shape = RoundedCornerShape(20.dp), onClick = onMoreAlbumsClick)
                }
            }
        }

        TrendingCategoryFilter.VIDEOS -> {
            if (isVideosLoading && suggestionVideos.isNullOrEmpty()) {
                item(key = "land_videos_tab_loading") {
                    Box(Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) {
                        ContainedLoadingIndicator()
                    }
                }
                return
            }
            if (suggestionVideos.isNullOrEmpty()) {
                item(key = "land_videos_tab_empty") {
                    TrendingEmptyStateCard(
                        onRefreshClick = onRefreshClick,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                    )
                }
                return
            }
            item(key = "land_videos_tab_header") {
                LandscapeSectionHeader(
                    title = stringResource(R.string.trending_music_videos),
                    onMoreClick = onMoreVideosClick
                )
            }
            items(
                items = suggestionVideos.chunked(videoColumns),
                key = { row -> "land_videos_tab_row_${row.first().rank}" }
            ) { rowVideos ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowVideos.forEach { video ->
                        TrendingVideoCard(
                            video = video,
                            onClick = { onVideoClick(video) },
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(16f / 9f)
                        )
                    }
                    repeat(videoColumns - rowVideos.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
            item(key = "land_videos_tab_more") {
                Box(modifier = Modifier.padding(bottom = 14.dp)) {
                    ViewMoreAppleMusicCard(shape = RoundedCornerShape(20.dp), onClick = onMoreVideosClick)
                }
            }
        }
    }

    item(key = "land_footer") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.data_from_apple_music),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
            Text(
                text = "${stringResource(R.string.app_name)} • ${resolvedRegionCode.uppercase()}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
        }
    }
}

@Composable
private fun LandscapeSectionHeader(
    title: String,
    onMoreClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Surface(
            onClick = onMoreClick,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Text(
                text = stringResource(R.string.more),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun TrendingLandscapeSongsGridPager(
    tracks: List<SuggestionTrack>,
    onTrackClick: (SuggestionTrack) -> Unit,
    onMoreClick: () -> Unit,
) {
    val pageSize = 6
    val totalItems = tracks.size + 1
    val pagerState = rememberPagerState(pageCount = { (totalItems + pageSize - 1) / pageSize })

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.trending_songs),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = pluralStringResource(R.plurals.n_song, tracks.size, tracks.size),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            verticalAlignment = Alignment.Top,
            pageSpacing = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(tween(260, easing = FastOutSlowInEasing))
        ) { page ->
            val startIdx = page * pageSize
            val endIdx = minOf(startIdx + pageSize, totalItems)
            val indices = (startIdx until endIdx).toList()

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                indices.chunked(2).forEach { rowIndices ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowIndices.forEach { i ->
                            Box(modifier = Modifier.weight(1f)) {
                                if (i == tracks.size) {
                                    ViewMoreAppleMusicCard(
                                        shape = RoundedCornerShape(16.dp),
                                        onClick = onMoreClick
                                    )
                                } else {
                                    val track = tracks[i]
                                    TrendingSongRow(
                                        track = track,
                                        shape = RoundedCornerShape(16.dp),
                                        onClick = { onTrackClick(track) }
                                    )
                                }
                            }
                        }
                        if (rowIndices.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        if (pagerState.pageCount > 1) {
            Spacer(Modifier.height(10.dp))
            TrendingPagerDotsIndicator(
                pageCount = pagerState.pageCount,
                currentPage = pagerState.currentPage,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}
