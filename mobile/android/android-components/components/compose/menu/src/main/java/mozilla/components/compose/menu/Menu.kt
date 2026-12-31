/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package mozilla.components.compose.menu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutBoundsHolder
import androidx.compose.ui.layout.layoutBounds
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import mozilla.components.compose.base.text.Text
import mozilla.components.compose.base.theme.AcornTheme
import mozilla.components.compose.base.theme.ArdiaTokens
import mozilla.components.compose.base.theme.ardiaPanelBorderColor
import mozilla.components.compose.base.theme.ardiaPanelColor
import mozilla.components.compose.menu.data.BannerMenuItem
import mozilla.components.compose.menu.data.MenuAttribution
import mozilla.components.compose.menu.data.MenuItemsGroup
import mozilla.components.compose.menu.store.MenuEvent
import mozilla.components.compose.menu.store.MenuState
import mozilla.components.compose.menu.store.MenuStore
import mozilla.components.compose.menu.ui.ListMenuItemsGroup
import mozilla.components.compose.menu.ui.LocalMenuViewport
import mozilla.components.compose.menu.ui.LocalLayeredMenuChrome
import mozilla.components.compose.menu.ui.LocalFloatingMenuChrome
import mozilla.components.compose.menu.ui.LocalArfoxPrimaryActionLabels
import mozilla.components.compose.menu.ui.LocalArfoxPrimaryActions
import mozilla.components.compose.menu.ui.MenuAttribution
import mozilla.components.compose.menu.ui.MenuGridContainer
import mozilla.components.compose.menu.ui.MenuItemIconRes
import mozilla.components.compose.menu.ui.utils.MenuPreviewParameterProvider
import mozilla.components.lib.state.ext.observeAsComposableState
import mozilla.components.ui.icons.R as iconsR

/**
 * A vertically scrollable container for menu items.
 *
 * @param store The [MenuStore] backing this menu.
 * @param modifier [Modifier] to be applied to the menu container.
 * @param onHeaderDarkBackgroundChanged Optional callback invoked when the sticky header's dark background state
 *   changes.
 * @param layeredChrome Opt in to wider, separated tonal cards for the browser menu.
 * @param floatingChrome Draw native groups above a single glass-inspired host sheet instead of opaque cards.
 * @param stickyContextLabel Optional current-site host displayed as context in the native sticky control group.
 * @param primaryActionsGroupId Optional group receiving compact, filled primary action tiles.
 * @param primaryActionShortLabels Optional concise labels for the primary action tiles (preserving full accessibility labels).
 */
