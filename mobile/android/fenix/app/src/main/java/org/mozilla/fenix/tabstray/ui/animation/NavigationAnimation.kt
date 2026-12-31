/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.tabstray.ui.animation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.navigation3.scene.Scene
import androidx.navigationevent.NavigationEvent
import mozilla.components.compose.base.theme.ArdiaTokens
import org.mozilla.fenix.tabstray.navigation.TabManagerNavDestination

private const val IN_PLACE_FADE_IN_MS = 150
private const val IN_PLACE_FADE_OUT_MS = 120

private typealias TabManagerScene = Scene<TabManagerNavDestination>

/**
 * In-place fade transition so opening tab search feels like filtering the current tray
 * instead of pushing a separate top-bar page.
 */
internal fun defaultTransitionSpec(): AnimatedContentTransitionScope<TabManagerScene>.() -> ContentTransform = {
    fadeIn(tween(IN_PLACE_FADE_IN_MS, easing = ArdiaTokens.Motion.easeOutCubic)) togetherWith
        fadeOut(tween(IN_PLACE_FADE_OUT_MS, easing = ArdiaTokens.Motion.easeInOut))
}

/**
 * In-place fade transition when returning from tab search to the tab manager.
 */
internal fun popTransitionSpec(): AnimatedContentTransitionScope<TabManagerScene>.() -> ContentTransform = {
    fadeIn(tween(IN_PLACE_FADE_IN_MS, easing = ArdiaTokens.Motion.easeOutCubic)) togetherWith
        fadeOut(tween(IN_PLACE_FADE_OUT_MS, easing = ArdiaTokens.Motion.easeInOut))
}

/**
 * Animation spec for transitioning from a screen, such as Tab Search, back to the Tab Manager's root screen via the
 * navigate back gesture.
 *
 * This scales out the current screen, so the previous screen becomes visible as the user performs the navigation
 * gesture.
 */
internal fun defaultPredictivePopTransitionSpec():
    AnimatedContentTransitionScope<TabManagerScene>.(@NavigationEvent.SwipeEdge Int) -> ContentTransform = {
    fadeIn(initialAlpha = 1f) togetherWith scaleOut(targetScale = 0.7f)
}
