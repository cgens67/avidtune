package com.cgens67.avidtune.ui.theme

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.palette.graphics.Palette
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.AppFont
import com.google.material.color.dynamiccolor.DynamicScheme
import com.google.material.color.hct.Hct
import com.google.material.color.scheme.SchemeMonochrome
import com.google.material.color.scheme.SchemeNeutral
import com.google.material.color.scheme.SchemeTonalSpot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val DefaultThemeColor = Color(0xFF4285F4)

val interFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.W400),
    Font(R.font.inter_medium, FontWeight.W500),
    Font(R.font.inter_semibold, FontWeight.W600),
    Font(R.font.inter_bold, FontWeight.W700),
    Font(R.font.inter_bold, FontWeight.W800),
    Font(R.font.inter_heavy, FontWeight.W900),
)

private fun interTypography(default: Typography): Typography = Typography(
    displayLarge = default.displayLarge.copy(
        fontFamily = interFontFamily,
        fontWeight = FontWeight.W800,
        letterSpacing = (-0.022).em,
    ),
    displayMedium = default.displayMedium.copy(
        fontFamily = interFontFamily,
        fontWeight = FontWeight.W800,
        letterSpacing = (-0.022).em,
    ),
    displaySmall = default.displaySmall.copy(
        fontFamily = interFontFamily,
        fontWeight = FontWeight.W800,
        letterSpacing = (-0.021).em,
    ),
    headlineLarge = default.headlineLarge.copy(
        fontFamily = interFontFamily,
        fontWeight = FontWeight.W800,
        letterSpacing = (-0.021).em,
    ),
    headlineMedium = default.headlineMedium.copy(
        fontFamily = interFontFamily,
        fontWeight = FontWeight.W700,
        letterSpacing = (-0.020).em,
    ),
    headlineSmall = default.headlineSmall.copy(
        fontFamily = interFontFamily,
        fontWeight = FontWeight.W700,
        letterSpacing = (-0.019).em,
    ),
    titleLarge = default.titleLarge.copy(
        fontFamily = interFontFamily,
        fontWeight = FontWeight.W700,
        letterSpacing = (-0.018).em,
    ),
    titleMedium = default.titleMedium.copy(
        fontFamily = interFontFamily,
        fontWeight = FontWeight.W600,
        letterSpacing = (-0.020).em,
    ),
    titleSmall = default.titleSmall.copy(
        fontFamily = interFontFamily,
        fontWeight = FontWeight.W600,
        letterSpacing = (-0.011).em,
    ),
    bodyLarge = default.bodyLarge.copy(
        fontFamily = interFontFamily,
        fontWeight = FontWeight.W400,
        letterSpacing = (-0.020).em,
    ),
    bodyMedium = default.bodyMedium.copy(
        fontFamily = interFontFamily,
        fontWeight = FontWeight.W400,
        letterSpacing = (-0.011).em,
    ),
    bodySmall = default.bodySmall.copy(
        fontFamily = interFontFamily,
        fontWeight = FontWeight.W400,
        letterSpacing = 0.0.em,
    ),
    labelLarge = default.labelLarge.copy(
        fontFamily = interFontFamily,
        fontWeight = FontWeight.W600,
        letterSpacing = (-0.011).em,
    ),
    labelMedium = default.labelMedium.copy(
        fontFamily = interFontFamily,
        fontWeight = FontWeight.W600,
        letterSpacing = 0.0.em,
    ),
    labelSmall = default.labelSmall.copy(
        fontFamily = interFontFamily,
        fontWeight = FontWeight.W600,
        letterSpacing = 0.005.em,
    ),
)
private fun googleSansFlexFontFamily(
    opticalSize: Float,
    roundness: Float = 0f,
): FontFamily = FontFamily(
    listOf(
        FontWeight.W300,
        FontWeight.W400,
        FontWeight.W500,
        FontWeight.W600,
        FontWeight.W700,
        FontWeight.W800,
        FontWeight.W900,
    ).map { weight ->
        Font(
            resId = R.font.google_sans_flex,
            weight = weight,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(weight.weight),
                FontVariation.Setting("opsz", opticalSize),
                FontVariation.Setting("ROND", roundness),
            ),
        )
    }
)

val googleSansFontFamily = googleSansFlexFontFamily(
    opticalSize = 18f,
    roundness = 0f,
)