@Suppress("CognitiveComplexMethod")
@Composable
fun Menu(
    store: MenuStore,
    modifier: Modifier = Modifier,
    onHeaderDarkBackgroundChanged: ((Boolean) -> Unit)? = null,
    layeredChrome: Boolean = false,
    floatingChrome: Boolean = false,
    stickyContextLabel: String? = null,
    primaryActionsGroupId: String? = null,
    primaryActionShortLabels: List<String> = emptyList(),
    onChromeDrag: ((Float) -> Unit)? = null,
    onChromeDragStart: (() -> Unit)? = null,
    onChromeDragEnd: ((Float) -> Unit)? = null,
) {
    CompositionLocalProvider(
        LocalLayeredMenuChrome provides layeredChrome,
        LocalFloatingMenuChrome provides floatingChrome,
        LocalArfoxPrimaryActionLabels provides primaryActionShortLabels,
    ) {
        val menuSurfaceColor = when {
            floatingChrome -> Color.Transparent
            layeredChrome -> MaterialTheme.colorScheme.surfaceContainerLow
            else -> ardiaPanelColor()
        }
        Surface(
            modifier = if (layeredChrome) {
                modifier.widthIn(max = 640.dp).fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
            } else {
                // The conventional native menu owns its own group insets.
                modifier
            },
            shape = RoundedCornerShape(if (layeredChrome) 20.dp else ArdiaTokens.Corners.panel),
            color = menuSurfaceColor,
            contentColor = if (floatingChrome) MaterialTheme.colorScheme.onSurface else contentColorFor(menuSurfaceColor),
            border = if (layeredChrome || floatingChrome) null else BorderStroke(1.dp, ardiaPanelBorderColor()),
        ) {
            val onInteraction: (MenuEvent) -> Unit = remember(store) { { store.dispatch(it) } }
            val menuState by store.observeAsComposableState { it }
            val menuGroups = menuState.menuGroups
            val attribution = menuState.attribution

            val headerGroup = menuGroups.firstOrNull()?.takeIf { it.isSticky }
            val footerGroup = menuGroups.lastOrNull()?.takeIf { menuGroups.size > 1 && it.isSticky }
            val scrollableGroups =
                menuGroups.drop(if (headerGroup != null) 1 else 0).dropLast(if (footerGroup != null) 1 else 0)

            val listState = rememberLazyListState()

            val isScrollable = listState.canScrollForward || listState.canScrollBackward
            val isHeaderDark = headerGroup != null && isScrollable

            LaunchedEffect(isHeaderDark) {
                onHeaderDarkBackgroundChanged?.invoke(isHeaderDark)
            }

            val stickyBackgroundColor =
                if (floatingChrome) {
                    Color.Transparent
                } else if (layeredChrome) {
                    MaterialTheme.colorScheme.surfaceContainerLow
                } else if (isScrollable) {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                }

            Column {
                if (attribution?.showAtTop == true) {
                    MenuAttribution(attribution = attribution)
                }

                val chromeDragModifier =
                    if (onChromeDrag != null) {
                        Modifier.draggable(
                            orientation = Orientation.Vertical,
                            state = rememberDraggableState { delta -> onChromeDrag(delta) },
                            onDragStarted = { onChromeDragStart?.invoke() },
                            onDragStopped = { velocity -> onChromeDragEnd?.invoke(velocity) },
                        )
                    } else {
                        Modifier
                    }

                if (headerGroup != null) {
                    MenuHeader(
                        headerGroup = headerGroup,
                        showDivider = listState.canScrollBackward,
                        onInteraction = onInteraction,
                        backgroundColor = stickyBackgroundColor,
                        contextLabel = stickyContextLabel,
                        modifier = chromeDragModifier,
                    )
                }

                MenuContent(
                    listState = listState,
                    scrollableGroups = scrollableGroups,
                    primaryActionsGroupId = primaryActionsGroupId,
                    onInteraction = onInteraction,
                    topPadding =
                        when {
                            headerGroup == null -> AcornTheme.layout.space.static100
                            headerGroup.isTitledGrid() -> AcornTheme.layout.space.static150
                            scrollableGroups.firstOrNull()?.isBanner() == true -> AcornTheme.layout.space.static100
                            else -> 0.dp
                        },
                    bottomPadding =
                        if (footerGroup == null || footerGroup.isTitledGrid()) AcornTheme.layout.space.static100 else 0.dp,
                    modifier = Modifier.weight(1f, fill = false),
                )

                if (footerGroup != null) {
                    MenuFooter(
                        footerGroup = footerGroup,
                        showDivider = listState.canScrollForward,
                        onInteraction = onInteraction,
                        backgroundColor = stickyBackgroundColor,
                        contextLabel = stickyContextLabel,
                        modifier = chromeDragModifier,
                    )
                }

                if (attribution?.showAtTop == false) {
                    MenuAttribution(attribution = attribution)
                }
            }
        }
    }
}

private fun MenuItemsGroup.isBanner() = this is MenuItemsGroup.Row && items.singleOrNull() is BannerMenuItem

private fun MenuItemsGroup.isTitledGrid() = this is MenuItemsGroup.Grid && showTitles

