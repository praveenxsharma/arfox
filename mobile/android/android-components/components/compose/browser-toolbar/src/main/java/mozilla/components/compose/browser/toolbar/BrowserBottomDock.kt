/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package mozilla.components.compose.browser.toolbar

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import mozilla.components.compose.base.progressbar.AnimatedProgressBar
import mozilla.components.compose.base.theme.ArfoxMotion
import mozilla.components.compose.browser.toolbar.concept.Action
import mozilla.components.compose.browser.toolbar.concept.Action.ActionButton
import mozilla.components.compose.browser.toolbar.concept.Action.ActionButtonRes
import mozilla.components.compose.browser.toolbar.concept.Action.SearchSelectorAction
import mozilla.components.compose.browser.toolbar.concept.Action.TabCounterAction
import mozilla.components.compose.browser.toolbar.concept.BrowserToolbarTestTags.ADDRESSBAR_HORIZONTAL_DIVIDER
import mozilla.components.compose.browser.toolbar.concept.BrowserToolbarTestTags.ADDRESSBAR_PROGRESSBAR
import mozilla.components.compose.browser.toolbar.concept.BrowserToolbarTestTags.ADDRESSBAR_URL_BOX
import mozilla.components.compose.browser.toolbar.concept.BrowserToolbarTestTags.NAVIGATION_BAR
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarInteraction.BrowserToolbarEvent
import mozilla.components.compose.browser.toolbar.store.DisplayState
import mozilla.components.compose.browser.toolbar.ui.Origin
import mozilla.components.ui.icons.R as iconsR

/**
 * Opt-in bottom dock configuration supplied by the browser that owns the actual action events.
 * A fallback new-tab action must respect the native tab counter's browsing mode and source.
 */
data class BrowserBottomDockSpec(
    @param:StringRes val menuDescription: Int,
    val newTabDescriptions: Set<Int>,
    val createNewTabAction: (TabCounterAction) -> ActionButtonRes?,
)

internal data class BottomDockActions(
    val tabCounter: TabCounterAction,
    val menu: ActionButtonRes,
    val newTab: ActionButtonRes,
    val supplemental: List<Action>,
)

/** Select by stable action identity and retain every other store-provided action in order. */
internal fun resolveBottomDockActions(
    browserStart: List<Action>,
    pageEnd: List<Action>,
    browserEnd: List<Action>,
    navigation: List<Action>,
    spec: BrowserBottomDockSpec,
): BottomDockActions? {
    val actions = browserStart + pageEnd + browserEnd + navigation
    val tabs = actions.indexOfFirst { it is TabCounterAction }
    val menu = actions.indexOfFirst { it is ActionButtonRes && it.contentDescription == spec.menuDescription }
    val plus = actions.indexOfFirst { it is ActionButtonRes && it.contentDescription in spec.newTabDescriptions }
    if (tabs < 0 || menu < 0) return null
    val tabCounter = actions[tabs] as TabCounterAction
    val newTab = if (plus >= 0) actions[plus] as ActionButtonRes else spec.createNewTabAction(tabCounter) ?: return null
    return BottomDockActions(
        tabCounter = tabCounter,
        menu = actions[menu] as ActionButtonRes,
        newTab = newTab,
        supplemental = actions.filterIndexed { index, _ -> index != tabs && index != menu && index != plus },
    )
}

/** Keep native layout in tiny windows, enlarged text, or pages with multiple leading security controls. */
internal fun supportsBottomDock(width: Dp, height: Dp, fontScale: Float, leadingPageActions: Int): Boolean =
    width >= 320.dp && width < 600.dp && height >= 480.dp && fontScale < 1.5f && leadingPageActions <= 1

/**
 * The outer row heights mirror Fenix's composable_browser_toolbar_height (64dp)
 * and composable_browser_toolbar_height_small + browser_navbar_height_small (56+48dp).
 * Never add a second row to simple mode: Gecko reserves only 64dp for it.
 */
internal fun dockPrimaryHeight(expandedNavigation: Boolean): Dp = if (expandedNavigation) 56.dp else 64.dp

internal fun dockOriginWidth(
    width: Dp,
    leadingPageActions: Int,
    inlineExtraActions: Int,
    hasSearchSelector: Boolean = false,
    showSearchGlyph: Boolean = false,
): Dp {
    val gap = if (width < 360.dp) 4.dp else 8.dp
    val originPadding = if (leadingPageActions == 0) 12.dp else 0.dp
    val selectorExtra = if (hasSearchSelector) 12.dp else 0.dp
    val glyphReservation = if (showSearchGlyph) 28.dp else 0.dp
    return width - 16.dp - 96.dp - gap * 2 - ((leadingPageActions + inlineExtraActions + 1) * 48).dp -
        originPadding - selectorExtra - glyphReservation
}

private fun Action.hasFixedDockWidth(): Boolean = this is ActionButtonRes || this is ActionButton

