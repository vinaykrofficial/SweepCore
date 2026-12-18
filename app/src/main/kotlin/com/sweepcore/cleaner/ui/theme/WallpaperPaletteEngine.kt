package com.sweepcore.cleaner.ui.theme

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils

@Immutable
data class WallpaperPaletteSuggestion(
    val key: String,
    val label: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val backgroundPreviewLight: Color,
    val backgroundPreviewDark: Color,
    val lightScheme: ColorScheme,
    val darkScheme: ColorScheme
)

object WallpaperPaletteEngine {

    const val KEY_WALLPAPER_AUTO = "wallpaper_auto"
    const val KEY_WALLPAPER_VIBRANT = "wallpaper_vibrant"
    const val KEY_WALLPAPER_SECONDARY = "wallpaper_secondary"
    const val KEY_OS_MONET = "system_monet"

    @Composable
    fun rememberWallpaperSuggestions(context: Context): List<WallpaperPaletteSuggestion> {
        var refreshTick by remember { mutableIntStateOf(0) }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            DisposableEffect(context) {
                val wm = runCatching { WallpaperManager.getInstance(context) }.getOrNull()
                val listener = WallpaperManager.OnColorsChangedListener { _, _ ->
                    refreshTick++
                }
                val handler = Handler(Looper.getMainLooper())
                runCatching { wm?.addOnColorsChangedListener(listener, handler) }
                onDispose {
                    runCatching { wm?.removeOnColorsChangedListener(listener) }
                }
            }
        }