private val googleSansFlexDisplayFamily = googleSansFlexFontFamily(
    opticalSize = 36f,
    roundness = 0f,
)

private val googleSansFlexBodyFamily = googleSansFlexFontFamily(
    opticalSize = 14f,
    roundness = 0f,
)

private fun googleSansFlexTypography(default: Typography): Typography = Typography(
    displayLarge = default.displayLarge.copy(
        fontFamily = googleSansFlexDisplayFamily,
        fontWeight = FontWeight.W400,
        letterSpacing = (-0.015).em,
    ),
    displayMedium = default.displayMedium.copy(
        fontFamily = googleSansFlexDisplayFamily,
        fontWeight = FontWeight.W400,
        letterSpacing = (-0.012).em,
    ),
    displaySmall = default.displaySmall.copy(
        fontFamily = googleSansFlexDisplayFamily,
        fontWeight = FontWeight.W400,
        letterSpacing = (-0.01).em,
    ),
    headlineLarge = default.headlineLarge.copy(
        fontFamily = googleSansFlexDisplayFamily,
        fontWeight = FontWeight.W400,
        letterSpacing = (-0.01).em,
    ),
    headlineMedium = default.headlineMedium.copy(
        fontFamily = googleSansFlexDisplayFamily,
        fontWeight = FontWeight.W400,
        letterSpacing = (-0.008).em,
    ),
    headlineSmall = default.headlineSmall.copy(
        fontFamily = googleSansFontFamily,
        fontWeight = FontWeight.W400,
        letterSpacing = (-0.005).em,
    ),
    titleLarge = default.titleLarge.copy(
        fontFamily = googleSansFontFamily,
        fontWeight = FontWeight.W400,
        letterSpacing = (-0.005).em,
    ),
    titleMedium = default.titleMedium.copy(
        fontFamily = googleSansFontFamily,
        fontWeight = FontWeight.W500,
        letterSpacing = (-0.01).em,
    ),
    titleSmall = default.titleSmall.copy(
        fontFamily = googleSansFlexBodyFamily,
        fontWeight = FontWeight.W500,
        letterSpacing = (-0.005).em,
    ),
    bodyLarge = default.bodyLarge.copy(
        fontFamily = googleSansFontFamily,
        fontWeight = FontWeight.W400,
        letterSpacing = (-0.005).em,
    ),
    bodyMedium = default.bodyMedium.copy(
        fontFamily = googleSansFlexBodyFamily,
        fontWeight = FontWeight.W400,
        letterSpacing = 0.sp,
    ),
    bodySmall = default.bodySmall.copy(
        fontFamily = googleSansFlexBodyFamily,
        fontWeight = FontWeight.W400,
        letterSpacing = 0.sp,
    ),
    labelLarge = default.labelLarge.copy(
        fontFamily = googleSansFontFamily,
        fontWeight = FontWeight.W500,
        letterSpacing = 0.sp,
    ),
    labelMedium = default.labelMedium.copy(
        fontFamily = googleSansFlexBodyFamily,
        fontWeight = FontWeight.W500,
        letterSpacing = 0.05.sp,
    ),
    labelSmall = default.labelSmall.copy(
        fontFamily = googleSansFlexBodyFamily,
        fontWeight = FontWeight.W500,
        letterSpacing = 0.05.sp,
    ),
)

val spaceGroteskFontFamily = FontFamily(
    Font(R.font.space_grotesk_light, FontWeight.W300),
    Font(R.font.space_grotesk_regular, FontWeight.W400),
    Font(R.font.space_grotesk_medium, FontWeight.W500),
    Font(R.font.space_grotesk_semibold, FontWeight.W600),
    Font(R.font.space_grotesk_bold, FontWeight.W700),
    Font(R.font.space_grotesk_bold, FontWeight.W800),
    Font(R.font.space_grotesk_bold, FontWeight.W900),
)

