package com.cgens67.avidtune.local

import android.net.Uri
import androidx.core.net.toUri

fun isLocalMediaId(id: String?): Boolean {
    if (id.isNullOrBlank()) return false
    return id.startsWith("local:") ||
        id.startsWith("content://") ||
        id.startsWith("file://")
}

fun unwrapLocalMediaUri(id: String?): Uri? {
    if (id.isNullOrBlank()) return null
    val raw = when {
        id.startsWith("local:") -> id.removePrefix("local:")
        id.startsWith("content://") || id.startsWith("file://") -> id
        else -> return null
    }.trim()
    return raw.takeIf { it.isNotEmpty() }?.let { stripArtworkVersion(it.toUri()) }
}

const val ARTWORK_VERSION_FRAGMENT_PREFIX = "avidtune_art="
const val ARTWORK_REMOVED_PREFIX = "${ARTWORK_VERSION_FRAGMENT_PREFIX}removed_"

fun withArtworkVersion(
    uriString: String,
    version: Long,
    removed: Boolean = false,
): String {
    if (uriString.isBlank()) return uriString
    val cleanUri = stripArtworkVersion(uriString.toUri())
    val safeVersion = version.coerceAtLeast(0L)
    val tag = if (removed) {
        "$ARTWORK_REMOVED_PREFIX$safeVersion"
    } else {
        "$ARTWORK_VERSION_FRAGMENT_PREFIX$safeVersion"
    }
    return cleanUri.buildUpon().fragment(tag).build().toString()
}

fun stripArtworkVersion(uri: Uri): Uri {
    val fragment = uri.fragment ?: return uri
    return if (fragment.startsWith(ARTWORK_VERSION_FRAGMENT_PREFIX)) {
        uri.buildUpon().fragment(null).build()
    } else {
        uri
    }
}

fun stripArtworkVersion(uriString: String): String {
    if (uriString.isBlank()) return uriString
    return stripArtworkVersion(uriString.toUri()).toString()
}

fun hasArtworkVersionTag(uri: Uri): Boolean =
    uri.fragment?.startsWith(ARTWORK_VERSION_FRAGMENT_PREFIX) == true

fun isArtworkRemovedUri(uri: Uri): Boolean =
    uri.fragment?.startsWith(ARTWORK_REMOVED_PREFIX) == true

const val LOCAL_LIKED_ROUTE = "local_liked"

fun localAlbumRoute(albumTitle: String): String =
    "local_album/${Uri.encode(albumTitle)}"

fun localArtistRoute(artistName: String): String =
    "local_artist/${Uri.encode(artistName)}"
