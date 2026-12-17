package com.cgens67.innertube.models

import kotlinx.serialization.Serializable

@Serializable
data class MusicEditablePlaylistDetailHeaderRenderer(
    val header: Header,
    val editHeader: EditHeader? = null,
) {
    @Serializable
    data class Header(
        val musicDetailHeaderRenderer: MusicDetailHeaderRenderer? = null,
        val musicResponsiveHeaderRenderer: MusicResponsiveHeaderRenderer? = null,
    )

    @Serializable
    data class EditHeader(
        val musicPlaylistEditHeaderRenderer: MusicPlaylistEditHeaderRenderer? = null,
    )
}

@Serializable
data class MusicDetailHeaderRenderer(
    val title: Runs = Runs(null),
    val subtitle: Runs = Runs(null),
    val secondSubtitle: Runs = Runs(null),
    val description: Runs? = null,
    val thumbnail: ThumbnailRenderer = ThumbnailRenderer(),
    val menu: Menu? = null,
)

@Serializable
data class MusicPlaylistEditHeaderRenderer(
    val editTitle: Runs? = null,
)