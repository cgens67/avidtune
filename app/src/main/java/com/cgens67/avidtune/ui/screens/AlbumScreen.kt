package com.cgens67.avidtune.ui.screens

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEachIndexed
import androidx.compose.ui.zIndex
import androidx.core.graphics.drawable.toBitmap
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavController
import androidx.palette.graphics.Palette
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.cgens67.avidtune.LocalDatabase
import com.cgens67.avidtune.LocalDownloadUtil
import com.cgens67.avidtune.LocalPlayerAwareWindowInsets
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.rememberAppSystemBarsInsets
import com.cgens67.avidtune.constants.CoverResolution
import com.cgens67.avidtune.constants.CoverResolutionKey
import com.cgens67.avidtune.constants.EnableDescriptionsKey
import com.cgens67.avidtune.db.entities.Album
import com.cgens67.avidtune.db.entities.AlbumWithSongs
import com.cgens67.avidtune.extensions.togglePlayPause
import com.cgens67.avidtune.playback.ExoDownloadService
import com.cgens67.avidtune.playback.queues.LocalAlbumRadio
import com.cgens67.avidtune.ui.component.AlbumArtistsDialog
import com.cgens67.avidtune.ui.component.AppConfig
import com.cgens67.avidtune.ui.component.LocalMenuState
import com.cgens67.avidtune.ui.component.NavigationTitle
import com.cgens67.avidtune.ui.component.SongListItem
import com.cgens67.avidtune.ui.component.YouTubeGridItem
import com.cgens67.avidtune.ui.component.extractAlbumTrackArtists
import com.cgens67.avidtune.ui.component.isVariousArtistsName
import com.cgens67.avidtune.ui.component.shimmer.ShimmerHost
import com.cgens67.avidtune.ui.menu.AlbumMenu
import com.cgens67.avidtune.ui.menu.SelectionSongMenu
import com.cgens67.avidtune.ui.menu.SongMenu
import com.cgens67.avidtune.ui.menu.YouTubeAlbumMenu
import com.cgens67.avidtune.ui.theme.PlayerColorExtractor
import com.cgens67.avidtune.ui.utils.ItemWrapper
import com.cgens67.avidtune.ui.utils.backToMain
import com.cgens67.avidtune.ui.utils.resize
import com.cgens67.avidtune.utils.rememberEnumPreference
import com.cgens67.avidtune.utils.rememberPreference
import com.cgens67.avidtune.viewmodels.AlbumViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

private enum class AlbumReleaseType {
    ALBUM,
    SINGLE,
    EP
}

