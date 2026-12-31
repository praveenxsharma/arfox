/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.tabstray.ui.fab

import androidx.annotation.DrawableRes
import androidx.annotation.VisibleForTesting
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import mozilla.components.compose.base.button.IconButton
import mozilla.components.compose.base.button.TextButton
import mozilla.components.compose.base.menu.DropdownMenu
import mozilla.components.compose.base.menu.MenuItem
import mozilla.components.compose.base.modifier.animateRotation
import mozilla.components.compose.base.text.Text
import mozilla.components.compose.base.theme.ArdiaTokens
import mozilla.components.compose.base.theme.ardiaPanelBorderColor
import mozilla.components.compose.base.theme.ardiaPanelColor
import mozilla.components.ui.icons.R as iconsR
import org.mozilla.fenix.R
import org.mozilla.fenix.tabstray.TabsTrayTestTag
import org.mozilla.fenix.tabstray.data.createTab
import org.mozilla.fenix.tabstray.redux.action.TabGroupAction
import org.mozilla.fenix.tabstray.redux.action.TabsTrayAction
import org.mozilla.fenix.tabstray.redux.state.Page
import org.mozilla.fenix.tabstray.redux.state.TabsTrayState
import org.mozilla.fenix.tabstray.redux.store.TabsTrayStore
import org.mozilla.fenix.tabstray.syncedtabs.SyncedTabsListItem
import org.mozilla.fenix.tabstray.ui.banner.TabDeckHeader
import org.mozilla.fenix.theme.FirefoxTheme

/**
 * Floating toolbar: switch local browsing modes, open native tab search, and
 * add a tab (or invoke the native group/sync action on those pages).
 *
 * @param state The current tab tray state.
 * @param modifier Modifier for the toolbar.
 * @param onAction Invoked to pass upwards a [TabsTrayAction].
 * @param onTabPageClick The same native page-selection path as the header tabs.
 * @param onOpenNewNormalTabClicked Invoked for a new normal tab.
 * @param onOpenNewPrivateTabClicked Invoked for a new private tab.
 * @param onSyncedTabsFabClicked Invoked for the synced-tabs refresh action.
 */
@Suppress("LongParameterList")
@Composable
internal fun TabManagerFloatingToolbar(
    state: TabsTrayState,
    modifier: Modifier = Modifier,
    onAction: (TabsTrayAction) -> Unit,
    onTabPageClick: (Page) -> Unit,
    onOpenNewNormalTabClicked: () -> Unit,
    onOpenNewPrivateTabClicked: () -> Unit,
    onSyncedTabsFabClicked: () -> Unit,
) {
    // Unlike ordinary selection/page transitions, private lock is a security boundary.
    // Do not leave a clickable disappearing toolbar alive during the exit animation.
    if (state.selectedPage == Page.PrivateTabs && state.privateBrowsing.isLocked) return

    AnimatedVisibility(
        visible = state.isFloatingToolbarVisible,
        modifier = modifier,
        enter = fadeIn(tween(ArdiaTokens.Motion.DOCK_MS, easing = ArdiaTokens.Motion.easeOutCubic)),
        exit = fadeOut(tween(ArdiaTokens.Motion.HOVER_OUT_MS, easing = ArdiaTokens.Motion.easeInOut)),
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth()
                .padding(horizontal = FirefoxTheme.layout.space.static200),
            shape = CircleShape,
            color = ardiaPanelColor(),
            border = BorderStroke(1.dp, ardiaPanelBorderColor()),
            shadowElevation = 2.dp,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val isPrivate = state.selectedPage == Page.PrivateTabs
                IconButton(
                    onClick = { onTabPageClick(if (isPrivate) Page.NormalTabs else Page.PrivateTabs) },
                    contentDescription = stringResource(
                        if (isPrivate) R.string.pbm_authentication_leave_private_tabs
                        else R.string.content_description_private_browsing,
                    ),
                    // Enforce the clickable layout itself, not only surrounding
                    // minimumInteractiveComponentSize space around the 24dp icon.
                    modifier = Modifier.size(48.dp)
                        .clip(CircleShape)
                        .background(
                            color = if (isPrivate) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                            shape = CircleShape,
                        )
                        .testTag("ARFOX_TRAY_PRIVATE_SWITCH"),
                ) {
                    Icon(
                        painter = painterResource(iconsR.drawable.mozac_ic_private_mode_24),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = if (isPrivate) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                    )
                }

                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    if (state.selectedPage == Page.NormalTabs || state.selectedPage == Page.PrivateTabs) {
                        TabDeckSearchButton(
                            enabled = state.searchIconEnabled,
                            onClick = { onAction(TabsTrayAction.TabSearchClicked) },
                        )
                    }
                }

                FloatingToolbarFAB(
                    state = state,
                    onOpenNewNormalTabClicked = onOpenNewNormalTabClicked,
                    onOpenNewPrivateTabClicked = onOpenNewPrivateTabClicked,
                    onSyncedTabsFabClicked = onSyncedTabsFabClicked,
                    onTabGroupsFabClicked = {
                        onAction(TabGroupAction.NewTabGroupFabClicked)
                    },
                )
            }
        }
    }
}

