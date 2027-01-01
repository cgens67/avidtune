package com.cgens67.innertube.models.comment

import kotlinx.serialization.Serializable

@Serializable
sealed class LiveChatPart {
    @Serializable
    data class Text(val text: String) : LiveChatPart()

    @Serializable
    data class Emoji(val imageUrl: String, val fallback: String) : LiveChatPart()
}

@Serializable
data class LiveChatMessage(
    val id: String,
    val authorName: String,
    val authorAvatarUrl: String? = null,
    val messageText: String,
    val messageParts: List<LiveChatPart> = emptyList(),
    val timestampText: String? = null,
    val videoOffsetTimeMs: Long? = null,
    val isAuthor: Boolean = false,
    val isModerator: Boolean = false,
    val isMember: Boolean = false,
    val isSuperChat: Boolean = false,
    val superChatAmount: String? = null,
)

@Serializable
data class LiveChatResult(
    val messages: List<LiveChatMessage> = emptyList(),
    val continuationToken: String? = null,
    val pollTimeoutMs: Long = 3_000L,
    val sendMessageParams: String? = null,
    val isChatEnded: Boolean = false,
    val isReplay: Boolean = false,
)

@Serializable
data class LiveChatSessionInfo(
    val continuationToken: String,
    val isReplay: Boolean = false,
)
