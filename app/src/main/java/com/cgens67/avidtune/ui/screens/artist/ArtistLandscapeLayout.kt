@file:OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalLayoutApi::class,
    ExperimentalMaterial3ExpressiveApi::class,
)

package com.cgens67.avidtune.ui.screens.artist

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.cgens67.avidtune.LocalPlayerAwareWindowInsets
import com.cgens67.avidtune.R
import com.cgens67.avidtune.db.entities.Artist
import com.cgens67.avidtune.db.entities.Song
import com.cgens67.avidtune.extensions.toMediaItem
import com.cgens67.avidtune.extensions.togglePlayPause
import com.cgens67.avidtune.models.MediaMetadata
import com.cgens67.avidtune.models.toMediaMetadata
import com.cgens67.avidtune.playback.PlayerConnection
import com.cgens67.avidtune.playback.queues.ListQueue
import com.cgens67.avidtune.playback.queues.YouTubeQueue
import com.cgens67.avidtune.rememberAppSystemBarsInsets
import com.cgens67.avidtune.ui.component.ArtistVideo
import com.cgens67.avidtune.ui.component.MenuState
import com.cgens67.avidtune.ui.component.SongListItem
import com.cgens67.avidtune.ui.component.YouTubeListItem
import com.cgens67.avidtune.ui.component.shimmer.ListItemPlaceHolder
import com.cgens67.avidtune.ui.component.shimmer.ShimmerHost
import com.cgens67.avidtune.ui.component.shimmer.TextPlaceholder
import com.cgens67.avidtune.ui.menu.SongMenu
import com.cgens67.avidtune.ui.menu.YouTubeAlbumMenu
import com.cgens67.avidtune.ui.menu.YouTubeArtistMenu
import com.cgens67.avidtune.ui.menu.YouTubePlaylistMenu
import com.cgens67.avidtune.ui.menu.YouTubeSongMenu
import com.cgens67.avidtune.ui.utils.resize
import com.cgens67.innertube.models.AlbumItem
import com.cgens67.innertube.models.ArtistItem
import com.cgens67.innertube.models.EpisodeItem
import com.cgens67.innertube.models.PlaylistItem
import com.cgens67.innertube.models.PodcastItem
import com.cgens67.innertube.models.SongItem
import com.cgens67.innertube.models.WatchEndpoint
import com.cgens67.innertube.models.YTItem
import com.cgens67.innertube.pages.ArtistPage
import com.cgens67.innertube.pages.ArtistSection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private data class ArtistJumpEntry(
    val key: String,
    val rawTitle: String,
    val targetIndex: Int,
)