@SuppressLint("LocalContextGetResourceValueCall")
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)
@Composable
fun AlbumScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    viewModel: AlbumViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val menuState = LocalMenuState.current
    val database = LocalDatabase.current
    val haptic = LocalHapticFeedback.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val scope = rememberCoroutineScope()

    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val (coverResolution) = rememberEnumPreference(
        key = CoverResolutionKey,
        defaultValue = CoverResolution.RES_1080
    )

    val (enableDescriptions) = rememberPreference(EnableDescriptionsKey, defaultValue = true)

    val playlistId by viewModel.playlistId.collectAsState()
    val albumWithSongs by viewModel.albumWithSongs.collectAsState()
    val otherVersions by viewModel.otherVersions.collectAsState()
    val albumDescription by viewModel.albumDescription.collectAsState()
    val descriptionProvider by viewModel.descriptionProvider.collectAsState()
    val isTranslated by viewModel.isTranslated.collectAsState()
    val canTranslate by viewModel.canTranslate.collectAsState()
    val isExplicit by viewModel.isExplicit.collectAsState()
    val explicitSongIds by viewModel.explicitSongIds.collectAsState()

    val songsList = albumWithSongs?.songs.orEmpty()
    val wrappedSongs = remember(songsList) {
        songsList.map { item -> ItemWrapper(item, initialSelected = false) }
    }
    var selection by remember { mutableStateOf(false) }

    if (selection) {
        BackHandler {
            selection = false
            wrappedSongs.forEach { it.isSelected = false }
        }
    }

    val downloadUtil = LocalDownloadUtil.current
    var downloadState by remember { mutableIntStateOf(Download.STATE_STOPPED) }

    var isDescriptionLoading by remember { mutableStateOf(true) }

    LaunchedEffect(albumWithSongs?.album?.id, enableDescriptions) {
        if (!enableDescriptions) {
            isDescriptionLoading = false
        } else if (albumWithSongs != null) {
            if (albumDescription == null) {
                isDescriptionLoading = true
                delay(8000)
                isDescriptionLoading = false
            } else {
                isDescriptionLoading = false
            }
        }
    }

    LaunchedEffect(albumDescription) {
        if (albumDescription != null) {
            isDescriptionLoading = false
        }
    }

    LaunchedEffect(albumWithSongs) {
        val songs = albumWithSongs?.songs?.map { it.id }
        if (songs.isNullOrEmpty()) return@LaunchedEffect
        downloadUtil.downloads.collect { downloads ->
            downloadState =
                if (songs.all { downloads[it]?.state == Download.STATE_COMPLETED }) {
                    Download.STATE_COMPLETED
                } else if (songs.all {
                        downloads[it]?.state == Download.STATE_QUEUED ||
                                downloads[it]?.state == Download.STATE_DOWNLOADING ||
                                downloads[it]?.state == Download.STATE_COMPLETED
                    }
                ) {
                    Download.STATE_DOWNLOADING
                } else {
                    Download.STATE_STOPPED
                }
        }
    }

    val lazyListState = rememberLazyListState()
    val landscapeScrollState = rememberScrollState()
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val layoutDirection = LocalLayoutDirection.current

    var thumbnailCornerRadius by remember { mutableFloatStateOf(16f) }
    LaunchedEffect(Unit) {
        thumbnailCornerRadius = AppConfig.getThumbnailCornerRadius(context)
    }

    val albumData = albumWithSongs
    val isCurrentAlbum = mediaMetadata?.album?.id == albumData?.album?.id

    var gradientColors by remember { mutableStateOf<List<Color>>(emptyList()) }
    val fallbackColor = MaterialTheme.colorScheme.surface.toArgb()
    val surfaceColor = MaterialTheme.colorScheme.surface
    val albumThumbnail = albumData?.album?.thumbnailUrl

    LaunchedEffect(albumThumbnail) {
        if (albumThumbnail != null) {
            val request = ImageRequest.Builder(context)
                .data(albumThumbnail)
                .size(100, 100)
                .allowHardware(false)
                .build()

            val result = runCatching {
                context.imageLoader.execute(request).drawable
            }.getOrNull()

            if (result != null) {
                val bitmap = (result as? BitmapDrawable)?.bitmap
                if (bitmap != null) {
                    val palette = withContext(Dispatchers.Default) {
                        Palette.from(bitmap)
                            .maximumColorCount(8)
                            .resizeBitmapArea(100 * 100)
                            .generate()
                    }

                    val extractedColors = PlayerColorExtractor.extractGradientColors(
                        palette = palette,
                        fallbackColor = fallbackColor
                    )
                    gradientColors = extractedColors
                }
            }
        } else {
            gradientColors = emptyList()
        }
    }

    val gradientAlpha by remember {
        derivedStateOf {
            if (isLandscape) {
                val offset = landscapeScrollState.value
                (1f - (offset / 500f)).coerceIn(0f, 1f)
            } else {
                if (lazyListState.firstVisibleItemIndex == 0) {
                    val offset = lazyListState.firstVisibleItemScrollOffset
                    (1f - (offset / 800f)).coerceIn(0f, 1f)
                } else {
                    0f
                }
            }
        }
    }

    val onPlayClick: () -> Unit = {
        albumData?.let {
            if (isPlaying && isCurrentAlbum) {
                playerConnection.player.pause()
            } else if (isCurrentAlbum) {
                playerConnection.player.play()
            } else {
                playerConnection.service.getAutomix(playlistId)
                playerConnection.playQueue(LocalAlbumRadio(it))
            }
        }
    }

    val onShuffleClick: () -> Unit = {
        albumData?.let {
            playerConnection.service.getAutomix(playlistId)
            playerConnection.playQueue(LocalAlbumRadio(it.copy(songs = it.songs.shuffled())))
        }
    }

    val onDownloadClick: () -> Unit = {
        albumData?.let {
            when (downloadState) {
                Download.STATE_COMPLETED, Download.STATE_DOWNLOADING -> {
                    it.songs.forEach { song ->
                        DownloadService.sendRemoveDownload(
                            context,
                            ExoDownloadService::class.java,
                            song.id,
                            false,
                        )
                    }
                }
                else -> {
                    it.songs.forEach { song ->
                        val downloadRequest = DownloadRequest
                            .Builder(song.id, song.id.toUri())
                            .setCustomCacheKey(song.id)
                            .setData(song.song.title.toByteArray())
                            .build()
                        DownloadService.sendAddDownload(
                            context,
                            ExoDownloadService::class.java,
                            downloadRequest,
                            false,
                        )
                    }
                }
            }
        }
    }

    val onLikeClick: () -> Unit = {
        albumData?.let {
            database.query {
                update(it.album.toggleLike())
            }
        }
    }

    val onShareClick: () -> Unit = {
        albumData?.let {
            val intent = Intent().apply {
                action = Intent.ACTION_SEND
                type = "text/plain"
                val shareArtists = it.artists.takeIf { list -> list.isNotEmpty() }
                    ?.joinToString { artist -> artist.name }
                    ?: run {
                        val leadCounts = it.songs
                            .mapNotNull { song -> song.artists.firstOrNull()?.takeIf { artist -> artist.name.isNotBlank() } }
                            .groupingBy { artist -> artist.name.trim().lowercase() }
                            .eachCount()
                        val topLead = leadCounts.maxByOrNull { entry -> entry.value }
                        when {
                            leadCounts.size == 1 -> it.songs.firstNotNullOfOrNull { song -> song.artists.firstOrNull()?.name?.takeIf(String::isNotBlank) }.orEmpty()
                            topLead != null && topLead.value >= maxOf(2, (it.songs.size * 0.6f).toInt()) ->
                                it.songs.firstNotNullOfOrNull { song ->
                                    song.artists.firstOrNull()?.name?.takeIf { n -> n.trim().lowercase() == topLead.key }
                                }.orEmpty()
                            leadCounts.size > 1 -> context.getString(R.string.various_artists)
                            else -> ""
                        }
                    }
                putExtra(
                    Intent.EXTRA_TEXT,
                    context.getString(
                        R.string.check_out_album_share,
                        it.album.title,
                        shareArtists,
                        "https://music.youtube.com/playlist?list=${it.album.playlistId}"
                    )
                )
            }
            context.startActivity(Intent.createChooser(intent, null))
        }
    }

    val onMoreOptionsClick: () -> Unit = {
        albumData?.let {
            menuState.show {
                AlbumMenu(
                    originalAlbum = Album(it.album, it.artists),
                    navController = navController,
                    onDismiss = menuState::dismiss,
                )
            }
        }
    }

    val albumSongsAndOtherVersions: LazyListScope.() -> Unit = {
        if (wrappedSongs.isNotEmpty()) {
            items(
                items = wrappedSongs,
                key = { song -> song.item.id },
            ) { songWrapper ->
                val isSongExplicit = songWrapper.item.id in explicitSongIds ||
                    songWrapper.item.song.title.contains("explicit", ignoreCase = true)
                SongListItem(
                    song = songWrapper.item,
                    albumIndex = wrappedSongs.indexOf(songWrapper) + 1,
                    isActive = songWrapper.item.id == mediaMetadata?.id,
                    isPlaying = isPlaying,
                    showInLibraryIcon = true,
                    isExplicit = isSongExplicit,
                    trailingContent = {
                        IconButton(
                            onClick = {
                                menuState.show {
                                    SongMenu(
                                        originalSong = songWrapper.item,
                                        navController = navController,
                                        onDismiss = menuState::dismiss,
                                    )
                                }
                            },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.more_vert),
                                contentDescription = null,
                            )
                        }
                    },
                    isSelected = songWrapper.isSelected && selection,
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = {
                                if (!selection) {
                                    if (songWrapper.item.id == mediaMetadata?.id) {
                                        playerConnection.player.togglePlayPause()
                                    } else {
                                        playerConnection.service.getAutomix(playlistId)
                                        playerConnection.playQueue(
                                            LocalAlbumRadio(
                                                albumData!!,
                                                startIndex = wrappedSongs.indexOf(songWrapper)
                                            ),
                                        )
                                    }
                                } else {
                                    songWrapper.isSelected = !songWrapper.isSelected
                                }
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (!selection) {
                                    selection = true
                                }
                                wrappedSongs.forEach { it.isSelected = false }
                                songWrapper.isSelected = true
                            },
                        ),
                )
            }
        }

        if (otherVersions.isNotEmpty()) {
            item(key = "other_versions_title") {
                NavigationTitle(
                    title = stringResource(R.string.other_versions),
                    modifier = Modifier.animateItem()
                )
            }
            item(key = "other_versions_list") {
                LazyRow(
                    contentPadding = rememberAppSystemBarsInsets().only(WindowInsetsSides.Horizontal).asPaddingValues(),
                ) {
                    items(
                        items = otherVersions.distinctBy { it.id },
                        key = { it.id },
                    ) { item ->
                        YouTubeGridItem(
                            item = item,
                            isActive = mediaMetadata?.album?.id == item.id,
                            isPlaying = isPlaying,
                            coroutineScope = scope,
                            modifier = Modifier
                                .combinedClickable(
                                    onClick = { navController.navigate("album/${item.id}") },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        menuState.show {
                                            YouTubeAlbumMenu(
                                                albumItem = item,
                                                navController = navController,
                                                onDismiss = menuState::dismiss,
                                            )
                                        }
                                    },
                                )
                                .animateItem(),
                        )
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(surfaceColor)
    ) {
        if (gradientColors.isNotEmpty() && gradientAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(if (isLandscape) 1f else 0.75f)
                    .align(Alignment.TopCenter)
                    .zIndex(-1f)
                    .drawBehind {
                        val width = size.width
                        val height = size.height
                        val isLightMode = surfaceColor.luminance() > 0.5f

                        fun adaptColor(c: Color, alphaFactor: Float): Color {
                            val a = (gradientAlpha * alphaFactor).coerceIn(0f, 1f)
                            return if (isLightMode) {
                                if (c.luminance() < 0.25f) c.copy(alpha = a * 0.32f)
                                else c.copy(alpha = a * 0.55f)
                            } else {
                                c.copy(alpha = a)
                            }
                        }

                        if (isLandscape) {
                            val leftPaneWidth = width * 0.42f
                            val centerX = leftPaneWidth * 0.5f
                            val centerY = (140.dp.toPx()).coerceAtMost(height * 0.42f)
                            val radius = maxOf(height * 0.85f, leftPaneWidth * 0.95f)

                            if (gradientColors.size >= 3) {
                                val c0 = gradientColors[0]
                                val c1 = gradientColors[1]
                                val c2 = gradientColors[2]

                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            adaptColor(c0, 0.75f),
                                            adaptColor(c0, 0.35f),
                                            Color.Transparent
                                        ),
                                        center = Offset(centerX, centerY),
                                        radius = radius
                                    )
                                )
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            adaptColor(c1, 0.55f),
                                            adaptColor(c1, 0.20f),
                                            Color.Transparent
                                        ),
                                        center = Offset(centerX * 0.4f, centerY * 0.65f),
                                        radius = radius * 0.8f
                                    )
                                )
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            adaptColor(c2, 0.50f),
                                            adaptColor(c2, 0.18f),
                                            Color.Transparent
                                        ),
                                        center = Offset(centerX * 1.5f, centerY * 1.35f),
                                        radius = radius * 0.85f
                                    )
                                )
                            } else if (gradientColors.isNotEmpty()) {
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            adaptColor(gradientColors[0], 0.65f),
                                            adaptColor(gradientColors[0], 0.25f),
                                            Color.Transparent
                                        ),
                                        center = Offset(centerX, centerY),
                                        radius = radius
                                    )
                                )
                            }

                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        surfaceColor.copy(alpha = 0.5f),
                                        surfaceColor,
                                        surfaceColor
                                    ),
                                    startX = leftPaneWidth * 0.65f,
                                    endX = leftPaneWidth * 1.05f
                                )
                            )

                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Transparent,
                                        surfaceColor.copy(alpha = 0.6f),
                                        surfaceColor
                                    ),
                                    startY = height * 0.62f,
                                    endY = height
                                )
                            )
                        } else {
                            val centerY = (160.dp.toPx()).coerceAtMost(height * 0.28f)
                            val radius = width * 0.75f

                            if (gradientColors.size >= 3) {
                                val c0 = gradientColors[0]
                                val c1 = gradientColors[1]
                                val c2 = gradientColors[2]
                                val c3 = gradientColors.getOrElse(3) { c0 }
                                val c4 = gradientColors.getOrElse(4) { c1 }

                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            adaptColor(c0, 0.72f),
                                            adaptColor(c0, 0.40f),
                                            Color.Transparent
                                        ),
                                        center = Offset(width * 0.5f, centerY),
                                        radius = radius
                                    )
                                )
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            adaptColor(c1, 0.56f),
                                            adaptColor(c1, 0.30f),
                                            Color.Transparent
                                        ),
                                        center = Offset(width * 0.15f, centerY * 1.5f),
                                        radius = width * 0.6f
                                    )
                                )
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            adaptColor(c2, 0.52f),
                                            adaptColor(c2, 0.26f),
                                            Color.Transparent
                                        ),
                                        center = Offset(width * 0.85f, centerY * 1.5f),
                                        radius = width * 0.65f
                                    )
                                )
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            adaptColor(c3, 0.34f),
                                            adaptColor(c3, 0.18f),
                                            Color.Transparent
                                        ),
                                        center = Offset(width * 0.35f, centerY * 2.1f),
                                        radius = width * 0.8f
                                    )
                                )
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            adaptColor(c4, 0.28f),
                                            adaptColor(c4, 0.14f),
                                            Color.Transparent
                                        ),
                                        center = Offset(width * 0.55f, centerY * 2.6f),
                                        radius = width * 0.95f
                                    )
                                )
                            } else if (gradientColors.isNotEmpty()) {
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            adaptColor(gradientColors[0], 0.60f),
                                            adaptColor(gradientColors[0], 0.30f),
                                            Color.Transparent
                                        ),
                                        center = Offset(width * 0.5f, centerY),
                                        radius = width * 0.8f
                                    )
                                )
                            }

                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Transparent,
                                        surfaceColor.copy(alpha = 0.3f),
                                        surfaceColor.copy(alpha = 0.7f),
                                        surfaceColor
                                    ),
                                    startY = height * 0.35f,
                                    endY = height * 0.85f
                                )
                            )
                        }
                    }
            )
        }

        if (albumData != null && albumData.songs.isNotEmpty()) {
            if (isLandscape) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .weight(0.42f)
                            .fillMaxHeight()
                            .padding(
                                start = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateStartPadding(layoutDirection) + 16.dp,
                                bottom = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding() + 16.dp
                            )
                            .verticalScroll(landscapeScrollState),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AlbumHeaderContent(
                            albumData = albumData,
                            artworkSize = 160.dp,
                            thumbnailCornerRadius = thumbnailCornerRadius,
                            coverResolution = coverResolution,
                            isPlaying = isPlaying,
                            isCurrentAlbum = isCurrentAlbum,
                            downloadState = downloadState,
                            enableDescriptions = enableDescriptions,
                            isDescriptionLoading = isDescriptionLoading,
                            albumDescription = albumDescription,
                            descriptionProvider = descriptionProvider,
                            isTranslated = isTranslated,
                            canTranslate = canTranslate,
                            isExplicit = isExplicit,
                            onToggleTranslation = viewModel::toggleDescriptionTranslation,
                            navController = navController,
                            onPlayClick = onPlayClick,
                            onShuffleClick = onShuffleClick,
                            onLikeClick = onLikeClick,
                            onDownloadClick = onDownloadClick,
                            onShareClick = onShareClick,
                            onMoreOptionsClick = onMoreOptionsClick,
                            modifier = Modifier.background(Color.Transparent)
                        )
                    }

                    LazyColumn(
                        state = lazyListState,
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight(),
                        contentPadding = PaddingValues(
                            top = 56.dp,
                            bottom = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding() + 24.dp,
                            end = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateEndPadding(layoutDirection) + 16.dp
                        )
                    ) {
                        item(key = "tracklist_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.songs),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = pluralStringResource(R.plurals.n_song, albumData.songs.size, albumData.songs.size),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        albumSongsAndOtherVersions()
                    }
                }
            } else {
                LazyColumn(
                    state = lazyListState,
                    contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(key = "album_header") {
                        AlbumHeaderContent(
                            albumData = albumData,
                            artworkSize = 280.dp,
                            thumbnailCornerRadius = thumbnailCornerRadius,
                            coverResolution = coverResolution,
                            isPlaying = isPlaying,
                            isCurrentAlbum = isCurrentAlbum,
                            downloadState = downloadState,
                            enableDescriptions = enableDescriptions,
                            isDescriptionLoading = isDescriptionLoading,
                            albumDescription = albumDescription,
                            descriptionProvider = descriptionProvider,
                            isTranslated = isTranslated,
                            canTranslate = canTranslate,
                            isExplicit = isExplicit,
                            onToggleTranslation = viewModel::toggleDescriptionTranslation,
                            navController = navController,
                            onPlayClick = onPlayClick,
                            onShuffleClick = onShuffleClick,
                            onLikeClick = onLikeClick,
                            onDownloadClick = onDownloadClick,
                            onShareClick = onShareClick,
                            onMoreOptionsClick = onMoreOptionsClick,
                            modifier = Modifier.background(Color.Transparent)
                        )
                    }

                    albumSongsAndOtherVersions()
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 64.dp),
                contentAlignment = Alignment.Center
            ) {
                ContainedLoadingIndicator()
            }
        }

        // Floating Sticky Top Header (matching ArtistScreen)
        val appSystemBarsInsets = rememberAppSystemBarsInsets()
        val statusBarTop = appSystemBarsInsets.asPaddingValues().calculateTopPadding()
        val showTopBarTitle by remember(isLandscape) {
            derivedStateOf {
                !isLandscape && (
                    lazyListState.firstVisibleItemIndex > 0 ||
                        lazyListState.firstVisibleItemScrollOffset > 460
                    )
            }
        }
        val topBarAlpha by animateFloatAsState(
            targetValue = if (showTopBarTitle || selection) 1f else 0f,
            animationSpec = tween(durationMillis = 220),
            label = "albumTopBarAlpha",
        )
        val selectedCount = wrappedSongs.count { it.isSelected }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
        ) {
            if (topBarAlpha > 0f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(topBarAlpha)
                        .background(surfaceColor.copy(alpha = 0.96f)),
                )
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .alpha(topBarAlpha),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(appSystemBarsInsets.only(WindowInsetsSides.Horizontal))
                    .padding(top = statusBarTop + 8.dp, bottom = 8.dp, start = 14.dp, end = 14.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("album_back_button"),
                ) {
                    com.cgens67.avidtune.ui.component.IconButton(
                        onClick = {
                            if (selection) {
                                selection = false
                                wrappedSongs.forEach { it.isSelected = false }
                            } else {
                                navController.navigateUp()
                            }
                        },
                        onLongClick = {
                            if (!selection) {
                                navController.backToMain()
                            }
                        },
                    ) {
                        Icon(
                            painter = painterResource(
                                if (selection) R.drawable.close else R.drawable.arrow_back
                            ),
                            contentDescription = stringResource(
                                if (selection) R.string.close else R.string.back
                            ),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Text(
                    text = if (selection) {
                        pluralStringResource(R.plurals.n_song, selectedCount, selectedCount)
                    } else {
                        albumData?.album?.title.orEmpty()
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                        .alpha(if (selection) 1f else if (isLandscape) 0f else topBarAlpha),
                )

                val enterTransition = fadeIn(tween(350)) +
                    expandHorizontally(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)) +
                    scaleIn(initialScale = 0.3f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))

                val exitTransition = fadeOut(tween(200)) +
                    shrinkHorizontally(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)) +
                    scaleOut(targetScale = 0.3f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))

                AnimatedVisibility(
                    visible = selection,
                    enter = enterTransition,
                    exit = exitTransition,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("album_select_all_button"),
                        ) {
                            IconButton(
                                onClick = {
                                    val selectAll = selectedCount != wrappedSongs.size
                                    wrappedSongs.forEach { it.isSelected = selectAll }
                                },
                            ) {
                                Icon(
                                    painter = painterResource(
                                        if (selectedCount == wrappedSongs.size) R.drawable.deselect else R.drawable.select_all
                                    ),
                                    contentDescription = stringResource(R.string.select_all),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("album_selection_more_button"),
                        ) {
                            IconButton(
                                onClick = {
                                    menuState.show {
                                        SelectionSongMenu(
                                            songSelection = wrappedSongs.filter { it.isSelected }.map { it.item },
                                            onDismiss = menuState::dismiss,
                                            clearAction = {
                                                selection = false
                                                wrappedSongs.forEach { it.isSelected = false }
                                            }
                                        )
                                    }
                                },
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.more_vert),
                                    contentDescription = stringResource(R.string.more_options),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = !selection,
                    enter = enterTransition,
                    exit = exitTransition,
                ) {
                    if (albumData != null) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("album_share_button"),
                        ) {
                            IconButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText(
                                        context.getString(R.string.clip_album_link),
                                        "https://music.youtube.com/playlist?list=${albumData.album.playlistId}"
                                    )
                                    clipboard.setPrimaryClip(clip)
                                    Toast.makeText(context, R.string.link_copied, Toast.LENGTH_SHORT).show()
                                },
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.link),
                                    contentDescription = stringResource(R.string.copy_link),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumHeaderContent(
    albumData: AlbumWithSongs,
    artworkSize: Dp,
    thumbnailCornerRadius: Float,
    coverResolution: CoverResolution,
    isPlaying: Boolean,
    isCurrentAlbum: Boolean,
    downloadState: Int,
    enableDescriptions: Boolean,
    isDescriptionLoading: Boolean,
    albumDescription: String?,
    descriptionProvider: String?,
    isTranslated: Boolean,
    canTranslate: Boolean,
    isExplicit: Boolean,
    onToggleTranslation: () -> Unit,
    navController: NavController,
    onPlayClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onLikeClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onShareClick: () -> Unit,
    onMoreOptionsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val horizontalPadding = if (artworkSize <= 160.dp) 20.dp else 32.dp

    val releaseType = remember(albumData) {
        val title = albumData.album.title.trim()
        val count = if (albumData.songs.isNotEmpty()) albumData.songs.size else albumData.album.songCount
        when {
            title.endsWith(" - Single", ignoreCase = true) ||
            title.endsWith(" (Single)", ignoreCase = true) ||
            title.endsWith("[Single]", ignoreCase = true) ||
            count == 1 -> AlbumReleaseType.SINGLE

            title.endsWith(" - EP", ignoreCase = true) ||
            title.endsWith(" (EP)", ignoreCase = true) ||
            title.endsWith("[EP]", ignoreCase = true) ||
            title.endsWith(" EP") ||
            count in 2..6 -> AlbumReleaseType.EP

            else -> AlbumReleaseType.ALBUM
        }
    }

    val effectiveIsExplicit = remember(isExplicit, albumData.album.title) {
        isExplicit || albumData.album.title.contains("explicit", ignoreCase = true)
    }

    val cleanAlbumTitle = remember(albumData.album.title, effectiveIsExplicit) {
        if (effectiveIsExplicit) {
            albumData.album.title
                .replace(Regex("""\s*[\(\[](Explicit|explicit)[\)\]]"""), "")
                .trim()
        } else {
            albumData.album.title
        }
    }

    val explicitTransitionState = remember(albumData.album.id) {
        MutableTransitionState(false)
    }

    LaunchedEffect(effectiveIsExplicit) {
        explicitTransitionState.targetState = effectiveIsExplicit
    }

    val explicitTransition = updateTransition(
        transitionState = explicitTransitionState,
        label = "explicitTransition"
    )

    val explicitWidth by explicitTransition.animateFloat(
        transitionSpec = {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "explicitWidth"
    ) { state ->
        if (state) 28f else 0f
    }

    val explicitScale by explicitTransition.animateFloat(
        transitionSpec = {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "explicitScale"
    ) { state ->
        if (state) 1f else 0.3f
    }

    val explicitAlpha by explicitTransition.animateFloat(
        transitionSpec = {
            tween(if (targetState) 350 else 200)
        },
        label = "explicitAlpha"
    ) { state ->
        if (state) 1f else 0f
    }

    val cleanAlbumTitleAnnotated = remember(cleanAlbumTitle, explicitWidth) {
        buildAnnotatedString {
            append(cleanAlbumTitle)
            if (explicitWidth > 0f) {
                appendInlineContent("explicitIcon", "[E]")
            }
        }
    }

    val inlineContent = remember(explicitWidth, explicitScale, explicitAlpha) {
        if (explicitWidth > 0f) {
            mapOf(
                "explicitIcon" to InlineTextContent(
                    Placeholder(
                        width = explicitWidth.sp,
                        height = 18.sp,
                        placeholderVerticalAlign = PlaceholderVerticalAlign.Center
                    )
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.explicit),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(16.dp)
                                .scale(explicitScale)
                                .alpha(explicitAlpha)
                        )
                    }
                }
            )
        } else {
            emptyMap()
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(56.dp))

        // Artwork
        Box(
            modifier = Modifier
                .size(artworkSize)
                .clip(RoundedCornerShape(thumbnailCornerRadius.dp))
        ) {
            AsyncImage(
                model = albumData.album.thumbnailUrl?.resize(coverResolution.size, coverResolution.size),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            IconButton(
                onClick = {
                    CoroutineScope(Dispatchers.IO).launch {
                        albumData.album.thumbnailUrl?.let {
                            saveAlbumImageToGallery(
                                context,
                                it.resize(coverResolution.size, coverResolution.size),
                                albumData.album.title
                            )
                        }
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f))
            ) {
                Icon(
                    painter = painterResource(R.drawable.download),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Title with inline animated Explicit icon
        Row(
            modifier = Modifier
                .padding(horizontal = horizontalPadding)
                .padding(top = 12.dp)
                .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = cleanAlbumTitleAnnotated,
                inlineContent = inlineContent,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Artists
        val variousArtistsLabel = stringResource(R.string.various_artists)
        val albumTrackArtists = remember(albumData.songs, albumData.album.title, variousArtistsLabel) {
            extractAlbumTrackArtists(
                songs = albumData.songs,
                albumTitle = albumData.album.title,
                localizedVariousLabel = variousArtistsLabel,
            )
        }
        var showAlbumArtistsDialog by rememberSaveable { mutableStateOf(false) }

        if (showAlbumArtistsDialog) {
            AlbumArtistsDialog(
                artists = albumTrackArtists,
                albumTitle = albumData.album.title,
                onArtistClick = { entry ->
                    showAlbumArtistsDialog = false
                    if (entry.id.isNotBlank()) {
                        navController.navigate("artist/${entry.id}")
                    }
                },
                onDismiss = { showAlbumArtistsDialog = false },
            )
        }

        val fallbackLeadArtists = remember(albumData.artists, albumData.songs) {
            if (albumData.artists.isNotEmpty()) {
                emptyList()
            } else {
                albumData.songs
                    .mapNotNull { song -> song.artists.firstOrNull()?.takeIf { artist -> artist.name.isNotBlank() } }
                    .distinctBy { artist -> artist.name.trim().lowercase() }
            }
        }
        val displayArtists = if (albumData.artists.isNotEmpty()) {
            albumData.artists
        } else if (fallbackLeadArtists.size == 1) {
            fallbackLeadArtists
        } else {
            emptyList()
        }
        val showFallbackVariousArtists = displayArtists.isEmpty() && fallbackLeadArtists.size > 1
        val canOpenVariousPicker = albumTrackArtists.isNotEmpty()
        val hasClickableArtist = if (showFallbackVariousArtists) {
            canOpenVariousPicker
        } else {
            displayArtists.any { artist ->
                val isVarious = isVariousArtistsName(artist.name, variousArtistsLabel)
                if (isVarious) canOpenVariousPicker else artist.id.isNotBlank()
            }
        }

        if (displayArtists.isNotEmpty() || showFallbackVariousArtists) {
            Text(
                text = buildAnnotatedString {
                    if (showFallbackVariousArtists) {
                        if (canOpenVariousPicker) {
                            val link = LinkAnnotation.Clickable("various_artists") {
                                showAlbumArtistsDialog = true
                            }
                            withLink(link) {
                                append(variousArtistsLabel)
                            }
                        } else {
                            append(variousArtistsLabel)
                        }
                    } else {
                        displayArtists.fastForEachIndexed { index, artist ->
                            val isVarious = isVariousArtistsName(artist.name, variousArtistsLabel)
                            when {
                                isVarious && canOpenVariousPicker -> {
                                    val link = LinkAnnotation.Clickable("various_artists_${artist.id}") {
                                        showAlbumArtistsDialog = true
                                    }
                                    withLink(link) {
                                        append(artist.name)
                                    }
                                }
                                !isVarious && artist.id.isNotBlank() -> {
                                    val link = LinkAnnotation.Clickable(artist.id) {
                                        navController.navigate("artist/${artist.id}")
                                    }
                                    withLink(link) {
                                        append(artist.name)
                                    }
                                }
                                else -> {
                                    append(artist.name)
                                }
                            }
                            if (index != displayArtists.lastIndex) {
                                append(", ")
                            }
                        }
                    }
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (hasClickableArtist) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(horizontal = horizontalPadding)
                    .padding(top = 4.dp)
                    .testTag("album_artists_text")
            )
        }

        // Meta line
        val totalDuration = albumData.songs.sumOf { it.song.duration }
        val hours = totalDuration / 3600
        val minutes = (totalDuration % 3600) / 60
        val durationStr = if (hours > 0) {
            stringResource(R.string.duration_hours_minutes, hours, minutes)
        } else {
            stringResource(R.string.minutes_short, minutes)
        }

        val releaseTypeText = when (releaseType) {
            AlbumReleaseType.ALBUM -> stringResource(R.string.album_text)
            AlbumReleaseType.SINGLE -> stringResource(R.string.single_text)
            AlbumReleaseType.EP -> stringResource(R.string.ep_text)
        }

        Text(
            text = listOfNotNull(
                releaseTypeText,
                albumData.album.year?.toString(),
                pluralStringResource(R.plurals.n_song, albumData.songs.size, albumData.songs.size),
                durationStr
            ).joinToString(" • "),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = horizontalPadding)
                .padding(top = 4.dp)
        )

        // Action Play / Shuffle Buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding)
                .padding(top = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val playInteractionSource = remember { MutableInteractionSource() }
            val isPlayPressed by playInteractionSource.collectIsPressedAsState()
            val playCornerRadius by animateDpAsState(
                targetValue = if (isPlayPressed) 28.dp else 16.dp,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "playCornerRadius"
            )

            Button(
                onClick = onPlayClick,
                interactionSource = playInteractionSource,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(playCornerRadius),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(
                    painter = painterResource(if (isPlaying && isCurrentAlbum) R.drawable.pause else R.drawable.play),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isPlaying && isCurrentAlbum) stringResource(R.string.media3_controls_pause_description) else stringResource(R.string.play),
                    fontWeight = FontWeight.SemiBold
                )
            }

            val shuffleInteractionSource = remember { MutableInteractionSource() }
            val isShufflePressed by shuffleInteractionSource.collectIsPressedAsState()
            val shuffleCornerRadius by animateDpAsState(
                targetValue = if (isShufflePressed) 28.dp else 16.dp,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "shuffleCornerRadius"
            )

            FilledTonalButton(
                onClick = onShuffleClick,
                interactionSource = shuffleInteractionSource,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(shuffleCornerRadius)
            ) {
                Icon(
                    painter = painterResource(R.drawable.shuffle),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.shuffle),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Icon Actions Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding)
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onLikeClick) {
                Icon(
                    painter = painterResource(
                        if (albumData.album.bookmarkedAt != null) R.drawable.favorite else R.drawable.favorite_border
                    ),
                    contentDescription = null,
                    tint = if (albumData.album.bookmarkedAt != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDownloadClick) {
                when (downloadState) {
                    Download.STATE_COMPLETED -> {
                        Icon(painterResource(R.drawable.offline), null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Download.STATE_DOWNLOADING -> {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    }
                    else -> {
                        Icon(painterResource(R.drawable.download), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            IconButton(onClick = onShareClick) {
                Icon(painterResource(R.drawable.share), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onMoreOptionsClick) {
                Icon(painterResource(R.drawable.more_vert), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Description Section: Controlled by EnableDescriptionsKey
        if (enableDescriptions) {
            if (isDescriptionLoading) {
                ShimmerHost(modifier = Modifier.padding(horizontal = horizontalPadding, vertical = 12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Spacer(modifier = Modifier.fillMaxWidth().height(12.dp).background(MaterialTheme.colorScheme.onSurface, RoundedCornerShape(6.dp)))
                        Spacer(modifier = Modifier.fillMaxWidth(0.7f).height(12.dp).background(MaterialTheme.colorScheme.onSurface, RoundedCornerShape(6.dp)))
                    }
                }
            } else if (!albumDescription.isNullOrBlank()) {
                var isDescExpanded by rememberSaveable { mutableStateOf(false) }
                val desc = albumDescription

                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(horizontal = horizontalPadding)
                        .padding(top = 8.dp)
                        .fillMaxWidth()
                        .clickable { isDescExpanded = !isDescExpanded }
                        .animateContentSize(),
                    maxLines = if (isDescExpanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding)
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!descriptionProvider.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    painter = painterResource(
                                        when (descriptionProvider) {
                                            "Wikipedia" -> R.drawable.language
                                            else -> R.drawable.info
                                        }
                                    ),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = stringResource(R.string.fetched_by, descriptionProvider),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }

                    if (canTranslate || isTranslated) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onToggleTranslation() }
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.translate),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isTranslated) stringResource(R.string.show_original) else stringResource(R.string.Translate),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

suspend fun saveAlbumImageToGallery(context: Context, imageUrl: String, albumTitle: String) {
    try {
        val request = ImageRequest.Builder(context)
            .data(imageUrl)
            .build()

        val drawable = context.imageLoader.execute(request).drawable

        if (drawable != null) {
            val bitmap = drawable.toBitmap()

            val displayName = "${albumTitle.replace(" ", "_")}.png"
            val mimeType = "image/png"

            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES)
            }

            val contentResolver = context.contentResolver
            val uri = contentResolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                contentValues
            )

            uri?.let {
                contentResolver.openOutputStream(it)?.use { outputStream ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 100, outputStream)
                }

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        R.string.save_picture_success,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    } catch (e: IOException) {
        withContext(Dispatchers.Main) {
            Toast.makeText(
                context,
                R.string.error_saving_image,
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
