package com.cgens67.avidtune.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.media3.common.C
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.request.ImageRequest
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.AccountChannelHandleKey
import com.cgens67.avidtune.constants.AccountNameKey
import com.cgens67.avidtune.constants.InnerTubeCookieKey
import com.cgens67.avidtune.ui.component.DefaultDialog
import com.cgens67.avidtune.ui.component.MenuGroup
import com.cgens67.avidtune.ui.component.MenuItemData
import com.cgens67.avidtune.utils.COMMENT_TOKEN_REGEX
import com.cgens67.avidtune.utils.parseCommentTimestampMs
import com.cgens67.avidtune.utils.rememberPreference
import com.cgens67.avidtune.viewmodels.HomeViewModel
import com.cgens67.avidtune.viewmodels.YTMusicCommentViewModel
import com.cgens67.innertube.YouTube
import com.cgens67.innertube.models.comment.CommentRenderer
import com.cgens67.innertube.models.comment.CommentThreadRenderer
import com.cgens67.innertube.models.comment.LiveChatMessage
import com.cgens67.innertube.models.comment.LiveChatPart
import com.cgens67.innertube.utils.parseCookieString
import kotlinx.coroutines.launch

enum class CommentSort {
    TOP,
    NEWEST,
    TIMED
}

private enum class CommentSheetTab {
    COMMENTS,
    LIVE_CHAT,
}