private fun customTypography(
    default: Typography,
    fontFamily: FontFamily,
    titleLetterSpacing: androidx.compose.ui.unit.TextUnit,
    bodyLetterSpacing: androidx.compose.ui.unit.TextUnit,
): Typography = Typography(
    displayLarge = default.displayLarge.copy(
        fontFamily = fontFamily,
        fontWeight = FontWeight.W700,
        letterSpacing = titleLetterSpacing,
    ),
    displayMedium = default.displayMedium.copy(
        fontFamily = fontFamily,
        fontWeight = FontWeight.W700,
        letterSpacing = titleLetterSpacing,
    ),
    displaySmall = default.displaySmall.copy(
        fontFamily = fontFamily,
        fontWeight = FontWeight.W700,
        letterSpacing = titleLetterSpacing,
    ),
    headlineLarge = default.headlineLarge.copy(
        fontFamily = fontFamily,
        fontWeight = FontWeight.W700,
        letterSpacing = titleLetterSpacing,
    ),
    headlineMedium = default.headlineMedium.copy(
        fontFamily = fontFamily,
        fontWeight = FontWeight.W700,
        letterSpacing = titleLetterSpacing,
    ),
    headlineSmall = default.headlineSmall.copy(
        fontFamily = fontFamily,
        fontWeight = FontWeight.W600,
        letterSpacing = titleLetterSpacing,
    ),
    titleLarge = default.titleLarge.copy(
        fontFamily = fontFamily,
        fontWeight = FontWeight.W700,
        letterSpacing = titleLetterSpacing,
    ),
    titleMedium = default.titleMedium.copy(
        fontFamily = fontFamily,
        fontWeight = FontWeight.W600,
        letterSpacing = titleLetterSpacing,
    ),
    titleSmall = default.titleSmall.copy(
        fontFamily = fontFamily,
        fontWeight = FontWeight.W600,
        letterSpacing = bodyLetterSpacing,
    ),
    bodyLarge = default.bodyLarge.copy(
        fontFamily = fontFamily,
        fontWeight = FontWeight.W400,
        letterSpacing = bodyLetterSpacing,
    ),
    bodyMedium = default.bodyMedium.copy(
        fontFamily = fontFamily,
        fontWeight = FontWeight.W400,
        letterSpacing = bodyLetterSpacing,
    ),
    bodySmall = default.bodySmall.copy(
        fontFamily = fontFamily,
        fontWeight = FontWeight.W400,
        letterSpacing = bodyLetterSpacing,
    ),
    labelLarge = default.labelLarge.copy(
        fontFamily = fontFamily,
        fontWeight = FontWeight.W600,
        letterSpacing = bodyLetterSpacing,
    ),
    labelMedium = default.labelMedium.copy(
        fontFamily = fontFamily,
        fontWeight = FontWeight.W500,
        letterSpacing = bodyLetterSpacing,
    ),
    labelSmall = default.labelSmall.copy(
        fontFamily = fontFamily,
        fontWeight = FontWeight.W500,
        letterSpacing = bodyLetterSpacing,
    ),
)

enum class PaletteStyle { Monochrome, Neutral, TonalSpot }

private fun paletteStyleFor(seedColor: Color): PaletteStyle {
    val chroma = Hct.fromInt(seedColor.toArgb()).chroma
    return when {
        chroma < 4.0 -> PaletteStyle.Monochrome
        chroma < 12.0 -> PaletteStyle.Neutral
        else -> PaletteStyle.TonalSpot
    }
}

private fun materialKolorDynamicColorScheme(
    seedColor: Color,
    isDark: Boolean,
    contrastLevel: Double,
    style: PaletteStyle
): ColorScheme {
    val hct = Hct.fromInt(seedColor.toArgb())
    val scheme = when (style) {
        PaletteStyle.Monochrome -> SchemeMonochrome(hct, isDark, contrastLevel)
        PaletteStyle.Neutral -> SchemeNeutral(hct, isDark, contrastLevel)
        PaletteStyle.TonalSpot -> SchemeTonalSpot(hct, isDark, contrastLevel)
    }
    return scheme.toColorScheme()
}

private fun exactPaletteColorScheme(
    palette: ThemeSeedPalette,
    isDark: Boolean,
): ColorScheme =
    mergedSeedColorScheme(
        primarySeed = palette.primary,
        secondarySeed = palette.secondary,
        tertiarySeed = palette.tertiary,
        neutralSeed = palette.neutral,
        isDark = isDark,
    )

