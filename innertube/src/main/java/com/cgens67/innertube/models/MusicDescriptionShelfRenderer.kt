package com.cgens67.innertube.models

import kotlinx.serialization.Serializable

@Serializable
data class MusicDescriptionShelfRenderer(
    val header: Runs? = null,
    val subheader: Runs? = null,
    val description: Runs? = null,
    val footer: Runs? = null,
)