@Composable
private fun TabDeckSearchButton(enabled: Boolean, onClick: () -> Unit) {
    val description = stringResource(R.string.tab_manager_open_tab_search)
    val contentColor = MaterialTheme.colorScheme.onSurfaceVariant.let {
        if (enabled) it else it.copy(alpha = 0.38f)
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .testTag(TabsTrayTestTag.TAB_SEARCH_ICON)
            .semantics { contentDescription = description },
        shape = CircleShape,
        color = Color.Transparent,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(iconsR.drawable.mozac_ic_search_24), contentDescription = null)
            Text(
                text = stringResource(R.string.tab_search_hint),
                modifier = Modifier.clearAndSetSemantics {},
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The top-right overflow reuses the native tab-manager callbacks and confirmation. */
@Suppress("LongParameterList")
@Composable
internal fun TabDeckOverflow(
    state: TabsTrayState,
    onAction: (TabsTrayAction) -> Unit,
    onTabSettingsClick: () -> Unit,
    onBrowserSettingsClick: () -> Unit,
    onRecentlyClosedClick: () -> Unit,
    onAccountSettingsClick: () -> Unit,
    onDeleteAllTabsClick: () -> Unit,
) {
    if (state.mode !is TabsTrayState.Mode.Normal ||
        (state.selectedPage == Page.PrivateTabs && state.privateBrowsing.isLocked) ||
        (state.selectedPage == Page.TabGroups && !state.config.tabGroupsEnabled)
    ) return

    // A popup/dialog for one mode must never survive a page change and apply to the other.
    var showMenu by remember(state.selectedPage) { mutableStateOf(false) }
    var showCloseAllTabsDialog by remember(state.selectedPage) { mutableStateOf(false) }

    val menuItems =
        generateMenuItems(
            selectedPage = state.selectedPage,
            normalTabCount = state.normalTabsState.items.size,
            privateTabCount = state.privateBrowsing.tabs.size,
            homepageAsNewTabEnabled = state.config.homepageAsNewTabEnabled,
            onAccountSettingsClick = onAccountSettingsClick,
            onTabSettingsClick = onTabSettingsClick,
            onBrowserSettingsClick = onBrowserSettingsClick,
            onRecentlyClosedClick = onRecentlyClosedClick,
            onNewTabGroupClick = { onAction(TabGroupAction.NewTabGroupMenuClicked) },
            onEnterMultiselectModeClick = { onAction(TabsTrayAction.EnterSelectMode) },
            onSelectAllTabsClick = { onAction(TabsTrayAction.SelectAllNormalTabs) },
            onDeleteAllTabsClick = { showCloseAllTabsDialog = true },
        )

    IconButton(
        onClick = {
            onAction(TabsTrayAction.ThreeDotMenuShown)
            showMenu = true
        },
        contentDescription = stringResource(R.string.open_tabs_menu),
        modifier = Modifier.size(48.dp).testTag(TabsTrayTestTag.THREE_DOT_BUTTON),
    ) {
        Icon(
            painter = painterResource(iconsR.drawable.mozac_ic_more_vertical_round_24),
            contentDescription = null,
            modifier = Modifier.size(24.dp).rotate(90f),
        )
        // Critical native dropdown items inherit the active scheme's error color.
        // Dark/private red is too dim on the popup's surfaceBright; scope its existing
        // contrasting error-container foreground to this popup without changing other UI.
        val colors = MaterialTheme.colorScheme
        MaterialTheme(colorScheme = colors.copy(error = tabDeckCriticalTextColor(colors))) {
            DropdownMenu(
                menuItems = menuItems,
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
            )
        }
    }

    if (showCloseAllTabsDialog) {
        CloseAllTabsConfirmationDialog(
            onConfirm = {
                showCloseAllTabsDialog = false
                onDeleteAllTabsClick()
            },
            onDismiss = { showCloseAllTabsDialog = false },
        )
    }
}

/** Readable semantic error foreground for the tab deck's native DropdownMenu surface. */
internal fun tabDeckCriticalTextColor(colors: ColorScheme): Color {
    val foreground = colors.error.luminance()
    val background = colors.surfaceBright.luminance()
    val contrast = (maxOf(foreground, background) + 0.05f) / (minOf(foreground, background) + 0.05f)
    return if (contrast >= 4.5f) colors.error else colors.onErrorContainer
}

@VisibleForTesting
@Composable
internal fun FloatingToolbarFAB(
    state: TabsTrayState,
    onOpenNewNormalTabClicked: () -> Unit,
    onOpenNewPrivateTabClicked: () -> Unit,
    onSyncedTabsFabClicked: () -> Unit,
    onTabGroupsFabClicked: () -> Unit,
) {
    val isSyncDisabled =
        !state.sync.isSignedIn ||
            state.sync.syncedTabs.any {
                it is SyncedTabsListItem.Error && it.errorText == stringResource(id = R.string.synced_tabs_reauth)
            }

    @DrawableRes val icon: Int
    val contentDescription: String
    val onClick: () -> Unit
    var iconModifier: Modifier = Modifier

    when (state.selectedPage) {
        Page.NormalTabs -> {
            icon = iconsR.drawable.mozac_ic_plus_24
            contentDescription = stringResource(id = R.string.add_tab)
            onClick = onOpenNewNormalTabClicked
        }

        Page.PrivateTabs -> {
            icon = iconsR.drawable.mozac_ic_plus_24
            contentDescription = stringResource(id = R.string.add_private_tab)
            onClick = onOpenNewPrivateTabClicked
        }

        Page.TabGroups -> {
            icon = iconsR.drawable.mozac_ic_plus_24
            contentDescription = stringResource(id = R.string.create_tab_group_content_description)
            onClick = onTabGroupsFabClicked
        }

        Page.SyncedTabs -> {
            icon = iconsR.drawable.mozac_ic_sync_24
            contentDescription = stringResource(id = R.string.resync_button_content_description)
            onClick = {
                if (!isSyncDisabled) {
                    onSyncedTabsFabClicked()
                }
            }
            iconModifier = Modifier.animateRotation(animate = state.sync.isSyncing)
        }
    }

    if (state.selectedPage == Page.SyncedTabs && isSyncDisabled) {
        val description = contentDescription
        Surface(
            modifier = Modifier.size(48.dp).testTag(TabsTrayTestTag.FAB).semantics {
                this.contentDescription = description
                role = Role.Button
                disabled()
            },
            shape = CircleShape,
            color = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(id = icon),
                    contentDescription = null,
                    modifier = iconModifier.size(24.dp),
                )
            }
        }
        return
    }

    Surface(
        onClick = onClick,
        modifier = Modifier.size(48.dp).testTag(TabsTrayTestTag.FAB),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = contentDescription,
                modifier = iconModifier.size(24.dp),
            )
        }
    }
}