private fun mergedSeedColorScheme(
    primarySeed: Color,
    secondarySeed: Color,
    tertiarySeed: Color,
    neutralSeed: Color,
    isDark: Boolean,
    contrastLevel: Double = 0.0,
    style: PaletteStyle = paletteStyleFor(primarySeed),
): ColorScheme {
    val primaryScheme = materialKolorDynamicColorScheme(primarySeed, isDark, contrastLevel, style)
    val secondaryScheme = materialKolorDynamicColorScheme(secondarySeed, isDark, contrastLevel, paletteStyleFor(secondarySeed))
    val tertiaryScheme = materialKolorDynamicColorScheme(tertiarySeed, isDark, contrastLevel, paletteStyleFor(tertiarySeed))
    val neutralScheme = materialKolorDynamicColorScheme(neutralSeed, isDark, contrastLevel, paletteStyleFor(neutralSeed))

    return ColorScheme(
        primary = primaryScheme.primary,
        onPrimary = primaryScheme.onPrimary,
        primaryContainer = primaryScheme.primaryContainer,
        onPrimaryContainer = primaryScheme.onPrimaryContainer,
        inversePrimary = primaryScheme.inversePrimary,
        secondary = secondaryScheme.primary,
        onSecondary = secondaryScheme.onPrimary,
        secondaryContainer = secondaryScheme.primaryContainer,
        onSecondaryContainer = secondaryScheme.onPrimaryContainer,
        tertiary = tertiaryScheme.primary,
        onTertiary = tertiaryScheme.onPrimary,
        tertiaryContainer = tertiaryScheme.primaryContainer,
        onTertiaryContainer = tertiaryScheme.onPrimaryContainer,
        background = neutralScheme.background,
        onBackground = neutralScheme.onBackground,
        surface = neutralScheme.surface,
        onSurface = neutralScheme.onSurface,
        surfaceVariant = neutralScheme.surfaceVariant,
        onSurfaceVariant = neutralScheme.onSurfaceVariant,
        inverseSurface = neutralScheme.inverseSurface,
        inverseOnSurface = neutralScheme.inverseOnSurface,
        surfaceBright = neutralScheme.surfaceBright,
        surfaceDim = neutralScheme.surfaceDim,
        surfaceContainer = neutralScheme.surfaceContainer,
        surfaceContainerLow = neutralScheme.surfaceContainerLow,
        surfaceContainerLowest = neutralScheme.surfaceContainerLowest,
        surfaceContainerHigh = neutralScheme.surfaceContainerHigh,
        surfaceContainerHighest = neutralScheme.surfaceContainerHighest,
        outline = neutralScheme.outline,
        outlineVariant = neutralScheme.outlineVariant,
        error = primaryScheme.error,
        onError = primaryScheme.onError,
        errorContainer = primaryScheme.errorContainer,
        onErrorContainer = primaryScheme.onErrorContainer,
        scrim = neutralScheme.scrim,
        surfaceTint = primaryScheme.surfaceTint,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AvidTuneTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    pureBlack: Boolean = false,
    expressive: Boolean = true,
    themeColor: Color = DefaultThemeColor,
    seedPalette: ThemeSeedPalette? = null,
    appFont: AppFont = AppFont.INTER,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val useSystemDynamicColor =
        (seedPalette == null && themeColor == DefaultThemeColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)

    val paletteStyle = remember(themeColor, seedPalette) {
        paletteStyleFor(seedPalette?.primary ?: themeColor)
    }

    val appColorScheme = remember(seedPalette, themeColor, darkTheme) {
        if (seedPalette != null) {
            exactPaletteColorScheme(
                palette = seedPalette,
                isDark = darkTheme,
            )
        } else {
            materialKolorDynamicColorScheme(
                seedColor = themeColor,
                isDark = darkTheme,
                contrastLevel = 0.0,
                style = paletteStyle,
            )
        }
    }

    val baseColorScheme = if (useSystemDynamicColor) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        appColorScheme
    }

    val colorScheme = remember(baseColorScheme, pureBlack, darkTheme) {
        if (darkTheme && pureBlack) baseColorScheme.pureBlack(true) else baseColorScheme
    }

    val motionScheme = if (expressive) {
        MotionScheme.expressive()
    } else {
        MotionScheme.standard()
    }

    val typography = remember(appFont) {
        val default = Typography()
        when (appFont) {
            AppFont.SYSTEM -> default
            AppFont.INTER -> interTypography(default)
            AppFont.GOOGLE_SANS -> googleSansFlexTypography(default)
            AppFont.SPACE_GROTESK -> customTypography(
                default = default,
                fontFamily = spaceGroteskFontFamily,
                titleLetterSpacing = (-0.5).sp,
                bodyLetterSpacing = (-0.2).sp,
            )
        }
    }

    CompositionLocalProvider(
        LocalOverscrollFactory provides null
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = MaterialTheme.shapes,
            motionScheme = motionScheme,
            content = content
        )
    }
}

