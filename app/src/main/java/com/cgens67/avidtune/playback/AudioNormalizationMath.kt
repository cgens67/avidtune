package com.cgens67.avidtune.playback

import kotlin.math.pow
import kotlin.math.roundToInt

data class NormalizationGainResult(
    val volumeScale: Float,
    val enhancerGainMb: Int,
)

object AudioNormalizationMath {
    const val MAX_ENHANCER_GAIN_MB = 500
    const val MIN_VOLUME_SCALE = 0.25f

    /**
     * Computes clean playback normalization without distortion or clipping:
     * - Disabled, null, or NaN loudness -> unity gain (1f, 0 mB)
     * - Loud track (loudnessDb > 0) -> attenuate via player volumeScale (clamped >= -12 dB / 0.25f), 0 mB boost
     * - Quiet track (loudnessDb < 0) -> unity volumeScale, upward boost via LoudnessEnhancer (clamped <= 500 mB)
     */
    fun compute(enabled: Boolean, loudnessDb: Float?): NormalizationGainResult {
        if (!enabled || loudnessDb == null || loudnessDb.isNaN()) {
            return NormalizationGainResult(volumeScale = 1f, enhancerGainMb = 0)
        }
        return when {
            loudnessDb > 0f -> {
                val scale = 10.0.pow((-loudnessDb / 20f).toDouble()).toFloat()
                    .coerceIn(MIN_VOLUME_SCALE, 1f)
                NormalizationGainResult(volumeScale = scale, enhancerGainMb = 0)
            }
            loudnessDb < 0f -> {
                val gainMb = (-loudnessDb * 100f).roundToInt()
                    .coerceIn(0, MAX_ENHANCER_GAIN_MB)
                NormalizationGainResult(volumeScale = 1f, enhancerGainMb = gainMb)
            }
            else -> NormalizationGainResult(volumeScale = 1f, enhancerGainMb = 0)
        }
    }
}