/**
 * Confirmation dialog shown when the user selects the "Close all tabs" action from the tab manager.
 *
 * @param onConfirm Invoked when the user confirms in closing all open tabs.
 * @param onDismiss Invoked when the dialog is dismissed without confirming.
 */
@Composable
private fun CloseAllTabsConfirmationDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.tab_manager_close_all_tabs_dialog_title),
                style = FirefoxTheme.typography.headline5,
            )
        },
        text = {
            Text(
                text = stringResource(R.string.tab_manager_close_all_tabs_dialog_body),
                style = FirefoxTheme.typography.body2,
            )
        },
        confirmButton = {
            TextButton(
                text = stringResource(R.string.tab_manager_close_all_tabs_dialog_confirm),
                onClick = onConfirm,
            )
        },
        dismissButton = {
            TextButton(
                text = stringResource(R.string.tab_manager_close_all_tabs_dialog_cancel),
                onClick = onDismiss,
            )
        },
    )
}

@Suppress("LongParameterList")
private fun generateMenuItems(
    selectedPage: Page,
    normalTabCount: Int,
    privateTabCount: Int,
    homepageAsNewTabEnabled: Boolean,
    onTabSettingsClick: () -> Unit,
    onBrowserSettingsClick: () -> Unit,
    onRecentlyClosedClick: () -> Unit,
    onNewTabGroupClick: () -> Unit,
    onEnterMultiselectModeClick: () -> Unit,
    onSelectAllTabsClick: () -> Unit,
    onDeleteAllTabsClick: () -> Unit,
    onAccountSettingsClick: () -> Unit,
): List<MenuItem> {
    val enterSelectModeItem =
        MenuItem.IconItem(
            text = Text.Resource(R.string.tabs_tray_select_tabs),
            drawableRes = iconsR.drawable.mozac_ic_checkmark_24,
            testTag = TabsTrayTestTag.SELECT_TABS,
            onClick = onEnterMultiselectModeClick,
        )
    val selectAllTabsItem =
        MenuItem.IconItem(
            text = Text.Resource(R.string.tab_tray_menu_select_all_tabs),
            drawableRes = iconsR.drawable.mozac_ic_select_all_24,
            testTag = TabsTrayTestTag.SELECT_ALL_TABS,
            onClick = onSelectAllTabsClick,
        )
    val recentlyClosedTabsItem =
        MenuItem.IconItem(
            text = Text.Resource(R.string.tab_tray_menu_recently_closed),
            drawableRes = iconsR.drawable.mozac_ic_history_24,
            testTag = TabsTrayTestTag.RECENTLY_CLOSED_TABS,
            onClick = onRecentlyClosedClick,
        )
    val newTabGroupItem =
        MenuItem.IconItem(
            text = Text.Resource(R.string.add_to_new_tab_group_title),
            drawableRes = iconsR.drawable.mozac_ic_tab_group_24,
            testTag = TabsTrayTestTag.NEW_TAB_GROUP,
            onClick = onNewTabGroupClick,
        )
    val tabSettingsItem =
        MenuItem.IconItem(
            text = Text.Resource(R.string.tab_tray_menu_tab_settings),
            drawableRes = iconsR.drawable.mozac_ic_settings_24,
            testTag = TabsTrayTestTag.TAB_SETTINGS,
            onClick = onTabSettingsClick,
        )
    val browserSettingsItem =
        MenuItem.IconItem(
            text = Text.Resource(R.string.arfox_menu_browser_settings),
            drawableRes = iconsR.drawable.mozac_ic_settings_24,
            testTag = "ARFOX_TRAY_BROWSER_SETTINGS",
            onClick = onBrowserSettingsClick,
        )
    val deleteAllTabsItem =
        MenuItem.IconItem(
            text = Text.Resource(R.string.tab_tray_menu_item_close),
            drawableRes = iconsR.drawable.mozac_ic_delete_24,
            testTag = TabsTrayTestTag.CLOSE_ALL_TABS,
            onClick = onDeleteAllTabsClick,
            level = MenuItem.FixedItem.Level.Critical,
        )
    val accountSettingsItem =
        MenuItem.IconItem(
            text = Text.Resource(R.string.tab_tray_menu_account_settings),
            drawableRes = iconsR.drawable.mozac_ic_avatar_circle_24,
            testTag = TabsTrayTestTag.ACCOUNT_SETTINGS,
            onClick = onAccountSettingsClick,
        )
    return when {
        selectedPage == Page.NormalTabs && normalTabCount == 0 ->
            listOfNotNull(
                recentlyClosedTabsItem,
                newTabGroupItem.takeIf { homepageAsNewTabEnabled },
                MenuItem.Divider,
                tabSettingsItem,
                browserSettingsItem,
            )

        selectedPage == Page.PrivateTabs && privateTabCount == 0 ->
            listOf(tabSettingsItem, browserSettingsItem)

        selectedPage == Page.NormalTabs ->
            listOfNotNull(
                enterSelectModeItem,
                selectAllTabsItem,
                newTabGroupItem.takeIf { homepageAsNewTabEnabled },
                recentlyClosedTabsItem,
                deleteAllTabsItem,
                MenuItem.Divider,
                tabSettingsItem,
                browserSettingsItem,
            )

        selectedPage == Page.PrivateTabs ->
            listOf(
                deleteAllTabsItem,
                MenuItem.Divider,
                tabSettingsItem,
                browserSettingsItem,
            )

        selectedPage == Page.SyncedTabs ->
            listOf(
                recentlyClosedTabsItem,
                MenuItem.Divider,
                accountSettingsItem,
                browserSettingsItem,
            )

        else -> listOf(tabSettingsItem, browserSettingsItem)
    }
}