@Composable
internal fun ArtistLandscapeContent(
    artistId: String,
    artistName: String,
    thumbnail: String?,
    artistVideoUrl: String?,
    artistPage: ArtistPage?,
    libraryArtist: Artist?,
    librarySongs: List<Song>,
    totalPlayCount: Int,
    isFetching: Boolean,
    enableDescriptions: Boolean,
    isDescriptionLoading: Boolean,
    artistDescription: String?,
    descriptionProvider: String?,
    isTranslated: Boolean,
    canTranslate: Boolean,
    onToggleTranslation: () -> Unit,
    onSubscribeClick: () -> Unit,
    mediaMetadata: MediaMetadata?,
    isPlaying: Boolean,
    lazyListState: LazyListState,
    navController: NavController,
    playerConnection: PlayerConnection,
    menuState: MenuState,
    haptic: HapticFeedback,
    coroutineScope: CoroutineScope,
    modifier: Modifier = Modifier,
) {
    val appSystemBarsInsets = rememberAppSystemBarsInsets()
    val statusBarTop = appSystemBarsInsets.asPaddingValues().calculateTopPadding()
    val awareBottom = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()
    val leftRailScrollState = rememberScrollState()

    val fromYourLibraryItems = remember(artistPage) {
        artistPage?.sections
            ?.filter { it.isFromYourLibrarySection() }
            ?.flatMap { it.items }
            ?.distinctBy { it.id }
            .orEmpty()
    }
    val topSongsSection = remember(artistPage) {
        artistPage?.sections?.firstOrNull { section ->
            !section.isFromYourLibrarySection() && section.items.all { it is SongItem }
        }
    }

    val jumpEntries = remember(librarySongs, fromYourLibraryItems, artistPage, topSongsSection) {
        buildList {
            var currentIndex = 0
            if (librarySongs.isNotEmpty() || fromYourLibraryItems.isNotEmpty()) {
                add(ArtistJumpEntry(key = "library", rawTitle = "", targetIndex = currentIndex))
                currentIndex += 1 + librarySongPreviewRowCount(librarySongs, fromYourLibraryItems)
                if (fromYourLibraryItems.any { it !is SongItem }) {
                    currentIndex += 1
                }
            }
            artistPage?.sections?.forEachIndexed { idx, section ->
                if (section.items.isNotEmpty() && !section.isFromYourLibrarySection()) {
                    add(
                        ArtistJumpEntry(
                            key = "section_$idx",
                            rawTitle = section.title,
                            targetIndex = currentIndex,
                        )
                    )
                    currentIndex += if (section === topSongsSection) {
                        1 + section.items.distinctBy { it.id }.chunked(2).size
                    } else {
                        2
                    }
                }
            }
        }
    }

    val activeJumpKey by remember(jumpEntries) {
        derivedStateOf {
            val firstVisible = lazyListState.firstVisibleItemIndex
            jumpEntries.lastOrNull { it.targetIndex <= firstVisible }?.key
                ?: jumpEntries.firstOrNull()?.key
        }
    }

    val surfaceColor = MaterialTheme.colorScheme.surface
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("artist_landscape_root"),
    ) {
        val isCompactHeight = maxHeight < 480.dp
        val isWideTablet = maxWidth >= 920.dp
        val railWeight = if (isWideTablet) 0.34f else 0.38f
        val contentWeight = 1f - railWeight
        val paneGap = if (isWideTablet) 24.dp else 20.dp
        val backdropWidthFraction = if (isWideTablet) 0.46f else 0.50f
        val heroSpacerHeight = (maxHeight * if (isCompactHeight) 0.24f else 0.36f)
            .coerceIn(76.dp, 260.dp)

        // Full-bleed ambient Artist Canvas / Hero Portrait spanning the entire left pane height
        if (!(isFetching && artistPage == null) && (!thumbnail.isNullOrBlank() || !artistVideoUrl.isNullOrBlank())) {
            ArtistLandscapeBackdrop(
                thumbnail = thumbnail,
                artistVideoUrl = artistVideoUrl,
                artistName = artistName,
                surfaceColor = surfaceColor,
                isRtl = isRtl,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth(backdropWidthFraction)
                    .fillMaxHeight()
                    .testTag("artist_landscape_canvas_backdrop"),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(appSystemBarsInsets.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(paneGap),
        ) {
            // Left Editorial Identity Rail floating over the full-bleed canvas
            Column(
                modifier = Modifier
                    .weight(railWeight)
                    .fillMaxHeight()
                    .verticalScroll(leftRailScrollState)
                    .padding(
                        top = statusBarTop + 56.dp,
                        bottom = awareBottom + 20.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (isFetching && artistPage == null) {
                    ArtistLandscapeHeroShimmer(isCompactHeight = isCompactHeight)
                } else {
                    // Open breathing room so the artist canvas displays prominently unobstructed
                    Spacer(modifier = Modifier.height(heroSpacerHeight))

                    val hasVisualBackdrop = !thumbnail.isNullOrBlank() || !artistVideoUrl.isNullOrBlank()
                    ArtistLandscapeOpenHeroIdentity(
                        artistName = artistName,
                        subscriberCountText = artistPage?.subscriberCountText,
                        monthlyListenerCount = artistPage?.monthlyListenerCount,
                        totalPlayCount = totalPlayCount,
                        isSubscribed = libraryArtist?.artist?.bookmarkedAt != null,
                        radioEndpoint = artistPage?.artist?.radioEndpoint,
                        shuffleEndpoint = artistPage?.artist?.shuffleEndpoint,
                        isCompactHeight = isCompactHeight,
                        hasVisualBackdrop = hasVisualBackdrop,
                        onSubscribeClick = onSubscribeClick,
                        onPlayQueue = playerConnection::playQueue,
                    )

                    if (jumpEntries.size > 1) {
                        ArtistLandscapeJumpRail(
                            entries = jumpEntries,
                            activeKey = activeJumpKey,
                            isCompactHeight = isCompactHeight,
                            onSelect = { targetIndex ->
                                coroutineScope.launch {
                                    lazyListState.animateScrollToItem(targetIndex)
                                }
                            },
                        )
                    }

                    if (enableDescriptions && (isDescriptionLoading || !artistDescription.isNullOrBlank())) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            ArtistDescriptionSection(
                                isDescriptionLoading = isDescriptionLoading,
                                artistDescription = artistDescription,
                                descriptionProvider = descriptionProvider,
                                isTranslated = isTranslated,
                                canTranslate = canTranslate,
                                onToggleTranslation = onToggleTranslation,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                            )
                        }
                    }
                }
            }

            // Right Adaptive Content Pane
            BoxWithConstraints(
                modifier = Modifier
                    .weight(contentWeight)
                    .fillMaxHeight(),
            ) {
                val contentWidth = maxWidth
                val discographyColumns = when {
                    contentWidth >= 780.dp -> 4
                    contentWidth >= 460.dp -> 3
                    else -> 2
                }
                val videoColumns = if (contentWidth >= 760.dp) 3 else 2

                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(
                        top = statusBarTop + 56.dp,
                        bottom = awareBottom + 28.dp,
                    ),
                ) {
                    if (isFetching && artistPage == null) {
                        item(key = "artist_landscape_shimmer_list") {
                            ShimmerHost(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                            ) {
                                TextPlaceholder(
                                    height = 24.dp,
                                    modifier = Modifier
                                        .fillMaxWidth(0.32f)
                                        .padding(bottom = 10.dp),
                                )
                                repeat(6) {
                                    ListItemPlaceHolder()
                                }
                            }
                        }
                    } else {
                        val hasLibrary = librarySongs.isNotEmpty() || fromYourLibraryItems.isNotEmpty()
                        val hasRemoteSections = artistPage?.sections?.any {
                            it.items.isNotEmpty() && !it.isFromYourLibrarySection()
                        } == true

                        if (!hasLibrary && !hasRemoteSections) {
                            item(key = "artist_landscape_empty") {
                                ArtistLandscapeEmptyState()
                            }
                        } else {
                            artistExpressiveLandscapeSections(
                                artistId = artistId,
                                artistName = artistName,
                                artistPage = artistPage,
                                libraryArtist = libraryArtist,
                                librarySongs = librarySongs,
                                topSongsSection = topSongsSection,
                                discographyColumns = discographyColumns,
                                videoColumns = videoColumns,
                                mediaMetadata = mediaMetadata,
                                isPlaying = isPlaying,
                                navController = navController,
                                playerConnection = playerConnection,
                                menuState = menuState,
                                haptic = haptic,
                                coroutineScope = coroutineScope,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun librarySongPreviewRowCount(
    librarySongs: List<Song>,
    fromYourLibraryItems: List<YTItem>,
): Int {
    val localIds = librarySongs.map { it.id }.toSet()
    val remoteSongsCount = fromYourLibraryItems.count { it is SongItem && it.id !in localIds }
    val previewCount = (librarySongs.size + remoteSongsCount).coerceAtMost(6)
    return if (previewCount == 0) 0 else (previewCount + 1) / 2
}

@Composable
private fun ArtistLandscapeHeroShimmer(isCompactHeight: Boolean) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        ShimmerHost(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            if (isCompactHeight) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Spacer(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.onSurface),
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        TextPlaceholder(height = 24.dp, modifier = Modifier.fillMaxWidth(0.82f))
                        TextPlaceholder(height = 18.dp, modifier = Modifier.fillMaxWidth(0.55f))
                    }
                }
            } else {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.08f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(MaterialTheme.colorScheme.onSurface),
                )
                Spacer(Modifier.height(14.dp))
                TextPlaceholder(height = 28.dp, modifier = Modifier.fillMaxWidth(0.76f))
                Spacer(Modifier.height(8.dp))
                TextPlaceholder(height = 18.dp, modifier = Modifier.fillMaxWidth(0.5f))
            }
            Spacer(Modifier.height(16.dp))
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface),
            )
        }
    }
}

