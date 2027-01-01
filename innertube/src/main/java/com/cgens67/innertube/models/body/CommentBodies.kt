package com.cgens67.innertube.models.body

import com.cgens67.innertube.models.YouTubeLocale
import com.metrolist.innertubex.models.YouTubeClient
import kotlinx.serialization.Serializable

@Serializable
data class CommentContext(
    val client: Client,
    val user: User = User(),
) {
    @Serializable
    data class Client(
        val clientName: String,
        val clientVersion: String,
        val gl: String,
        val hl: String,
        val visitorData: String? = null,
        val userAgent: String? = null,
    )

    @Serializable
    data class User(
        val lockedSafetyMode: Boolean = false,
        val onBehalfOfUser: String? = null,
    )
}

fun YouTubeClient.toCommentContext(
    locale: YouTubeLocale,
    visitorData: String?,
    dataSyncId: String?,
): CommentContext = CommentContext(
    client = CommentContext.Client(
        clientName = clientName,
        clientVersion = clientVersion,
        gl = locale.gl,
        hl = locale.hl,
        visitorData = visitorData,
        userAgent = if (includeUserAgentInContext) userAgent else null,
    ),
    user = CommentContext.User(
        onBehalfOfUser = if (loginSupported) dataSyncId else null,
    ),
)

@Serializable
data class CreateCommentBody(
    val context: CommentContext,
    val commentText: String,
    val createCommentParams: String,
)

@Serializable
data class CreateCommentReplyBody(
    val context: CommentContext,
    val commentText: String,
    val createReplyParams: String,
)

@Serializable
data class PerformCommentActionBody(
    val context: CommentContext,
    val actions: List<String>,
)

@Serializable
data class GetLiveChatBody(
    val context: CommentContext,
    val continuation: String,
    val currentPlayerState: CurrentPlayerState? = null,
) {
    @Serializable
    data class CurrentPlayerState(
        val playerOffsetMs: String,
    )
}

@Serializable
data class SendLiveChatMessageBody(
    val context: CommentContext,
    val params: String,
    val clientMessageId: String,
    val richMessage: RichMessage,
) {
    @Serializable
    data class RichMessage(
        val textSegments: List<TextSegment>,
    )

    @Serializable
    data class TextSegment(
        val text: String,
    )
}

