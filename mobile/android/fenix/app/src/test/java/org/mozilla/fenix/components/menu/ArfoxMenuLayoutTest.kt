/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.components.menu

import kotlinx.coroutines.flow.MutableStateFlow
import mozilla.components.compose.base.text.Text
import mozilla.components.compose.menu.data.ExpandableMenuItem
import mozilla.components.compose.menu.data.MenuItem
import mozilla.components.compose.menu.data.MenuItemTitle
import mozilla.components.compose.menu.data.StandardMenuItem
import mozilla.components.compose.menu.store.MenuEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mozilla.fenix.components.appstate.SupportedMenuNotifications
import org.mozilla.fenix.components.menu.configuration.BrowserMenuConfiguration
import org.mozilla.fenix.components.menu.configuration.FenixMenuItem
import org.mozilla.fenix.components.menu.configuration.HomeMenuConfiguration
import org.mozilla.fenix.components.menu.configuration.MenuPresentationMode
import org.mozilla.fenix.components.menu.configuration.MenuSectionConfiguration
import org.mozilla.fenix.components.menu.store.MenuAction

class ArfoxMenuLayoutTest {
    private fun section(id: String, vararg items: FenixMenuItem) =
        MenuSectionConfiguration(id, MenuPresentationMode.Row, items.toList())

    @Test
    fun browserHeaderAndActionsFollowApprovedOrder() {
        val original = listOf(
            section("promo", FenixMenuItem.DefaultBrowserBanner),
            section("controls", FenixMenuItem.Back, FenixMenuItem.Forward, FenixMenuItem.Refresh),
            section("tools", FenixMenuItem.FindInPage, FenixMenuItem.Share, FenixMenuItem.Bookmark),
            section("account", FenixMenuItem.Settings),
        )
        val result = arfoxMenuLayout(original, browser = true)
        assertEquals(listOf(ARFOX_MENU_NAV, ARFOX_MENU_ACTIONS), result.take(2).map { it.id })
        assertEquals(listOf(FenixMenuItem.Back, FenixMenuItem.Forward, FenixMenuItem.Bookmark, FenixMenuItem.Refresh), result.first().items)
        assertTrue(result.first().isSticky)
        assertFalse(result.first().showTitles)
        assertEquals(
            listOf(FenixMenuItem.ArfoxReaderView, FenixMenuItem.FindInPage, FenixMenuItem.Share, FenixMenuItem.ArfoxCopyLink),
            result[1].items,
        )
        assertEquals(MenuPresentationMode.Grid, result[1].presentationMode)
        val settingsSection = result.single { it.items.contains(FenixMenuItem.Settings) }
        assertEquals(MenuPresentationMode.Row, settingsSection.presentationMode)
        assertFalse(settingsSection.isSticky)
        assertEquals("promo", result.last().id)
    }

    @Test
    fun extensionAndOtherNativeActionsArePreservedWithoutDuplicates() {
        val result = arfoxMenuLayout(
            listOf(
                section(
                    "tools",
                    FenixMenuItem.FindInPage,
                    FenixMenuItem.More(listOf(FenixMenuItem.Extensions, FenixMenuItem.Print, FenixMenuItem.Settings, FenixMenuItem.OpenInApp)),
                ),
                section("library", FenixMenuItem.Bookmarks, FenixMenuItem.Downloads),
                section("accounts", FenixMenuItem.MozillaAccount, FenixMenuItem.Settings),
            ),
            browser = true,
        )
        assertEquals(listOf(FenixMenuItem.Extensions), result.single { it.id == ARFOX_MENU_EXTENSIONS }.items)
        assertEquals(listOf(FenixMenuItem.More(listOf(FenixMenuItem.Print, FenixMenuItem.OpenInApp))), result.single { it.id == "tools" }.items)
        assertEquals(listOf(FenixMenuItem.Bookmarks, FenixMenuItem.Downloads, FenixMenuItem.Settings), result.single { it.id == "library" }.items)
        assertEquals(MenuPresentationMode.Row, result.single { it.id == "library" }.presentationMode)
        assertEquals(listOf(FenixMenuItem.MozillaAccount), result.single { it.id == "accounts" }.items)
        assertEquals(1, result.sumOf { it.items.count { item -> item == FenixMenuItem.Settings } })
        assertEquals(1, result.sumOf { it.items.count { item -> item == FenixMenuItem.FindInPage } })
        assertEquals(1, result.sumOf { it.items.count { item -> item == FenixMenuItem.Share } })
        assertEquals(1, result.sumOf { it.items.count { item -> item == FenixMenuItem.Extensions } })
    }

