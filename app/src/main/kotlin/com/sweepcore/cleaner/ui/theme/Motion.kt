package com.sweepcore.cleaner.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Design-engineering motion curves and spring physics inspired by:
 * - emilkowalski/skills (strong ease-out, responsive press scale, <300ms UI timings)
 * - motiondivision/motion & franciscop/ola (interruptible springs for live values)
 * - juliangarnier/anime, jeremyckahn/shifty & CreateJS/TweenJS (layered stagger & tween curves)
 */
object SweepMotion {
    val EaseOutStrong = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
    val EaseInOutStrong = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)
    val EaseDrawer = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

    const val DURATION_PRESS_MS = 130
    const val DURATION_UI_FAST_MS = 180
    const val DURATION_UI_MEDIUM_MS = 240
    const val DURATION_SHEET_MS = 320

    val SpringSnappy = spring<Float>(
        dampingRatio = 0.84f,
        stiffness = Spring.StiffnessMediumLow
    )

    val SpringGentle = spring<Float>(
        dampingRatio = 0.90f,
        stiffness = Spring.StiffnessLow
    )

    fun <T> uiTween(durationMs: Int = DURATION_UI_FAST_MS) = tween<T>(
        durationMillis = durationMs,
        easing = EaseOutStrong
    )
}

/**
 * Applies subtle tactile press feedback (scale 0.975f) on pointer down without interfering
 * with child clickable / scroll gestures.
 */
fun Modifier.pressScale(
    enabled: Boolean = true,
    targetScale: Float = 0.975f
): Modifier = composed {
    if (!enabled) return@composed this
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) targetScale else 1f,
        animationSpec = tween(
            durationMillis = SweepMotion.DURATION_PRESS_MS,
            easing = SweepMotion.EaseOutStrong
        ),
        label = "pressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                isPressed = true
                waitForUpOrCancellation()
                isPressed = false
            }
        }
}