private class TabManagerFloatingToolbarParameterProvider : PreviewParameterProvider<TabsTrayState> {
    val data =
        listOf(
            Pair(
                "Normal tabs page with at least one tab",
                TabsTrayState(
                    selectedPage = Page.NormalTabs,
                    normalTabsState = TabsTrayState.NormalTabsState(items = listOf(createTab(url = "url"))),
                ),
            ),
            Pair(
                "Private tabs page with no tabs",
                TabsTrayState(
                    selectedPage = Page.NormalTabs,
                    normalTabsState = TabsTrayState.NormalTabsState(items = emptyList()),
                ),
            ),
            Pair(
                "Private tabs page with tabs",
                TabsTrayState(
                    selectedPage = Page.PrivateTabs,
                    privateBrowsing = TabsTrayState.PrivateBrowsingState(tabs = listOf(createTab(url = "url"))),
                ),
            ),
            Pair(
                "Private tabs page with no tabs",
                TabsTrayState(
                    selectedPage = Page.PrivateTabs,
                    privateBrowsing = TabsTrayState.PrivateBrowsingState(tabs = emptyList()),
                ),
            ),
            Pair(
                "Synced page while signed in",
                TabsTrayState(
                    selectedPage = Page.SyncedTabs,
                    sync = TabsTrayState.SyncState(isSignedIn = true),
                ),
            ),
            Pair(
                "Synced page while syncing",
                TabsTrayState(
                    selectedPage = Page.SyncedTabs,
                    sync =
                        TabsTrayState.SyncState(
                            isSignedIn = true,
                            isSyncing = true,
                        ),
                ),
            ),
            Pair(
                "Synced page while signed out",
                TabsTrayState(
                    selectedPage = Page.SyncedTabs,
                    sync = TabsTrayState.SyncState(isSignedIn = false),
                ),
            ),
        )

