/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.components.toolbar

import android.net.Uri
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import java.util.Locale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.core.view.isVisible
import mozilla.components.browser.state.selector.selectedTab
import mozilla.components.browser.state.store.BrowserStore
import mozilla.components.compose.base.theme.ardiaPanelBorderColor
import mozilla.components.compose.base.theme.ardiaPanelColor
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarStore
import mozilla.components.lib.state.ext.observeAsComposableState
import mozilla.components.support.utils.KeyboardState
import mozilla.components.support.utils.keyboardAsState
import mozilla.components.ui.icons.R as iconsR
import org.mozilla.fenix.R
import org.mozilla.fenix.theme.FirefoxTheme

private const val REVEAL_START_FRACTION = 0.20f
private const val REVEAL_END_FRACTION = 0.85f
private const val DOCK_FADE_END_FRACTION = 0.55f
private const val CLICKABLE_THRESHOLD = 0.45f

/**
 * Attaches Ardia's compact centered `[favicon domain]` pill that fades in above the gesture bar
 * while the bottom browsing dock scrolls out of view, without altering GeckoView clipping or
 * scrolling behavior. Tapping the pill expands the full dock again.
 */
internal fun attachArfoxScrolledUrlPill(
    container: ViewGroup,
    toolbarLayout: View,
    toolbarStore: BrowserToolbarStore,
    browserStore: BrowserStore,
    onExpand: () -> Unit,
) {
    if (container !is CoordinatorLayout) {
        return
    }
    val density = container.resources.displayMetrics.density
    val risePx = 14f * density
    val behavior = ArfoxScrolledPillBehavior(toolbarLayout, risePx)
    val pillView =
        ComposeView(container.context).apply {
            // Keep INVISIBLE (not GONE) so CoordinatorLayout measures it and callbacks stay alive.
            visibility = View.INVISIBLE
            alpha = 0f
            scaleX = 0.70f
            scaleY = 0.78f
            translationY = risePx
            isClickable = false
            isFocusable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            elevation = toolbarLayout.elevation + (2f * density)
            layoutParams =
                CoordinatorLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply {
                    gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                    bottomMargin = (6f * density).toInt()
                    this.behavior = behavior
                }
            setContent {
                val isSearching = toolbarStore.observeAsComposableState { it.isEditMode() }.value
                val keyboardState = keyboardAsState().value
                val url = browserStore.observeAsComposableState { it.selectedTab?.content?.url }.value
                val iconBitmap = browserStore.observeAsComposableState { it.selectedTab?.content?.icon }.value
                val domain =
                    remember(url) {
                        extractWebDomain(url)
                    }
                val eligible = !isSearching && keyboardState != KeyboardState.Opened && domain != null

                LaunchedEffect(eligible) {
                    behavior.updateEligibility(this@apply, eligible)
                }

                if (domain != null && !isSearching && keyboardState != KeyboardState.Opened) {
                    val expandDescription = stringResource(R.string.arfox_scrolled_pill_description, domain)
                    FirefoxTheme {
                        // Outer 48dp touch wrapper centers the sleek 36dp visual capsule ~8dp above the edge.
                        Box(
                            modifier =
                                Modifier.height(48.dp)
                                    .clickable(
                                        role = Role.Button,
                                        onClickLabel = expandDescription,
                                        onClick = onExpand,
                                    )
                                    .semantics {
                                        contentDescription = expandDescription
                                        testTag = "ARFOX_SCROLLED_URL_PILL"
                                    },
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = ardiaPanelColor(),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                shadowElevation = 4.dp,
                                border = BorderStroke(1.dp, ardiaPanelBorderColor()),
                                modifier = Modifier.height(36.dp).widthIn(max = 220.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (iconBitmap != null) {
                                        Image(
                                            bitmap = iconBitmap.asImageBitmap(),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp).clip(CircleShape),
                                        )
                                    } else {
                                        Icon(
                                            painter = painterResource(iconsR.drawable.mozac_ic_globe_24),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    Text(
                                        text = domain,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    container.addView(pillView)
    // Track every scroll & snap animation frame on toolbarLayout directly (CoordinatorLayout can skip
    // onDependentViewChanged for INVISIBLE/translating children across Android versions).
    val preDrawListener =
        ViewTreeObserver.OnPreDrawListener {
            behavior.sync(pillView)
            true
        }
    toolbarLayout.viewTreeObserver.addOnPreDrawListener(preDrawListener)
    toolbarLayout.addOnAttachStateChangeListener(
        object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = Unit

            override fun onViewDetachedFromWindow(v: View) {
                if (v.viewTreeObserver.isAlive) {
                    v.viewTreeObserver.removeOnPreDrawListener(preDrawListener)
                }
                toolbarLayout.alpha = 1f
                // Defer removal until after ViewGroup.dispatchDetachedFromWindow() finishes iterating mChildren.
                container.post {
                    if (pillView.parent === container) {
                        container.removeView(pillView)
                    }
                }
                v.removeOnAttachStateChangeListener(this)
            }
        }
    )
}

private fun extractWebDomain(url: String?): String? {
    if (url.isNullOrBlank()) return null
    if (!url.startsWith("https://") && !url.startsWith("http://")) return null
    // selectedTab.content.url is a plain String (not Spanned), so parse the host directly.
    val host = Uri.parse(url).host?.trim()?.lowercase(Locale.ROOT)?.removePrefix("www.")
    return host?.takeIf { it.isNotBlank() }
}

private class ArfoxScrolledPillBehavior(
    private val toolbarLayout: View,
    private val risePx: Float,
) : CoordinatorLayout.Behavior<View>() {
    private var eligible: Boolean = false
    private var lastProgress: Float = -1f
    private var lastVisibleState: Boolean? = null
    private var lastPivotWidth: Int = -1
    private var lastPivotHeight: Int = -1

    fun updateEligibility(pillView: View, isEligible: Boolean) {
        if (eligible == isEligible) return
        eligible = isEligible
        lastProgress = -1f
        syncPillState(pillView)
    }

    fun sync(pillView: View) {
        syncPillState(pillView)
    }

    override fun layoutDependsOn(parent: CoordinatorLayout, child: View, dependency: View): Boolean =
        dependency === toolbarLayout

    override fun onDependentViewChanged(parent: CoordinatorLayout, child: View, dependency: View): Boolean {
        syncPillState(child)
        return false
    }

    private fun syncPillState(child: View) {
        val height = toolbarLayout.height
        val toolbarShown = toolbarLayout.isVisible
        val progress =
            if (height > 0 && !toolbarLayout.translationY.isNaN()) {
                (toolbarLayout.translationY / height.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }

        // Skip redundant property writes on idle frames for steady 120 Hz scrolling.
        if (progress == lastProgress && lastVisibleState == (eligible && toolbarShown)) {
            return
        }
        lastProgress = progress
        lastVisibleState = eligible && toolbarShown

        // Smoothly dissolve the outgoing full dock so it morphs directly into the rising mini-pill.
        val dockAlpha = (1f - (progress / DOCK_FADE_END_FRACTION)).coerceIn(0f, 1f)
        val targetDockAlpha = if (eligible && progress > 0f) dockAlpha else 1f
        if (toolbarLayout.alpha != targetDockAlpha) {
            toolbarLayout.alpha = targetDockAlpha
        }

        if (!eligible || !toolbarShown || progress <= REVEAL_START_FRACTION) {
            if (child.visibility != View.INVISIBLE) {
                child.visibility = View.INVISIBLE
            }
            if (child.alpha != 0f) child.alpha = 0f
            if (child.scaleX != 0.72f) child.scaleX = 0.72f
            if (child.scaleY != 0.80f) child.scaleY = 0.80f
            if (child.translationY != risePx) child.translationY = risePx
            if (child.isClickable) child.isClickable = false
            if (child.isFocusable) child.isFocusable = false
            if (child.importantForAccessibility != View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS) {
                child.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            }
            return
        }
        val linear = ((progress - REVEAL_START_FRACTION) / (REVEAL_END_FRACTION - REVEAL_START_FRACTION)).coerceIn(0f, 1f)
        // Asymmetric cubic-out curve: fast confident lift-off, velvet deceleration.
        val inv = 1f - linear
        val eased = 1f - (inv * inv * inv)
        if (child.width > 0 && child.height > 0 &&
            (child.width != lastPivotWidth || child.height != lastPivotHeight)
        ) {
            lastPivotWidth = child.width
            lastPivotHeight = child.height
            child.pivotX = child.width * 0.5f
            child.pivotY = child.height.toFloat()
        }
        if (child.visibility != View.VISIBLE) {
            child.visibility = View.VISIBLE
            if (child.width == 0) {
                child.requestLayout()
            }
        }
        child.alpha = eased
        child.scaleX = 0.72f + (0.28f * eased)
        child.scaleY = 0.80f + (0.20f * eased)
        child.translationY = (1f - eased) * risePx
        val interactive = linear >= CLICKABLE_THRESHOLD
        if (child.isClickable != interactive) child.isClickable = interactive
        if (child.isFocusable != interactive) child.isFocusable = interactive
        val a11yMode =
            if (interactive) {
                View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
            } else {
                View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            }
        if (child.importantForAccessibility != a11yMode) {
            child.importantForAccessibility = a11yMode
        }
    }
}