private fun commentListItemShape(index: Int, count: Int, radius: Dp = 20.dp): RoundedCornerShape {
    val smallRadius = 6.dp
    return when {
        count <= 1 -> RoundedCornerShape(radius)
        index == 0 -> RoundedCornerShape(
            topStart = radius,
            topEnd = radius,
            bottomStart = smallRadius,
            bottomEnd = smallRadius
        )
        index == count - 1 -> RoundedCornerShape(
            topStart = smallRadius,
            topEnd = smallRadius,
            bottomStart = radius,
            bottomEnd = radius
        )
        else -> RoundedCornerShape(smallRadius)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CommentSheet(
    videoId: String,
    onDismiss: () -> Unit,
    onNavigateToLogin: (() -> Unit)? = null,
    isLive: Boolean = false,
    homeViewModel: HomeViewModel = hiltViewModel(),
    commentViewModel: YTMusicCommentViewModel = hiltViewModel()
) {
    val scope = rememberCoroutineScope()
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

    val (innerTubeCookie, _) = rememberPreference(InnerTubeCookieKey, "")
    val (accountChannelHandle, _) = rememberPreference(AccountChannelHandleKey, "")
    val (accountNamePref, _) = rememberPreference(AccountNameKey, "")
    val accountName by homeViewModel.accountName.collectAsState()
    val accountImageUrl by homeViewModel.accountImageUrl.collectAsState()
    val currentAccountInfo by commentViewModel.currentAccountInfo.collectAsState()

    val isLoggedIn = remember(innerTubeCookie) {
        innerTubeCookie.isNotEmpty() && "SAPISID" in parseCookieString(innerTubeCookie)
    }

    val comments by commentViewModel.comments.collectAsState()
    val isLoading by commentViewModel.isLoading.collectAsState()
    val isLoadingMore by commentViewModel.isLoadingMore.collectAsState()
    val isError by commentViewModel.isError.collectAsState()
    val totalComments by commentViewModel.totalComments.collectAsState()
    val selectedSort by commentViewModel.selectedSort.collectAsState()
    val isSubmitting by commentViewModel.isSubmitting.collectAsState()

    val replies by commentViewModel.replies.collectAsState()
    val isLoadingReplies by commentViewModel.isLoadingReplies.collectAsState()
    val hasNextPage by commentViewModel.hasNextPage.collectAsState()
    val hasNextRepliesPage by commentViewModel.hasNextRepliesPage.collectAsState()
    val likedCommentIds by commentViewModel.likedCommentIds.collectAsState()
    val translatedComments by commentViewModel.translatedComments.collectAsState()
    val showingOriginalIds by commentViewModel.showingOriginalIds.collectAsState()
    val translatingCommentIds by commentViewModel.translatingCommentIds.collectAsState()
    val liveChatMessages by commentViewModel.liveChatMessages.collectAsState()
    val isLiveChatLoading by commentViewModel.isLiveChatLoading.collectAsState()
    val isLiveChatUnavailable by commentViewModel.isLiveChatUnavailable.collectAsState()
    val isLiveChatAvailable by commentViewModel.isLiveChatAvailable.collectAsState()
    val isLiveChatReplay by commentViewModel.isLiveChatReplay.collectAsState()
    val isLiveChatEnded by commentViewModel.isLiveChatEnded.collectAsState()
    val isLoadingMoreLiveChat by commentViewModel.isLoadingMoreLiveChat.collectAsState()
    val canSendLiveChat by commentViewModel.canSendLiveChat.collectAsState()
    val isSendingLiveChat by commentViewModel.isSendingLiveChat.collectAsState()
    val autoTranslateLiveChat by commentViewModel.autoTranslateLiveChat.collectAsState()
    val liveChatListState = rememberLazyListState()
    var activeTab by rememberSaveable(videoId, isLive) {
        mutableStateOf(if (isLive) CommentSheetTab.LIVE_CHAT else CommentSheetTab.COMMENTS)
    }
    val isShowingLiveChat = activeTab == CommentSheetTab.LIVE_CHAT
    val hasCommentsTab = !isLive || comments.isNotEmpty() || !totalComments.isNullOrBlank()
    val hasLiveChatTab = isLive || isLiveChatAvailable
    val context = LocalContext.current
    val guestLikePrompt = stringResource(R.string.sign_in_to_like)
    val fallbackAuthorLabel = stringResource(R.string.you)
    val justNowLabel = stringResource(R.string.just_now)
    val translationFailedLabel = stringResource(R.string.translation_failed)
    val playerConnection = LocalPlayerConnection.current
    val onTimestampClick: (Long) -> Unit = { positionMs ->
        playerConnection?.player?.let { player ->
            val dur = player.duration
            val targetMs = if (dur != C.TIME_UNSET && dur > 0L) {
                positionMs.coerceIn(0L, dur)
            } else {
                positionMs.coerceAtLeast(0L)
            }
            player.seekTo(targetMs)
        }
    }

    var selectedThread by remember { mutableStateOf<CommentThreadRenderer?>(null) }
    var textInput by remember { mutableStateOf("") }
    var replyingToAuthor by remember { mutableStateOf<String?>(null) }

    var menuComment by remember { mutableStateOf<CommentRenderer?>(null) }
    var deleteCommentId by remember { mutableStateOf<String?>(null) }
    var fullscreenGifUrl by remember { mutableStateOf<String?>(null) }

    val commentsListState = rememberLazyListState()
    val repliesListState = rememberLazyListState()

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val clipboardManager = LocalClipboardManager.current
    val isDark = isSystemInDarkTheme()
    val cookie12 = MaterialShapes.Cookie12Sided.toShape()

    val currentUserName = remember(accountNamePref, currentAccountInfo, accountName) {
        accountNamePref.ifBlank { currentAccountInfo?.name.orEmpty() }
            .ifBlank { accountName }
    }
    val currentUserHandle = remember(accountChannelHandle, currentAccountInfo) {
        accountChannelHandle.ifBlank { currentAccountInfo?.channelHandle.orEmpty() }
    }
    val currentUserAvatar = remember(currentAccountInfo, accountImageUrl) {
        currentAccountInfo?.thumbnailUrl ?: accountImageUrl
    }

    LaunchedEffect(Unit) {
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    LaunchedEffect(isLoggedIn, innerTubeCookie) {
        if (isLoggedIn) {
            commentViewModel.ensureAccountInfo(innerTubeCookie)
        } else {
            commentViewModel.ensureAccountInfo("")
        }
    }

    LaunchedEffect(videoId, innerTubeCookie) {
        commentViewModel.loadComments(videoId, forceRefresh = false)
    }

    LaunchedEffect(videoId, isLive) {
        if (!isLive) {
            commentViewModel.probeLiveChatAvailability(videoId)
        }
    }

    DisposableEffect(videoId, isShowingLiveChat) {
        if (isShowingLiveChat) {
            commentViewModel.stopLiveSync()
            commentViewModel.startLiveChat(videoId)
        } else {
            commentViewModel.stopLiveChat()
            commentViewModel.startLiveSync(videoId)
        }
        onDispose {
            commentViewModel.stopLiveSync()
            commentViewModel.stopLiveChat()
        }
    }

    var liveChatAutoScroll by remember(videoId) { mutableStateOf(true) }
    var didInitialLiveScroll by remember(videoId) { mutableStateOf(false) }

    val liveChatPauseOnScrollUp = remember(videoId) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f && liveChatListState.canScrollForward) {
                    liveChatAutoScroll = false
                }
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(isShowingLiveChat, isLiveChatReplay, liveChatListState) {
        if (!isShowingLiveChat || isLiveChatReplay) return@LaunchedEffect
        snapshotFlow {
            liveChatListState.canScrollForward to liveChatListState.layoutInfo.totalItemsCount
        }.collect { (canScrollForward, totalCount) ->
            if (!canScrollForward && totalCount > 0) {
                liveChatAutoScroll = true
            }
        }
    }

    val latestLiveChatId = liveChatMessages.lastOrNull()?.id
    LaunchedEffect(isShowingLiveChat, isLiveChatReplay, latestLiveChatId, liveChatMessages.size, liveChatAutoScroll) {
        if (isShowingLiveChat && !isLiveChatReplay && liveChatMessages.isNotEmpty() && liveChatAutoScroll) {
            val lastIndex = liveChatMessages.lastIndex
            if (!didInitialLiveScroll) {
                liveChatListState.scrollToItem(lastIndex)
                didInitialLiveScroll = true
            } else {
                liveChatListState.animateScrollToItem(lastIndex)
            }
        }
    }

    LaunchedEffect(selectedThread) {
        commentViewModel.selectThread(selectedThread)
    }

    val onSend: () -> Unit = {
        if (isShowingLiveChat) {
            if (textInput.isNotBlank() && !isSendingLiveChat && !isLiveChatReplay) {
                val msg = textInput
                commentViewModel.sendLiveChatMessage(
                    text = msg,
                    authorName = currentUserName.ifBlank { fallbackAuthorLabel },
                    authorAvatarUrl = currentUserAvatar,
                    onSuccess = {
                        textInput = ""
                        liveChatAutoScroll = true
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    },
                    onError = {
                        Toast.makeText(context, context.getString(R.string.live_chat_unavailable), Toast.LENGTH_SHORT).show()
                    },
                )
            }
        } else {
        val currentThread = selectedThread
        if (currentThread == null) {
            if (textInput.isNotBlank() && !isSubmitting) {
                val textToPost = textInput.trim()
                textInput = ""
                focusManager.clearFocus()
                commentViewModel.postComment(
                    videoId = videoId,
                    text = textToPost,
                    authorName = currentUserName,
                    authorAvatar = currentUserAvatar,
                    fallbackAuthorLabel = fallbackAuthorLabel,
                    justNowLabel = justNowLabel,
                    onSuccess = {
                        scope.launch { commentsListState.animateScrollToItem(0) }
                    }
                )
            }
        } else {
            val mainComment = currentThread.comment?.commentRenderer
            val cid = mainComment?.commentId.orEmpty()
            val replyParams = mainComment?.actionButtons?.commentActionButtonsRenderer?.replyButton
                ?.buttonRenderer?.serviceEndpoint?.createCommentReplyEndpoint?.createReplyParams
                ?: mainComment?.actionButtons?.commentActionButtonsRenderer?.replyButton
                    ?.buttonRenderer?.command?.createCommentReplyEndpoint?.createReplyParams
                ?: if (videoId.isNotBlank() && cid.isNotBlank()) YouTube.buildReplyParams(videoId, cid) else null

            if (textInput.isNotBlank() && !isSubmitting && replyParams != null) {
                val textToPost = textInput.trim()
                textInput = ""
                replyingToAuthor = null
                focusManager.clearFocus()
                commentViewModel.postReply(
                    text = textToPost,
                    createReplyParams = replyParams,
                    videoId = videoId,
                    commentId = cid,
                    authorName = currentUserName,
                    authorAvatar = currentUserAvatar,
                    fallbackAuthorLabel = fallbackAuthorLabel,
                    justNowLabel = justNowLabel,
                    onSuccess = {
                        scope.launch { repliesListState.animateScrollToItem(replies.size) }
                    }
                )
            }
        }
        }
    }

    val onDeleteComment: (String) -> Unit = { id ->
        if (selectedThread?.comment?.commentRenderer?.commentId == id) {
            selectedThread = null
        }
        commentViewModel.deleteComment(id)
        commentViewModel.deleteReply(id)
    }

    val onReplyToAuthor: (String) -> Unit = { author ->
        val clean = author.trim().removePrefix("@")
        replyingToAuthor = clean
        val handle = "@$clean"
        if (!textInput.contains(handle)) {
            textInput = if (textInput.isBlank()) "$handle " else "$textInput $handle "
        }
        scope.launch {
            try {
                focusRequester.requestFocus()
                keyboardController?.show()
            } catch (_: Exception) {
            }
        }
    }

    val onLikeClick: (CommentRenderer) -> Unit = { renderer ->
        val cid = renderer.commentId.orEmpty()
        if (cid.isNotBlank()) {
            if (isLoggedIn) {
                val initialLiked = renderer.voteStatus == "UPVOTE"
                commentViewModel.toggleLikeComment(cid, initialLiked)
            } else {
                Toast.makeText(context, guestLikePrompt, Toast.LENGTH_SHORT).show()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        properties = ModalBottomSheetProperties(
            shouldDismissOnBackPress = selectedThread == null
        )
    ) {
        BackHandler(enabled = selectedThread != null) {
            focusManager.clearFocus()
            keyboardController?.hide()
            selectedThread = null
            textInput = ""
            replyingToAuthor = null
        }

        Column(
            modifier = Modifier
                .fillMaxHeight()
                .nestedScroll(nestedScrollConnection)
                .windowInsetsPadding(com.cgens67.avidtune.rememberAppSystemBarsInsets().only(WindowInsetsSides.Bottom))
        ) {
            val isDetail = selectedThread != null

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (isDetail) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                selectedThread = null
                                textInput = ""
                                replyingToAuthor = null
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .testTag("comments_back_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(R.drawable.arrow_back),
                                    contentDescription = stringResource(R.string.back),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.replies),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isShowingLiveChat && !isLiveChatReplay) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.error)
                            )
                        }
                        Text(
                            text = stringResource(
                                when {
                                    isShowingLiveChat && isLiveChatReplay -> R.string.live_chat_replay
                                    isShowingLiveChat -> R.string.live_chat
                                    else -> R.string.comments_header
                                }
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (!isShowingLiveChat) {
                            val countDisplay = if (!totalComments.isNullOrBlank()) {
                                totalComments!!.replace("Comments", "", ignoreCase = true)
                                    .replace("Comment", "", ignoreCase = true)
                                    .trim()
                            } else if (comments.isNotEmpty()) {
                                "${comments.size}"
                            } else {
                                null
                            }

                            if (countDisplay != null) {
                                Text(
                                    text = countDisplay,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isShowingLiveChat && !isDetail) {
                        Surface(
                            onClick = { commentViewModel.toggleAutoTranslateLiveChat() },
                            shape = CircleShape,
                            color = if (autoTranslateLiveChat) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            },
                            contentColor = if (autoTranslateLiveChat) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("live_chat_auto_translate_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.translate),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.live_chat_auto_translate),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (autoTranslateLiveChat) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            scope.launch { sheetState.hide() }.invokeOnCompletion {
                                if (!sheetState.isVisible) onDismiss()
                            }
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(38.dp)
                            .testTag("comments_close_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.close),
                                contentDescription = stringResource(R.string.close),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (!isDetail && hasCommentsTab && hasLiveChatTab) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val chatLabel = stringResource(
                        if (isLiveChatReplay) R.string.live_chat_replay else R.string.live_chat
                    )
                    Surface(
                        onClick = {
                            activeTab = CommentSheetTab.COMMENTS
                            focusManager.clearFocus()
                        },
                        shape = CircleShape,
                        color = if (!isShowingLiveChat) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        contentColor = if (!isShowingLiveChat) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("comments_tab_button")
                    ) {
                        Text(
                            text = stringResource(R.string.comments_header),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (!isShowingLiveChat) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }

                    Surface(
                        onClick = {
                            activeTab = CommentSheetTab.LIVE_CHAT
                            selectedThread = null
                            replyingToAuthor = null
                            focusManager.clearFocus()
                        },
                        shape = CircleShape,
                        color = if (isShowingLiveChat) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        contentColor = if (isShowingLiveChat) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("live_chat_tab_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            if (!isLiveChatReplay) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.error)
                                )
                            }
                            Text(
                                text = chatLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isShowingLiveChat) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            if (!isDetail && !isShowingLiveChat) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            commentViewModel.switchSort(CommentSort.TOP)
                            scope.launch { commentsListState.scrollToItem(0) }
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selectedSort == CommentSort.TOP) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        contentColor = if (selectedSort == CommentSort.TOP) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.testTag("comments_sort_top")
                    ) {
                        Text(
                            text = stringResource(R.string.top_comments),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selectedSort == CommentSort.TOP) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }

                    Surface(
                        onClick = {
                            commentViewModel.switchSort(CommentSort.NEWEST)
                            scope.launch { commentsListState.scrollToItem(0) }
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selectedSort == CommentSort.NEWEST) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        contentColor = if (selectedSort == CommentSort.NEWEST) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.testTag("comments_sort_newest")
                    ) {
                        Text(
                            text = stringResource(R.string.newest_comments),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selectedSort == CommentSort.NEWEST) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }

                    Surface(
                        onClick = {
                            commentViewModel.switchSort(CommentSort.TIMED)
                            scope.launch { commentsListState.scrollToItem(0) }
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selectedSort == CommentSort.TIMED) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        contentColor = if (selectedSort == CommentSort.TIMED) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.testTag("comments_sort_timed")
                    ) {
                        Text(
                            text = stringResource(R.string.timed_comments),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selectedSort == CommentSort.TIMED) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            } else {
                Spacer(modifier = Modifier.height(4.dp))
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))

            var timedAutoFetchPages by remember(videoId) { mutableIntStateOf(0) }
            LaunchedEffect(selectedSort, comments.isEmpty(), hasNextPage, isLoading, isLoadingMore) {
                if (
                    selectedSort == CommentSort.TIMED &&
                    comments.isEmpty() &&
                    hasNextPage &&
                    !isLoading &&
                    !isLoadingMore &&
                    timedAutoFetchPages < 2
                ) {
                    timedAutoFetchPages++
                    commentViewModel.loadMoreComments()
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = selectedThread,
                    transitionSpec = {
                        if (targetState != null) {
                            (slideInHorizontally { it / 3 } + fadeIn()).togetherWith(
                                slideOutHorizontally { -it / 3 } + fadeOut()
                            )
                        } else {
                            (slideInHorizontally { -it / 3 } + fadeIn()).togetherWith(
                                slideOutHorizontally { it / 3 } + fadeOut()
                            )
                        }
                    },
                    label = "CommentViewTransition"
                ) { thread ->
                    if (isShowingLiveChat) {
                        when {
                            isLiveChatLoading && liveChatMessages.isEmpty() -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    LoadingIndicator(
                                        modifier = Modifier.size(36.dp),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            isLiveChatUnavailable && liveChatMessages.isEmpty() -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Surface(
                                            shape = cookie12,
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier.size(76.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    painter = painterResource(R.drawable.chat_msg),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(34.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        Text(
                                            text = stringResource(R.string.live_chat_unavailable),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                            liveChatMessages.isEmpty() -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.chat_msg),
                                            contentDescription = null,
                                            modifier = Modifier.size(36.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = stringResource(R.string.live_chat_empty),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                            else -> {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    LazyColumn(
                                        state = liveChatListState,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .nestedScroll(liveChatPauseOnScrollUp)
                                            .testTag("live_chat_list"),
                                        contentPadding = PaddingValues(
                                            start = 16.dp,
                                            end = 16.dp,
                                            top = 8.dp,
                                            bottom = 14.dp,
                                        ),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        items(
                                            items = liveChatMessages,
                                            key = { it.id },
                                        ) { chatMessage ->
                                            LiveChatMessageRow(
                                                message = chatMessage,
                                                translatedText = translatedComments[chatMessage.id],
                                                isShowingOriginal = chatMessage.id in showingOriginalIds,
                                                isTranslating = chatMessage.id in translatingCommentIds,
                                                onTimestampClick = if (isLiveChatReplay) onTimestampClick else null,
                                                onToggleTranslate = {
                                                    commentViewModel.toggleTranslateLiveChatMessage(
                                                        message = chatMessage,
                                                        onFailure = {
                                                            Toast.makeText(
                                                                context,
                                                                translationFailedLabel,
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        }
                                                    )
                                                }
                                            )
                                        }

                                        if (isLiveChatReplay && !isLiveChatEnded) {
                                            item(key = "live_chat_replay_more") {
                                                LaunchedEffect(liveChatMessages.size) {
                                                    commentViewModel.loadMoreLiveChatReplay()
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 12.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (isLoadingMoreLiveChat) {
                                                        LoadingIndicator(
                                                            modifier = Modifier.size(28.dp),
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    } else {
                                                        TextButton(
                                                            onClick = { commentViewModel.loadMoreLiveChatReplay() },
                                                            modifier = Modifier.testTag("live_chat_load_more")
                                                        ) {
                                                            Text(text = stringResource(R.string.live_chat_load_more))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = !isLiveChatReplay && !liveChatAutoScroll && liveChatListState.canScrollForward,
                                        enter = fadeIn(),
                                        exit = fadeOut(),
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 12.dp)
                                    ) {
                                        Surface(
                                            onClick = {
                                                liveChatAutoScroll = true
                                                if (liveChatMessages.isNotEmpty()) {
                                                    scope.launch {
                                                        liveChatListState.animateScrollToItem(liveChatMessages.lastIndex)
                                                    }
                                                }
                                            },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            shadowElevation = 4.dp,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("live_chat_jump_latest")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.arrow_downward),
                                                    contentDescription = stringResource(R.string.live_chat_jump_to_latest),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = stringResource(R.string.live_chat_jump_to_latest),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else if (thread == null) {
                        when {
                            (isLoading || (selectedSort == CommentSort.TIMED && isLoadingMore)) && comments.isEmpty() -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(300.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    LoadingIndicator(
                                        modifier = Modifier.size(48.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            isError -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(300.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            painter = painterResource(R.drawable.error),
                                            contentDescription = null,
                                            modifier = Modifier.size(48.dp),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Text(text = stringResource(R.string.no_comments))
                                    }
                                }
                            }
                            comments.isEmpty() -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = cookie12,
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier.size(76.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    painter = painterResource(R.drawable.person),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(36.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text(
                                            text = stringResource(R.string.no_comments),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            else -> {
                                LazyColumn(
                                    state = commentsListState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    itemsIndexed(
                                        comments,
                                        key = { _, item -> item.comment?.commentRenderer?.commentId ?: "comment-${item.hashCode()}" }
                                    ) { index, itemThread ->
                                        val renderer = itemThread.comment?.commentRenderer ?: return@itemsIndexed
                                        val isOwn = commentViewModel.checkIsOwnComment(
                                            renderer,
                                            currentUserName,
                                            currentUserHandle,
                                            isLoggedIn
                                        )
                                        val shape = commentListItemShape(index, comments.size, radius = 20.dp)
                                        val liveReplyCount = commentViewModel.getLiveReplyCount(itemThread)
                                        val cid = renderer.commentId.orEmpty()
                                        val isLiked = likedCommentIds[cid] ?: (renderer.voteStatus == "UPVOTE")
                                        val translatedText = translatedComments[cid]
                                        val isShowingTranslated = translatedText != null && cid !in showingOriginalIds
                                        val isTranslating = cid in translatingCommentIds
                                        val commentRawText = renderer.contentText?.runs?.joinToString("") { it.text }.orEmpty()

                                        CommentCard(
                                            renderer = renderer,
                                            shape = shape,
                                            isOwn = isOwn,
                                            isDark = isDark,
                                            replyCount = liveReplyCount,
                                            isLoggedIn = isLoggedIn,
                                            isLiked = isLiked,
                                            translatedText = translatedText,
                                            isShowingTranslated = isShowingTranslated,
                                            isTranslating = isTranslating,
                                            onToggleTranslate = if (cid.isNotBlank() && commentRawText.isNotBlank()) {
                                                {
                                                    commentViewModel.toggleTranslateComment(cid, commentRawText) {
                                                        Toast.makeText(context, translationFailedLabel, Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            } else {
                                                null
                                            },
                                            onLikeClick = { onLikeClick(renderer) },
                                            onCardClick = {
                                                selectedThread = itemThread
                                                textInput = ""
                                                replyingToAuthor = null
                                            },
                                            onReplyClick = if (isLoggedIn) {
                                                {
                                                    selectedThread = itemThread
                                                    textInput = ""
                                                    val author = renderer.authorText?.runs?.firstOrNull()?.text ?: ""
                                                    onReplyToAuthor(author)
                                                }
                                            } else {
                                                null
                                            },
                                            onTimestampClick = onTimestampClick,
                                            onGifClick = { url -> fullscreenGifUrl = url },
                                            onMoreClick = { menuComment = renderer }
                                        )
                                    }

                                    if (!isLoading && comments.isNotEmpty() && hasNextPage) {
                                        item(key = "pagination_loader") {
                                            LaunchedEffect(comments.size) {
                                                commentViewModel.loadMoreComments()
                                            }
                                            if (isLoadingMore) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 32.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    LoadingIndicator(
                                                        modifier = Modifier.size(36.dp),
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val mainComment = thread.comment?.commentRenderer
                        if (mainComment != null) {
                            val isMainOwn = commentViewModel.checkIsOwnComment(
                                mainComment,
                                currentUserName,
                                currentUserHandle,
                                isLoggedIn
                            )
                            val parentAuthor = mainComment.authorText?.runs?.firstOrNull()?.text ?: ""

                            LazyColumn(
                                state = repliesListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                val mainCid = mainComment.commentId.orEmpty()
                                val isMainLiked = likedCommentIds[mainCid] ?: (mainComment.voteStatus == "UPVOTE")
                                val mainTranslatedText = translatedComments[mainCid]
                                val isMainShowingTranslated = mainTranslatedText != null && mainCid !in showingOriginalIds
                                val isMainTranslating = mainCid in translatingCommentIds
                                val mainRawText = mainComment.contentText?.runs?.joinToString("") { it.text }.orEmpty()

                                item {
                                    CommentCard(
                                        renderer = mainComment,
                                        shape = RoundedCornerShape(24.dp),
                                        isOwn = isMainOwn,
                                        isHero = true,
                                        isDark = isDark,
                                        replyCount = 0,
                                        isLoggedIn = isLoggedIn,
                                        isLiked = isMainLiked,
                                        translatedText = mainTranslatedText,
                                        isShowingTranslated = isMainShowingTranslated,
                                        isTranslating = isMainTranslating,
                                        onToggleTranslate = if (mainCid.isNotBlank() && mainRawText.isNotBlank()) {
                                            {
                                                commentViewModel.toggleTranslateComment(mainCid, mainRawText) {
                                                    Toast.makeText(context, translationFailedLabel, Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        } else {
                                            null
                                        },
                                        onLikeClick = { onLikeClick(mainComment) },
                                        onReplyClick = if (isLoggedIn) {
                                            { onReplyToAuthor(parentAuthor) }
                                        } else {
                                            null
                                        },
                                        onTimestampClick = onTimestampClick,
                                        onGifClick = { url -> fullscreenGifUrl = url },
                                        onMoreClick = { menuComment = mainComment }
                                    )
                                }

                                item {
                                    val liveTotalReplies = maxOf(commentViewModel.getLiveReplyCount(thread), replies.size)
                                    Text(
                                        text = if (liveTotalReplies > 0) {
                                            "$liveTotalReplies " + if (liveTotalReplies == 1) {
                                                stringResource(R.string.reply)
                                            } else {
                                                stringResource(R.string.replies)
                                            }
                                        } else {
                                            stringResource(R.string.replies)
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp)
                                    )
                                }

                                itemsIndexed(
                                    replies,
                                    key = { _, item -> item.commentId ?: "reply-${item.hashCode()}" }
                                ) { index, replyRenderer ->
                                    val isReplyOwn = commentViewModel.checkIsOwnComment(
                                        replyRenderer,
                                        currentUserName,
                                        currentUserHandle,
                                        isLoggedIn
                                    )
                                    val replyShape = commentListItemShape(index, replies.size, radius = 20.dp)
                                    val replyAuthor = replyRenderer.authorText?.runs?.firstOrNull()?.text ?: ""
                                    val replyCid = replyRenderer.commentId.orEmpty()
                                    val isReplyLiked = likedCommentIds[replyCid] ?: (replyRenderer.voteStatus == "UPVOTE")
                                    val replyTranslatedText = translatedComments[replyCid]
                                    val isReplyShowingTranslated = replyTranslatedText != null && replyCid !in showingOriginalIds
                                    val isReplyTranslating = replyCid in translatingCommentIds
                                    val replyRawText = replyRenderer.contentText?.runs?.joinToString("") { it.text }.orEmpty()

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp)
                                    ) {
                                        CommentCard(
                                            renderer = replyRenderer,
                                            shape = replyShape,
                                            isOwn = isReplyOwn,
                                            isReply = true,
                                            isDark = isDark,
                                            replyCount = 0,
                                            isLoggedIn = isLoggedIn,
                                            isLiked = isReplyLiked,
                                            translatedText = replyTranslatedText,
                                            isShowingTranslated = isReplyShowingTranslated,
                                            isTranslating = isReplyTranslating,
                                            onToggleTranslate = if (replyCid.isNotBlank() && replyRawText.isNotBlank()) {
                                                {
                                                    commentViewModel.toggleTranslateComment(replyCid, replyRawText) {
                                                        Toast.makeText(context, translationFailedLabel, Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            } else {
                                                null
                                            },
                                            onLikeClick = { onLikeClick(replyRenderer) },
                                            onReplyClick = if (isLoggedIn) {
                                                { onReplyToAuthor(replyAuthor) }
                                            } else {
                                                null
                                            },
                                            onTimestampClick = onTimestampClick,
                                            onGifClick = { url -> fullscreenGifUrl = url },
                                            onMoreClick = { menuComment = replyRenderer }
                                        )
                                    }
                                }

                                if (replies.isEmpty() && !isLoadingReplies) {
                                    item {
                                        Surface(
                                            shape = RoundedCornerShape(20.dp),
                                            color = if (isDark) {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                modifier = Modifier.padding(16.dp)
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.chat_msg),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(20.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = stringResource(R.string.no_comments),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }

                                if (hasNextRepliesPage) {
                                    item(key = "replies_pagination") {
                                        LaunchedEffect(replies.size) {
                                            commentViewModel.loadMoreReplies()
                                        }
                                        if (isLoadingReplies) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                LoadingIndicator(
                                                    modifier = Modifier.size(32.dp),
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isDetail && replyingToAuthor != null) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 2.dp, bottom = 2.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.chat_msg),
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.replying_to, replyingToAuthor!!),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { replyingToAuthor = null },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.close),
                                contentDescription = stringResource(R.string.close),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            if (isShowingLiveChat && (isLiveChatReplay || (isLiveChatUnavailable && liveChatMessages.isEmpty()))) {
                // Read-only replay chat or disabled live chat
            } else if (isShowingLiveChat && isLoggedIn && !canSendLiveChat) {
                // Read-only stream chat (e.g., members-only or slow/disabled composer)
            } else if (isLoggedIn) {
                val placeholder = when {
                    isShowingLiveChat -> stringResource(R.string.live_chat_placeholder)
                    isDetail -> {
                        val target = replyingToAuthor
                            ?: selectedThread?.comment?.commentRenderer?.authorText?.runs?.firstOrNull()?.text
                        if (!target.isNullOrBlank()) {
                            stringResource(R.string.reply_to_comment, target)
                        } else {
                            stringResource(R.string.add_a_comment)
                        }
                    }
                    else -> stringResource(R.string.add_a_comment)
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!currentUserAvatar.isNullOrBlank()) {
                            AsyncImage(
                                model = currentUserAvatar,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(cookie12),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(cookie12)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.person),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 4.dp)
                                .clickable(
                                    indication = null,
                                    interactionSource = remember { MutableInteractionSource() }
                                ) {
                                    try {
                                        focusRequester.requestFocus()
                                    } catch (_: Exception) {
                                    }
                                },
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (textInput.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = textInput,
                                onValueChange = { textInput = it },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                maxLines = 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                                    .testTag("comment_input_field")
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        if (if (isShowingLiveChat) isSendingLiveChat else isSubmitting) {
                            Box(
                                modifier = Modifier.size(36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                LoadingIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else {
                            Surface(
                                onClick = onSend,
                                enabled = textInput.isNotBlank(),
                                shape = CircleShape,
                                color = if (textInput.isNotBlank()) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                },
                                contentColor = if (textInput.isNotBlank()) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                                },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("comment_send_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(R.drawable.send_chat),
                                        contentDescription = stringResource(R.string.send),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.person),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(if (isShowingLiveChat) R.string.sign_in_to_live_chat else R.string.sign_in_to_comment),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = {
                                scope.launch { sheetState.hide() }.invokeOnCompletion {
                                    if (!sheetState.isVisible) {
                                        onDismiss()
                                        onNavigateToLogin?.invoke()
                                    }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("comments_login_button")
                        ) {
                            Text(
                                text = stringResource(R.string.login),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    menuComment?.let { comment ->
        val actionSheetState = rememberModalBottomSheetState()
        val isOwn = commentViewModel.checkIsOwnComment(
            comment,
            currentUserName,
            currentUserHandle,
            isLoggedIn
        )
        val cid = comment.commentId.orEmpty()
        val commentText = comment.contentText?.runs?.joinToString("") { it.text }.orEmpty()
        val translatedText = translatedComments[cid]
        val isShowingTranslated = translatedText != null && cid !in showingOriginalIds
        val displayedCommentText = if (isShowingTranslated) translatedText.orEmpty() else commentText

        ModalBottomSheet(
            onDismissRequest = { menuComment = null },
            sheetState = actionSheetState,
            dragHandle = { BottomSheetDefaults.DragHandle() },
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(com.cgens67.avidtune.rememberAppSystemBarsInsets().only(WindowInsetsSides.Bottom))
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 32.dp)
            ) {
                MenuGroup(
                    items = listOfNotNull(
                        if (displayedCommentText.isNotBlank()) {
                            MenuItemData(
                                icon = {
                                    Icon(
                                        painter = painterResource(R.drawable.content_copy),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                title = { Text(stringResource(R.string.copy)) },
                                onClick = {
                                    menuComment = null
                                    clipboardManager.setText(AnnotatedString(displayedCommentText))
                                }
                            )
                        } else {
                            null
                        },
                        if (commentText.isNotBlank() && cid.isNotBlank()) {
                            MenuItemData(
                                icon = {
                                    Icon(
                                        painter = painterResource(R.drawable.translate),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                title = {
                                    Text(
                                        stringResource(
                                            if (isShowingTranslated) R.string.show_original_comment else R.string.Translate
                                        )
                                    )
                                },
                                onClick = {
                                    menuComment = null
                                    commentViewModel.toggleTranslateComment(cid, commentText) {
                                        Toast.makeText(context, translationFailedLabel, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                        } else {
                            null
                        },
                        if (isOwn) {
                            MenuItemData(
                                icon = {
                                    Icon(
                                        painter = painterResource(R.drawable.delete),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                title = {
                                    Text(
                                        stringResource(R.string.delete),
                                        color = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    menuComment = null
                                    deleteCommentId = cid
                                }
                            )
                        } else {
                            null
                        }
                    )
                )
            }
        }
    }

    deleteCommentId?.let { cid ->
        DefaultDialog(
            onDismiss = { deleteCommentId = null },
            title = { Text(stringResource(R.string.delete_comment)) },
            buttons = {
                TextButton(onClick = { deleteCommentId = null }) {
                    Text(stringResource(android.R.string.cancel))
                }
                TextButton(
                    onClick = {
                        deleteCommentId = null
                        onDeleteComment(cid)
                    },
                    modifier = Modifier.testTag("comment_delete_confirm_button")
                ) {
                    Text(
                        text = stringResource(R.string.delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        ) {
            Text(
                text = stringResource(R.string.delete_comment_confirm),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }

    fullscreenGifUrl?.let { gifUrl ->
        FullscreenGifDialog(
            gifUrl = gifUrl,
            onDismiss = { fullscreenGifUrl = null }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FullscreenGifDialog(
    gifUrl: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        var imageState by remember(gifUrl) { mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty) }
        val isLoading = imageState is AsyncImagePainter.State.Loading || imageState is AsyncImagePainter.State.Empty
        var scale by remember(gifUrl) { mutableFloatStateOf(1f) }
        var offsetX by remember(gifUrl) { mutableFloatStateOf(0f) }
        var offsetY by remember(gifUrl) { mutableFloatStateOf(0f) }
        var isGesturing by remember(gifUrl) { mutableStateOf(false) }

        val animatedScale by animateFloatAsState(
            targetValue = scale,
            animationSpec = if (isGesturing) spring(stiffness = Spring.StiffnessHigh) else spring(stiffness = Spring.StiffnessMediumLow),
            label = "FullscreenGifScale",
        )
        val animatedOffsetX by animateFloatAsState(
            targetValue = offsetX,
            animationSpec = if (isGesturing) spring(stiffness = Spring.StiffnessHigh) else spring(stiffness = Spring.StiffnessMediumLow),
            label = "FullscreenGifOffsetX",
        )
        val animatedOffsetY by animateFloatAsState(
            targetValue = offsetY,
            animationSpec = if (isGesturing) spring(stiffness = Spring.StiffnessHigh) else spring(stiffness = Spring.StiffnessMediumLow),
            label = "FullscreenGifOffsetY",
        )

        val intrinsicSize = (imageState as? AsyncImagePainter.State.Success)?.painter?.intrinsicSize

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
        ) {
            val vpW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val vpH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

            val (fittedW, fittedH) = remember(intrinsicSize, vpW, vpH) {
                if (intrinsicSize != null &&
                    intrinsicSize.isSpecified &&
                    intrinsicSize.width > 0f &&
                    intrinsicSize.height > 0f
                ) {
                    val ratio = intrinsicSize.width / intrinsicSize.height
                    val vpRatio = vpW / vpH
                    if (ratio > vpRatio) {
                        vpW to (vpW / ratio)
                    } else {
                        (vpH * ratio) to vpH
                    }
                } else {
                    vpW to vpH
                }
            }

            fun clampOffsets(rawX: Float, rawY: Float, targetScale: Float): Offset {
                val maxX = ((fittedW * targetScale) - vpW).coerceAtLeast(0f) / 2f
                val maxY = ((fittedH * targetScale) - vpH).coerceAtLeast(0f) / 2f
                return Offset(
                    x = rawX.coerceIn(-maxX, maxX),
                    y = rawY.coerceIn(-maxY, maxY),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(gifUrl, fittedW, fittedH) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            isGesturing = true
                            val newScale = (scale * zoom).coerceIn(1f, 5f)
                            scale = newScale
                            if (newScale > 1.01f) {
                                val clamped = clampOffsets(offsetX + pan.x, offsetY + pan.y, newScale)
                                offsetX = clamped.x
                                offsetY = clamped.y
                            } else {
                                offsetX = 0f
                                offsetY = 0f
                            }
                            if (zoom == 1f && pan == Offset.Zero) {
                                isGesturing = false
                            }
                        }
                    }
                    .pointerInput(gifUrl, fittedW, fittedH) {
                        detectTapGestures(
                            onDoubleTap = { tapOffset ->
                                isGesturing = false
                                if (scale > 1.05f) {
                                    scale = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                } else {
                                    val targetScale = 2.5f
                                    val centerX = vpW / 2f
                                    val centerY = vpH / 2f
                                    val desiredX = (centerX - tapOffset.x) * (targetScale - 1f)
                                    val desiredY = (centerY - tapOffset.y) * (targetScale - 1f)
                                    val clamped = clampOffsets(desiredX, desiredY, targetScale)
                                    scale = targetScale
                                    offsetX = clamped.x
                                    offsetY = clamped.y
                                }
                            },
                            onTap = {
                                if (scale <= 1.02f) {
                                    onDismiss()
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(gifUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = stringResource(R.string.comment_gif),
                    contentScale = ContentScale.Fit,
                    onState = { imageState = it },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = animatedScale
                            scaleY = animatedScale
                            translationX = animatedOffsetX
                            translationY = animatedOffsetY
                            clip = false
                        }
                )

                androidx.compose.animation.AnimatedVisibility(
                    visible = isLoading,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    LoadingIndicator(
                        modifier = Modifier.size(52.dp),
                        color = Color.White
                    )
                }

                if (imageState is AsyncImagePainter.State.Error) {
                    Icon(
                        painter = painterResource(R.drawable.error),
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(44.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(com.cgens67.avidtune.rememberAppSystemBarsInsets().only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "GIF",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("fullscreen_gif_close_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.18f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.close),
                                contentDescription = stringResource(R.string.close),
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CommentCard(
    renderer: CommentRenderer,
    shape: Shape,
    isOwn: Boolean,
    isDark: Boolean,
    isHero: Boolean = false,
    isReply: Boolean = false,
    replyCount: Int = 0,
    isLoggedIn: Boolean = false,
    isLiked: Boolean = false,
    translatedText: String? = null,
    isShowingTranslated: Boolean = false,
    isTranslating: Boolean = false,
    onToggleTranslate: (() -> Unit)? = null,
    onLikeClick: () -> Unit,
    onCardClick: (() -> Unit)? = null,
    onReplyClick: (() -> Unit)? = null,
    onTimestampClick: ((Long) -> Unit)? = null,
    onGifClick: ((String) -> Unit)? = null,
    onMoreClick: () -> Unit
) {
    Surface(
        shape = shape,
        color = if (isOwn) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            if (isDark) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onCardClick != null) {
                    Modifier.clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { onCardClick() }
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (isHero) 16.dp else if (isReply) 12.dp else 14.dp)
        ) {
            val authorThumbnailUrl = renderer.authorThumbnail?.thumbnails?.lastOrNull()?.url
            val avatarSize = if (isHero) 42.dp else if (isReply) 28.dp else 36.dp
            val avatarIconSize = if (isHero) 22.dp else if (isReply) 16.dp else 20.dp
            val authorName = renderer.authorText?.runs?.firstOrNull()?.text.orEmpty()
            val cookie12 = MaterialShapes.Cookie12Sided.toShape()

            if (!authorThumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = authorThumbnailUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .size(avatarSize)
                        .clip(cookie12),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(avatarSize)
                        .clip(cookie12)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.person),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(avatarIconSize)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                val showPinnedBadge = renderer.isPinned || !renderer.pinnedText.isNullOrBlank()
                if (showPinnedBadge) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .padding(bottom = 4.dp)
                            .testTag("comment_pinned_badge")
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.push_pin),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = renderer.pinnedText?.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.comment_pinned),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = authorName,
                        style = if (isHero) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isOwn) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = stringResource(R.string.you),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        text = renderer.publishedTimeText?.runs?.firstOrNull()?.text ?: "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                val rawText = renderer.contentText?.runs?.joinToString("") { it.text } ?: ""
                val displayText = if (isShowingTranslated && !translatedText.isNullOrBlank()) translatedText else rawText
                val hasGif = !renderer.gifUrl.isNullOrBlank()
                val hasMenuActions = rawText.isNotBlank() || isOwn
                val primaryColor = MaterialTheme.colorScheme.primary
                val styledText = remember(displayText, primaryColor, onTimestampClick) {
                    val timestampLinkStyles = TextLinkStyles(
                        style = SpanStyle(
                            color = primaryColor,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = TextDecoration.Underline
                        )
                    )
                    buildAnnotatedString {
                        var lastIndex = 0
                        COMMENT_TOKEN_REGEX.findAll(displayText).forEach { match ->
                            if (match.range.first > lastIndex) {
                                append(displayText.substring(lastIndex, match.range.first))
                            }
                            val token = match.value
                            if (token.startsWith("@")) {
                                withStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.SemiBold)) {
                                    append(token)
                                }
                            } else {
                                val timestampMs = parseCommentTimestampMs(token)
                                if (timestampMs != null && onTimestampClick != null) {
                                    withLink(
                                        LinkAnnotation.Clickable(
                                            tag = "timestamp_$token",
                                            styles = timestampLinkStyles,
                                            linkInteractionListener = { onTimestampClick(timestampMs) }
                                        )
                                    ) {
                                        append(token)
                                    }
                                } else if (timestampMs != null) {
                                    withStyle(
                                        SpanStyle(
                                            color = primaryColor,
                                            fontWeight = FontWeight.SemiBold,
                                            textDecoration = TextDecoration.Underline
                                        )
                                    ) {
                                        append(token)
                                    }
                                } else {
                                    append(token)
                                }
                            }
                            lastIndex = match.range.last + 1
                        }
                        if (lastIndex < displayText.length) {
                            append(displayText.substring(lastIndex))
                        }
                    }
                }

                if (displayText.isNotBlank() || !hasGif) {
                    Text(
                        text = styledText,
                        style = if (isHero) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                        lineHeight = if (isHero) 22.sp else 20.sp
                    )
                }

                if (isTranslating) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 1.5.dp,
                            color = primaryColor
                        )
                        Text(
                            text = stringResource(R.string.translating),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (!translatedText.isNullOrBlank() && onToggleTranslate != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onToggleTranslate)
                            .padding(vertical = 2.dp, horizontal = 2.dp)
                            .testTag("comment_translation_toggle")
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.translate),
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isShowingTranslated) {
                                "${stringResource(R.string.translated)} · ${stringResource(R.string.show_original_comment)}"
                            } else {
                                stringResource(R.string.Translate)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryColor
                        )
                    }
                }

                if (hasGif) {
                    val gifUrl = renderer.gifUrl!!
                    if (displayText.isNotBlank() || isTranslating || !translatedText.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    var gifState by remember(gifUrl) {
                        mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty)
                    }
                    val isGifLoading = gifState is AsyncImagePainter.State.Loading ||
                        gifState is AsyncImagePainter.State.Empty
                    val isGifError = gifState is AsyncImagePainter.State.Error
                    val intrinsicSize = (gifState as? AsyncImagePainter.State.Success)?.painter?.intrinsicSize

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val maxW = minOf(maxWidth, 320.dp)
                        val maxH = 300.dp
                        val (targetW, targetH) = remember(intrinsicSize, maxW, maxH) {
                            if (intrinsicSize != null && intrinsicSize.isSpecified &&
                                intrinsicSize.width > 0f && intrinsicSize.height > 0f
                            ) {
                                val ratio = (intrinsicSize.width / intrinsicSize.height).coerceIn(0.45f, 2.5f)
                                if (maxW / ratio <= maxH) {
                                    maxW to (maxW / ratio)
                                } else {
                                    (maxH * ratio) to maxH
                                }
                            } else {
                                maxW to 190.dp
                            }
                        }
                        val animatedW by animateDpAsState(
                            targetValue = targetW,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "CommentGifWidth"
                        )
                        val animatedH by animateDpAsState(
                            targetValue = targetH,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "CommentGifHeight"
                        )

                        Box(
                            modifier = Modifier
                                .size(width = animatedW, height = animatedH)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f))
                                .clickable { onGifClick?.invoke(gifUrl) }
                                .testTag("comment_gif_box")
                        ) {
                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(gifUrl)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = stringResource(R.string.comment_gif),
                                contentScale = ContentScale.Fit,
                                onState = { gifState = it },
                                modifier = Modifier.fillMaxSize()
                            )

                            androidx.compose.animation.AnimatedVisibility(
                                visible = isGifLoading,
                                enter = fadeIn(),
                                exit = fadeOut(),
                                modifier = Modifier.align(Alignment.Center)
                            ) {
                                LoadingIndicator(
                                    modifier = Modifier.size(38.dp),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            if (isGifError) {
                                Icon(
                                    painter = painterResource(R.drawable.error),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .align(Alignment.Center)
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = "GIF",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val rawVoteCount = renderer.voteCount?.runs?.firstOrNull()?.text
                    val initiallyLiked = renderer.voteStatus == "UPVOTE"
                    val displayVoteCount = remember(rawVoteCount, isLiked, initiallyLiked) {
                        if (isLiked == initiallyLiked) {
                            rawVoteCount ?: ""
                        } else if (isLiked && !initiallyLiked) {
                            if (rawVoteCount.isNullOrBlank() || rawVoteCount == "0") {
                                "1"
                            } else {
                                val num = rawVoteCount.toIntOrNull()
                                if (num != null) "${num + 1}" else rawVoteCount
                            }
                        } else {
                            val num = rawVoteCount?.toIntOrNull()
                            if (num != null && num > 1) {
                                "${num - 1}"
                            } else if (num == 1) {
                                ""
                            } else {
                                rawVoteCount ?: ""
                            }
                        }
                    }

                    Surface(
                        onClick = onLikeClick,
                        shape = RoundedCornerShape(16.dp),
                        color = if (isLiked) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f)
                        },
                        contentColor = if (isLiked) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("comment_like_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.thumb_up),
                                contentDescription = stringResource(R.string.like),
                                modifier = Modifier.size(15.dp)
                            )
                            if (displayVoteCount.isNotBlank() && displayVoteCount != "0") {
                                Text(
                                    text = displayVoteCount,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    if (replyCount > 0) {
                        Surface(
                            onClick = { onCardClick?.invoke() ?: onReplyClick?.invoke() },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("comment_reply_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.chat_msg),
                                    contentDescription = stringResource(R.string.replies),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = replyCount.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    } else if (isLoggedIn && onReplyClick != null) {
                        Surface(
                            onClick = onReplyClick,
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("comment_reply_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.chat_msg),
                                    contentDescription = stringResource(R.string.reply),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = stringResource(R.string.reply),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    if (renderer.isCreatorHearted) {
                        val heartDescription = renderer.creatorHeartTooltip?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.comment_hearted_by_creator)
                        val heartColor = Color(0xFFFF3B5C)
                        val creatorAvatarUrl = renderer.creatorHeartAvatarUrl?.takeIf { it.isNotBlank() }
                        if (creatorAvatarUrl != null) {
                            Box(
                                modifier = Modifier
                                    .size(width = 28.dp, height = 24.dp)
                                    .testTag("comment_creator_heart_badge")
                            ) {
                                AsyncImage(
                                    model = creatorAvatarUrl,
                                    contentDescription = heartDescription,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(21.dp)
                                        .align(Alignment.CenterStart)
                                        .clip(CircleShape)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(13.dp)
                                        .align(Alignment.BottomEnd)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface)
                                        .padding(1.5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.favorite),
                                        contentDescription = null,
                                        tint = heartColor,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = heartColor.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .size(28.dp)
                                    .testTag("comment_creator_heart_badge")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(R.drawable.favorite),
                                        contentDescription = heartDescription,
                                        tint = heartColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (hasMenuActions) {
                        Surface(
                            onClick = onMoreClick,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("comment_more_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(R.drawable.more_vert),
                                    contentDescription = stringResource(R.string.more_options),
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveChatMessageRow(
    message: LiveChatMessage,
    translatedText: String? = null,
    isShowingOriginal: Boolean = false,
    isTranslating: Boolean = false,
    onTimestampClick: ((Long) -> Unit)? = null,
    onToggleTranslate: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (message.isSuperChat) {
        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
    }
    val authorColor = when {
        message.isAuthor -> MaterialTheme.colorScheme.primary
        message.isModerator -> MaterialTheme.colorScheme.secondary
        message.isMember -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val primaryColor = MaterialTheme.colorScheme.primary
    val isShowingTranslated = !translatedText.isNullOrBlank() && !isShowingOriginal
    val hasTranslatableText = remember(message.messageParts, message.messageText) {
        val textOnly = if (message.messageParts.isNotEmpty()) {
            message.messageParts.filterIsInstance<LiveChatPart.Text>().joinToString(" ") { it.text }
        } else {
            message.messageText
        }
        textOnly.any { it.isLetterOrDigit() }
    }

    val emojiParts = remember(message.messageParts) {
        message.messageParts.filterIsInstance<LiveChatPart.Emoji>()
    }
    val inlineEmojiContent = remember(emojiParts) {
        emojiParts.mapIndexed { index, part ->
            "lc_emoji_$index" to InlineTextContent(
                placeholder = Placeholder(
                    width = 18.sp,
                    height = 18.sp,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.Center,
                )
            ) {
                AsyncImage(
                    model = part.imageUrl,
                    contentDescription = part.fallback.ifBlank { null },
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }.toMap()
    }

    val displayMessage = remember(message.messageParts, message.messageText, translatedText, isShowingTranslated) {
        buildAnnotatedString {
            if (isShowingTranslated) {
                append(translatedText.orEmpty())
                if (emojiParts.isNotEmpty()) {
                    append(" ")
                    emojiParts.forEachIndexed { index, part ->
                        appendInlineContent("lc_emoji_$index", part.fallback.ifBlank { " " })
                    }
                }
            } else if (message.messageParts.isNotEmpty()) {
                var emojiIdx = 0
                message.messageParts.forEach { part ->
                    when (part) {
                        is LiveChatPart.Text -> append(part.text)
                        is LiveChatPart.Emoji -> {
                            appendInlineContent("lc_emoji_${emojiIdx++}", part.fallback.ifBlank { " " })
                        }
                    }
                }
            } else {
                append(message.messageText)
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!message.authorAvatarUrl.isNullOrBlank()) {
                AsyncImage(
                    model = message.authorAvatarUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.person),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = message.authorName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (message.isAuthor || message.isModerator) FontWeight.Bold else FontWeight.SemiBold,
                        color = authorColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    val superChatAmount = message.superChatAmount
                    if (!superChatAmount.isNullOrBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiary,
                        ) {
                            Text(
                                text = superChatAmount,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    val offsetMs = message.videoOffsetTimeMs
                    val timestampText = message.timestampText?.takeIf { it.isNotBlank() }
                        ?: offsetMs?.let { com.cgens67.avidtune.utils.makeTimeString(it) }
                    if (!timestampText.isNullOrBlank()) {
                        if (onTimestampClick != null && offsetMs != null && offsetMs >= 0L) {
                            Surface(
                                onClick = { onTimestampClick(offsetMs) },
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("live_chat_timestamp_chip"),
                            ) {
                                Text(
                                    text = timestampText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        } else {
                            Text(
                                text = timestampText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (hasTranslatableText && onToggleTranslate != null && translatedText.isNullOrBlank() && !isTranslating) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(24.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onToggleTranslate)
                                .testTag("live_chat_translate_button")
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.translate),
                                contentDescription = stringResource(R.string.Translate),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                if (displayMessage.text.isNotBlank() || inlineEmojiContent.isNotEmpty()) {
                    Text(
                        text = displayMessage,
                        inlineContent = inlineEmojiContent,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (message.isSuperChat) {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                }

                if (isTranslating) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 1.5.dp,
                            color = primaryColor,
                        )
                        Text(
                            text = stringResource(R.string.translating),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else if (!translatedText.isNullOrBlank() && onToggleTranslate != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onToggleTranslate)
                            .padding(vertical = 2.dp, horizontal = 2.dp)
                            .testTag("live_chat_translation_toggle")
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.translate),
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = if (isShowingTranslated) {
                                "${stringResource(R.string.translated)} · ${stringResource(R.string.show_original_comment)}"
                            } else {
                                stringResource(R.string.Translate)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryColor,
                        )
                    }
                }
            }
        }
    }
}

