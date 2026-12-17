package com.cgens67.innertube.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MusicMultiRowListItemRenderer(
    val title: Runs? = null,
    val subtitle: Runs? = null,
    @SerialName("secondSubtitle")
    val secondSubtitle: Runs? = null,
    @SerialName("secondarySubtitle")
    val secondarySubtitle: Runs? = null,
    val thumbnail: ThumbnailRenderer? = null,
    val onTap: NavigationEndpoint? = null,
    val playbackProgress: PlaybackProgress? = null,
    val displayStyle: String? = null,
    val menu: Menu? = null,
) {
    @Serializable
    data class PlaybackProgress(
        val value: Float? = null,
    )
}