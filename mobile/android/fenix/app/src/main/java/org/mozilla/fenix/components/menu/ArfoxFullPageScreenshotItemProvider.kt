/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.components.menu

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import mozilla.components.browser.state.ext.getUrl
import mozilla.components.browser.state.state.TabSessionState
import mozilla.components.browser.state.store.BrowserStore
import mozilla.components.compose.base.text.Text
import mozilla.components.compose.menu.data.MenuItem
import mozilla.components.compose.menu.data.MenuItemTitle
import mozilla.components.compose.menu.data.StandardMenuItem
import mozilla.components.compose.menu.store.MenuEvent
import mozilla.components.compose.menu.ui.MenuItemIconRes
import mozilla.components.compose.menu.ui.MenuItemState
import mozilla.components.ui.icons.R as iconsR
import org.mozilla.fenix.R
import org.mozilla.fenix.browser.ArfoxScreenshotTrigger

internal data object ArfoxFullPageScreenshotEvent : MenuEvent

/** Supplies the "Full-page screenshot" row inside the browser `•••` popup menu. */
internal class ArfoxFullPageScreenshotItemProvider(
    private val target: MenuTarget,
    private val browserStore: BrowserStore,
    scope: CoroutineScope,
) : MenuItemProvider {
    private fun currentTab() = target.browserSessionFrom(browserStore.state) as? TabSessionState

    private fun buildItem(tab: TabSessionState?): StandardMenuItem {
        val enabled = arfoxPageActionAvailable(tab?.getUrl())
        return StandardMenuItem(
            title = MenuItemTitle(Text.Resource(R.string.arfox_menu_full_page_screenshot)),
            icon = MenuItemIconRes(iconsR.drawable.mozac_ic_screenshot_24),
            onClickEvent = if (enabled) ArfoxFullPageScreenshotEvent else null,
            state = if (enabled) MenuItemState.DEFAULT else MenuItemState.DISABLED,
        )
    }

    override val itemsFlow: StateFlow<List<MenuItem>> = browserStore.stateFlow
        .map { listOf(buildItem(target.browserSessionFrom(it) as? TabSessionState)) }
        .stateIn(scope, SharingStarted.Eagerly, listOf(buildItem(currentTab())))

    override fun handles(event: MenuEvent): Boolean = event is ArfoxFullPageScreenshotEvent

    override fun onEvent(event: MenuEvent, menu: MenuHost) {
        if (event !is ArfoxFullPageScreenshotEvent) return
        if (!arfoxPageActionAvailable(currentTab()?.getUrl())) return
        menu.dismiss()
        ArfoxScreenshotTrigger.requests.tryEmit(Unit)
    }
}