fun Bitmap.extractThemeColor(): Color {
    val colorsToPopulation = Palette.from(this)
        .maximumColorCount(8)
        .generate()
        .swatches
        .associate { it.rgb to it.population }
    val rankedColors = com.google.material.color.score.Score.score(colorsToPopulation)
    return Color(rankedColors.first())
}

fun Bitmap.extractGradientColors(): List<Color> {
    val extractedColors = Palette.from(this)
        .maximumColorCount(64)
        .generate()
        .swatches
        .associate { it.rgb to it.population }

    val orderedColors = com.google.material.color.score.Score.score(extractedColors, 2, 0xFF4285F4.toInt(), true)
        .sortedByDescending { Color(it).luminance() }

    return if (orderedColors.size >= 2)
        listOf(Color(orderedColors[0]), Color(orderedColors[1]))
    else
        listOf(Color(0xFF595959), Color(0xFF0D0D0D))
}

object PlayerColorExtractor {
    val gradientCache = android.util.LruCache<String, List<Color>>(50)

    fun clear() {
        gradientCache.evictAll()
    }

    private val BLACK_COVER_FALLBACK = listOf(
        Color(0xFF171717),
        Color(0xFF0B0B0B),
    )

    suspend fun extractGradientColors(
        palette: Palette,
        fallbackColor: Int
    ): List<Color> = withContext(Dispatchers.Default) {
        val prioritySwatches = listOfNotNull(
            palette.vibrantSwatch,
            palette.darkVibrantSwatch,
            palette.lightVibrantSwatch,
            palette.mutedSwatch,
            palette.darkMutedSwatch,
            palette.lightMutedSwatch,
        )
        val priorityRgbs = prioritySwatches.mapTo(mutableSetOf()) { it.rgb }
        val allSwatches = (prioritySwatches + listOfNotNull(palette.dominantSwatch) + palette.swatches)
            .distinctBy { it.rgb }

        // Discard pure black / dark muddy shadows (< 0.08f) and near-pure-white (> 0.94f)
        val nonBlackSwatches = allSwatches.filter { swatch ->
            val luminance = Color(swatch.rgb).luminance()
            luminance in 0.08f..0.94f
        }

        if (nonBlackSwatches.isEmpty()) {
            return@withContext BLACK_COVER_FALLBACK
        }

        val chromaticSwatches = nonBlackSwatches
            .filterNot { isNeutralGraySwatch(it) }
            .sortedByDescending { calculateColorWeight(it, isPriorityTarget = it.rgb in priorityRgbs) }

        val availableColors = mutableListOf<Color>()

        fun addIfUnique(color: Color, saturationFactor: Float) {
            if (!isSimilarToAny(color, availableColors)) {
                availableColors.add(enhanceColorVividness(color, saturationFactor))
            }
        }

        if (chromaticSwatches.isEmpty()) {
            val neutralSwatches = nonBlackSwatches.sortedByDescending {
                val lum = Color(it.rgb).luminance()
                val preferredMidLum = 1f - kotlin.math.abs(lum - 0.30f)
                val priorityBonus = if (it.rgb in priorityRgbs) 0.15f else 0f
                preferredMidLum + priorityBonus
            }
            for (swatch in neutralSwatches) {
                val hsv = FloatArray(3)
                android.graphics.Color.colorToHSV(swatch.rgb, hsv)
                hsv[1] = 0f
                hsv[2] = hsv[2].coerceIn(0.14f, 0.42f)
                val tunedGray = Color(android.graphics.Color.HSVToColor(hsv))
                if (!isSimilarToAny(tunedGray, availableColors)) {
                    availableColors.add(tunedGray)
                }
                if (availableColors.size >= 4) break
            }
            if (availableColors.isEmpty()) {
                return@withContext BLACK_COVER_FALLBACK
            }
            val topGray = availableColors.first()
            while (availableColors.size < 2) {
                val hsv = FloatArray(3)
                android.graphics.Color.colorToHSV(topGray.toArgb(), hsv)
                hsv[2] = (hsv[2] * 0.65f).coerceIn(0.09f, 0.25f)
                availableColors.add(Color(android.graphics.Color.HSVToColor(hsv)))
            }
            return@withContext availableColors
        }

        for (swatch in chromaticSwatches) {
            val hsv = FloatArray(3)
            android.graphics.Color.colorToHSV(swatch.rgb, hsv)
            val satFactor = when {
                hsv[1] > 0.45f -> 1.18f
                hsv[1] > 0.25f -> 1.25f
                else -> 1.15f
            }
            addIfUnique(Color(swatch.rgb), satFactor)
            if (availableColors.size >= 6) break
        }

        if (availableColors.isEmpty()) {
            return@withContext BLACK_COVER_FALLBACK
        }

        val seed = availableColors.first()
        val hueShifts = listOf(14f, -14f, 24f, -24f, 36f, -36f)
        val valueTargets = floatArrayOf(0.72f, 0.54f, 0.42f, 0.64f, 0.48f, 0.36f)

        val baseCandidates = availableColors.toList()
        var baseIndex = 0
        var targetIndex = 0
        while (availableColors.size < 6) {
            val baseColor = baseCandidates[baseIndex % baseCandidates.size]
            val hueShiftDegrees = hueShifts[targetIndex % hueShifts.size]
            val valueTarget = valueTargets[availableColors.size % valueTargets.size]
            val derived = tuneColorForMesh(
                hueShift(baseColor, hueShiftDegrees),
                saturationMin = 0.55f,
                saturationBoost = 1.06f,
                valueTarget = valueTarget,
                valueMin = 0.28f,
                valueMax = 0.88f,
            )
            if (!isSimilarToAny(derived, availableColors)) {
                availableColors.add(derived)
            }
            baseIndex++
            targetIndex++
            if (baseIndex > 36) break
        }

        if (availableColors.size == 1) {
            availableColors.add(
                tuneColorForMesh(
                    seed,
                    saturationMin = 0.55f,
                    saturationBoost = 1.05f,
                    valueTarget = 0.45f,
                    valueMin = 0.28f,
                    valueMax = 0.70f,
                )
            )
        }

        return@withContext availableColors
    }