    @Test
    fun homeKeepsFourPrimaryTilesAndBottomLibraryListWithSettings() {
        val result = arfoxMenuLayout(
            listOf(
                section("ext", FenixMenuItem.Extensions),
                MenuSectionConfiguration("library", MenuPresentationMode.Grid, listOf(FenixMenuItem.History)),
                section("accounts", FenixMenuItem.MozillaAccount, FenixMenuItem.CustomizeHomepage),
            ),
            browser = false,
        )
        assertEquals(ARFOX_MENU_ACTIONS, result.first().id)
        assertFalse(result.any { it.id == ARFOX_MENU_NAV })
        assertEquals(
            listOf(FenixMenuItem.ArfoxReaderView, FenixMenuItem.FindInPage, FenixMenuItem.Share, FenixMenuItem.ArfoxCopyLink),
            result[0].items,
        )
        assertEquals(listOf(FenixMenuItem.MozillaAccount, FenixMenuItem.CustomizeHomepage), result.single { it.id == "accounts" }.items)
        val library = result.single { it.id == "library" }
        assertEquals(MenuPresentationMode.Row, library.presentationMode)
        assertEquals(listOf(FenixMenuItem.History, FenixMenuItem.Settings), library.items)
        assertEquals(library, result.last())
        assertEquals(1, result.sumOf { it.items.count { item -> item == FenixMenuItem.Extensions } })
        assertEquals(1, result.sumOf { it.items.count { item -> item == FenixMenuItem.Settings } })
    }

    @Test
    fun globalSettingsStaysReachableAtBottomEvenWithoutLibrarySection() {
        val original = listOf(
            section("account", FenixMenuItem.MozillaAccount, FenixMenuItem.Settings),
            section("tools", FenixMenuItem.Print),
        )
        listOf(true, false).forEach { browser ->
            val result = arfoxMenuLayout(original, browser)
            assertEquals(ARFOX_MENU_SETTINGS, result.last().id)
            assertEquals(listOf(FenixMenuItem.Settings), result.last().items)
            assertEquals(MenuPresentationMode.Row, result.last().presentationMode)
            assertEquals(listOf("account", "tools"), result.filter { it.id in original.map { section -> section.id } }.map { it.id })
            assertEquals(listOf(FenixMenuItem.MozillaAccount), result.single { it.id == "account" }.items)
        }
    }

    @Test
    fun customizationPreviewShowsTheSameFixedBrowserLayoutWithoutChangingOtherChoices() {
        val original = listOf(
            MenuSectionConfiguration("library", MenuPresentationMode.Grid, listOf(FenixMenuItem.History)),
            section("account", FenixMenuItem.MozillaAccount),
            section("tools", FenixMenuItem.Print, FenixMenuItem.More(listOf(FenixMenuItem.Extensions, FenixMenuItem.OpenInApp))),
        )
        val preview = arfoxMenuLayoutForAccessPoint(original, MenuAccessPoint.Preview)
        assertEquals(arfoxMenuLayoutForAccessPoint(original, MenuAccessPoint.Browser), preview)
        assertEquals(
            listOf(ARFOX_MENU_NAV, ARFOX_MENU_ACTIONS, "account", "tools", ARFOX_MENU_EXTENSIONS, "library"),
            preview.map { it.id },
        )
        assertEquals(
            listOf(FenixMenuItem.ArfoxReaderView, FenixMenuItem.FindInPage, FenixMenuItem.Share, FenixMenuItem.ArfoxCopyLink),
            preview[1].items,
        )
        assertEquals(
            listOf(FenixMenuItem.Print, FenixMenuItem.More(listOf(FenixMenuItem.OpenInApp))),
            preview[3].items,
        )
        assertEquals(listOf(FenixMenuItem.Extensions), preview[4].items)
        assertEquals(MenuPresentationMode.Row, preview[5].presentationMode)
        assertEquals(listOf(FenixMenuItem.History, FenixMenuItem.Settings), preview[5].items)
        assertEquals(listOf("library", "account", "tools"), original.map { it.id })
        assertEquals(
            listOf(FenixMenuItem.Print, FenixMenuItem.More(listOf(FenixMenuItem.Extensions, FenixMenuItem.OpenInApp))),
            original.last().items,
        )
        assertFalse(arfoxMenuLayoutForAccessPoint(original, MenuAccessPoint.Home).any { it.id == ARFOX_MENU_NAV })
        assertTrue(arfoxMenuLayoutForAccessPoint(original, MenuAccessPoint.External) === original)
    }