        return remember(context, refreshTick) {
            extractSuggestions(context)
        }
    }

    fun extractSuggestions(context: Context): List<WallpaperPaletteSuggestion> {
        val wpColors: WallpaperColors? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            runCatching {
                WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            }.getOrNull()
        } else {
            null
        }

        val osLight = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { dynamicLightColorScheme(context) }.getOrNull()
        } else {
            null
        }
        val osDark = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { dynamicDarkColorScheme(context) }.getOrNull()
        } else {
            null
        }

        val fallbackPrimary = osLight?.primary?.toArgb() ?: EmeraldPrimary.toArgb()
        val rawPrimary = wpColors?.primaryColor?.toArgb() ?: fallbackPrimary
        val rawSecondary = wpColors?.secondaryColor?.toArgb()
            ?: shiftHue(rawPrimary, 36f)
        val rawTertiary = wpColors?.tertiaryColor?.toArgb()
            ?: shiftHue(rawPrimary, -32f)

        val candidates = listOf(rawPrimary, rawSecondary, rawTertiary)
        val richestChromatic = candidates.maxByOrNull { argb ->
            val hsl = FloatArray(3)
            ColorUtils.colorToHSL(argb, hsl)
            hsl[1]
        } ?: rawPrimary

        val autoColors = buildTonalPair(
            primarySeed = normalizeAccentSeed(rawPrimary, minSat = 0.42f),
            secondarySeed = normalizeAccentSeed(rawSecondary, minSat = 0.36f),
            tertiarySeed = normalizeAccentSeed(rawTertiary, minSat = 0.36f)
        )

        val vibrantColors = buildTonalPair(
            primarySeed = normalizeAccentSeed(richestChromatic, minSat = 0.62f),
            secondarySeed = normalizeAccentSeed(shiftHue(richestChromatic, 34f), minSat = 0.48f),
            tertiarySeed = normalizeAccentSeed(shiftHue(richestChromatic, -42f), minSat = 0.45f)
        )

        val secondarySeedFinal = if (hueDistance(rawSecondary, rawPrimary) < 18f) {
            shiftHue(rawPrimary, 42f)
        } else {
            rawSecondary
        }
        val secondaryColors = buildTonalPair(
            primarySeed = normalizeAccentSeed(secondarySeedFinal, minSat = 0.48f),
            secondarySeed = normalizeAccentSeed(rawPrimary, minSat = 0.42f),
            tertiarySeed = normalizeAccentSeed(rawTertiary, minSat = 0.40f)
        )

        val list = mutableListOf(
            WallpaperPaletteSuggestion(
                key = KEY_WALLPAPER_AUTO,
                label = "Wallpaper Match",
                primaryColor = autoColors.first.primary,
                secondaryColor = autoColors.first.secondary,
                backgroundPreviewLight = autoColors.first.background,
                backgroundPreviewDark = autoColors.second.background,
                lightScheme = autoColors.first,
                darkScheme = autoColors.second
            ),
            WallpaperPaletteSuggestion(
                key = KEY_WALLPAPER_VIBRANT,
                label = "Wallpaper Vibrant",
                primaryColor = vibrantColors.first.primary,
                secondaryColor = vibrantColors.first.secondary,
                backgroundPreviewLight = vibrantColors.first.background,
                backgroundPreviewDark = vibrantColors.second.background,
                lightScheme = vibrantColors.first,
                darkScheme = vibrantColors.second
            ),
            WallpaperPaletteSuggestion(
                key = KEY_WALLPAPER_SECONDARY,
                label = "Wallpaper Blend",
                primaryColor = secondaryColors.first.primary,
                secondaryColor = secondaryColors.first.secondary,
                backgroundPreviewLight = secondaryColors.first.background,
                backgroundPreviewDark = secondaryColors.second.background,
                lightScheme = secondaryColors.first,
                darkScheme = secondaryColors.second
            )
        )

        if (osLight != null && osDark != null) {
            list += WallpaperPaletteSuggestion(
                key = KEY_OS_MONET,
                label = "System Accent",
                primaryColor = osLight.primary,
                secondaryColor = osLight.secondary,
                backgroundPreviewLight = osLight.background,
                backgroundPreviewDark = osDark.background,
                lightScheme = osLight,
                darkScheme = osDark
            )
        }
        return list
    }

    fun buildTonalPair(
        primarySeed: Int,
        secondarySeed: Int,
        tertiarySeed: Int
    ): Pair<ColorScheme, ColorScheme> {
        val pHsl = FloatArray(3).also { ColorUtils.colorToHSL(primarySeed, it) }
        val sHsl = FloatArray(3).also { ColorUtils.colorToHSL(secondarySeed, it) }
        val tHsl = FloatArray(3).also { ColorUtils.colorToHSL(tertiarySeed, it) }

        val pHue = pHsl[0]
        val pSat = pHsl[1].coerceIn(0.32f, 0.85f)
        val sHue = sHsl[0]
        val sSat = sHsl[1].coerceIn(0.28f, 0.80f)
        val tHue = tHsl[0]
        val tSat = tHsl[1].coerceIn(0.28f, 0.78f)

        // Light scheme with gentle wallpaper-tinted surfaces & background
        val lPrimary = hslColor(pHue, pSat.coerceAtLeast(0.45f), 0.36f)
        val lOnPrimary = bestOnColor(lPrimary)
        val lPrimaryContainer = hslColor(pHue, (pSat * 0.72f).coerceIn(0.28f, 0.65f), 0.88f)
        val lOnPrimaryContainer = hslColor(pHue, pSat.coerceAtLeast(0.45f), 0.14f)

        val lSecondary = hslColor(sHue, sSat, 0.38f)
        val lOnSecondary = bestOnColor(lSecondary)
        val lSecondaryContainer = hslColor(sHue, (sSat * 0.65f).coerceIn(0.24f, 0.58f), 0.89f)
        val lOnSecondaryContainer = hslColor(sHue, sSat, 0.15f)

        val lTertiary = hslColor(tHue, tSat, 0.42f)
        val lTertiaryContainer = hslColor(tHue, (tSat * 0.65f).coerceIn(0.24f, 0.55f), 0.89f)

        val lBg = hslColor(pHue, (pSat * 0.36f).coerceIn(0.10f, 0.28f), 0.96f)
        val lOnBg = hslColor(pHue, 0.18f, 0.10f)
        val lSurfaceCard = hslColor(pHue, (pSat * 0.24f).coerceIn(0.06f, 0.20f), 0.99f)
        val lSurfaceHigh = hslColor(pHue, (pSat * 0.34f).coerceIn(0.12f, 0.28f), 0.915f)
        val lOnSurfaceVar = hslColor(pHue, 0.14f, 0.34f)
        val lOutlineVar = hslColor(pHue, 0.18f, 0.83f)

        val light = lightColorScheme(
            primary = lPrimary,
            onPrimary = lOnPrimary,
            primaryContainer = lPrimaryContainer,
            onPrimaryContainer = lOnPrimaryContainer,
            secondary = lSecondary,
            onSecondary = lOnSecondary,
            secondaryContainer = lSecondaryContainer,
            onSecondaryContainer = lOnSecondaryContainer,
            tertiary = lTertiary,
            tertiaryContainer = lTertiaryContainer,
            background = lBg,
            onBackground = lOnBg,
            surface = lBg,
            onSurface = lOnBg,
            surfaceContainerLow = lSurfaceCard,
            surfaceContainer = lSurfaceCard,
            surfaceContainerHigh = lSurfaceHigh,
            surfaceVariant = lSurfaceHigh,
            onSurfaceVariant = lOnSurfaceVar,
            outlineVariant = lOutlineVar
        )

        // Dark scheme with deep wallpaper-tinted obsidian background & cards
        val dPrimary = hslColor(pHue, pSat.coerceIn(0.45f, 0.82f), 0.66f)
        val dOnPrimary = hslColor(pHue, pSat.coerceAtLeast(0.40f), 0.12f)
        val dPrimaryContainer = hslColor(pHue, (pSat * 0.72f).coerceIn(0.32f, 0.68f), 0.24f)
        val dOnPrimaryContainer = hslColor(pHue, (pSat * 0.8f).coerceIn(0.35f, 0.85f), 0.88f)

        val dSecondary = hslColor(sHue, sSat.coerceIn(0.40f, 0.78f), 0.68f)
        val dSecondaryContainer = hslColor(sHue, (sSat * 0.65f).coerceIn(0.28f, 0.62f), 0.24f)

        val dTertiary = hslColor(tHue, tSat.coerceIn(0.40f, 0.78f), 0.68f)
        val dTertiaryContainer = hslColor(tHue, (tSat * 0.65f).coerceIn(0.28f, 0.62f), 0.24f)

        val dBg = hslColor(pHue, (pSat * 0.42f).coerceIn(0.14f, 0.34f), 0.06f)
        val dOnBg = hslColor(pHue, 0.14f, 0.94f)
        val dSurfaceCard = hslColor(pHue, (pSat * 0.38f).coerceIn(0.12f, 0.30f), 0.105f)
        val dSurfaceHigh = hslColor(pHue, (pSat * 0.36f).coerceIn(0.14f, 0.30f), 0.155f)
        val dOnSurfaceVar = hslColor(pHue, 0.14f, 0.72f)
        val dOutlineVar = hslColor(pHue, 0.20f, 0.24f)

        val dark = darkColorScheme(
            primary = dPrimary,
            onPrimary = dOnPrimary,
            primaryContainer = dPrimaryContainer,
            onPrimaryContainer = dOnPrimaryContainer,
            secondary = dSecondary,
            secondaryContainer = dSecondaryContainer,
            tertiary = dTertiary,
            tertiaryContainer = dTertiaryContainer,
            background = dBg,
            onBackground = dOnBg,
            surface = dBg,
            onSurface = dOnBg,
            surfaceContainerLow = dSurfaceCard,
            surfaceContainer = dSurfaceCard,
            surfaceContainerHigh = dSurfaceHigh,
            surfaceVariant = dSurfaceHigh,
            onSurfaceVariant = dOnSurfaceVar,
            outlineVariant = dOutlineVar
        )

        return light to dark
    }

    private fun normalizeAccentSeed(argb: Int, minSat: Float): Int {
        val hsl = FloatArray(3).also { ColorUtils.colorToHSL(argb, it) }
        // If wallpaper primary happens to be almost neutral grayscale, preserve emerald-green hue cleanly
        if (hsl[1] < 0.08f) {
            hsl[0] = 152f
            hsl[1] = minSat
        } else {
            hsl[1] = hsl[1].coerceIn(minSat, 0.85f)
        }
        hsl[2] = hsl[2].coerceIn(0.30f, 0.62f)
        return ColorUtils.HSLToColor(hsl)
    }

    private fun shiftHue(argb: Int, degrees: Float): Int {
        val hsl = FloatArray(3).also { ColorUtils.colorToHSL(argb, it) }
        hsl[0] = ((hsl[0] + degrees) % 360f + 360f) % 360f
        return ColorUtils.HSLToColor(hsl)
    }

    private fun hueDistance(a: Int, b: Int): Float {
        val ha = FloatArray(3).also { ColorUtils.colorToHSL(a, it) }[0]
        val hb = FloatArray(3).also { ColorUtils.colorToHSL(b, it) }[0]
        val diff = kotlin.math.abs(ha - hb) % 360f
        return minOf(diff, 360f - diff)
    }

    private fun hslColor(hue: Float, sat: Float, light: Float): Color {
        val argb = ColorUtils.HSLToColor(floatArrayOf(hue, sat.coerceIn(0f, 1f), light.coerceIn(0f, 1f)))
        return Color(argb)
    }

    private fun bestOnColor(bg: Color): Color {
        val bgArgb = bg.toArgb()
        val whiteContrast = ColorUtils.calculateContrast(android.graphics.Color.WHITE, bgArgb)
        val darkContrast = ColorUtils.calculateContrast(0xFF0A1410.toInt(), bgArgb)
        return if (whiteContrast >= darkContrast) Color.White else Color(0xFF0A1410)
    }
}
