/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package mozilla.components.compose.base.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntSize

/**
 * Shared physics-first motion tokens for ARFOX (Material 3 Expressive springs + emphasized curves).
 * Designed for 120 Hz fluidity: spatial moves use lightly damped springs, color/alpha fades use
 * critically damped springs, and press feedback runs strictly inside GPU `graphicsLayer`.
 */
object ArfoxMotion {
    const val SHEET_ENTER_MS = 320L
    const val SHEET_SETTLE_MS = 260L
    const val SHEET_EXIT_MS = 200L

    /** M3 Expressive emphasized decelerate — confident launch, velvet landing. */
    val emphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)

    /** M3 Expressive emphasized accelerate — crisp, intentional dismissal. */
    val emphasizedAccelerate: Easing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)

    /** Standard spatial spring for cards, rows, layout shifts, and containers. */
    fun <T> spatialSpring(): SpringSpec<T> =
        spring(dampingRatio = 0.78f, stiffness = 380f)

    /** Playful spatial spring with subtle organic bounce for selected swatches and check badges. */
    fun <T> spatialBouncy(): SpringSpec<T> =
        spring(dampingRatio = 0.62f, stiffness = 420f)

    /** Snappy spring for tactile presses, chevrons, and compact icon controls. */
    fun <T> spatialQuick(): SpringSpec<T> =
        spring(dampingRatio = 0.82f, stiffness = 620f)

    /** Critically damped spring for zero-overshoot color, alpha, and surface tint transitions. */
    fun <T> effectsSpring(): SpringSpec<T> =
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 520f)

    /** Smooth continuous spring for webpage progress bars and loading washes. */
    val progressSpring: SpringSpec<Float> =
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 280f)

    /** Smooth continuous spring for integer progress values (0..100). */
    val progressIntSpring: SpringSpec<Int> =
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 280f)

    /** Size-change spring for expandable groups and adaptive toolbar layouts. */
    fun sizeSpring(): SpringSpec<IntSize> =
        spring(dampingRatio = 0.80f, stiffness = 380f)
}

/**
 * Pure GPU-layer tactile press feedback (`scaleX`/`scaleY`) with zero layout invalidation.
 */
@Composable
fun Modifier.arfoxPressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.94f,
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = ArfoxMotion.spatialQuick(),
        label = "arfox_press_scale",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
