package com.cgens67.avidtune.ui.player

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import coil.imageLoader
import coil.request.ImageRequest
import com.cgens67.avidtune.constants.ColoredPlayerSliderKey
import com.cgens67.avidtune.constants.PlayerBackgroundStyle
import com.cgens67.avidtune.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val HUE_BIN_COUNT = 36
private const val MIN_CHROMATIC_SATURATION = 0.18f
private const val MIN_CHROMATIC_VALUE = 0.16f
private const val MAX_CHROMATIC_VALUE = 0.95f
private const val MIN_CHROMATIC_PIXEL_RATIO = 0.02f

private object AlbumSliderColorCache {
    // Stores raw dominant chromatic color, or Color.Unspecified when cover is monochrome.
    val rawColorCache = LruCache<String, Color>(120)

    fun clear() {
        rawColorCache.evictAll()
    }
}

private fun extractDominantChromaticColor(bitmap: Bitmap): Color {
    val width = bitmap.width
    val height = bitmap.height
    if (width <= 0 || height <= 0) return Color.Unspecified

    val pixelCount = width * height
    val pixels = IntArray(pixelCount)
    bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

    val binWeights = FloatArray(HUE_BIN_COUNT)
    val binRed = FloatArray(HUE_BIN_COUNT)
    val binGreen = FloatArray(HUE_BIN_COUNT)
    val binBlue = FloatArray(HUE_BIN_COUNT)
    val hsv = FloatArray(3)

    var opaqueCount = 0
    var chromaticCount = 0

    for (pixel in pixels) {
        val alpha = (pixel ushr 24) and 0xFF
        if (alpha < 128) continue
        opaqueCount++

        android.graphics.Color.colorToHSV(pixel, hsv)
        val hue = hsv[0]
        val sat = hsv[1]
        val value = hsv[2]

        // Strictly exclude black, white, and near-achromatic gray pixels.
        if (sat < MIN_CHROMATIC_SATURATION ||
            value < MIN_CHROMATIC_VALUE ||
            value > MAX_CHROMATIC_VALUE
        ) {
            continue
        }

        chromaticCount++
        val bin = ((hue / 360f) * HUE_BIN_COUNT).toInt().coerceIn(0, HUE_BIN_COUNT - 1)
        val weight = 0.35f + (sat * 0.65f)
        val r = ((pixel ushr 16) and 0xFF) / 255f
        val g = ((pixel ushr 8) and 0xFF) / 255f
        val b = (pixel and 0xFF) / 255f

        binWeights[bin] += weight
        binRed[bin] += r * weight
        binGreen[bin] += g * weight
        binBlue[bin] += b * weight
    }

    if (opaqueCount == 0 || chromaticCount.toFloat() / opaqueCount.toFloat() < MIN_CHROMATIC_PIXEL_RATIO) {
        return Color.Unspecified
    }

    var bestBin = -1
    var bestScore = -1f
    for (i in 0 until HUE_BIN_COUNT) {
        val prev = (i - 1 + HUE_BIN_COUNT) % HUE_BIN_COUNT
        val next = (i + 1) % HUE_BIN_COUNT
        val smoothScore = binWeights[i] + 0.35f * (binWeights[prev] + binWeights[next])
        if (smoothScore > bestScore) {
            bestScore = smoothScore
            bestBin = i
        }
    }

    if (bestBin < 0 || binWeights[bestBin] <= 0f) return Color.Unspecified

    val neighbors = intArrayOf(
        (bestBin - 1 + HUE_BIN_COUNT) % HUE_BIN_COUNT,
        bestBin,
        (bestBin + 1) % HUE_BIN_COUNT,
    )
    var totalWeight = 0f
    var sumR = 0f
    var sumG = 0f
    var sumB = 0f
    for (bin in neighbors) {
        val factor = if (bin == bestBin) 1f else 0.35f
        totalWeight += binWeights[bin] * factor
        sumR += binRed[bin] * factor
        sumG += binGreen[bin] * factor
        sumB += binBlue[bin] * factor
    }
    if (totalWeight <= 0f) return Color.Unspecified

    return Color(
        red = (sumR / totalWeight).coerceIn(0f, 1f),
        green = (sumG / totalWeight).coerceIn(0f, 1f),
        blue = (sumB / totalWeight).coerceIn(0f, 1f),
        alpha = 1f,
    )
}

