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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import coil.imageLoader
import coil.request.ImageRequest
import com.cgens67.avidtune.constants.ColoredPlayerSliderKey
import com.cgens67.avidtune.constants.PlayerBackgroundStyle
import com.cgens67.avidtune.ui.theme.PlayerColorExtractor
import com.cgens67.avidtune.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

private const val HUE_BIN_COUNT = 36
private const val MIN_CHROMATIC_SATURATION = 0.18f
private const val MIN_CHROMATIC_VALUE = 0.16f
private const val MAX_CHROMATIC_VALUE = 0.95f
private const val MIN_CHROMATIC_PIXEL_RATIO = 0.02f

private data class AlbumSliderPalette(
    // Dominant chromatic color, or Color.Unspecified when cover is monochrome.
    val rawColor: Color,
    val avgOverall: Color,
    val avgBottom: Color,
)

private object AlbumSliderColorCache {
    val paletteCache = LruCache<String, AlbumSliderPalette>(120)

    fun clear() {
        paletteCache.evictAll()
    }
}

private fun extractAlbumSliderPalette(bitmap: Bitmap): AlbumSliderPalette {
    val width = bitmap.width
    val height = bitmap.height
    if (width <= 0 || height <= 0) {
        return AlbumSliderPalette(
            rawColor = Color.Unspecified,
            avgOverall = Color(0xFF1A1A1A),
            avgBottom = Color(0xFF141414),
        )
    }

    val pixelCount = width * height
    val pixels = IntArray(pixelCount)
    bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

    val binWeights = FloatArray(HUE_BIN_COUNT)
    val binRed = FloatArray(HUE_BIN_COUNT)
    val binGreen = FloatArray(HUE_BIN_COUNT)
    val binBlue = FloatArray(HUE_BIN_COUNT)
    val hsv = FloatArray(3)

    val bottomStartRow = (height * 0.55f).toInt().coerceIn(0, height - 1)
    var opaqueCount = 0
    var chromaticCount = 0
    var overallR = 0.0
    var overallG = 0.0
    var overallB = 0.0
    var bottomCount = 0
    var bottomR = 0.0
    var bottomG = 0.0
    var bottomB = 0.0

    for (y in 0 until height) {
        val rowOffset = y * width
        val isBottom = y >= bottomStartRow
        for (x in 0 until width) {
            val pixel = pixels[rowOffset + x]
            val alpha = (pixel ushr 24) and 0xFF
            if (alpha < 128) continue
            opaqueCount++

            val r = ((pixel ushr 16) and 0xFF) / 255f
            val g = ((pixel ushr 8) and 0xFF) / 255f
            val b = (pixel and 0xFF) / 255f
            overallR += r
            overallG += g
            overallB += b
            if (isBottom) {
                bottomCount++
                bottomR += r
                bottomG += g
                bottomB += b
            }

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

            binWeights[bin] += weight
            binRed[bin] += r * weight
            binGreen[bin] += g * weight
            binBlue[bin] += b * weight
        }
    }

    val avgOverall = if (opaqueCount > 0) {
        Color(
            red = (overallR / opaqueCount).toFloat().coerceIn(0f, 1f),
            green = (overallG / opaqueCount).toFloat().coerceIn(0f, 1f),
            blue = (overallB / opaqueCount).toFloat().coerceIn(0f, 1f),
            alpha = 1f,
        )
    } else {
        Color(0xFF1A1A1A)
    }
    val avgBottom = if (bottomCount > 0) {
        Color(
            red = (bottomR / bottomCount).toFloat().coerceIn(0f, 1f),
            green = (bottomG / bottomCount).toFloat().coerceIn(0f, 1f),
            blue = (bottomB / bottomCount).toFloat().coerceIn(0f, 1f),
            alpha = 1f,
        )
    } else {
        avgOverall
    }

    if (opaqueCount == 0 || chromaticCount.toFloat() / opaqueCount.toFloat() < MIN_CHROMATIC_PIXEL_RATIO) {
        return AlbumSliderPalette(Color.Unspecified, avgOverall, avgBottom)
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

    if (bestBin < 0 || binWeights[bestBin] <= 0f) {
        return AlbumSliderPalette(Color.Unspecified, avgOverall, avgBottom)
    }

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
    val rawColor = if (totalWeight > 0f) {
        Color(
            red = (sumR / totalWeight).coerceIn(0f, 1f),
            green = (sumG / totalWeight).coerceIn(0f, 1f),
            blue = (sumB / totalWeight).coerceIn(0f, 1f),
            alpha = 1f,
        )
    } else {
        Color.Unspecified
    }

    return AlbumSliderPalette(rawColor, avgOverall, avgBottom)
}

private fun contrastRatio(c1: Color, c2: Color): Float {
    val l1 = c1.luminance()
    val l2 = c2.luminance()
    val bright = maxOf(l1, l2)
    val dark = minOf(l1, l2)
    return (bright + 0.05f) / (dark + 0.05f)
}

private fun hueDistanceDegrees(h1: Float, h2: Float): Float {
    val diff = abs(h1 - h2) % 360f
    return if (diff > 180f) 360f - diff else diff
}

private fun averageColors(colors: List<Color>, fallback: Color): Color {
    if (colors.isEmpty()) return fallback
    var r = 0f
    var g = 0f
    var b = 0f
    colors.forEach {
        r += it.red
        g += it.green
        b += it.blue
    }
    val n = colors.size.toFloat()
    return Color(r / n, g / n, b / n, 1f)
}

private fun estimateSurroundingBackgroundColor(
    playerBackground: PlayerBackgroundStyle,
    palette: AlbumSliderPalette,
    surfaceColor: Color,
    isDarkTheme: Boolean,
    surroundingColors: List<Color>,
): Color {
    return when (playerBackground) {
        PlayerBackgroundStyle.DEFAULT -> surfaceColor
        PlayerBackgroundStyle.GRADIENT -> {
            val baseGradient = if (surroundingColors.isNotEmpty()) {
                val lowerHalf = when {
                    surroundingColors.size >= 3 -> surroundingColors.subList(1, surroundingColors.size)
                    else -> surroundingColors
                }
                averageColors(lowerHalf, surroundingColors.last())
            } else {
                lerp(palette.avgOverall, palette.avgBottom, 0.65f)
            }
            val scrimAlpha = if (isDarkTheme) 0.18f else 0.25f
            lerp(baseGradient, Color.Black, scrimAlpha)
        }
        PlayerBackgroundStyle.BLUR -> {
            // PlayerBackground applies 0.30 black + outer scrim applies 0.30 (dark) / 0.45 (light).
            val totalDarken = if (isDarkTheme) 0.51f else 0.61f
            lerp(palette.avgBottom, Color.Black, totalDarken)
        }
        PlayerBackgroundStyle.LIVE_MESH -> {
            val meshBase = if (surroundingColors.isNotEmpty()) {
                lerp(averageColors(surroundingColors, palette.avgOverall), palette.avgBottom, 0.4f)
            } else {
                lerp(palette.avgOverall, palette.avgBottom, 0.5f)
            }
            val totalDarken = if (isDarkTheme) 0.36f else 0.48f
            lerp(meshBase, Color.Black, totalDarken)
        }
        PlayerBackgroundStyle.APPLE_MUSIC,
        PlayerBackgroundStyle.IMMERSIVE_ARTWORK -> surfaceColor
    }
}

private fun tuneSliderColorForSurrounding(
    rawColor: Color,
    surroundingColor: Color,
    playerBackground: PlayerBackgroundStyle,
): Color {
    val fgHsv = FloatArray(3)
    val bgHsv = FloatArray(3)
    android.graphics.Color.colorToHSV(rawColor.toArgb(), fgHsv)
    android.graphics.Color.colorToHSV(surroundingColor.toArgb(), bgHsv)

    val bgLum = surroundingColor.luminance()
    val isCustomBackdrop = playerBackground == PlayerBackgroundStyle.GRADIENT ||
        playerBackground == PlayerBackgroundStyle.BLUR ||
        playerBackground == PlayerBackgroundStyle.LIVE_MESH

    val hueClose = bgHsv[1] > 0.20f && hueDistanceDegrees(fgHsv[0], bgHsv[0]) < 32f
    val shouldLighten = isCustomBackdrop || bgLum < 0.45f

    if (shouldLighten) {
        val targetContrast = when {
            hueClose && bgLum < 0.22f -> 5.4f
            hueClose -> 4.6f
            bgLum < 0.14f -> 4.8f
            bgLum < 0.30f -> 4.3f
            else -> 3.6f
        }

        // Start slightly brighter and more legible on dark/matching backdrops.
        fgHsv[1] = fgHsv[1].coerceIn(0.32f, if (hueClose) 0.72f else 0.82f)
        fgHsv[2] = fgHsv[2].coerceIn(if (bgLum < 0.16f) 0.78f else 0.72f, 0.96f)
        var candidate = Color(android.graphics.Color.HSVToColor(fgHsv))

        // Lift value first to preserve hue richness.
        var liftStep = 0
        while (contrastRatio(candidate, surroundingColor) < targetContrast && liftStep < 10) {
            liftStep++
            fgHsv[2] = (fgHsv[2] + 0.04f).coerceAtMost(1f)
            if (fgHsv[2] >= 0.96f) {
                fgHsv[1] = (fgHsv[1] - 0.05f).coerceAtLeast(0.20f)
            }
            candidate = Color(android.graphics.Color.HSVToColor(fgHsv))
        }

        // For naturally dark hues (blue/violet/deep red), blend subtly toward white until clear.
        var whiteMix = 0f
        while (contrastRatio(candidate, surroundingColor) < targetContrast && whiteMix < 0.65f) {
            whiteMix += 0.05f
            candidate = lerp(candidate, Color.White, 0.08f)
        }

        // If a custom BLUR/GRADIENT backdrop is unusually bright and lightening hits the ceiling,
        // fall back cleanly to darkening if that yields clearly better contrast.
        if (isCustomBackdrop && bgLum > 0.50f && contrastRatio(candidate, surroundingColor) < 2.6f) {
            val darkCandidate = darkenForContrast(rawColor, surroundingColor, 4.2f)
            if (contrastRatio(darkCandidate, surroundingColor) > contrastRatio(candidate, surroundingColor)) {
                return darkCandidate
            }
        }
        return candidate
    }

    return darkenForContrast(rawColor, surroundingColor, if (hueClose) 4.6f else 4.2f)
}

private fun darkenForContrast(
    rawColor: Color,
    surroundingColor: Color,
    targetContrast: Float,
): Color {
    val fgHsv = FloatArray(3)
    android.graphics.Color.colorToHSV(rawColor.toArgb(), fgHsv)
    fgHsv[1] = fgHsv[1].coerceIn(0.45f, 0.86f)
    fgHsv[2] = fgHsv[2].coerceIn(0.26f, 0.58f)
    var candidate = Color(android.graphics.Color.HSVToColor(fgHsv))

    var step = 0
    while (contrastRatio(candidate, surroundingColor) < targetContrast && step < 12) {
        step++
        fgHsv[2] = (fgHsv[2] - 0.04f).coerceAtLeast(0.14f)
        candidate = Color(android.graphics.Color.HSVToColor(fgHsv))
    }
    return candidate
}

/**
 * Returns the dominant non-black/non-white chromatic color from the current album artwork
 * adapted to contrast clearly against the surrounding player background theme when
 * [ColoredPlayerSliderKey] is enabled.
 *
 * Applies to Follow Theme (DEFAULT), Blur, Gradient, and Live Mesh backgrounds.
 * Always returns null for APPLE_MUSIC and IMMERSIVE_ARTWORK backgrounds.
 */
@Composable
fun rememberColoredPlayerSliderColor(
    thumbnailUrl: String?,
    playerBackground: PlayerBackgroundStyle,
    fallbackColor: Color? = null,
    surroundingColors: List<Color> = emptyList(),
): Color? {
    val coloredSliderEnabled by rememberPreference(ColoredPlayerSliderKey, defaultValue = false)
    val isExcludedBackground =
        playerBackground == PlayerBackgroundStyle.APPLE_MUSIC ||
            playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK

    val active = coloredSliderEnabled && !isExcludedBackground && !thumbnailUrl.isNullOrBlank()
    val context = LocalContext.current
    val surfaceColor = MaterialTheme.colorScheme.surface
    val isDarkTheme = surfaceColor.luminance() < 0.5f

    var palette by remember(thumbnailUrl, active) {
        mutableStateOf(
            if (active) {
                AlbumSliderColorCache.paletteCache.get(thumbnailUrl)
            } else {
                null
            }
        )
    }

    LaunchedEffect(thumbnailUrl, active) {
        if (!active || thumbnailUrl.isNullOrBlank()) {
            palette = null
            return@LaunchedEffect
        }
        val cached = AlbumSliderColorCache.paletteCache.get(thumbnailUrl)
        if (cached != null) {
            palette = cached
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
                    ?: return@runCatching AlbumSliderPalette(Color.Unspecified, Color(0xFF1A1A1A), Color(0xFF141414))
                val bitmap = drawable.bitmap
                    ?: return@runCatching AlbumSliderPalette(Color.Unspecified, Color(0xFF1A1A1A), Color(0xFF141414))
                extractAlbumSliderPalette(bitmap)
            }.getOrDefault(AlbumSliderPalette(Color.Unspecified, Color(0xFF1A1A1A), Color(0xFF141414)))
        }
        AlbumSliderColorCache.paletteCache.put(thumbnailUrl, extracted)
        palette = extracted
    }

    val effectiveSurroundingColors = remember(thumbnailUrl, surroundingColors, playerBackground) {
        if (surroundingColors.isNotEmpty()) {
            surroundingColors
        } else if (!thumbnailUrl.isNullOrBlank() &&
            (playerBackground == PlayerBackgroundStyle.GRADIENT || playerBackground == PlayerBackgroundStyle.LIVE_MESH)
        ) {
            PlayerColorExtractor.gradientCache.get(thumbnailUrl).orEmpty()
        } else {
            emptyList()
        }
    }

    val resolvedTarget = remember(
        active,
        palette,
        playerBackground,
        surfaceColor,
        isDarkTheme,
        effectiveSurroundingColors,
    ) {
        if (!active) {
            null
        } else {
            val loaded = palette
            if (loaded == null || loaded.rawColor == Color.Unspecified) {
                null
            } else {
                val surrounding = estimateSurroundingBackgroundColor(
                    playerBackground = playerBackground,
                    palette = loaded,
                    surfaceColor = surfaceColor,
                    isDarkTheme = isDarkTheme,
                    surroundingColors = effectiveSurroundingColors,
                )
                tuneSliderColorForSurrounding(
                    rawColor = loaded.rawColor,
                    surroundingColor = surrounding,
                    playerBackground = playerBackground,
                )
            }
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