@Composable
private fun ArtistLandscapeBackdrop(
    thumbnail: String?,
    artistVideoUrl: String?,
    artistName: String,
    surfaceColor: Color,
    isRtl: Boolean,
    modifier: Modifier = Modifier,
) {
    val horizontalStops = if (isRtl) {
        arrayOf(
            0.0f to surfaceColor,
            0.14f to surfaceColor.copy(alpha = 0.88f),
            0.40f to surfaceColor.copy(alpha = 0.36f),
            0.70f to Color.Transparent,
            1.0f to Color.Transparent,
        )
    } else {
        arrayOf(
            0.0f to Color.Transparent,
            0.30f to Color.Transparent,
            0.60f to surfaceColor.copy(alpha = 0.36f),
            0.86f to surfaceColor.copy(alpha = 0.88f),
            1.0f to surfaceColor,
        )
    }

    Box(modifier = modifier) {
        ArtistHeroMedia(
            thumbnail = thumbnail,
            artistVideoUrl = artistVideoUrl,
            contentDescription = artistName,
            modifier = Modifier.fillMaxSize(),
        )
        // Subtle top vignette for the floating back button
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Black.copy(alpha = 0.30f),
                            0.20f to Color.Transparent,
                            0.42f to Color.Transparent,
                            0.64f to surfaceColor.copy(alpha = 0.56f),
                            0.84f to surfaceColor.copy(alpha = 0.88f),
                            0.98f to surfaceColor,
                        ),
                    ),
                ),
        )
        // Smooth RTL-aware horizontal fade melting canvas into the content pane
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(colorStops = horizontalStops)),
        )
    }
}

