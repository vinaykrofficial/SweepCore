package com.sweepcore.cleaner.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom geometric stroke-and-fill vector icon set crafted specifically for SweepCore.
 * Consistent 24dp grid, 1.85dp rounded strokes, zero generic fallback icons for core branding/nav.
 */
object SweepIcons {

    val LogoMark: ImageVector by lazy {
        ImageVector.Builder(
            name = "SweepLogoMark",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Outer sweeping ring arc
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(20.5f, 12f)
                arcTo(8.5f, 8.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 12f, 3.5f)
            }
            // Inner core spark diamond
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.NonZero
            ) {
                moveTo(12f, 7.2f)
                lineTo(13.6f, 10.4f)
                lineTo(16.8f, 12f)
                lineTo(13.6f, 13.6f)
                lineTo(12f, 16.8f)
                lineTo(10.4f, 13.6f)
                lineTo(7.2f, 12f)
                lineTo(10.4f, 10.4f)
                close()
            }
            // Accent orbital dot
            path(fill = SolidColor(Color.Black)) {
                moveTo(18.5f, 5.5f)
                moveToRelative(-1.8f, 0f)
                arcToRelative(1.8f, 1.8f, 0f, true, true, 3.6f, 0f)
                arcToRelative(1.8f, 1.8f, 0f, true, true, -3.6f, 0f)
            }
        }.build()
    }

    val NavOverview: ImageVector by lazy {
        ImageVector.Builder("NavOverview", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.5f)
                arcTo(8.5f, 8.5f, 0f, true, false, 20.5f, 12f)
                moveTo(12f, 12f)
                lineTo(17.8f, 6.2f)
                moveTo(12f, 8f)
                arcTo(4f, 4f, 0f, true, false, 16f, 12f)
            }
        }.build()
    }

    val NavCleaner: ImageVector by lazy {
        ImageVector.Builder("NavCleaner", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 3.5f)
                lineTo(11f, 10.5f)
                moveTo(6f, 11.5f)
                lineTo(16.5f, 11.5f)
                lineTo(18.5f, 19.5f)
                lineTo(4f, 19.5f)
                close()
                moveTo(8.5f, 19.5f)
                lineTo(9.2f, 15.5f)
                moveTo(13.5f, 19.5f)
                lineTo(13f, 15.5f)
            }
        }.build()
    }

    val NavMedia: ImageVector by lazy {
        ImageVector.Builder("NavMedia", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6f)
                lineTo(16f, 6f)
                lineTo(16f, 18f)
                lineTo(4f, 18f)
                close()
                moveTo(8f, 3.5f)
                lineTo(20f, 3.5f)
                lineTo(20f, 15.5f)
                moveTo(6.5f, 15f)
                lineTo(9.5f, 11.5f)
                lineTo(12f, 14f)
                lineTo(13.5f, 12.2f)
                lineTo(15.5f, 15f)
            }
        }.build()
    }

    val NavApps: ImageVector by lazy {
        ImageVector.Builder("NavApps", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(19.8f, 7.5f)
                lineTo(19.8f, 16.5f)
                lineTo(12f, 21f)
                lineTo(4.2f, 16.5f)
                lineTo(4.2f, 7.5f)
                close()
                moveTo(12f, 12f)
                lineTo(19.8f, 7.5f)
                moveTo(12f, 12f)
                lineTo(4.2f, 7.5f)
                moveTo(12f, 12f)
                lineTo(12f, 21f)
            }
        }.build()
    }

    val NavHealth: ImageVector by lazy {
        ImageVector.Builder("NavHealth", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(19.5f, 6.2f)
                lineTo(19.5f, 12f)
                curveTo(19.5f, 16.5f, 16.2f, 19.8f, 12f, 21f)
                curveTo(7.8f, 19.8f, 4.5f, 16.5f, 4.5f, 12f)
                lineTo(4.5f, 6.2f)
                close()
                moveTo(7.2f, 12.2f)
                lineTo(9.8f, 12.2f)
                lineTo(11.2f, 9f)
                lineTo(13.1f, 15f)
                lineTo(14.5f, 12.2f)
                lineTo(16.8f, 12.2f)
            }
        }.build()
    }

    val RadarPulse: ImageVector by lazy {
        ImageVector.Builder("RadarPulse", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 3f)
                arcTo(9f, 9f, 0f, true, false, 21f, 12f)
                moveTo(12f, 7f)
                arcTo(5f, 5f, 0f, true, false, 17f, 12f)
                moveTo(12f, 12f)
                lineTo(18.5f, 5.5f)
            }
        }.build()
    }

    val ShizukuBolt: ImageVector by lazy {
        ImageVector.Builder("ShizukuBolt", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13.5f, 2.5f)
                lineTo(5.5f, 13.5f)
                lineTo(12f, 13.5f)
                lineTo(10.5f, 21.5f)
                lineTo(18.5f, 10.5f)
                lineTo(12f, 10.5f)
                close()
            }
        }.build()
    }

    val TreemapGrid: ImageVector by lazy {
        ImageVector.Builder("TreemapGrid", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.5f, 4f)
                lineTo(20.5f, 4f)
                lineTo(20.5f, 20f)
                lineTo(3.5f, 20f)
                close()
                moveTo(12.5f, 4f)
                lineTo(12.5f, 20f)
                moveTo(12.5f, 12f)
                lineTo(20.5f, 12f)
                moveTo(3.5f, 14f)
                lineTo(12.5f, 14f)
            }
        }.build()
    }

    val ApkCube: ImageVector by lazy {
        ImageVector.Builder("ApkCube", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(20f, 7.5f)
                lineTo(20f, 16.5f)
                lineTo(12f, 21f)
                lineTo(4f, 16.5f)
                lineTo(4f, 7.5f)
                close()
                moveTo(8f, 5.2f)
                lineTo(16f, 9.7f)
                moveTo(12f, 12f)
                lineTo(20f, 7.5f)
                moveTo(12f, 12f)
                lineTo(4f, 7.5f)
                moveTo(12f, 12f)
                lineTo(12f, 21f)
            }
        }.build()
    }

    val SettingsGear: ImageVector by lazy {
        ImageVector.Builder("SettingsGear", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 15f)
                arcTo(3f, 3f, 0f, true, true, 12f, 9f)
                arcTo(3f, 3f, 0f, true, true, 12f, 15f)
                moveTo(12f, 3f)
                lineTo(12f, 5.2f)
                moveTo(12f, 18.8f)
                lineTo(12f, 21f)
                moveTo(3f, 12f)
                lineTo(5.2f, 12f)
                moveTo(18.8f, 12f)
                lineTo(21f, 12f)
                moveTo(5.6f, 5.6f)
                lineTo(7.2f, 7.2f)
                moveTo(16.8f, 16.8f)
                lineTo(18.4f, 18.4f)
                moveTo(18.4f, 5.6f)
                lineTo(16.8f, 7.2f)
                moveTo(7.2f, 16.8f)
                lineTo(5.6f, 18.4f)
            }
        }.build()
    }

    /**
     * Custom scalable smartphone vector chassis (3:4 proportion) for Phone Health percentage display.
     */
    val PhoneHealthOutline: ImageVector by lazy {
        ImageVector.Builder("PhoneHealthOutline", 24.dp, 32.dp, 24f, 32f).apply {
            // Outer sleek smartphone frame with rounded corners
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.5f, 2f)
                lineTo(17.5f, 2f)
                arcTo(3f, 3f, 0f, false, true, 20.5f, 5f)
                lineTo(20.5f, 27f)
                arcTo(3f, 3f, 0f, false, true, 17.5f, 30f)
                lineTo(6.5f, 30f)
                arcTo(3f, 3f, 0f, false, true, 3.5f, 27f)
                lineTo(3.5f, 5f)
                arcTo(3f, 3f, 0f, false, true, 6.5f, 2f)
                close()
            }
            // Top camera / speaker island pill & bottom gesture pill
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(9.5f, 4.9f)
                lineTo(14.5f, 4.9f)
                moveTo(9.2f, 27.1f)
                lineTo(14.8f, 27.1f)
            }
        }.build()
    }
}