internal fun fitsDockActions(
    width: Dp,
    leading: List<Action>,
    supplemental: List<Action>,
    expandedNavigation: Boolean,
    showSearchGlyph: Boolean = false,
): Boolean {
    // SearchSelector's native fixed total width is 60dp (52dp plus horizontal 4dp twice).
    if (leading.any { !it.hasFixedDockWidth() && it !is SearchSelectorAction }) return false
    if (!expandedNavigation && (supplemental.size > 1 || supplemental.any { !it.hasFixedDockWidth() })) {
        return false
    }
    return dockOriginWidth(
        width, leading.size, if (expandedNavigation) 0 else supplemental.size,
        hasSearchSelector = leading.any { it is SearchSelectorAction },
        showSearchGlyph = showSearchGlyph,
    ) >= 96.dp
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DockAwareDisplayToolbar(
    displayState: DisplayState,
    spec: BrowserBottomDockSpec,
    onInteraction: (BrowserToolbarEvent) -> Unit,
    backgroundColor: Color,
    outlineColor: Color,
    showDivider: Boolean,
    fallback: @Composable () -> Unit,
    navigationFallback: (@Composable () -> Unit)?,
    expandedNavigation: Boolean = false,
) {
    val slots = remember(
        displayState.browserActionsStart,
        displayState.pageActionsEnd,
        displayState.browserActionsEnd,
        displayState.navigationActions,
        spec,
    ) {
        resolveBottomDockActions(
            displayState.browserActionsStart,
            displayState.pageActionsEnd,
            displayState.browserActionsEnd,
            displayState.navigationActions,
            spec,
        )
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val useDock = supportsBottomDock(
            width = maxWidth,
            height = LocalConfiguration.current.screenHeightDp.dp,
            fontScale = LocalDensity.current.fontScale,
            leadingPageActions = displayState.pageActionsStart.size,
        )
        val keyboardVisible = WindowInsets.isImeVisible
        val showSearchGlyph = displayState.pageActionsStart.isEmpty() && displayState.pageOrigin.url.isNullOrBlank()
        if (useDock && !keyboardVisible && slots != null &&
            fitsDockActions(maxWidth, displayState.pageActionsStart, slots.supplemental, expandedNavigation, showSearchGlyph)
        ) {
            BottomDock(
                displayState, slots, onInteraction, backgroundColor, outlineColor, showDivider,
                compact = maxWidth < 360.dp,
                expandedNavigation = expandedNavigation,
                showSearchGlyph = showSearchGlyph,
            )
        } else {
            Column {
                fallback()
                navigationFallback?.invoke()
            }
        }
    }
}

@Composable
private fun DockWell(action: Action, tag: String, onInteraction: (BrowserToolbarEvent) -> Unit) {
    Surface(
        modifier = Modifier.size(48.dp).testTag(tag),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = CircleShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box(contentAlignment = Alignment.Center) {
            ActionContainer(listOf(action), onInteraction)
        }
    }
}

@Composable
private fun BottomDock(
    state: DisplayState,
    slots: BottomDockActions,
    onInteraction: (BrowserToolbarEvent) -> Unit,
    backgroundColor: Color,
    outlineColor: Color,
    showDivider: Boolean,
    compact: Boolean,
    expandedNavigation: Boolean,
    showSearchGlyph: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    Surface(color = backgroundColor, modifier = Modifier.testTag("ARFOX_DOCK_SURFACE")) {
        Box(
            Modifier.fillMaxWidth().semantics {
                testTagsAsResourceId = true
                if (expandedNavigation) testTag = NAVIGATION_BAR
            }
        ) {
            Column {
                if (expandedNavigation) {
                    // Expanded navigation, user shortcuts, reader/video actions remain available.
                    // No new state/store or imitation of the native page actions.
                    Row(
                        modifier = Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 8.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ActionContainer(
                            actions = slots.supplemental,
                            onInteraction = onInteraction,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().height(dockPrimaryHeight(expandedNavigation)).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp),
                ) {
                    DockWell(slots.tabCounter, "ARFOX_DOCK_TABS_WELL", onInteraction)
                    Surface(
                        modifier = Modifier.weight(1f).height(48.dp),
                        color = colors.surfaceContainerHigh,
                        contentColor = colors.onSurface,
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, colors.outlineVariant),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (state.pageActionsStart.isNotEmpty()) {
                                ActionContainer(state.pageActionsStart, onInteraction)
                            }
                            val origin = state.pageOrigin
                            Origin(
                                hint = origin.hint,
                                modifier = Modifier.height(48.dp).weight(1f).testTag(ADDRESSBAR_URL_BOX)
                                    .padding(start = if (state.pageActionsStart.isEmpty()) 12.dp else 0.dp),
                                url = origin.url,
                                title = origin.title,
                                textGravity = origin.textGravity,
                                contextualMenuOptions = origin.contextualMenuOptions,
                                onClick = origin.onClick,
                                onLongClick = origin.onLongClick,
                                onInteraction = onInteraction,
                                centerContent = true,
                                showSearchGlyph = showSearchGlyph,
                            )
                            if (!expandedNavigation && slots.supplemental.isNotEmpty()) {
                                ActionContainer(slots.supplemental, onInteraction)
                            }
                            // Change only the glyph; preserve highlight, click/long-click, and tag.
                            ActionContainer(
                                listOf(slots.menu.copy(drawableResId = iconsR.drawable.mozac_ic_ellipsis_horizontal_24)),
                                onInteraction,
                            )
                        }
                    }
                    DockWell(slots.newTab, "ARFOX_DOCK_PLUS_WELL", onInteraction)
                }
            }

            if (showDivider) {
                HorizontalDivider(
                    modifier = Modifier.align(Alignment.TopCenter).testTag(ADDRESSBAR_HORIZONTAL_DIVIDER),
                    color = outlineColor,
                )
            }
            state.progressBarConfig?.let { progress ->
                val accent = MaterialTheme.colorScheme.primary
                AnimatedProgressBar(
                    progress = progress.progress,
                    color = progress.color ?: listOf(accent.copy(alpha = 0.55f), accent),
                    trackColor = Color.Transparent,
                    strokeWidth = 2.dp,
                    glowRadius = null,
                    strokeCap = StrokeCap.Round,
                    progressAnimSpec = ArfoxMotion.progressIntSpring,
                    modifier = Modifier.align(Alignment.TopCenter).height(2.dp)
                        .semantics { testTag = ADDRESSBAR_PROGRESSBAR },
                )
            }
        }
    }
}
