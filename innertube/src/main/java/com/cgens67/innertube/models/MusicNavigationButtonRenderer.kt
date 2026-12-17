package com.cgens67.innertube.models

import kotlinx.serialization.Serializable

@Serializable
data class MusicNavigationButtonRenderer(
    val buttonText: Runs = Runs(null),
    val solid: Solid? = null,
    val iconStyle: IconStyle? = null,
    val clickCommand: NavigationEndpoint = NavigationEndpoint(),
) {
    @Serializable
    data class Solid(
        val leftStripeColor: Long,
    )

    @Serializable
    data class IconStyle(
        val icon: Icon,
    )
}