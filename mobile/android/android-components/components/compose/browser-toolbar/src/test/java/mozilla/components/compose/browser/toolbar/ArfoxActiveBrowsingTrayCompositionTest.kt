/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package mozilla.components.compose.browser.toolbar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import mozilla.components.compose.base.theme.AcornTheme
import mozilla.components.compose.browser.toolbar.concept.Action.ActionButtonRes
import mozilla.components.compose.browser.toolbar.concept.Action.SearchSelectorAction
import mozilla.components.compose.browser.toolbar.concept.Action.TabCounterAction
import mozilla.components.compose.browser.toolbar.concept.BrowserToolbarTestTags.ADDRESSBAR_URL_BOX
import mozilla.components.compose.browser.toolbar.concept.BrowserToolbarTestTags.ADDRESSBAR_PROGRESSBAR
import mozilla.components.compose.browser.toolbar.concept.BrowserToolbarTestTags.NAVIGATION_BAR
import mozilla.components.compose.browser.toolbar.concept.BrowserToolbarTestTags.SEARCH_SELECTOR
import mozilla.components.compose.browser.toolbar.concept.BrowserToolbarTestTags.TABS_COUNTER
import mozilla.components.compose.browser.toolbar.concept.PageOrigin
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarInteraction.BrowserToolbarEvent
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarInteraction.BrowserToolbarMenu
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarState
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarStore
import mozilla.components.compose.browser.toolbar.store.DisplayState
import mozilla.components.compose.browser.toolbar.store.ProgressBarConfig
import mozilla.components.compose.browser.toolbar.store.ToolbarGravity
import mozilla.components.ui.icons.R as iconsR
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp")
class ArfoxActiveBrowsingTrayCompositionTest {
    @get:Rule val compose = createComposeRule()

    private data object OpenTabs : BrowserToolbarEvent
    private data object LongTabs : BrowserToolbarEvent
    private data object EditOrigin : BrowserToolbarEvent
    private data object OpenMenu : BrowserToolbarEvent
    private data object OpenNew : BrowserToolbarEvent
    private data object SiteInfo : BrowserToolbarEvent
    private data object Reader : BrowserToolbarEvent

    private fun action(description: Int, tag: String, event: BrowserToolbarEvent) = ActionButtonRes(
        drawableResId = iconsR.drawable.mozac_ic_globe_24,
        contentDescription = description,
        testTag = tag,
        onClick = event,
    )

    private val events = mutableListOf<BrowserToolbarEvent>()

    private fun render(width: Dp, expanded: Boolean = false) {
        val state = DisplayState(
            pageOrigin = PageOrigin(title = null, url = "https://example.com", onClick = EditOrigin),
            pageActionsStart = listOf(action(android.R.string.ok, "site-info", SiteInfo)),
            pageActionsEnd = listOf(action(android.R.string.copy, "reader", Reader)),
            navigationActions = listOf(
                TabCounterAction(3, "Tabs", false, OpenTabs, LongTabs),
                action(android.R.string.cancel, "menu", OpenMenu),
                action(android.R.string.paste, "plus", OpenNew),
            ),
            progressBarConfig = ProgressBarConfig(25),
        )
        compose.setContent {
            AcornTheme {
                Box(Modifier.width(width)) {
                    ActiveBrowsingTray(
                        state = state,
                        spec = BrowserBottomDockSpec(android.R.string.cancel, setOf(android.R.string.paste)) { null },
                        style = BrowsingTrayStyle.Solid,
                        expanded = expanded,
                        onInteraction = events::add,
                        fallback = { Box(Modifier.testTag("native-fallback")) },
                    )
                }
            }
        }
    }

