/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package mozilla.components.compose.browser.toolbar

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import mozilla.components.compose.browser.toolbar.concept.Action
import mozilla.components.compose.browser.toolbar.concept.Action.ActionButtonRes
import mozilla.components.compose.browser.toolbar.concept.Action.SearchSelectorAction
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarInteraction.BrowserToolbarEvent
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarInteraction.BrowserToolbarMenu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArfoxBrowsingTrayGeometryTest {
    private object Click : BrowserToolbarEvent
    private val site = listOf(ActionButtonRes(drawableResId = 1, contentDescription = 2, onClick = Click))
    private val reader = listOf(ActionButtonRes(drawableResId = 3, contentDescription = 4, onClick = Click))
    private val selector = SearchSelectorAction(
        icon = SearchSelectorAction.Icon.DrawableResIcon(1),
        contentDescription = SearchSelectorAction.ContentDescription.StringContentDescription("Search engine"),
        menu = BrowserToolbarMenu { emptyList() },
        onClick = Click,
    )

    private fun layout(width: Int, leading: List<Action> = site, extras: List<Action> = reader, expanded: Boolean = false) =
        selectBrowsingTrayGeometry(width.dp, 800.dp, 1f, false, leading, extras, expanded)

    @Test fun `never request page-adaptive alpha for Home or transient empty origins`() {
        listOf(null, "", "  ", "about:home", "ABOUT:newtab?x#y", "about:blank#initial").forEach {
            assertFalse(isActiveBrowsingPage(it))
        }
        listOf("https://example.org/", "about:reader?url=test", "about:homebrew", "file:///article.html").forEach {
            assertTrue(isActiveBrowsingPage(it))
        }
    }

    @Test fun `primary tray never squeezes origin or reduces native 48dp actions`() {
        assertEquals(BrowsingTrayGeometry(16.dp, 4.dp, 4.dp), layout(390))
        assertEquals(BrowsingTrayGeometry(8.dp, 2.dp, 2.dp), layout(360))
        assertEquals(96.dp, browsingOriginWidth(360.dp, requireNotNull(layout(360)), site, reader))
        assertNull(layout(359))
        val compact = requireNotNull(layout(320, site, emptyList()))
        assertEquals(104.dp, browsingOriginWidth(320.dp, compact, site, emptyList()))
    }

    @Test fun `reserve native selector width and keep expanded actions on separate row`() {
        assertNull(layout(360, listOf(selector), reader))
        assertTrue(layout(390, listOf(selector), reader) != null)
        assertNull(layout(390, site, reader + reader))
        assertTrue(layout(390, site, reader + reader, expanded = true) != null)
        // An unknown variable-width inline action is never silently dropped.
        assertNull(layout(500, site, listOf(selector)))
        assertTrue(layout(500, site, listOf(selector), expanded = true) != null)
    }

    @Test fun `engine reservation and native fallback boundaries`() {
        assertEquals(64.dp, dockPrimaryHeight(false))
        assertEquals(104.dp, 48.dp + dockPrimaryHeight(true))
        assertNull(layout(319))
        assertNull(layout(600))
        assertNull(selectBrowsingTrayGeometry(390.dp, 479.dp, 1f, false, site, reader, false))
        assertNull(selectBrowsingTrayGeometry(390.dp, 800.dp, 1.5f, false, site, reader, false))
        assertNull(selectBrowsingTrayGeometry(390.dp, 800.dp, 1f, true, site, reader, false))
    }

    @Test fun `fresh Home with selector and voice stays single-row without an orphan row`() {
        for (width in 320..420) {
            val plan = requireNotNull(
                selectFloatingDockPlan(
                    width.dp, 800.dp, 1f, false, listOf(selector), reader, false, BrowsingTrayStyle.Home, false,
                )
            )
            assertFalse(plan.accessoryRow)
            val inline = if (plan.omitSupplemental) emptyList() else reader
            assertTrue(browsingOriginWidth(width.dp, plan.geometry, listOf(selector), inline) >= 64.dp)
            if (width >= 336) {
                assertFalse(plan.omitSupplemental)
            } else {
                assertTrue(plan.omitSupplemental)
            }
        }
        val standardPhone = requireNotNull(selectFloatingDockPlan(360.dp, 800.dp, 1f, false, listOf(selector), reader, false, BrowsingTrayStyle.Home, false))
        assertFalse(standardPhone.accessoryRow)
        assertFalse(standardPhone.omitSupplemental)
    }

    @Test fun `empty browser retains floating reservation without depending on URL text`() {
        val plan = requireNotNull(selectFloatingDockPlan(360.dp, 800.dp, 1f, false, emptyList(), reader, false, BrowsingTrayStyle.Adaptive, true))
        assertFalse(plan.accessoryRow)
        assertTrue(browsingOriginWidth(360.dp, plan.geometry, emptyList(), reader, true) >= 96.dp)
        val compact = requireNotNull(selectFloatingDockPlan(
            320.dp, 800.dp, 1f, false, listOf(selector), emptyList(), false, BrowsingTrayStyle.Adaptive, false, emptyOrigin = true,
        ))
        assertFalse(compact.accessoryRow)
        assertEquals(96.dp, browsingOriginWidth(320.dp, compact.geometry, listOf(selector), emptyList()))
        val withSiteAndShortcut = requireNotNull(selectFloatingDockPlan(
            360.dp, 800.dp, 1f, false, site, reader, false, BrowsingTrayStyle.Solid, false, emptyOrigin = true,
        ))
        assertFalse(withSiteAndShortcut.accessoryRow)
        assertNull(selectFloatingDockPlan(340.dp, 800.dp, 1f, false, listOf(selector), reader, false, BrowsingTrayStyle.Adaptive, false, emptyOrigin = true))
    }

    @Test fun `Home accessibility and keyboard fallbacks are intentional rather than URL-dependent`() {
        assertNull(selectFloatingDockPlan(360.dp, 800.dp, 1f, true, listOf(selector), reader, false, BrowsingTrayStyle.Home, false))
        assertNull(selectFloatingDockPlan(360.dp, 400.dp, 1f, false, listOf(selector), reader, false, BrowsingTrayStyle.Home, false))
        assertNull(selectFloatingDockPlan(360.dp, 800.dp, 1.5f, false, listOf(selector), reader, false, BrowsingTrayStyle.Home, false))
        val expanded = requireNotNull(selectFloatingDockPlan(320.dp, 800.dp, 1f, false, listOf(selector), reader, true, BrowsingTrayStyle.Home, false))
        assertTrue(expanded.accessoryRow)
    }

    @Test fun `transparent wallpaper cannot make the dock paint transparent`() {
        val light = Color(0xFFF2F2F2)
        val privateSurface = Color(0xFF312A42)
        assertEquals(light, dockPaintBase(Color.Transparent, light))
        assertEquals(privateSurface, dockPaintBase(privateSurface, light))
        assertEquals(1f, dockPaintBase(Color.Transparent, light.copy(alpha = 0.5f)).alpha, 0f)
    }
}