    @Test
    fun ipProtectionAppearsOnceAndRetainsTheUserChosenVisiblePlacement() {
        val vpn = FenixMenuItem.IPProtection
        val print = FenixMenuItem.Print
        val tools = section("tools", FenixMenuItem.More(listOf(print, vpn)))
        val moved = section("tools", vpn, FenixMenuItem.More(listOf(print, vpn)))
        val dedicated = section(BrowserMenuConfiguration.VPN_GROUP_ID, vpn)
        val original = listOf(tools, dedicated)
        val variants = listOf(
            original to dedicated.id,
            listOf(moved, dedicated) to dedicated.id,
            listOf(tools) to tools.id,
            listOf(moved) to moved.id,
            listOf(dedicated) to dedicated.id,
            listOf(section("tools", FenixMenuItem.More(listOf(print)))) to null,
        )

        fun MenuSectionConfiguration.vpnCount() = items.sumOf { item ->
            when (item) {
                vpn -> 1
                is FenixMenuItem.More -> item.subMenuItems.count { it == vpn }
                else -> 0
            }
        }

        for ((configuration, expectedSection) in variants) {
            listOf(true, false).forEach { browser ->
                val result = arfoxMenuLayout(configuration, browser)
                assertEquals(if (expectedSection == null) 0 else 1, result.sumOf { it.vpnCount() })
                assertEquals(expectedSection, result.singleOrNull { it.vpnCount() > 0 }?.id)
                if (configuration.any { it.id == tools.id }) {
                    val section = result.single { it.id == tools.id }
                    val more = section.items.filterIsInstance<FenixMenuItem.More>().single()
                    assertTrue(print in more.subMenuItems)
                    if (dedicated in configuration || configuration.contains(moved)) {
                        assertFalse(vpn in more.subMenuItems)
                    }
                }
            }
        }

        // Preserve the library/configuration rather than rewriting the saved menu to resolve duplication.
        assertEquals(listOf(FenixMenuItem.More(listOf(print, vpn))), tools.items)
        assertEquals(listOf(vpn), dedicated.items)
    }

    @Test
    fun ipProtectionDedupKeepsNativeProviderEligibilityAndOtherMoreItems() {
        val vpn = FenixMenuItem.IPProtection
        val print = FenixMenuItem.Print
        val vpnItem = StandardMenuItem(title = MenuItemTitle(Text.String("VPN fixture")))
        val printItem = StandardMenuItem(title = MenuItemTitle(Text.String("Print fixture")))
        val moreItem = ExpandableMenuItem(
            title = MenuItemTitle(Text.String("More fixture")),
            onClickEvent = MenuAction.OnMoreMenuClicked,
            subMenuItems = emptyList(),
        )
        val tools = section("tools", FenixMenuItem.More(listOf(print, vpn)))
        val dedicated = section(BrowserMenuConfiguration.VPN_GROUP_ID, vpn)
        val configurations = listOf(listOf(tools, dedicated), listOf(tools), listOf(dedicated))

        fun shown(configuration: List<MenuSectionConfiguration>, eligible: Boolean): List<MenuItem> {
            val registry = MenuItemsRegistry(configuration) { item ->
                val offered = when (item) {
                    vpn -> if (eligible) listOf(vpnItem) else emptyList()
                    print -> listOf(printItem)
                    is FenixMenuItem.More -> listOf(moreItem)
                    else -> emptyList()
                }
                object : ExpandableMenuItemProvider {
                    override val itemsFlow = MutableStateFlow<List<MenuItem>>(offered)
                    override fun handles(event: MenuEvent) = false
                    override fun onEvent(event: MenuEvent, menu: MenuHost) = Unit
                }
            }
            return MenuBuilder(registry).currentMenuStructure.flatMap { it.items }.flatMap { item ->
                if (item is ExpandableMenuItem) item.subMenuItems else listOf(item)
            }
        }

        // Reproduce the actual native menu assembler showing two eligible rows before ARFOX dedup.
        assertEquals(2, shown(listOf(tools, dedicated), eligible = true).count { it == vpnItem })
        for (configuration in configurations) {
            val actual = arfoxMenuLayout(configuration, browser = true)
            assertEquals(1, shown(actual, eligible = true).count { it == vpnItem })
            assertEquals(0, shown(actual, eligible = false).count { it == vpnItem })
            val expectedPrintCount = if (tools in configuration) 1 else 0
            assertEquals(expectedPrintCount, shown(actual, eligible = true).count { it == printItem })
            assertEquals(expectedPrintCount, shown(actual, eligible = false).count { it == printItem })
        }
    }