    @Test
    fun `compact grouped tray keeps minimums and dispatches native click events`() {
        render(360.dp)
        val root = compose.onNodeWithTag("ARFOX_BROWSING_DOCK", useUnmergedTree = true)
        val tray = compose.onNodeWithTag("ARFOX_BROWSING_TRAY", useUnmergedTree = true)
        val host = compose.onNodeWithTag("ARFOX_BROWSING_HOST", useUnmergedTree = true)
        val origin = compose.onNodeWithTag(ADDRESSBAR_URL_BOX, useUnmergedTree = true)
        assertEquals(64.dp, root.getUnclippedBoundsInRoot().height)
        assertEquals(56.dp, tray.getUnclippedBoundsInRoot().height)
        assertTrue(root.getUnclippedBoundsInRoot().left < tray.getUnclippedBoundsInRoot().left)
        assertTrue(tray.getUnclippedBoundsInRoot().left < host.getUnclippedBoundsInRoot().left)
        origin.assertWidthIsAtLeast(96.dp)
        for (tag in listOf(TABS_COUNTER, "menu", "plus", "site-info", "reader")) {
            compose.onNodeWithTag(tag, useUnmergedTree = true)
                .assertHasClickAction().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        }
        compose.onNodeWithTag(ADDRESSBAR_PROGRESSBAR, useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("native-fallback").assertDoesNotExist()
        compose.onNodeWithTag(TABS_COUNTER).performClick()
        origin.assertHasClickAction().performClick()
        compose.onNodeWithTag("site-info").performClick()
        compose.onNodeWithTag("reader").performClick()
        compose.onNodeWithTag("menu").performClick()
        compose.onNodeWithTag("plus").performClick()
        compose.runOnIdle { assertEquals(listOf(OpenTabs, EditOrigin, SiteInfo, Reader, OpenMenu, OpenNew), events) }
    }

    @Test
    fun `expanded native reservation keeps page tools accessible above group`() {
        render(360.dp, expanded = true)
        val navigation = compose.onNodeWithTag(NAVIGATION_BAR, useUnmergedTree = true)
        assertEquals(104.dp, navigation.getUnclippedBoundsInRoot().height)
        val reader = compose.onNodeWithTag("reader", useUnmergedTree = true)
        val origin = compose.onNodeWithTag(ADDRESSBAR_URL_BOX, useUnmergedTree = true)
        assertTrue(reader.getUnclippedBoundsInRoot().bottom <= origin.getUnclippedBoundsInRoot().top)
        reader.performClick()
        compose.runOnIdle { assertEquals(listOf(Reader), events) }
    }

    @Test
    fun `insufficient room delegates to real toolbar slot without duplicate actions`() {
        render(340.dp)
        compose.onNodeWithTag("native-fallback").assertExists()
        compose.onNodeWithTag("ARFOX_BROWSING_TRAY").assertDoesNotExist()
    }

    private fun emptyOriginState(home: Boolean): DisplayState {
        val searchSelector = SearchSelectorAction(
            icon = SearchSelectorAction.Icon.DrawableResIcon(iconsR.drawable.mozac_ic_globe_24),
            contentDescription = SearchSelectorAction.ContentDescription.StringContentDescription("Search engine"),
            menu = BrowserToolbarMenu { emptyList() },
            onClick = SiteInfo,
        )
        return DisplayState(
            pageOrigin = PageOrigin(title = null, url = null, onClick = EditOrigin),
            pageActionsStart = if (home) listOf(searchSelector) else emptyList(),
            pageActionsEnd = listOf(action(android.R.string.copy, "voice-search", Reader)),
            browserActionsEnd = listOf(
                TabCounterAction(0, "Tabs", false, OpenTabs, LongTabs),
                action(android.R.string.cancel, "menu", OpenMenu),
            ),
        )
    }

    @Test
    fun `real toolbar Home entry renders float before any typing even when optional actions crowd it`() {
        val store = BrowserToolbarStore(BrowserToolbarState(
            displayState = emptyOriginState(home = true),
            gravity = ToolbarGravity.Bottom,
        ))
        compose.setContent {
            AcornTheme {
                MaterialTheme(colorScheme = MaterialTheme.colorScheme.copy(surface = Color.Transparent)) {
                    Box(Modifier.width(360.dp)) {
                        BrowserToolbar(
                            store = store,
                            bottomDock = BrowserBottomDockSpec(android.R.string.cancel, setOf(android.R.string.paste)) {
                                action(android.R.string.paste, "plus", OpenNew)
                            },
                            browsingTray = BrowsingTrayStyle.Home,
                        )
                    }
                }
            }
        }
        val tray = compose.onNodeWithTag("ARFOX_BROWSING_TRAY", useUnmergedTree = true)
        val origin = compose.onNodeWithTag(ADDRESSBAR_URL_BOX, useUnmergedTree = true)
        val tabs = compose.onNodeWithTag(TABS_COUNTER, useUnmergedTree = true)
        val plus = compose.onNodeWithTag("plus", useUnmergedTree = true)
        val voice = compose.onNodeWithTag("voice-search", useUnmergedTree = true)
        val root = compose.onNodeWithTag("ARFOX_BROWSING_DOCK", useUnmergedTree = true)
        assertEquals(64.dp, root.getUnclippedBoundsInRoot().height)
        assertTrue(root.getUnclippedBoundsInRoot().left < tray.getUnclippedBoundsInRoot().left)
        origin.assertWidthIsAtLeast(64.dp).assertHasClickAction()
        compose.onNodeWithTag(SEARCH_SELECTOR, useUnmergedTree = true)
            .assertHasClickAction().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        voice.assertHasClickAction().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        assertTrue(tabs.getUnclippedBoundsInRoot().right <= origin.getUnclippedBoundsInRoot().left)
        assertTrue(origin.getUnclippedBoundsInRoot().right <= voice.getUnclippedBoundsInRoot().left)
        assertTrue(voice.getUnclippedBoundsInRoot().right <= plus.getUnclippedBoundsInRoot().left)
        compose.onNodeWithTag("ARFOX_DOCK_SURFACE").assertDoesNotExist()
    }

    @Test
    fun `real browser entry also groups an empty address into its existing 64dp reservation`() {
        val store = BrowserToolbarStore(BrowserToolbarState(
            displayState = emptyOriginState(home = false),
            gravity = ToolbarGravity.Bottom,
        ))
        compose.setContent {
            AcornTheme {
                Box(Modifier.width(360.dp)) {
                    BrowserToolbar(
                        store = store,
                        bottomDock = BrowserBottomDockSpec(android.R.string.cancel, setOf(android.R.string.paste)) {
                            action(android.R.string.paste, "plus", OpenNew)
                        },
                        browsingTray = BrowsingTrayStyle.Adaptive,
                    )
                }
            }
        }
        assertEquals(64.dp, compose.onNodeWithTag("ARFOX_BROWSING_DOCK", useUnmergedTree = true).getUnclippedBoundsInRoot().height)
        compose.onNodeWithTag(ADDRESSBAR_URL_BOX, useUnmergedTree = true).assertHasClickAction()
        compose.onNodeWithTag("ARFOX_BROWSING_TRAY").assertExists()
        compose.onNodeWithTag("ARFOX_DOCK_SURFACE").assertDoesNotExist()
    }
}
