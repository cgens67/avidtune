package com.cgens67.avidtune.lastfm.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Authentication(
    val session: Session,
) {
    @Serializable
    data class Session(
        val name: String,
        val key: String,
        val subscriber: Int,
    )
}

@Serializable
data class TokenResponse(
    val token: String,
)

@Serializable
data class LastFmError(
    val error: Int,
    val message: String,
)

@Serializable
data class PendingScrobble(
    val artist: String,
    val track: String,
    val timestamp: Long,
    val album: String? = null,
    val trackNumber: Int? = null,
    val duration: Int? = null,
)

@Serializable
data class PendingFavorite(
    val artist: String,
    val track: String,
    val isFavorite: Boolean,
)

@Serializable
data class UserInfoResponse(
    val user: UserInfo,
)

@Serializable
data class UserInfo(
    val name: String,
    val playcount: String = "0",
    val image: List<LastFmImage> = emptyList(),
)

@Serializable
data class LastFmImage(
    val size: String,
    @SerialName("#text") val url: String,
)
