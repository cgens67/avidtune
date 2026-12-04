package com.cgens67.innertube.models

import kotlinx.serialization.Serializable

@Serializable
data class ReturnYouTubeDislikeResponse(
    val id: String? = null,
    val dateCreated: String? = null,
    val likes: Long? = null,
    val dislikes: Long? = null,
    val rating: Double? = null,
    val viewCount: Long? = null,
    val deleted: Boolean? = null,
)