    private fun enhanceColorVividness(color: Color, saturationFactor: Float = 1.25f): Color {
        val argb = color.toArgb()
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(argb, hsv)
        hsv[1] = (hsv[1] * saturationFactor).coerceAtMost(1.0f)
        hsv[2] = (hsv[2] * 1.04f).coerceIn(0.32f, 0.88f)
        return Color(android.graphics.Color.HSVToColor(hsv))
    }

    private fun calculateColorWeight(
        swatch: Palette.Swatch?,
        isPriorityTarget: Boolean = false,
    ): Float {
        if (swatch == null) return 0f
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(swatch.rgb, hsv)
        val hsl = swatch.hsl
        val hsvSaturation = hsv[1]
        val hslSaturation = hsl[1]
        val combinedSaturation = (hsvSaturation * 0.55f) + (hslSaturation * 0.45f)
        val peakSaturation = kotlin.math.max(hsvSaturation, hslSaturation)
        val targetBonus = if (isPriorityTarget) 0.10f else 0f
        val balancedLightnessBonus = if (hsl[2] in 0.20f..0.72f) 0.06f else 0f
        val tinyArtifactPenalty = if (swatch.population < 4) 0.85f else 1.0f
        val subtlePopTieBreaker = kotlin.math.ln((swatch.population + 1).toFloat()) * 0.008f
        return (combinedSaturation * 0.65f + peakSaturation * 0.35f + targetBonus + balancedLightnessBonus + subtlePopTieBreaker) * tinyArtifactPenalty
    }

    private fun isNeutralGraySwatch(swatch: Palette.Swatch): Boolean {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(swatch.rgb, hsv)
        return hsv[1] < 0.14f && swatch.hsl[1] < 0.16f
    }

