/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package mozilla.components.compose.browser.toolbar

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import mozilla.components.compose.browser.toolbar.concept.Action
import mozilla.components.compose.browser.toolbar.concept.Action.ActionButton
import mozilla.components.compose.browser.toolbar.concept.Action.ActionButtonRes
import mozilla.components.compose.browser.toolbar.concept.Action.SearchSelectorAction

/** Floating display treatment; absence preserves generic and custom toolbar hosts. */
enum class BrowsingTrayStyle {
    /** Keep chrome opaque when a page backdrop is not appropriate. */
    Solid,

    /** Permit contrast-guarded alpha for a known normal tab on a dynamic toolbar. */
    Adaptive,

    /** Home is owned by its Scaffold and can reserve an additional row for optional tools. */
    Home,
}

/** Identify origins eligible for page-adaptive paint; never gate the floating layout on URL presence. */
internal fun isActiveBrowsingPage(url: CharSequence?): Boolean {
    if (url.isNullOrBlank()) return false
    if (!url.startsWith("about:", ignoreCase = true)) return true
    val name = url.toString().substringBefore('?').substringBefore('#')
    return !name.equals("about:home", true) && !name.equals("about:newtab", true) && !name.equals("about:blank", true)
}

internal data class BrowsingTrayGeometry(val outside: Dp, val inside: Dp, val gap: Dp)

private val traySizes = listOf(
    BrowsingTrayGeometry(16.dp, 4.dp, 4.dp),
    BrowsingTrayGeometry(8.dp, 2.dp, 2.dp),
)

private fun Action.isStandardButton() = this is ActionButton || this is ActionButtonRes

/** Budget the actual control widths, including the native 60dp search selector. Keep 96dp for origin. */
internal fun browsingOriginWidth(
    width: Dp,
    layout: BrowsingTrayGeometry,
    leading: List<Action>,
    inline: List<Action>,
    showSearchGlyph: Boolean = false,
): Dp {
    val edgeAndGaps = (layout.outside + layout.inside + layout.gap) * 2
    val fixed = (3 + leading.size + inline.size) * 48 // tabs, overflow, plus, and native page actions
    val selectors = leading.count { it is SearchSelectorAction } * 12
    val originPadding = (if (leading.isEmpty()) 12 else 0) + (if (showSearchGlyph) 28 else 0)
    return width - edgeAndGaps - (fixed + selectors + originPadding).dp
}

internal fun selectBrowsingTrayGeometry(
    width: Dp,
    height: Dp,
    fontScale: Float,
    keyboardVisible: Boolean,
    leading: List<Action>,
    supplemental: List<Action>,
    expanded: Boolean,
    showSearchGlyph: Boolean = false,
    allowTighterMargins: Boolean = false,
    minOriginWidth: Dp = 96.dp,
): BrowsingTrayGeometry? {
    if (keyboardVisible || width < 320.dp || width >= 600.dp || height < 480.dp || fontScale >= 1.5f) return null
    if (leading.any { !it.isStandardButton() && it !is SearchSelectorAction }) return null
    if (!expanded && supplemental.any { !it.isStandardButton() }) return null
    val inline = if (expanded) emptyList() else supplemental
    val sizes = if (allowTighterMargins) traySizes + BrowsingTrayGeometry(6.dp, 2.dp, 2.dp) else traySizes
    return sizes.firstOrNull { browsingOriginWidth(width, it, leading, inline, showSearchGlyph) >= minOriginWidth }
}

/** The wallpaper host's transparent toolbar surface is not an actual legible chrome color. */
internal fun dockPaintBase(surface: Color, container: Color): Color =
    if (surface.alpha < 1f) container.copy(alpha = 1f) else surface

internal data class FloatingDockPlan(
    val geometry: BrowsingTrayGeometry,
    val accessoryRow: Boolean,
    val omitSupplemental: Boolean = false,
)

/**
 * Keep the resting dock to a single floating capsule (matching Ardia's clean bottom bar).
 * On Home, place optional tools such as voice search inside the search pill when a readable
 * label slot (>= 64dp) remains; on ultra-narrow widths omit them from the resting pill only,
 * because voice search stays reachable inside the edit-mode bar. Only Fenix's explicit
 * expanded toolbar setting reserves a second row.
 */
internal fun selectFloatingDockPlan(
    width: Dp,
    height: Dp,
    fontScale: Float,
    keyboardVisible: Boolean,
    leading: List<Action>,
    supplemental: List<Action>,
    expanded: Boolean,
    style: BrowsingTrayStyle,
    showSearchGlyph: Boolean,
    emptyOrigin: Boolean = false,
): FloatingDockPlan? {
    val isHome = style == BrowsingTrayStyle.Home
    val minOrigin = if (isHome && !expanded) 64.dp else 96.dp
    val geometry = selectBrowsingTrayGeometry(
        width, height, fontScale, keyboardVisible, leading, supplemental, expanded, showSearchGlyph, isHome || emptyOrigin, minOrigin,
    )
    if (geometry != null) return FloatingDockPlan(geometry, expanded)
    if (!isHome || expanded || supplemental.isEmpty()) return null
    val singleRowGeometry = selectBrowsingTrayGeometry(
        width, height, fontScale, keyboardVisible, leading, emptyList(), false, showSearchGlyph, true, 64.dp,
    ) ?: return null
    return FloatingDockPlan(singleRowGeometry, accessoryRow = false, omitSupplemental = true)
}