    override val values: Sequence<TabsTrayState>
        get() = data.map { it.second }.asSequence()

    override fun getDisplayName(index: Int): String {
        return data[index].first
    }
}

@PreviewLightDark
@Composable
private fun TabManagerFloatingToolbarPreview(
    @PreviewParameter(TabManagerFloatingToolbarParameterProvider::class) previewState: TabsTrayState
) {
    val store = remember { TabsTrayStore(initialState = previewState) }
    val state by store.stateFlow.collectAsState(initial = store.state)

    FirefoxTheme {
        Surface {
            Column {
                TabDeckHeader(state.selectedPage) {
                    TabDeckOverflow(
                        state = state,
                        onAction = store::dispatch,
                        onTabSettingsClick = {},
                        onBrowserSettingsClick = {},
                        onAccountSettingsClick = {},
                        onDeleteAllTabsClick = {},
                        onRecentlyClosedClick = {},
                    )
                }
                TabManagerFloatingToolbar(
                    state = state,
                    modifier = Modifier.padding(all = 16.dp),
                    onAction = store::dispatch,
                    onTabPageClick = { store.dispatch(TabsTrayAction.PageSelected(it)) },
                    onOpenNewNormalTabClicked = {},
                    onOpenNewPrivateTabClicked = {},
                    onSyncedTabsFabClicked = {},
                )
            }
        }
    }
}
