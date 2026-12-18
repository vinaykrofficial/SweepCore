package com.sweepcore.cleaner.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/**
 * High-refresh-rate (90Hz / 120Hz / 144Hz) motion curves and spring physics.
 * Zero per-item pointerInput loops so LazyColumn scrolling stays locked at native display refresh rate.
 */
object SweepMotion {
    val EaseOutStrong = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
    val EaseInOutStrong = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)
    val EaseDrawer = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

    const val DURATION_PRESS_MS = 110
    const val DURATION_UI_FAST_MS = 150
    const val DURATION_UI_MEDIUM_MS = 220

    val SpringSnappy = spring<Float>(
        dampingRatio = 0.86f,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> uiTween(durationMs: Int = DURATION_UI_FAST_MS) = tween<T>(
        durationMillis = durationMs,
        easing = EaseOutStrong
    )
}

/**
 * Lightweight press feedback using an existing InteractionSource (no extra pointerInput coroutines).
 */
@Composable
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    targetScale: Float = 0.975f
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) targetScale else 1f,
        animationSpec = tween(
            durationMillis = SweepMotion.DURATION_PRESS_MS,
            easing = SweepMotion.EaseOutStrong
        ),
        label = "pressScale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * No-op overload kept source-compatible for list/button call sites where Android's native
 * RenderThread ripple provides zero-overhead 120Hz feedback without extra composition slots.
 */
fun Modifier.pressScale(
    enabled: Boolean = true,
    targetScale: Float = 0.975f
): Modifier = this