private fun tuneSliderColorForSurface(rawColor: Color, isDarkSurface: Boolean): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(rawColor.toArgb(), hsv)
    if (isDarkSurface) {
        hsv[1] = hsv[1].coerceIn(0.32f, 0.80f)
        hsv[2] = hsv[2].coerceIn(0.65f, 0.94f)
    } else {
        hsv[1] = hsv[1].coerceIn(0.45f, 0.86f)
        hsv[2] = hsv[2].coerceIn(0.28f, 0.58f)
    }
    return Color(android.graphics.Color.HSVToColor(hsv))
}

/**
 * Returns the dominant non-black/non-white chromatic color from the current album artwork
 * for tinting the player slider when [ColoredPlayerSliderKey] is enabled.
 *
 * Applies to Follow Theme (DEFAULT), Blur, Gradient, and Live Mesh backgrounds.
 * Always returns null for APPLE_MUSIC and IMMERSIVE_ARTWORK backgrounds.
 */
@Composable
fun rememberColoredPlayerSliderColor(
    thumbnailUrl: String?,
    playerBackground: PlayerBackgroundStyle,
    fallbackColor: Color? = null,
): Color? {
    val coloredSliderEnabled by rememberPreference(ColoredPlayerSliderKey, defaultValue = false)
    val isExcludedBackground =
        playerBackground == PlayerBackgroundStyle.APPLE_MUSIC ||
            playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK

    val active = coloredSliderEnabled && !isExcludedBackground && !thumbnailUrl.isNullOrBlank()
    val context = LocalContext.current
    val isDarkSurface = playerBackground != PlayerBackgroundStyle.DEFAULT ||
        MaterialTheme.colorScheme.surface.luminance() < 0.5f

    var rawColor by remember(thumbnailUrl, active) {
        mutableStateOf(
            if (active && thumbnailUrl != null) {
                AlbumSliderColorCache.rawColorCache.get(thumbnailUrl)
            } else {
                null
            }
        )
    }

    LaunchedEffect(thumbnailUrl, active) {
        if (!active || thumbnailUrl.isNullOrBlank()) {
            rawColor = null
            return@LaunchedEffect
        }
        val cached = AlbumSliderColorCache.rawColorCache.get(thumbnailUrl)
        if (cached != null) {
            rawColor = cached
            return@LaunchedEffect
        }
        val extracted = withContext(Dispatchers.IO) {
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(thumbnailUrl)
                    .size(96, 96)
                    .allowHardware(false)
                    .build()
                val drawable = context.imageLoader.execute(request).drawable as? BitmapDrawable
                    ?: return@runCatching Color.Unspecified
                val bitmap = drawable.bitmap ?: return@runCatching Color.Unspecified
                extractDominantChromaticColor(bitmap)
            }.getOrDefault(Color.Unspecified)
        }
        AlbumSliderColorCache.rawColorCache.put(thumbnailUrl, extracted)
        rawColor = extracted
    }

    val resolvedTarget = remember(active, rawColor, isDarkSurface) {
        if (!active) {
            null
        } else {
            val raw = rawColor
            if (raw == null || raw == Color.Unspecified) null
            else tuneSliderColorForSurface(raw, isDarkSurface)
        }
    }

    if (fallbackColor != null) {
        val animated by animateColorAsState(
            targetValue = resolvedTarget ?: fallbackColor,
            animationSpec = tween(durationMillis = 320),
            label = "coloredPlayerSlider",
        )
        return animated
    }
    return resolvedTarget
}