@Composable
private fun ArtistLandscapeOpenHeroIdentity(
    artistName: String,
    subscriberCountText: String?,
    monthlyListenerCount: String?,
    totalPlayCount: Int,
    isSubscribed: Boolean,
    radioEndpoint: WatchEndpoint?,
    shuffleEndpoint: WatchEndpoint?,
    isCompactHeight: Boolean,
    hasVisualBackdrop: Boolean,
    onSubscribeClick: () -> Unit,
    onPlayQueue: (YouTubeQueue) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 10.dp else 14.dp),
    ) {
        val titleStyle = if (isCompactHeight) {
            MaterialTheme.typography.headlineMedium
        } else {
            MaterialTheme.typography.displaySmall
        }
        if (hasVisualBackdrop) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                ),
            ) {
                Text(
                    text = artistName,
                    style = titleStyle,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(
                        horizontal = 16.dp,
                        vertical = if (isCompactHeight) 8.dp else 10.dp,
                    ),
                )
            }
        } else {
            Text(
                text = artistName,
                style = titleStyle,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        ArtistBadgesRow(
            subscriberCountText = subscriberCountText,
            monthlyListenerCount = monthlyListenerCount,
            totalPlayCount = totalPlayCount,
            centered = false,
            modifier = Modifier.fillMaxWidth(),
        )
        ArtistActionButtons(
            isSubscribed = isSubscribed,
            radioEndpoint = radioEndpoint,
            shuffleEndpoint = shuffleEndpoint,
            compactTwoRow = true,
            onSubscribeClick = onSubscribeClick,
            onPlayQueue = onPlayQueue,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ArtistHeroMedia(
    thumbnail: String?,
    artistVideoUrl: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        if (!thumbnail.isNullOrBlank()) {
            AsyncImage(
                model = thumbnail.resize(1200, 1200),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                painter = painterResource(R.drawable.person),
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(48.dp),
            )
        }
        artistVideoUrl?.let { url ->
            ArtistVideo(
                videoUrl = url,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun ArtistLandscapeJumpRail(
    entries: List<ArtistJumpEntry>,
    activeKey: String?,
    isCompactHeight: Boolean,
    onSelect: (Int) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.78f),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.artist_sections),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )

            if (isCompactHeight) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    entries.forEach { entry ->
                        val label = if (entry.rawTitle.isEmpty()) {
                            stringResource(R.string.filter_library)
                        } else {
                            getTranslatedArtistSectionTitle(entry.rawTitle)
                        }
                        val isActive = entry.key == activeKey
                        val chipContainer by animateColorAsState(
                            targetValue = if (isActive) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "artist_jump_chip_bg",
                        )
                        val chipContent by animateColorAsState(
                            targetValue = if (isActive) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "artist_jump_chip_fg",
                        )
                        Surface(
                            color = chipContainer,
                            shape = CircleShape,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .semantics {
                                    role = Role.Tab
                                    selected = isActive
                                }
                                .clickable { onSelect(entry.targetIndex) }
                                .testTag("artist_landscape_jump_${entry.key}"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                    color = chipContent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            } else {
                entries.forEach { entry ->
                    val label = if (entry.rawTitle.isEmpty()) {
                        stringResource(R.string.filter_library)
                    } else {
                        getTranslatedArtistSectionTitle(entry.rawTitle)
                    }
                    val isActive = entry.key == activeKey
                    val rowBg by animateColorAsState(
                        targetValue = if (isActive) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            Color.Transparent
                        },
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "artist_jump_row_bg",
                    )
                    val rowFg by animateColorAsState(
                        targetValue = if (isActive) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "artist_jump_row_fg",
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .background(rowBg)
                            .semantics {
                                role = Role.Tab
                                selected = isActive
                            }
                            .clickable { onSelect(entry.targetIndex) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("artist_landscape_jump_${entry.key}"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isActive) 8.dp else 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isActive) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                            color = rowFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (isActive) {
                            Icon(
                                painter = painterResource(R.drawable.navigate_next),
                                contentDescription = null,
                                tint = rowFg,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.artistExpressiveLandscapeSections(
    artistId: String,
    artistName: String,
    artistPage: ArtistPage?,
    libraryArtist: Artist?,
    librarySongs: List<Song>,
    topSongsSection: ArtistSection?,
    discographyColumns: Int,
    videoColumns: Int,
    mediaMetadata: MediaMetadata?,
    isPlaying: Boolean,
    navController: NavController,
    playerConnection: PlayerConnection,
    menuState: MenuState,
    haptic: HapticFeedback,
    coroutineScope: CoroutineScope,
) {
    val fromYourLibrarySections = artistPage?.sections?.filter { it.isFromYourLibrarySection() }.orEmpty()
    val fromYourLibraryItems = fromYourLibrarySections.flatMap { it.items }.distinctBy { it.id }
    val localSongIds = librarySongs.map { it.id }.toSet()
    val remoteLibrarySongs = fromYourLibraryItems
        .filterIsInstance<SongItem>()
        .filter { it.id !in localSongIds }
    val remoteLibraryOtherItems = fromYourLibraryItems.filter { it !is SongItem }
    val fromYourLibraryMoreEndpoint = fromYourLibrarySections.firstNotNullOfOrNull { it.moreEndpoint }
    val mergedLibrarySongs: List<MergedLibrarySong> =
        librarySongs.map { MergedLibrarySong.Local(it) } +
            remoteLibrarySongs.map { MergedLibrarySong.Remote(it) }
    val mergedLibraryMediaItems =
        librarySongs.map { it.toMediaItem() } +
            remoteLibrarySongs.map { it.toMediaItem() }
    val mergedLibraryQueueTitle = libraryArtist?.artist?.name ?: artistName

    // 1. From Your Library (clean header + 2-column track grid, no outer card wrapper clutter)
    if (mergedLibrarySongs.isNotEmpty() || remoteLibraryOtherItems.isNotEmpty()) {
        val previewSongs = mergedLibrarySongs.take(6)
        val moreClick: (() -> Unit)? = when {
            librarySongs.isNotEmpty() -> {
                { navController.navigate("artist/$artistId/songs") }
            }
            fromYourLibraryMoreEndpoint != null -> {
                {
                    navController.navigate(
                        "artist/$artistId/items?browseId=${fromYourLibraryMoreEndpoint.browseId}?params=${fromYourLibraryMoreEndpoint.params}",
                    )
                }
            }
            else -> null
        }

        item(key = "artist_landscape_library_header") {
            ArtistExpressiveSectionHeader(
                title = stringResource(R.string.from_your_library),
                count = mergedLibrarySongs.size + remoteLibraryOtherItems.size,
                onMoreClick = moreClick,
                testTag = "artist_landscape_more_library",
            )
        }

        val libRows = previewSongs.chunked(2)
        itemsIndexed(
            items = libRows,
            key = { rowIdx, _ -> "artist_landscape_library_row_$rowIdx" },
        ) { rowIdx, pair ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem(),
            ) {
                pair.forEachIndexed { colIdx, entry ->
                    val songIndex = rowIdx * 2 + colIdx
                    val active = entry.id == mediaMetadata?.id
                    ArtistLandscapeTrackTile(
                        entry = entry,
                        isActive = active,
                        isPlaying = isPlaying,
                        onClick = {
                            if (entry.id == mediaMetadata?.id) {
                                playerConnection.player.togglePlayPause()
                            } else {
                                playerConnection.playQueue(
                                    ListQueue(
                                        title = mergedLibraryQueueTitle,
                                        items = mergedLibraryMediaItems,
                                        startIndex = songIndex,
                                    ),
                                )
                            }
                        },
                        onLongClickOrMenu = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuState.show {
                                when (entry) {
                                    is MergedLibrarySong.Local -> SongMenu(
                                        originalSong = entry.song,
                                        navController = navController,
                                        onDismiss = menuState::dismiss,
                                    )
                                    is MergedLibrarySong.Remote -> YouTubeSongMenu(
                                        song = entry.song,
                                        navController = navController,
                                        onDismiss = menuState::dismiss,
                                    )
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        if (remoteLibraryOtherItems.isNotEmpty()) {
            item(key = "artist_landscape_library_other") {
                ArtistResponsiveMediaGrid(
                    items = remoteLibraryOtherItems,
                    columns = discographyColumns,
                    isVideoGrid = false,
                    artistName = artistName,
                    mediaMetadata = mediaMetadata,
                    isPlaying = isPlaying,
                    navController = navController,
                    playerConnection = playerConnection,
                    menuState = menuState,
                    haptic = haptic,
                    coroutineScope = coroutineScope,
                )
            }
        }
    }

    // 2. Remote Artist Sections
    artistPage?.sections?.fastForEachIndexed { sectionIndex, section ->
        if (section.items.isNotEmpty() && !section.isFromYourLibrarySection()) {
            val distinctItems = section.items.distinctBy { it.id }
            val sectionMoreClick = section.moreEndpoint?.let { ep ->
                {
                    navController.navigate(
                        "artist/$artistId/items?browseId=${ep.browseId}?params=${ep.params}",
                    )
                }
            }

            item(key = "artist_landscape_header_${sectionIndex}_${section.title}") {
                ArtistExpressiveSectionHeader(
                    title = getTranslatedArtistSectionTitle(section.title),
                    count = distinctItems.size,
                    onMoreClick = sectionMoreClick,
                    testTag = "artist_landscape_more_$sectionIndex",
                    modifier = Modifier.padding(top = 10.dp),
                )
            }

            when {
                section === topSongsSection -> {
                    val songPairs = distinctItems.filterIsInstance<SongItem>().chunked(2)
                    itemsIndexed(
                        items = songPairs,
                        key = { pairIdx, _ -> "artist_landscape_top_row_${sectionIndex}_$pairIdx" },
                    ) { _, pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem(),
                        ) {
                            pair.forEach { song ->
                                val active = mediaMetadata?.id == song.id
                                ArtistLandscapeTrackTile(
                                    entry = MergedLibrarySong.Remote(song),
                                    isActive = active,
                                    isPlaying = isPlaying,
                                    onClick = {
                                        if (song.id == mediaMetadata?.id) {
                                            playerConnection.player.togglePlayPause()
                                        } else {
                                            playerConnection.playQueue(
                                                YouTubeQueue(
                                                    WatchEndpoint(videoId = song.id),
                                                    song.toMediaMetadata(),
                                                    fallbackTitle = artistName.ifBlank { null },
                                                ),
                                            )
                                        }
                                    },
                                    onLongClickOrMenu = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        menuState.show {
                                            YouTubeSongMenu(
                                                song = song,
                                                navController = navController,
                                                onDismiss = menuState::dismiss,
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                distinctItems.all { it is ArtistItem } -> {
                    item(key = "artist_landscape_artists_$sectionIndex") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize(
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow,
                                    ),
                                ),
                        ) {
                            items(
                                items = distinctItems.filterIsInstance<ArtistItem>(),
                                key = { it.id },
                            ) { relatedArtist ->
                                ArtistPortraitChipCard(
                                    artist = relatedArtist,
                                    onClick = { navController.navigate("artist/${relatedArtist.id}") },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        menuState.show {
                                            YouTubeArtistMenu(
                                                artist = relatedArtist,
                                                onDismiss = menuState::dismiss,
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                section.title.contains("video", ignoreCase = true) ||
                    section.title.contains("live", ignoreCase = true) ||
                    (distinctItems.isNotEmpty() && distinctItems.all { it is SongItem && it.isVideoSong }) -> {
                    item(key = "artist_landscape_videos_$sectionIndex") {
                        ArtistResponsiveMediaGrid(
                            items = distinctItems,
                            columns = videoColumns,
                            isVideoGrid = true,
                            artistName = artistName,
                            mediaMetadata = mediaMetadata,
                            isPlaying = isPlaying,
                            navController = navController,
                            playerConnection = playerConnection,
                            menuState = menuState,
                            haptic = haptic,
                            coroutineScope = coroutineScope,
                        )
                    }
                }

                else -> {
                    item(key = "artist_landscape_grid_$sectionIndex") {
                        ArtistResponsiveMediaGrid(
                            items = distinctItems,
                            columns = discographyColumns,
                            isVideoGrid = false,
                            artistName = artistName,
                            mediaMetadata = mediaMetadata,
                            isPlaying = isPlaying,
                            navController = navController,
                            playerConnection = playerConnection,
                            menuState = menuState,
                            haptic = haptic,
                            coroutineScope = coroutineScope,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistExpressiveSectionHeader(
    title: String,
    count: Int,
    onMoreClick: (() -> Unit)?,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(22.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = CircleShape,
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        if (onMoreClick != null) {
            Spacer(Modifier.width(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = CircleShape,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onMoreClick)
                    .testTag(testTag),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(start = 14.dp, end = 8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.view_all),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                    Icon(
                        painter = painterResource(R.drawable.navigate_next),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ArtistLandscapeTrackTile(
    entry: MergedLibrarySong,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onLongClickOrMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor by animateColorAsState(
        targetValue = if (isActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "artist_track_tile_bg",
    )

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClickOrMenu,
            ),
    ) {
        when (entry) {
            is MergedLibrarySong.Local -> SongListItem(
                song = entry.song,
                showInLibraryIcon = true,
                isActive = isActive,
                isPlaying = isPlaying,
                trailingContent = {
                    IconButton(
                        onClick = onLongClickOrMenu,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.more_vert),
                            contentDescription = stringResource(R.string.more_options),
                        )
                    }
                },
            )
            is MergedLibrarySong.Remote -> YouTubeListItem(
                item = entry.song,
                isActive = isActive,
                isPlaying = isPlaying,
                trailingContent = {
                    IconButton(
                        onClick = onLongClickOrMenu,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.more_vert),
                            contentDescription = stringResource(R.string.more_options),
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun ArtistResponsiveMediaGrid(
    items: List<YTItem>,
    columns: Int,
    isVideoGrid: Boolean,
    artistName: String,
    mediaMetadata: MediaMetadata?,
    isPlaying: Boolean,
    navController: NavController,
    playerConnection: PlayerConnection,
    menuState: MenuState,
    haptic: HapticFeedback,
    coroutineScope: CoroutineScope,
) {
    val rows = remember(items, columns) { items.chunked(columns) }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                rowItems.forEach { item ->
                    val isActive = when (item) {
                        is SongItem -> mediaMetadata?.id == item.id
                        is AlbumItem -> mediaMetadata?.album?.id == item.id
                        is EpisodeItem -> mediaMetadata?.id == item.id
                        else -> false
                    }
                    ArtistExpressiveReleaseCard(
                        item = item,
                        isVideo = isVideoGrid,
                        isActive = isActive,
                        isPlaying = isPlaying,
                        onClick = {
                            when (item) {
                                is SongItem -> playerConnection.playQueue(
                                    YouTubeQueue(
                                        WatchEndpoint(videoId = item.id),
                                        item.toMediaMetadata(),
                                        fallbackTitle = artistName.ifBlank { null },
                                    ),
                                )
                                is EpisodeItem -> playerConnection.playQueue(
                                    YouTubeQueue(
                                        WatchEndpoint(videoId = item.id),
                                        item.asSongItem().toMediaMetadata(),
                                        fallbackTitle = artistName.ifBlank { null },
                                    ),
                                )
                                is AlbumItem -> navController.navigate("album/${item.id}")
                                is ArtistItem -> navController.navigate("artist/${item.id}")
                                is PlaylistItem -> navController.navigate("online_playlist/${item.id}")
                                is PodcastItem -> navController.navigate("online_playlist/${item.id}")
                            }
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuState.show {
                                when (item) {
                                    is SongItem -> YouTubeSongMenu(
                                        song = item,
                                        navController = navController,
                                        onDismiss = menuState::dismiss,
                                    )
                                    is AlbumItem -> YouTubeAlbumMenu(
                                        albumItem = item,
                                        navController = navController,
                                        onDismiss = menuState::dismiss,
                                        fallbackArtistName = artistName.takeIf { it.isNotBlank() },
                                    )
                                    is ArtistItem -> YouTubeArtistMenu(
                                        artist = item,
                                        onDismiss = menuState::dismiss,
                                    )
                                    is PlaylistItem -> YouTubePlaylistMenu(
                                        playlist = item,
                                        coroutineScope = coroutineScope,
                                        onDismiss = menuState::dismiss,
                                    )
                                    is EpisodeItem -> YouTubeSongMenu(
                                        song = item.asSongItem(),
                                        navController = navController,
                                        onDismiss = menuState::dismiss,
                                    )
                                    is PodcastItem -> YouTubePlaylistMenu(
                                        playlist = item.asPlaylistItem(),
                                        coroutineScope = coroutineScope,
                                        onDismiss = menuState::dismiss,
                                    )
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - rowItems.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ArtistExpressiveReleaseCard(
    item: YTItem,
    isVideo: Boolean,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val subtitle = remember(item) {
        when (item) {
            is AlbumItem -> buildList {
                item.year?.let { add(it.toString()) }
                item.artists?.joinToString(", ") { it.name }?.takeIf { it.isNotBlank() }?.let { add(it) }
            }.joinToString(" • ")
            is SongItem -> buildList {
                item.artists.joinToString(", ") { it.name }.takeIf { it.isNotBlank() }?.let { add(it) }
                item.views?.takeIf { it.isNotBlank() }?.let { add(it) }
            }.joinToString(" • ")
            is PlaylistItem -> listOfNotNull(item.author?.name, item.songCountText).joinToString(" • ")
            is PodcastItem -> listOfNotNull(item.author?.name, item.episodeCountText).joinToString(" • ")
            else -> ""
        }
    }
    val containerColor = if (isActive) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
    } else {
        Color.Transparent
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(if (isVideo) 16f / 9f else 1f)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            AsyncImage(
                model = item.thumbnail?.resize(600, if (isVideo) 338 else 600),
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (isVideo || (isActive && isPlaying)) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(
                            if (isActive && isPlaying) R.drawable.pause else R.drawable.play
                        ),
                        contentDescription = null,
                        tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ArtistPortraitChipCard(
    artist: ArtistItem,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .width(116.dp)
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(vertical = 6.dp, horizontal = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            if (!artist.thumbnail.isNullOrBlank()) {
                AsyncImage(
                    model = artist.thumbnail?.resize(360, 360),
                    contentDescription = artist.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.person),
                    contentDescription = artist.title,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(36.dp),
                )
            }
        }
        Text(
            text = artist.title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ArtistLandscapeEmptyState() {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.music_note),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(40.dp),
            )
            Text(
                text = stringResource(R.string.artist_empty_state),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
