/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.components.menu

import java.net.URI
import org.mozilla.fenix.components.appstate.SupportedMenuNotifications
import org.mozilla.fenix.components.menu.configuration.BrowserMenuConfiguration
import org.mozilla.fenix.components.menu.configuration.FenixMenuItem
import org.mozilla.fenix.components.menu.configuration.HomeMenuConfiguration
import org.mozilla.fenix.components.menu.configuration.MenuPresentationMode
import org.mozilla.fenix.components.menu.configuration.MenuSectionConfiguration

internal const val ARFOX_MENU_NAV = "arfox_header_navigation"
internal const val ARFOX_MENU_ACTIONS = "arfox_primary_page_actions"
internal const val ARFOX_MENU_SETTINGS = "arfox_browser_settings"
internal const val ARFOX_MENU_EXTENSIONS = "arfox_extensions"

/**
 * Main ARFOX menu geometry, composed from the same native providers. The source
 * customization remains intact; only its presentation at the actual access point is reorganized
 * to match Ardia: sticky nav capsule, 4 primary tiles, segmented action rows, then library + Settings.
 */
internal fun arfoxMenuLayout(
    original: List<MenuSectionConfiguration>,
    browser: Boolean,
): List<MenuSectionConfiguration> {
    val tiles = listOf(
        FenixMenuItem.ArfoxReaderView,
        FenixMenuItem.FindInPage,
        FenixMenuItem.Share,
        FenixMenuItem.ArfoxCopyLink,
    )
    val nav = listOf(FenixMenuItem.Back, FenixMenuItem.Forward, FenixMenuItem.Bookmark, FenixMenuItem.Refresh)
    val relocated = (tiles + FenixMenuItem.Settings + nav + FenixMenuItem.Extensions).toSet()

    // The fork can configure IP protection both in More and in its native standalone section.
    // Prefer the standalone section if shown, then any visible top-level occurrence, otherwise
    // preserve the first chosen nested occurrence. Do not insert a hidden VPN or change its provider.
    val vpnSection = original.firstOrNull {
        it.id == BrowserMenuConfiguration.VPN_GROUP_ID && FenixMenuItem.IPProtection in it.items
    } ?: original.firstOrNull { FenixMenuItem.IPProtection in it.items }
    var vpnRetained = false

    fun retain(
        item: FenixMenuItem,
        section: MenuSectionConfiguration,
        nested: Boolean = false,
    ): FenixMenuItem? = when {
        item in relocated -> null
        item == FenixMenuItem.IPProtection -> {
            if (vpnRetained || (vpnSection != null && (nested || section !== vpnSection))) {
                null
            } else {
                vpnRetained = true
                item
            }
        }
        item is FenixMenuItem.More -> item.copy(
            subMenuItems = item.subMenuItems.mapNotNull { retain(it, section, nested = true) },
        ).takeIf { it.subMenuItems.isNotEmpty() }
        else -> item
    }

    // Keep native feature controls and user ordering in segmented full-width list rows (never a
    // mid-menu 2x2 grid). Library and Settings sit together at the bottom like Ardia's menu sheet.
    val cleaned = original.mapNotNull { section ->
        val items = section.items.mapNotNull { retain(it, section) }
        if (items.isEmpty()) {
            null
        } else {
            section.copy(
                presentationMode = MenuPresentationMode.Row,
                items = items,
                isSticky = false,
                isFirstScrollingSection = false,
            )
        }
    }
    val (promos, nonPromos) = cleaned.partition {
        it.items.all { item -> item == FenixMenuItem.DefaultBrowserBanner || item == FenixMenuItem.CustomizeMenuBanner }
    }
    val (librarySections, middleSections) = nonPromos.partition {
        it.id == BrowserMenuConfiguration.LIBRARY_GROUP_ID
    }
    val extensions = MenuSectionConfiguration(
        id = ARFOX_MENU_EXTENSIONS,
        presentationMode = MenuPresentationMode.Row,
        items = if (browser) {
            listOf(FenixMenuItem.ArfoxFullPageScreenshot, FenixMenuItem.Extensions)
        } else {
            listOf(FenixMenuItem.Extensions)
        },
    )
    val primary = MenuSectionConfiguration(
        id = ARFOX_MENU_ACTIONS,
        presentationMode = MenuPresentationMode.Grid,
        items = tiles,
    )
    // Combine Library destinations and global Settings into one cohesive bottom segmented card group.
    // If the user hid the Library section, Settings still remains pinned as its own row.
    val bottomLibraryAndSettings = if (librarySections.isNotEmpty()) {
        librarySections.mapIndexed { index, section ->
            if (index == librarySections.lastIndex) {
                section.copy(presentationMode = MenuPresentationMode.Row, items = section.items + FenixMenuItem.Settings)
            } else {
                section
            }
        }
    } else {
        listOf(
            MenuSectionConfiguration(
                id = ARFOX_MENU_SETTINGS,
                presentationMode = MenuPresentationMode.Row,
                items = listOf(FenixMenuItem.Settings),
            )
        )
    }
    val top = if (browser) listOf(
        MenuSectionConfiguration(
            id = ARFOX_MENU_NAV,
            presentationMode = MenuPresentationMode.Grid,
            items = nav,
            isSticky = true,
            showTitles = false,
        )
    ) else emptyList()

    return top + primary + middleSections + extensions + bottomLibraryAndSettings + promos
}

/** Preview shows the same pinned browser layout, without targeting any open tab. */
internal fun arfoxMenuLayoutForAccessPoint(
    original: List<MenuSectionConfiguration>,
    accessPoint: MenuAccessPoint,
): List<MenuSectionConfiguration> = when (accessPoint) {
    MenuAccessPoint.Browser,
    MenuAccessPoint.Preview -> arfoxMenuLayout(original, browser = true)
    MenuAccessPoint.Home -> arfoxMenuLayout(original, browser = false)
    MenuAccessPoint.External -> original
}

/**
 * Match the main ARFOX menu's pinned Extensions row, which remains reachable even when the
 * original Tools section or Extensions item is hidden. All other native highlight rules remain
 * tied to the user's saved customization. Only Browser and Home toolbars use this predicate.
 */
internal fun arfoxMenuHasNotificationToShow(
    notifications: Collection<SupportedMenuNotifications>,
    customizationInfo: CustomizedMenuInfo?,
    customizedSectionsInfo: Map<String, CustomizedSectionInfo> = emptyMap(),
    browser: Boolean,
): Boolean =
    SupportedMenuNotifications.ExtensionUpdate in notifications ||
        if (browser) {
            BrowserMenuConfiguration.hasNotificationToShow(notifications, customizationInfo, customizedSectionsInfo)
        } else {
            HomeMenuConfiguration.hasNotificationToShow(notifications, customizationInfo, customizedSectionsInfo)
        }

/** Page controls are visible, but never operable against a home screen or absent tab. */
internal fun arfoxPageUrl(url: String?): String? =
    url?.takeIf { candidate ->
        runCatching {
            val parsed = URI(candidate)
            parsed.rawAuthority != null && (parsed.scheme.equals("http", ignoreCase = true) ||
                parsed.scheme.equals("https", ignoreCase = true))
        }.getOrDefault(false)
    }

internal fun arfoxReaderEnabled(pageUrl: String?, readable: Boolean, active: Boolean): Boolean =
    active || (arfoxPageUrl(pageUrl) != null && readable)

internal fun arfoxPageActionAvailable(url: String?): Boolean =
    !url.isNullOrBlank() && !url.startsWith("about:", ignoreCase = true)
