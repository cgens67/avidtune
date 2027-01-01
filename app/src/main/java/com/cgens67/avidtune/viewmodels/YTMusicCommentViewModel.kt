package com.cgens67.avidtune.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cgens67.avidtune.ui.screens.CommentSort
import com.cgens67.avidtune.utils.TranslationHelper
import com.cgens67.avidtune.utils.filterAndSortTimedComments
import com.cgens67.innertube.YouTube
import com.cgens67.innertube.models.AccountInfo
import com.cgens67.innertube.models.Run
import com.cgens67.innertube.models.Runs
import com.cgens67.innertube.models.Thumbnail
import com.cgens67.innertube.models.Thumbnails
import com.cgens67.innertube.models.comment.CommentRenderer
import com.cgens67.innertube.models.comment.CommentThreadRenderer
import com.cgens67.innertube.models.comment.LiveChatMessage
import com.cgens67.innertube.models.comment.LiveChatSessionInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class YTMusicCommentViewModel @Inject constructor() : ViewModel() {

    private val _comments = MutableStateFlow<List<CommentThreadRenderer>>(emptyList())
    val comments: StateFlow<List<CommentThreadRenderer>> = _comments.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    private val _isError = MutableStateFlow(false)
    val isError: StateFlow<Boolean> = _isError.asStateFlow()

    private val _totalComments = MutableStateFlow<String?>(null)
    val totalComments: StateFlow<String?> = _totalComments.asStateFlow()

    private val _selectedSort = MutableStateFlow(CommentSort.TOP)
    val selectedSort: StateFlow<CommentSort> = _selectedSort.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _likedCommentIds = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val likedCommentIds: StateFlow<Map<String, Boolean>> = _likedCommentIds.asStateFlow()

    private val _translatedComments = MutableStateFlow<Map<String, String>>(emptyMap())
    val translatedComments: StateFlow<Map<String, String>> = _translatedComments.asStateFlow()

    private val _showingOriginalIds = MutableStateFlow<Set<String>>(emptySet())
    val showingOriginalIds: StateFlow<Set<String>> = _showingOriginalIds.asStateFlow()

    private val _translatingCommentIds = MutableStateFlow<Set<String>>(emptySet())
    val translatingCommentIds: StateFlow<Set<String>> = _translatingCommentIds.asStateFlow()

    private val _currentAccountInfo = MutableStateFlow<AccountInfo?>(null)
    val currentAccountInfo: StateFlow<AccountInfo?> = _currentAccountInfo.asStateFlow()

    private var accountInfoFetchedForCookie: String? = null

    fun ensureAccountInfo(cookie: String) {
        if (cookie.isBlank()) {
            _currentAccountInfo.value = null
            accountInfoFetchedForCookie = null
            return
        }
        if (accountInfoFetchedForCookie == cookie && _currentAccountInfo.value != null) return
        accountInfoFetchedForCookie = cookie
        viewModelScope.launch {
            YouTube.accountInfo().onSuccess { info ->
                _currentAccountInfo.value = info
            }.onFailure {
                Timber.w(it, "Failed to load account info for comments")
            }
        }
    }

    fun toggleLikeComment(commentId: String, initialLiked: Boolean = false) {
        val current = _likedCommentIds.value[commentId] ?: initialLiked
        _likedCommentIds.value = _likedCommentIds.value + (commentId to !current)
    }

    fun toggleTranslateComment(
        commentId: String,
        originalText: String,
        onFailure: () -> Unit = {}
    ) {
        if (commentId.isBlank() || originalText.isBlank()) return
        if (commentId in _translatingCommentIds.value) return

        if (_translatedComments.value.containsKey(commentId)) {
            val currentOriginal = _showingOriginalIds.value
            _showingOriginalIds.value = if (commentId in currentOriginal) {
                currentOriginal - commentId
            } else {
                currentOriginal + commentId
            }
            return
        }

        _translatingCommentIds.value = _translatingCommentIds.value + commentId
        viewModelScope.launch {
            val translated = withContext(Dispatchers.IO) {
                TranslationHelper.translate(originalText)
            }
            _translatingCommentIds.value = _translatingCommentIds.value - commentId
            if (!translated.isNullOrBlank()) {
                _translatedComments.value = _translatedComments.value + (commentId to translated)
                _showingOriginalIds.value = _showingOriginalIds.value - commentId
            } else {
                onFailure()
            }
        }
    }

    fun getLiveReplyCount(thread: CommentThreadRenderer): Int {
        val rendererCount = thread.comment?.commentRenderer?.replyCount ?: 0
        if (rendererCount > 0) return rendererCount

        val viewRepliesText = thread.replies?.commentRepliesRenderer?.viewReplies
            ?.buttonRenderer?.text?.runs?.firstOrNull()?.text
        if (!viewRepliesText.isNullOrBlank()) {
            val parsed = viewRepliesText.filter { it.isDigit() }.toIntOrNull()
            if (parsed != null && parsed > 0) return parsed
        }

        return thread.replies?.commentRepliesRenderer?.contents?.size ?: 0
    }

    fun checkIsOwnComment(
        renderer: CommentRenderer,
        userName: String,
        userChannelHandle: String,
        isLoggedIn: Boolean
    ): Boolean {
        if (!isLoggedIn) return false
        if (renderer.commentId?.startsWith("local-") == true || renderer.commentId?.startsWith("temp-") == true) return true
        val author = renderer.authorText?.runs?.firstOrNull()?.text?.trim().orEmpty()
        val cleanUserHandle = userChannelHandle.trim().removePrefix("@")
        val cleanAuthor = author.removePrefix("@")
        val matchesUser = author.isNotBlank() && (
            (userName.isNotBlank() && author.equals(userName.trim(), ignoreCase = true)) ||
                (cleanUserHandle.isNotBlank() && cleanAuthor.equals(cleanUserHandle, ignoreCase = true))
            )
        if (matchesUser) return true
        if (renderer.isAuthor) return true
        if (author.isBlank() && renderer.getDeleteActionToken() != null) return true
        return false
    }

    private var currentVideoId: String? = null
    private var nextToken: String? = null
    private var topToken: String? = null
    private var newestToken: String? = null
    private val deletedCommentIds = mutableSetOf<String>()

    private var topComments = listOf<CommentThreadRenderer>()
    private var topNextToken: String? = null
    private var newestComments = listOf<CommentThreadRenderer>()
    private var newestNextToken: String? = null

    private val _hasNextPage = MutableStateFlow(false)
    val hasNextPage: StateFlow<Boolean> = _hasNextPage.asStateFlow()

    private val _hasNextRepliesPage = MutableStateFlow(false)
    val hasNextRepliesPage: StateFlow<Boolean> = _hasNextRepliesPage.asStateFlow()

    private val _selectedThread = MutableStateFlow<CommentThreadRenderer?>(null)
    val selectedThread: StateFlow<CommentThreadRenderer?> = _selectedThread.asStateFlow()

    private val _replies = MutableStateFlow<List<CommentRenderer>>(emptyList())
    val replies: StateFlow<List<CommentRenderer>> = _replies.asStateFlow()

    private val _isLoadingReplies = MutableStateFlow(false)
    val isLoadingReplies: StateFlow<Boolean> = _isLoadingReplies.asStateFlow()

    private var nextRepliesToken: String? = null
    private var liveSyncJob: Job? = null

    private fun buildTimedCommentsSnapshot(): List<CommentThreadRenderer> {
        val combined = (topComments + newestComments)
            .filterNot { it.comment?.commentRenderer?.commentId in deletedCommentIds }
            .distinctBy { it.comment?.commentRenderer?.commentId ?: it.hashCode() }
        return filterAndSortTimedComments(combined)
    }

    private fun resolveTimedNextToken(): String? = topNextToken ?: newestNextToken

    fun loadComments(videoId: String, forceRefresh: Boolean = false) {
        val sameVideo = currentVideoId == videoId
        if (!forceRefresh && sameVideo && (topComments.isNotEmpty() || newestComments.isNotEmpty())) {
            when (_selectedSort.value) {
                CommentSort.TIMED -> {
                    _comments.value = buildTimedCommentsSnapshot()
                    nextToken = resolveTimedNextToken()
                    _hasNextPage.value = nextToken != null
                    _isLoading.value = false
                    return
                }
                CommentSort.NEWEST -> {
                    if (newestComments.isNotEmpty()) {
                        _comments.value = newestComments
                        nextToken = newestNextToken
                        _hasNextPage.value = nextToken != null
                        _isLoading.value = false
                        return
                    }
                }
                CommentSort.TOP -> {
                    if (topComments.isNotEmpty()) {
                        _comments.value = topComments
                        nextToken = topNextToken
                        _hasNextPage.value = nextToken != null
                        _isLoading.value = false
                        return
                    }
                }
            }
        }

        if (!sameVideo) {
            _likedCommentIds.value = emptyMap()
            _translatedComments.value = emptyMap()
            _showingOriginalIds.value = emptySet()
            _translatingCommentIds.value = emptySet()
            topComments = emptyList()
            topNextToken = null
            newestComments = emptyList()
            newestNextToken = null
            _selectedSort.value = CommentSort.TOP
            deletedCommentIds.clear()
        }

        currentVideoId = videoId
        _isLoading.value = true
        _isError.value = false
        if (!sameVideo || forceRefresh) {
            _comments.value = emptyList()
        }

        viewModelScope.launch {
            YouTube.comments(videoId).onSuccess { result ->
                val filtered = result.comments.filterNot { it.comment?.commentRenderer?.commentId in deletedCommentIds }
                topComments = filtered
                topNextToken = result.nextToken
                when (_selectedSort.value) {
                    CommentSort.TOP -> {
                        _comments.value = filtered
                        nextToken = result.nextToken
                        _hasNextPage.value = nextToken != null
                    }
                    CommentSort.TIMED -> {
                        _comments.value = buildTimedCommentsSnapshot()
                        nextToken = resolveTimedNextToken()
                        _hasNextPage.value = nextToken != null
                    }
                    CommentSort.NEWEST -> Unit
                }
                _totalComments.value = result.totalComments
                topToken = result.topToken
                newestToken = result.newestToken
                _isLoading.value = false
            }.onFailure { ex ->
                Timber.e(ex, "Failed to load comments for video %s", videoId)
                _isLoading.value = false
                _isError.value = true
            }
        }
    }

    fun loadMoreComments() {
        val token = nextToken ?: return
        if (_isLoadingMore.value) return

        val sortAtRequest = _selectedSort.value
        val fetchedFromTopToken = token == topNextToken

        _isLoadingMore.value = true
        viewModelScope.launch {
            YouTube.commentContinuation(token).onSuccess { result ->
                val newItems = result.comments.filterNot { it.comment?.commentRenderer?.commentId in deletedCommentIds }
                if (sortAtRequest == CommentSort.TIMED) {
                    if (fetchedFromTopToken || token != newestNextToken) {
                        topComments = (topComments + newItems).distinctBy {
                            it.comment?.commentRenderer?.commentId ?: it.hashCode()
                        }
                        topNextToken = result.nextToken
                    } else {
                        newestComments = (newestComments + newItems).distinctBy {
                            it.comment?.commentRenderer?.commentId ?: it.hashCode()
                        }
                        newestNextToken = result.nextToken
                    }
                    if (_selectedSort.value == CommentSort.TIMED) {
                        _comments.value = buildTimedCommentsSnapshot()
                        nextToken = resolveTimedNextToken()
                        _hasNextPage.value = nextToken != null
                    }
                } else if (sortAtRequest == CommentSort.TOP) {
                    topComments = (topComments + newItems).distinctBy {
                        it.comment?.commentRenderer?.commentId ?: it.hashCode()
                    }
                    topNextToken = result.nextToken
                    if (_selectedSort.value == CommentSort.TOP) {
                        _comments.value = topComments
                        nextToken = result.nextToken
                        _hasNextPage.value = nextToken != null
                    }
                } else {
                    newestComments = (newestComments + newItems).distinctBy {
                        it.comment?.commentRenderer?.commentId ?: it.hashCode()
                    }
                    newestNextToken = result.nextToken
                    if (_selectedSort.value == CommentSort.NEWEST) {
                        _comments.value = newestComments
                        nextToken = result.nextToken
                        _hasNextPage.value = nextToken != null
                    }
                }

                if (result.totalComments != null) _totalComments.value = result.totalComments
                _isLoadingMore.value = false
            }.onFailure { ex ->
                Timber.e(ex, "Failed to load more comments")
                _isLoadingMore.value = false
            }
        }
    }

    fun switchSort(sort: CommentSort) {
        if (_selectedSort.value == sort) return
        _selectedSort.value = sort

        val videoId = currentVideoId ?: return

        when (sort) {
            CommentSort.TOP -> {
                if (topComments.isNotEmpty()) {
                    _comments.value = topComments
                    nextToken = topNextToken
                    _hasNextPage.value = nextToken != null
                    return
                }
                val targetToken = topToken ?: YouTube.createCommentsContinuationToken(videoId, 0)
                _isLoading.value = true
                viewModelScope.launch {
                    YouTube.commentContinuation(targetToken).onSuccess { result ->
                        val filtered = result.comments.filterNot { it.comment?.commentRenderer?.commentId in deletedCommentIds }
                        topComments = filtered
                        topNextToken = result.nextToken
                        if (_selectedSort.value == CommentSort.TOP) {
                            _comments.value = filtered
                            nextToken = result.nextToken
                            _hasNextPage.value = nextToken != null
                        }
                        if (result.totalComments != null) _totalComments.value = result.totalComments
                        _isLoading.value = false
                    }.onFailure { ex ->
                        Timber.e(ex, "Failed to load top comments")
                        _isLoading.value = false
                        _isError.value = true
                    }
                }
            }
            CommentSort.NEWEST -> {
                if (newestComments.isNotEmpty()) {
                    _comments.value = newestComments
                    nextToken = newestNextToken
                    _hasNextPage.value = nextToken != null
                    return
                }
                val targetToken = newestToken ?: YouTube.createCommentsContinuationToken(videoId, 1)
                _isLoading.value = true
                viewModelScope.launch {
                    YouTube.commentContinuation(targetToken).onSuccess { result ->
                        val filtered = result.comments.filterNot { it.comment?.commentRenderer?.commentId in deletedCommentIds }
                        newestComments = filtered
                        newestNextToken = result.nextToken
                        if (_selectedSort.value == CommentSort.NEWEST) {
                            _comments.value = filtered
                            nextToken = result.nextToken
                            _hasNextPage.value = nextToken != null
                        }
                        if (result.totalComments != null) _totalComments.value = result.totalComments
                        _isLoading.value = false
                    }.onFailure { ex ->
                        Timber.e(ex, "Failed to load newest comments")
                        _isLoading.value = false
                        _isError.value = true
                    }
                }
            }
            CommentSort.TIMED -> {
                if (topComments.isNotEmpty() || newestComments.isNotEmpty()) {
                    _comments.value = buildTimedCommentsSnapshot()
                    nextToken = resolveTimedNextToken()
                    _hasNextPage.value = nextToken != null
                    return
                }
                val targetToken = topToken ?: YouTube.createCommentsContinuationToken(videoId, 0)
                _isLoading.value = true
                viewModelScope.launch {
                    YouTube.commentContinuation(targetToken).onSuccess { result ->
                        val filtered = result.comments.filterNot { it.comment?.commentRenderer?.commentId in deletedCommentIds }
                        topComments = filtered
                        topNextToken = result.nextToken
                        if (_selectedSort.value == CommentSort.TIMED) {
                            _comments.value = buildTimedCommentsSnapshot()
                            nextToken = resolveTimedNextToken()
                            _hasNextPage.value = nextToken != null
                        }
                        if (result.totalComments != null) _totalComments.value = result.totalComments
                        _isLoading.value = false
                    }.onFailure { ex ->
                        Timber.e(ex, "Failed to load timed comments")
                        _isLoading.value = false
                        _isError.value = true
                    }
                }
            }
        }
    }

    fun selectThread(thread: CommentThreadRenderer?) {
        _selectedThread.value = thread
        if (thread != null) {
            loadReplies(thread)
        } else {
            _replies.value = emptyList()
            nextRepliesToken = null
            _hasNextRepliesPage.value = false
        }
    }

    fun loadReplies(thread: CommentThreadRenderer) {
        val token = thread.replies?.commentRepliesRenderer?.contents
            ?.firstOrNull()?.continuationItemRenderer?.continuationEndpoint
            ?.continuationCommand?.token
            ?: thread.replies?.commentRepliesRenderer?.viewReplies?.buttonRenderer
                ?.command?.continuationCommand?.token

        if (token == null) {
            _replies.value = emptyList()
            nextRepliesToken = null
            _hasNextRepliesPage.value = false
            return
        }

        _isLoadingReplies.value = true
        _replies.value = emptyList()
        nextRepliesToken = token
        _hasNextRepliesPage.value = true

        viewModelScope.launch {
            YouTube.commentReplies(token).onSuccess { (repliesList, next) ->
                _replies.value = repliesList
                nextRepliesToken = next
                _hasNextRepliesPage.value = next != null
                _isLoadingReplies.value = false
            }.onFailure { ex ->
                Timber.e(ex, "Failed to load replies")
                _isLoadingReplies.value = false
            }
        }
    }

    fun loadMoreReplies() {
        val token = nextRepliesToken ?: return
        if (_isLoadingReplies.value) return

        _isLoadingReplies.value = true
        viewModelScope.launch {
            YouTube.commentReplies(token).onSuccess { (repliesList, next) ->
                _replies.value = (_replies.value + repliesList).distinctBy {
                    it.commentId ?: it.hashCode()
                }
                nextRepliesToken = next
                _hasNextRepliesPage.value = next != null
                _isLoadingReplies.value = false
            }.onFailure { ex ->
                Timber.e(ex, "Failed to load more replies")
                _isLoadingReplies.value = false
            }
        }
    }

    fun postComment(
        videoId: String,
        text: String,
        authorName: String,
        authorAvatar: String?,
        fallbackAuthorLabel: String,
        justNowLabel: String,
        createParams: String? = null,
        onSuccess: () -> Unit = {},
        onError: (Throwable) -> Unit = {}
    ) {
        if (text.isBlank() || _isSubmitting.value) return
        _isSubmitting.value = true

        val optimisticThread = CommentThreadRenderer(
            comment = CommentThreadRenderer.Comment(
                commentRenderer = CommentRenderer(
                    authorText = Runs(runs = listOf(Run(text = authorName.ifBlank { fallbackAuthorLabel }))),
                    authorThumbnail = Thumbnails(
                        thumbnails = listOf(Thumbnail(url = authorAvatar.orEmpty(), width = 0, height = 0))
                    ),
                    contentText = Runs(runs = listOf(Run(text = text))),
                    publishedTimeText = Runs(runs = listOf(Run(text = justNowLabel))),
                    commentId = "temp-${System.currentTimeMillis()}",
                    voteCount = Runs(runs = listOf(Run(text = "0"))),
                    replyCount = 0,
                    isAuthor = true
                )
            )
        )

        topComments = listOf(optimisticThread) + topComments
        if (newestComments.isNotEmpty()) {
            newestComments = listOf(optimisticThread) + newestComments
        }
        _comments.value = if (_selectedSort.value == CommentSort.TIMED) {
            buildTimedCommentsSnapshot()
        } else {
            listOf(optimisticThread) + _comments.value
        }

        viewModelScope.launch {
            YouTube.createComment(videoId, text, createParams)
                .onSuccess {
                    _isSubmitting.value = false
                    onSuccess()
                }
                .onFailure { ex ->
                    _isSubmitting.value = false
                    Timber.e(ex, "Failed to post comment")
                    onError(ex)
                }
        }
    }

    fun postReply(
        text: String,
        createReplyParams: String? = null,
        videoId: String = currentVideoId.orEmpty(),
        commentId: String = "",
        authorName: String,
        authorAvatar: String?,
        fallbackAuthorLabel: String,
        justNowLabel: String,
        onSuccess: () -> Unit = {},
        onError: (Throwable) -> Unit = {}
    ) {
        if (text.isBlank() || _isSubmitting.value) return
        _isSubmitting.value = true

        val optimisticReply = CommentRenderer(
            authorText = Runs(runs = listOf(Run(text = authorName.ifBlank { fallbackAuthorLabel }))),
            authorThumbnail = Thumbnails(
                thumbnails = listOf(Thumbnail(url = authorAvatar.orEmpty(), width = 0, height = 0))
            ),
            contentText = Runs(runs = listOf(Run(text = text))),
            publishedTimeText = Runs(runs = listOf(Run(text = justNowLabel))),
            commentId = "temp-reply-${System.currentTimeMillis()}",
            voteCount = Runs(runs = listOf(Run(text = "0"))),
            replyCount = 0,
            isAuthor = true
        )

        _replies.value = _replies.value + optimisticReply

        viewModelScope.launch {
            YouTube.createCommentReply(
                commentText = text,
                createReplyParams = createReplyParams,
                videoId = videoId,
                commentId = commentId
            )
                .onSuccess {
                    _isSubmitting.value = false
                    onSuccess()
                }
                .onFailure { ex ->
                    _isSubmitting.value = false
                    Timber.e(ex, "Failed to post reply")
                    onError(ex)
                }
        }
    }

    fun deleteComment(
        commentId: String,
        onSuccess: () -> Unit = {},
        onError: (Throwable) -> Unit = {}
    ) {
        deletedCommentIds.add(commentId)
        val threadToDelete = _comments.value.firstOrNull {
            it.comment?.commentRenderer?.commentId == commentId
        }
        val actionToken = threadToDelete?.comment?.commentRenderer?.getDeleteActionToken()
            ?: currentVideoId?.let { YouTube.buildDeleteActionToken(commentId, it) }

        _comments.value = _comments.value.filterNot {
            it.comment?.commentRenderer?.commentId == commentId
        }
        topComments = topComments.filterNot {
            it.comment?.commentRenderer?.commentId == commentId
        }
        newestComments = newestComments.filterNot {
            it.comment?.commentRenderer?.commentId == commentId
        }
        if (_selectedThread.value?.comment?.commentRenderer?.commentId == commentId) {
            _selectedThread.value = null
        }

        if (actionToken != null && !commentId.startsWith("temp-")) {
            viewModelScope.launch {
                YouTube.deleteComment(actionToken)
                    .onSuccess { onSuccess() }
                    .onFailure { ex ->
                        Timber.e(ex, "Failed to delete comment %s", commentId)
                        onError(ex)
                    }
            }
        } else {
            onSuccess()
        }
    }

    fun deleteReply(
        commentId: String,
        onSuccess: () -> Unit = {},
        onError: (Throwable) -> Unit = {}
    ) {
        deletedCommentIds.add(commentId)
        val replyToDelete = _replies.value.firstOrNull { it.commentId == commentId }
        val actionToken = replyToDelete?.getDeleteActionToken()
            ?: currentVideoId?.let { YouTube.buildDeleteActionToken(commentId, it) }

        _replies.value = _replies.value.filterNot { it.commentId == commentId }

        if (actionToken != null && !commentId.startsWith("temp-")) {
            viewModelScope.launch {
                YouTube.deleteComment(actionToken)
                    .onSuccess { onSuccess() }
                    .onFailure { ex ->
                        Timber.e(ex, "Failed to delete reply %s", commentId)
                        onError(ex)
                    }
            }
        } else {
            onSuccess()
        }
    }

    fun startLiveSync(videoId: String) {
        liveSyncJob?.cancel()
        liveSyncJob = viewModelScope.launch {
            while (isActive) {
                delay(15_000)
                val currentThread = _selectedThread.value
                if (currentThread != null) {
                    val replyToken = currentThread.replies?.commentRepliesRenderer?.contents
                        ?.firstOrNull()?.continuationItemRenderer?.continuationEndpoint
                        ?.continuationCommand?.token
                        ?: currentThread.replies?.commentRepliesRenderer?.viewReplies?.buttonRenderer
                            ?.command?.continuationCommand?.token
                    if (replyToken != null) {
                        YouTube.commentReplies(replyToken).onSuccess { (freshReplies, _) ->
                            val existingReplyIds = _replies.value.mapNotNull { it.commentId }.toSet()
                            val newReplies = freshReplies.filter {
                                val cid = it.commentId
                                cid != null && cid !in existingReplyIds && cid !in deletedCommentIds
                            }
                            if (newReplies.isNotEmpty()) {
                                _replies.value = (_replies.value + newReplies).distinctBy {
                                    it.commentId ?: it.hashCode()
                                }
                            }
                        }
                    }
                } else {
                    val targetToken = if (_selectedSort.value == CommentSort.NEWEST) {
                        newestToken ?: YouTube.createCommentsContinuationToken(videoId, 1)
                    } else {
                        topToken ?: YouTube.createCommentsContinuationToken(videoId, 0)
                    }
                    YouTube.commentContinuation(targetToken).onSuccess { result ->
                        val existingIds = _comments.value.mapNotNull { it.comment?.commentRenderer?.commentId }.toSet()
                        val newArrivals = result.comments.filter { thread ->
                            val id = thread.comment?.commentRenderer?.commentId
                            id != null && id !in existingIds && id !in deletedCommentIds
                        }
                        if (newArrivals.isNotEmpty()) {
                            when (_selectedSort.value) {
                                CommentSort.TOP -> {
                                    topComments = newArrivals + topComments
                                    _comments.value = newArrivals + _comments.value
                                }
                                CommentSort.NEWEST -> {
                                    newestComments = newArrivals + newestComments
                                    _comments.value = newArrivals + _comments.value
                                }
                                CommentSort.TIMED -> {
                                    topComments = newArrivals + topComments
                                    _comments.value = buildTimedCommentsSnapshot()
                                }
                            }
                        }
                        if (result.totalComments != null && result.totalComments != _totalComments.value) {
                            _totalComments.value = result.totalComments
                        }
                    }
                }
            }
        }
    }

    fun stopLiveSync() {
        liveSyncJob?.cancel()
        liveSyncJob = null
    }

    private val _liveChatMessages = MutableStateFlow<List<LiveChatMessage>>(emptyList())
    val liveChatMessages: StateFlow<List<LiveChatMessage>> = _liveChatMessages.asStateFlow()

    private val _isLiveChatLoading = MutableStateFlow(false)
    val isLiveChatLoading: StateFlow<Boolean> = _isLiveChatLoading.asStateFlow()

    private val _isLiveChatUnavailable = MutableStateFlow(false)
    val isLiveChatUnavailable: StateFlow<Boolean> = _isLiveChatUnavailable.asStateFlow()

    private val _isLiveChatAvailable = MutableStateFlow(false)
    val isLiveChatAvailable: StateFlow<Boolean> = _isLiveChatAvailable.asStateFlow()

    private val _isLiveChatReplay = MutableStateFlow(false)
    val isLiveChatReplay: StateFlow<Boolean> = _isLiveChatReplay.asStateFlow()

    private val _isLiveChatEnded = MutableStateFlow(false)
    val isLiveChatEnded: StateFlow<Boolean> = _isLiveChatEnded.asStateFlow()

    private val _isLoadingMoreLiveChat = MutableStateFlow(false)
    val isLoadingMoreLiveChat: StateFlow<Boolean> = _isLoadingMoreLiveChat.asStateFlow()

    private val _liveChatSendParams = MutableStateFlow<String?>(null)
    private val _canSendLiveChat = MutableStateFlow(false)
    val canSendLiveChat: StateFlow<Boolean> = _canSendLiveChat.asStateFlow()

    private val _isSendingLiveChat = MutableStateFlow(false)
    val isSendingLiveChat: StateFlow<Boolean> = _isSendingLiveChat.asStateFlow()

    private val _autoTranslateLiveChat = MutableStateFlow(false)
    val autoTranslateLiveChat: StateFlow<Boolean> = _autoTranslateLiveChat.asStateFlow()

    private var liveChatVideoId: String? = null
    private var liveChatPollJob: Job? = null
    private var liveChatProbeJob: Job? = null
    private var probedLiveChatSession: Pair<String, LiveChatSessionInfo>? = null
    private var liveChatProbedVideoId: String? = null
    private var liveChatReplayNextToken: String? = null
    private var liveChatReplayIsLoadingMore: Boolean = false

    fun toggleAutoTranslateLiveChat() {
        val next = !_autoTranslateLiveChat.value
        _autoTranslateLiveChat.value = next
        if (next) {
            val pending = _liveChatMessages.value.filter { msg ->
                val textOnly = msg.translatableText()
                textOnly.isNotBlank() &&
                    !_translatedComments.value.containsKey(msg.id) &&
                    msg.id !in _translatingCommentIds.value
            }
            if (pending.isNotEmpty()) {
                viewModelScope.launch {
                    pending.takeLast(35).forEach { msg ->
                        translateLiveChatMessageInternal(msg)
                    }
                }
            }
            // Also restore translated view if user previously toggled some back to original
            val allLiveIds = _liveChatMessages.value.asSequence().map { it.id }.toSet()
            _showingOriginalIds.value = _showingOriginalIds.value - allLiveIds
        }
    }

    private fun LiveChatMessage.translatableText(): String {
        val textPart = if (messageParts.isNotEmpty()) {
            messageParts.filterIsInstance<com.cgens67.innertube.models.comment.LiveChatPart.Text>()
                .joinToString(" ") { it.text }
                .trim()
        } else {
            messageText.trim()
        }
        return textPart.takeIf { s -> s.any { it.isLetterOrDigit() } }.orEmpty()
    }

    private fun translateLiveChatMessageInternal(msg: LiveChatMessage) {
        val textToTranslate = msg.translatableText()
        if (textToTranslate.isBlank()) return
        if (msg.id in _translatingCommentIds.value || _translatedComments.value.containsKey(msg.id)) return
        _translatingCommentIds.value = _translatingCommentIds.value + msg.id
        viewModelScope.launch {
            val translated = withContext(Dispatchers.IO) {
                TranslationHelper.translate(textToTranslate)
            }
            _translatingCommentIds.value = _translatingCommentIds.value - msg.id
            if (!translated.isNullOrBlank()) {
                _translatedComments.value = _translatedComments.value + (msg.id to translated)
                _showingOriginalIds.value = _showingOriginalIds.value - msg.id
            }
        }
    }

    fun toggleTranslateLiveChatMessage(
        message: LiveChatMessage,
        onFailure: () -> Unit = {},
    ) {
        val text = message.translatableText()
        if (text.isBlank()) return
        toggleTranslateComment(
            commentId = message.id,
            originalText = text,
            onFailure = onFailure,
        )
    }

    private fun mergeLiveChatMessages(incoming: List<LiveChatMessage>) {
        if (incoming.isEmpty()) return
        val current = _liveChatMessages.value
        val existingIds = current.asSequence().map { it.id }.toHashSet()
        val uniqueNew = incoming.filter { it.id !in existingIds }
        if (uniqueNew.isEmpty()) return
        val merged = (current + uniqueNew)
        _liveChatMessages.value = if (merged.size > MAX_LIVE_CHAT_MESSAGES) {
            merged.takeLast(MAX_LIVE_CHAT_MESSAGES)
        } else {
            merged
        }
        if (_autoTranslateLiveChat.value) {
            uniqueNew.forEach { msg -> translateLiveChatMessageInternal(msg) }
        }
    }

    private fun resetLiveChatForVideo(videoId: String) {
        if (liveChatVideoId != videoId) {
            _liveChatMessages.value = emptyList()
            _liveChatSendParams.value = null
            _canSendLiveChat.value = false
            _isLiveChatUnavailable.value = false
            _isLiveChatAvailable.value = false
            _isLiveChatReplay.value = false
            _isLiveChatEnded.value = false
            _isLoadingMoreLiveChat.value = false
            liveChatReplayNextToken = null
            liveChatReplayIsLoadingMore = false
            liveChatVideoId = videoId
        }
    }

    fun probeLiveChatAvailability(videoId: String) {
        if (videoId.isBlank()) return
        resetLiveChatForVideo(videoId)
        if (liveChatProbedVideoId == videoId) return
        liveChatProbedVideoId = videoId
        liveChatProbeJob?.cancel()
        liveChatProbeJob = viewModelScope.launch {
            val session = YouTube.probeLiveChatSession(videoId).getOrNull()
            if (liveChatVideoId != videoId) return@launch
            if (session != null) {
                probedLiveChatSession = videoId to session
                _isLiveChatAvailable.value = true
                _isLiveChatReplay.value = session.isReplay
            }
        }
    }

    fun loadMoreLiveChatReplay() {
        val token = liveChatReplayNextToken?.takeIf { it.isNotBlank() } ?: return
        val videoId = liveChatVideoId ?: return
        if (liveChatReplayIsLoadingMore || _isLiveChatEnded.value) return
        liveChatReplayIsLoadingMore = true
        _isLoadingMoreLiveChat.value = true
        viewModelScope.launch {
            val result = YouTube.liveChatContinuation(
                continuationToken = token,
                isReplay = true,
            )
            if (liveChatVideoId != videoId) {
                liveChatReplayIsLoadingMore = false
                _isLoadingMoreLiveChat.value = false
                return@launch
            }
            val page = result.getOrNull()
            liveChatReplayIsLoadingMore = false
            _isLoadingMoreLiveChat.value = false
            if (page == null) {
                Timber.w(result.exceptionOrNull(), "Failed to load more live chat replay for $videoId")
                return@launch
            }
            mergeLiveChatMessages(page.messages)
            liveChatReplayNextToken = page.continuationToken
            _isLiveChatEnded.value = page.isChatEnded || page.continuationToken.isNullOrBlank()
        }
    }

    fun startLiveChat(videoId: String) {
        if (videoId.isBlank()) return
        resetLiveChatForVideo(videoId)
        liveChatPollJob?.cancel()
        liveChatPollJob = viewModelScope.launch {
            _isLiveChatLoading.value = _liveChatMessages.value.isEmpty()
            _isLiveChatUnavailable.value = false

            val cachedSession = probedLiveChatSession?.takeIf { it.first == videoId }?.second
            val initialResult = YouTube.liveChat(videoId, cachedSession = cachedSession)
            _isLiveChatLoading.value = false

            var result = initialResult.getOrNull()
            if (result == null) {
                Timber.w(initialResult.exceptionOrNull(), "Live chat unavailable for $videoId")
                _isLiveChatUnavailable.value = _liveChatMessages.value.isEmpty()
                return@launch
            }

            _isLiveChatAvailable.value = true
            _isLiveChatReplay.value = result.isReplay
            _isLiveChatEnded.value = result.isChatEnded
            mergeLiveChatMessages(result.messages)

            if (result.isReplay) {
                _canSendLiveChat.value = false
                _liveChatSendParams.value = null
                liveChatReplayNextToken = result.continuationToken
                // If the opening replay batch is very small, fetch one more page so the sheet feels populated.
                var extraPages = 0
                while (
                    isActive &&
                    _liveChatMessages.value.size < 12 &&
                    !liveChatReplayNextToken.isNullOrBlank() &&
                    extraPages < 2
                ) {
                    extraPages++
                    val nextPage = YouTube.liveChatContinuation(
                        continuationToken = liveChatReplayNextToken!!,
                        isReplay = true,
                    ).getOrNull() ?: break
                    mergeLiveChatMessages(nextPage.messages)
                    liveChatReplayNextToken = nextPage.continuationToken
                    _isLiveChatEnded.value = nextPage.isChatEnded || nextPage.continuationToken.isNullOrBlank()
                }
                return@launch
            }

            result.sendMessageParams?.let { params ->
                _liveChatSendParams.value = params
                _canSendLiveChat.value = true
            }

            var nextToken = result.continuationToken
            var delayMs = result.pollTimeoutMs.coerceIn(1_500L, 15_000L)
            var consecutiveFailures = 0

            while (isActive && !nextToken.isNullOrBlank()) {
                delay(delayMs)
                val poll = YouTube.liveChatContinuation(nextToken, isReplay = false)
                val page = poll.getOrNull()
                if (page == null) {
                    consecutiveFailures++
                    if (consecutiveFailures >= 4) {
                        Timber.w(poll.exceptionOrNull(), "Stopping live chat poll for $videoId after repeated errors")
                        break
                    }
                    delayMs = (delayMs * 2L).coerceAtMost(15_000L)
                    continue
                }
                consecutiveFailures = 0
                mergeLiveChatMessages(page.messages)
                if (page.isReplay) {
                    _isLiveChatReplay.value = true
                    _canSendLiveChat.value = false
                    _liveChatSendParams.value = null
                    liveChatReplayNextToken = page.continuationToken
                    _isLiveChatEnded.value = page.isChatEnded || page.continuationToken.isNullOrBlank()
                    break
                }
                page.sendMessageParams?.let { params ->
                    _liveChatSendParams.value = params
                    _canSendLiveChat.value = true
                }
                if (page.isChatEnded) {
                    _isLiveChatEnded.value = true
                    break
                }
                nextToken = page.continuationToken
                delayMs = page.pollTimeoutMs.coerceIn(1_500L, 15_000L)
            }
        }
    }

    fun sendLiveChatMessage(
        text: String,
        authorName: String,
        authorAvatarUrl: String?,
        onSuccess: () -> Unit = {},
        onError: () -> Unit = {},
    ) {
        val trimmed = text.trim()
        val params = _liveChatSendParams.value
        if (trimmed.isEmpty() || params.isNullOrBlank() || _isSendingLiveChat.value) return

        _isSendingLiveChat.value = true
        viewModelScope.launch {
            val result = YouTube.sendLiveChatMessage(params = params, message = trimmed)
            _isSendingLiveChat.value = false
            result.onSuccess { confirmed ->
                val msg = confirmed ?: LiveChatMessage(
                    id = "local_lc_${System.currentTimeMillis()}",
                    authorName = authorName.ifBlank { "You" },
                    authorAvatarUrl = authorAvatarUrl,
                    messageText = trimmed,
                )
                mergeLiveChatMessages(listOf(msg))
                onSuccess()
            }.onFailure { err ->
                Timber.w(err, "Failed to send live chat message")
                onError()
            }
        }
    }

    fun stopLiveChat() {
        liveChatPollJob?.cancel()
        liveChatPollJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopLiveSync()
        stopLiveChat()
        liveChatProbeJob?.cancel()
        liveChatProbeJob = null
    }

    companion object {
        private const val MAX_LIVE_CHAT_MESSAGES = 250
    }
}