    @Test
    fun pendingExtensionUpdateHighlightsThePinnedExtensionsRowEvenWhenCustomizedAway() {
        val toolsId = BrowserMenuConfiguration.TOOLS_GROUP_ID
        val hiddenTools = CustomizedMenuInfo(
            visibleSectionIds = listOf(BrowserMenuConfiguration.LIBRARY_GROUP_ID),
            hiddenSectionIds = listOf(toolsId),
        )
        val hiddenExtension = mapOf(
            toolsId to CustomizedSectionInfo(
                sectionId = toolsId,
                items = listOf(CustomizedItemInfo(FenixMenuItem.FindInPage.id)),
                hiddenItems = listOf(CustomizedItemInfo(FenixMenuItem.Extensions.id)),
            ),
        )
        val pending = listOf(SupportedMenuNotifications.ExtensionUpdate)
        val customizations = listOf(hiddenTools to emptyMap(), null to hiddenExtension, hiddenTools to hiddenExtension)
        for ((menuInfo, sectionsInfo) in customizations) {
            assertFalse(BrowserMenuConfiguration.hasNotificationToShow(pending, menuInfo, sectionsInfo))
            assertFalse(HomeMenuConfiguration.hasNotificationToShow(pending, menuInfo, sectionsInfo))
            val browser = BrowserMenuConfiguration.sections(false, false, menuInfo, sectionsInfo)
            val home = HomeMenuConfiguration.sections(menuInfo, sectionsInfo)
            listOf(browser to true, home to false).forEach { (original, isBrowser) ->
                val actual = arfoxMenuLayout(original, isBrowser)
                assertEquals(
                    listOf(FenixMenuItem.Extensions),
                    actual.single { it.id == ARFOX_MENU_EXTENSIONS }.items,
                )
                assertTrue(arfoxMenuHasNotificationToShow(pending, menuInfo, sectionsInfo, browser = isBrowser))
                assertFalse(arfoxMenuHasNotificationToShow(emptyList(), menuInfo, sectionsInfo, browser = isBrowser))
            }
        }
    }

    @Test
    fun otherNotificationHighlightsStillFollowTheNativeCustomizationRules() {
        val toolsId = BrowserMenuConfiguration.TOOLS_GROUP_ID
        val libraryId = BrowserMenuConfiguration.LIBRARY_GROUP_ID
        val hiddenTools = CustomizedMenuInfo(listOf(libraryId), listOf(toolsId))
        val hiddenLibrary = CustomizedMenuInfo(listOf(toolsId), listOf(libraryId))
        val hiddenExtension = mapOf(
            toolsId to CustomizedSectionInfo(
                sectionId = toolsId,
                items = listOf(CustomizedItemInfo(FenixMenuItem.FindInPage.id)),
                hiddenItems = listOf(CustomizedItemInfo(FenixMenuItem.Extensions.id)),
            ),
        )
        val notifications = listOf(
            SupportedMenuNotifications.Downloads,
            SupportedMenuNotifications.OpenInApp,
            SupportedMenuNotifications.NotDefaultBrowser,
            SupportedMenuNotifications.Summarize,
            SupportedMenuNotifications.TabGroups,
        )
        for (menuInfo in listOf(null, hiddenTools, hiddenLibrary)) {
            for (sectionsInfo in listOf(emptyMap(), hiddenExtension)) {
                for (pending in notifications.map(::listOf) + listOf(notifications, emptyList())) {
                    assertEquals(
                        BrowserMenuConfiguration.hasNotificationToShow(pending, menuInfo, sectionsInfo),
                        arfoxMenuHasNotificationToShow(pending, menuInfo, sectionsInfo, browser = true),
                    )
                    assertEquals(
                        HomeMenuConfiguration.hasNotificationToShow(pending, menuInfo, sectionsInfo),
                        arfoxMenuHasNotificationToShow(pending, menuInfo, sectionsInfo, browser = false),
                    )
                }
                listOf(true, false).forEach { browser ->
                    assertTrue(
                        arfoxMenuHasNotificationToShow(
                            notifications + SupportedMenuNotifications.ExtensionUpdate,
                            menuInfo,
                            sectionsInfo,
                            browser,
                        )
                    )
                }
            }
        }
    }

    @Test
    fun pageAndReaderEligibilityAreConservative() {
        val web = "https://example.invalid/article"
        assertEquals(web, arfoxPageUrl(web))
        assertNull(arfoxPageUrl(null))
        assertNull(arfoxPageUrl("about:home"))
        assertNull(arfoxPageUrl("javascript:alert(1)"))
        assertNull(arfoxPageUrl("https:bad"))
        assertFalse(arfoxReaderEnabled(web, readable = false, active = false))
        assertTrue(arfoxReaderEnabled(web, readable = true, active = false))
        assertFalse(arfoxReaderEnabled("about:home", readable = true, active = false))
        assertTrue(arfoxReaderEnabled(null, readable = false, active = true))
        assertFalse(arfoxPageActionAvailable("about:blank"))
        assertFalse(arfoxPageActionAvailable(null))
        assertTrue(arfoxPageActionAvailable(web))
    }
}