@Composable
private fun MenuContent(
    listState: LazyListState,
    scrollableGroups: List<MenuItemsGroup>,
    primaryActionsGroupId: String?,
    onInteraction: (MenuEvent) -> Unit,
    topPadding: Dp,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val viewport = remember { LayoutBoundsHolder() }
    CompositionLocalProvider(LocalMenuViewport provides viewport) {
        LazyColumn(
            state = listState,
            modifier = modifier.fillMaxWidth().layoutBounds(viewport),
            contentPadding =
                PaddingValues(
                    top = topPadding,
                    bottom = bottomPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(if (LocalLayeredMenuChrome.current) 12.dp else AcornTheme.layout.space.static150),
        ) {
            scrollableGroups.forEach { group ->
                item(key = group.id) {
                    CompositionLocalProvider(
                        LocalArfoxPrimaryActions provides (primaryActionsGroupId != null && group.id == primaryActionsGroupId)
                    ) {
                        MenuGroupContent(
                            group,
                            onInteraction,
                            Modifier.padding(horizontal = AcornTheme.layout.space.static100),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuGroupContent(
    group: MenuItemsGroup,
    onInteraction: (MenuEvent) -> Unit,
    modifier: Modifier = Modifier,
    isSticky: Boolean = false,
    backgroundColor: Color = Color.Transparent,
    contextLabel: String? = null,
) {
    when (group) {
        is MenuItemsGroup.Grid -> {
            MenuGridContainer(
                items = group.items,
                onInteraction = onInteraction,
                modifier = modifier,
                isSticky = isSticky,
                showTitles = group.showTitles,
                backgroundColor = backgroundColor,
                contextLabel = contextLabel,
            )
        }

        is MenuItemsGroup.Row -> {
            ListMenuItemsGroup(group.items, onInteraction, modifier)
        }
    }
}

/**
 * The group staying at the top of the menu while the others scroll.
 *
 * This is kept out of the scrolling list, as a sticky header of it would keep the menu busy forever if one of its items
 * gets focused.
 */
@Composable
private fun MenuHeader(
    headerGroup: MenuItemsGroup,
    showDivider: Boolean,
    onInteraction: (MenuEvent) -> Unit,
    backgroundColor: Color,
    contextLabel: String?,
    modifier: Modifier = Modifier,
) {
    val isTitled = headerGroup.isTitledGrid()
    Column(
        modifier =
            modifier.background(backgroundColor)
                .padding(top = if (isTitled) AcornTheme.layout.space.static100 else AcornTheme.layout.space.static150)
    ) {
        MenuGroupContent(
            headerGroup,
            onInteraction,
            modifier = if (isTitled) Modifier else Modifier.padding(bottom = AcornTheme.layout.space.static100),
            isSticky = true,
            backgroundColor = backgroundColor,
            contextLabel = contextLabel,
        )

        if (showDivider) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun MenuFooter(
    footerGroup: MenuItemsGroup,
    showDivider: Boolean,
    onInteraction: (MenuEvent) -> Unit,
    backgroundColor: Color,
    contextLabel: String?,
    modifier: Modifier = Modifier,
) {
    val isTitled = footerGroup.isTitledGrid()
    val bottomPadding = if (isTitled) 0.dp else AcornTheme.layout.space.static150
    Column(modifier = modifier.background(backgroundColor).padding(bottom = bottomPadding)) {
        if (showDivider) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }

        MenuGroupContent(
            footerGroup,
            onInteraction,
            modifier = if (isTitled) Modifier else Modifier.padding(top = AcornTheme.layout.space.static100),
            isSticky = true,
            backgroundColor = backgroundColor,
            contextLabel = contextLabel,
        )
    }
}

@PreviewLightDark
@Composable
private fun MenuPreview(@PreviewParameter(MenuPreviewParameterProvider::class) menuGroups: List<MenuItemsGroup>) {
    AcornTheme {
        Menu(
            store =
                MenuStore(
                    initialState =
                        MenuState(
                            menuGroups = menuGroups,
                            attribution =
                                MenuAttribution(
                                    title = Text.String("Powered by Mozilla"),
                                    icon = MenuItemIconRes(iconsR.drawable.mozac_ic_logo_firefox_24),
                                    showAtTop = false,
                                ),
                        )
                )
        )
    }
}
