package com.cgens67.avidtune.utils

import com.cgens67.innertube.models.comment.CommentThreadRenderer

val COMMENT_TIMESTAMP_REGEX = Regex("""(?<![\d:])(?:\d{1,2}:)?\d{1,2}:[0-5]\d(?![\d:])""")
val COMMENT_TOKEN_REGEX = Regex("""(?<!\S)@[A-Za-z0-9_.\-]+|(?<![\d:])(?:\d{1,2}:)?\d{1,2}:[0-5]\d(?![\d:])""")

fun parseCommentTimestampMs(token: String): Long? {
    val parts = token.split(":")
    return when (parts.size) {
        2 -> {
            val mins = parts[0].toLongOrNull() ?: return null
            val secs = parts[1].toLongOrNull() ?: return null
            if (mins < 0L || secs !in 0L..59L) null else (mins * 60L + secs) * 1000L
        }
        3 -> {
            val hours = parts[0].toLongOrNull() ?: return null
            val mins = parts[1].toLongOrNull() ?: return null
            val secs = parts[2].toLongOrNull() ?: return null
            if (hours < 0L || mins !in 0L..59L || secs !in 0L..59L) null
            else (hours * 3600L + mins * 60L + secs) * 1000L
        }
        else -> null
    }
}

fun extractCommentPlainText(thread: CommentThreadRenderer): String =
    thread.comment?.commentRenderer?.contentText?.runs?.joinToString("") { it.text }.orEmpty()

fun extractEarliestTimestampMs(text: String): Long? {
    if (text.isBlank()) return null
    var earliest: Long? = null
    for (match in COMMENT_TIMESTAMP_REGEX.findAll(text)) {
        val ms = parseCommentTimestampMs(match.value) ?: continue
        if (earliest == null || ms < earliest) {
            earliest = ms
        }
    }
    return earliest
}

private data class TimedCommentEntry(
    val thread: CommentThreadRenderer,
    val earliestMs: Long,
    val index: Int,
)

fun filterAndSortTimedComments(comments: List<CommentThreadRenderer>): List<CommentThreadRenderer> =
    comments.mapIndexedNotNull { index, thread ->
        val earliest = extractEarliestTimestampMs(extractCommentPlainText(thread)) ?: return@mapIndexedNotNull null
        TimedCommentEntry(thread = thread, earliestMs = earliest, index = index)
    }.sortedWith(compareBy<TimedCommentEntry>({ it.earliestMs }, { it.index }))
        .map { it.thread }
