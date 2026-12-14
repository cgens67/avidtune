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
    return raw.takeIf { it.isNotEmpty() }?.toUri()
}

const val LOCAL_LIKED_ROUTE = "local_liked"

fun localAlbumRoute(albumTitle: String): String =
    "local_album/${Uri.encode(albumTitle)}"

fun localArtistRoute(artistName: String): String =
    "local_artist/${Uri.encode(artistName)}"