    private fun isSimilarColor(color1: Color?, color2: Color?): Boolean {
        if (color1 == null || color2 == null) return false
        val hsv1 = FloatArray(3)
        val hsv2 = FloatArray(3)
        android.graphics.Color.colorToHSV(color1.toArgb(), hsv1)
        android.graphics.Color.colorToHSV(color2.toArgb(), hsv2)

        val hueDiffRaw = kotlin.math.abs(hsv1[0] - hsv2[0])
        val hueDiff = kotlin.math.min(hueDiffRaw, 360f - hueDiffRaw)
        val satDiff = kotlin.math.abs(hsv1[1] - hsv2[1])
        val valueDiff = kotlin.math.abs(hsv1[2] - hsv2[2])
        if (hueDiff < 14f && satDiff < 0.15f && valueDiff < 0.15f) return true

        val threshold = 28
        val r1 = (color1.red * 255).toInt()
        val g1 = (color1.green * 255).toInt()
        val b1 = (color1.blue * 255).toInt()
        val r2 = (color2.red * 255).toInt()
        val g2 = (color2.green * 255).toInt()
        val b2 = (color2.blue * 255).toInt()

        return kotlin.math.abs(r1 - r2) < threshold &&
            kotlin.math.abs(g1 - g2) < threshold &&
            kotlin.math.abs(b1 - b2) < threshold
    }

    private fun isSimilarToAny(color: Color, colors: List<Color>): Boolean = colors.any { isSimilarColor(color, it) }

    private fun hueShift(color: Color, degrees: Float): Color {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(color.toArgb(), hsv)
        hsv[0] = ((hsv[0] + degrees) % 360f + 360f) % 360f
        return Color(android.graphics.Color.HSVToColor(hsv))
    }

    private fun tuneColorForMesh(
        color: Color,
        saturationMin: Float,
        saturationBoost: Float,
        valueTarget: Float,
        valueMin: Float,
        valueMax: Float,
    ): Color {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(color.toArgb(), hsv)
        hsv[1] = (kotlin.math.max(hsv[1], saturationMin) * saturationBoost).coerceIn(0f, 1f)
        hsv[2] = (hsv[2] * 0.80f + valueTarget * 0.20f).coerceIn(valueMin, valueMax)
        return Color(android.graphics.Color.HSVToColor(hsv))
    }
}

fun DynamicScheme.toColorScheme() = ColorScheme(
    primary = Color(this.primary),
    onPrimary = Color(this.onPrimary),
    primaryContainer = Color(this.primaryContainer),
    onPrimaryContainer = Color(this.onPrimaryContainer),
    inversePrimary = Color(this.inversePrimary),
    secondary = Color(this.secondary),
    onSecondary = Color(this.onSecondary),
    secondaryContainer = Color(this.secondaryContainer),
    onSecondaryContainer = Color(this.onSecondaryContainer),
    tertiary = Color(this.tertiary),
    onTertiary = Color(this.onTertiary),
    tertiaryContainer = Color(this.tertiaryContainer),
    onTertiaryContainer = Color(this.onTertiaryContainer),
    background = Color(this.background),
    onBackground = Color(this.onBackground),
    surface = Color(this.surface),
    onSurface = Color(this.onSurface),
    surfaceVariant = Color(this.surfaceVariant),
    onSurfaceVariant = Color(this.onSurfaceVariant),
    surfaceTint = Color(this.primary),
    inverseSurface = Color(this.inverseSurface),
    inverseOnSurface = Color(this.inverseOnSurface),
    error = Color(this.error),
    onError = Color(this.onError),
    errorContainer = Color(this.errorContainer),
    onErrorContainer = Color(this.onErrorContainer),
    outline = Color(this.outline),
    outlineVariant = Color(this.outlineVariant),
    scrim = Color(this.scrim),
    surfaceBright = Color(this.surfaceBright),
    surfaceDim = Color(this.surfaceDim),
    surfaceContainer = Color(this.surfaceContainer),
    surfaceContainerHigh = Color(this.surfaceContainerHigh),
    surfaceContainerHighest = Color(this.surfaceContainerHighest),
    surfaceContainerLow = Color(this.surfaceContainerLow),
    surfaceContainerLowest = Color(this.surfaceContainerLowest),
)

fun ColorScheme.pureBlack(apply: Boolean) =
    if (apply) {
        copy(
            surface = Color.Black,
            background = Color.Black,
            surfaceContainer = Color.Black,
            surfaceContainerLow = Color.Black,
            surfaceContainerLowest = Color.Black,
        )
    } else {
        this
    }

val ColorSaver = object : Saver<Color, Int> {
    override fun restore(value: Int): Color = Color(value)
    override fun SaverScope.save(value: Color): Int = value.toArgb()
}
