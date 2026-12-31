/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package mozilla.components.compose.menu.ui

import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.Role.Companion.Button
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.withTimeoutOrNull
import mozilla.components.compose.base.R as composeBaseR
import mozilla.components.compose.base.text.Text
import mozilla.components.compose.base.text.value
import mozilla.components.compose.base.theme.AcornTheme
import mozilla.components.compose.base.theme.ArfoxMotion
import mozilla.components.compose.menu.R
import mozilla.components.compose.menu.data.MenuItemBadge
import mozilla.components.compose.menu.data.MenuItemSummary
import mozilla.components.compose.menu.data.MenuItemTitle
import mozilla.components.compose.menu.data.StandardMenuItem
import mozilla.components.compose.menu.store.MenuEvent
import mozilla.components.compose.menu.ui.MenuItemState.DEFAULT
import mozilla.components.compose.menu.ui.utils.moveAccessibilityFocusToTarget
import mozilla.components.ui.icons.R as iconsR

private const val ANIMATION_DURATION_MS = 300
private const val FOCUS_MOVE_TIMEOUT_MS = ANIMATION_DURATION_MS.toLong()

/**
 * A menu item that can be expanded to show others or collapsed to hide them.
 *
 * @param title The title of the menu item.
 * @param subMenuItems List of [StandardMenuItem] to show when this item is expanded.
 * @param modifier The modifier to apply to the menu item.
 * @param hideOnExpand Whether to automatically hide the menu item when it is expanded so that only its [subMenuItems]
 *   will remain displayed. This also means that once expanded the list of [subMenuItems] cannot be collapsed again.
 *   With a touch exploration service on, the accessibility focus moves to the first of the [subMenuItems] when the user
 *   expands this item.
 * @param onClickEvent [MenuEvent] to dispatch when the menu item is clicked.
 * @param onInteraction The callback to invoke when the menu item is interacted with.
 * @param role The [Role] of the menu item.
 * @param contentDescription Optional custom content description for the menu item.
 * @param summary An optional summary of the menu item.
 * @param icon An optional icon of the menu item.
 * @param showNewIndicator Whether to show a new indicator.
 * @param badge An optional badge to show.
 * @param actionButtonText An optional text to show in the expanded button indicator.
 * @param state The state of this menu item.
 * @param collapseTitle An optional explicit title when expanded. Used with a retained header: collapsing changes
 *   only local UI state and removes the children immediately, never dispatching an expansion event.
 */
@Composable
fun ExpandableHeaderItem(
    title: MenuItemTitle,
    subMenuItems: List<StandardMenuItem>,
    modifier: Modifier = Modifier,
    hideOnExpand: Boolean = false,
    onClickEvent: MenuEvent? = null,
    onInteraction: (MenuEvent) -> Unit = {},
    role: Role = Button,
    contentDescription: Text? = null,
    summary: MenuItemSummary? = null,
    icon: MenuItemIcon? = null,
    showNewIndicator: Boolean = false,
    badge: MenuItemBadge? = null,
    actionButtonText: Text? = null,
    state: MenuItemState = DEFAULT,
    collapseTitle: MenuItemTitle? = null,
    isFirstInGroup: Boolean = false,
    isLastInGroup: Boolean = false,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    var headerHeight by remember { mutableIntStateOf(0) }
    val view = LocalView.current
    val context = LocalContext.current
    var shouldMoveFocus by remember { mutableStateOf(false) }
    val layered = LocalLayeredMenuChrome.current
    val outerRadius = if (layered) 20.dp else 28.dp
    val innerRadius = 4.dp
    val headerTop = if (isFirstInGroup) outerRadius else innerRadius
    val headerBottom = if (isLastInGroup && (!isExpanded || subMenuItems.isEmpty())) outerRadius else innerRadius
    val headerShape = RoundedCornerShape(
        topStart = headerTop,
        topEnd = headerTop,
        bottomStart = headerBottom,
        bottomEnd = headerBottom,
    )

    LaunchedEffect(shouldMoveFocus) {
        if (!shouldMoveFocus) return@LaunchedEffect
        withTimeoutOrNull(FOCUS_MOVE_TIMEOUT_MS) {
            while (!view.moveAccessibilityFocusToTarget()) withFrameNanos {}
        }
        shouldMoveFocus = false
    }

    if (!hideOnExpand || !isExpanded) {
        ExpandableMenuItemHeader(
            title = if (isExpanded) collapseTitle ?: title else title,
            isExpanded = isExpanded,
            onClick = {
                isExpanded = !isExpanded
                shouldMoveFocus =
                    hideOnExpand && isExpanded && subMenuItems.isNotEmpty() && context.isTouchExplorationEnabled()
                if (isExpanded || collapseTitle == null) {
                    onClickEvent?.let { onInteraction(it) }
                }
            },
            modifier = modifier.clip(headerShape).onSizeChanged { headerHeight = it.height },
            role = role,
            contentDescription = if (isExpanded && collapseTitle != null) null else contentDescription,
            summary = summary,
            icon = icon,
            showNewIndicator = showNewIndicator,
            badge = badge,
            actionButtonText = actionButtonText,
            state = state,
        )
    }

    // Retained headers must remove the whole child composition immediately when collapsed.
    // Keeping an exit AnimatedVisibility alive can retain its last interactive content.
    // Native non-opt-in headers still use their original enter/exit animation.
    if (isExpanded || collapseTitle == null) {
        MenuItemAnimation(
            isExpanded = isExpanded,
            initialHeight = if (hideOnExpand) headerHeight else 0,
            animateEntryOnMount = collapseTitle != null,
        ) {
            subMenuItems.forEachIndexed { index, item ->
                val childTop = if (hideOnExpand && isFirstInGroup && index == 0) outerRadius else innerRadius
                val childBottom = if (isLastInGroup && index == subMenuItems.lastIndex) outerRadius else innerRadius
                val childShape = RoundedCornerShape(
                    topStart = childTop,
                    topEnd = childTop,
                    bottomStart = childBottom,
                    bottomEnd = childBottom,
                )
                MenuListItem(
                    title = item.title,
                    contentDescription = item.contentDescription,
                    modifier = Modifier.clip(childShape),
                    role = item.role,
                    summary = item.summary,
                    icon = item.icon,
                    showNewIndicator = item.showNewIndicator,
                    badge = item.badge,
                    actionButton = item.actionButton,
                    trailingIcon = item.trailingIcon,
                    state = item.state,
                    onClickEvent = item.onClickEvent,
                    onShownEvent = item.onShownEvent,
                    onInteraction = onInteraction,
                    isAccessibilityFocusTarget = shouldMoveFocus && index == 0,
                )
            }
        }
    }
}

private fun Context.isTouchExplorationEnabled() =
    getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled == true

/**
 * The header of a menu item that can be expanded to show others or collapsed to hide them.
 *
 * @param title The title of the menu item.
 * @param isExpanded Whether the menu item is expanded.
 * @param onClick Called when the header is clicked.
 * @param modifier The modifier to apply to the header.
 * @param role The [Role] of the menu item.
 * @param contentDescription Optional custom content description for the menu item.
 * @param summary An optional summary of the menu item.
 * @param icon An optional icon of the menu item.
 * @param showNewIndicator Whether to show a new indicator.
 * @param badge An optional badge to show.
 * @param actionButtonText An optional text to show in the expanded button indicator.
 * @param state The state of this menu item.
 */
@Composable
internal fun ExpandableMenuItemHeader(
    title: MenuItemTitle,
    isExpanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    role: Role = Button,
    contentDescription: Text? = null,
    summary: MenuItemSummary? = null,
    icon: MenuItemIcon? = null,
    showNewIndicator: Boolean = false,
    badge: MenuItemBadge? = null,
    actionButtonText: Text? = null,
    state: MenuItemState = DEFAULT,
) {
    val contentDescriptionValue = contentDescription?.value
    val expandedDescription = stringResource(composeBaseR.string.mozac_compose_base_a11y_state_label_expanded)
    val collapsedDescription = stringResource(composeBaseR.string.mozac_compose_base_a11y_state_label_collapsed)

    Row(
        modifier =
            modifier
                .background(menuItemSurfaceColor())
                .defaultMinSize(
                    minHeight =
                        when (summary) {
                            null -> dimensionResource(R.dimen.mozac_menu_item_min_height)
                            else -> dimensionResource(R.dimen.mozac_menu_item_with_summary_min_height)
                        }
                )
                .semantics(mergeDescendants = true) {
                    contentDescriptionValue?.let { this.contentDescription = it }
                    this.stateDescription = if (isExpanded) expandedDescription else collapsedDescription
                    this.role = role
                }
                .clickable(
                    enabled = state != MenuItemState.DISABLED,
                    onClickLabel =
                        if (isExpanded) {
                            stringResource(composeBaseR.string.mozac_compose_base_a11y_action_label_collapse)
                        } else {
                            stringResource(composeBaseR.string.mozac_compose_base_a11y_action_label_expand)
                        },
                    onClick = onClick,
                )
                .padding(
                    horizontal = AcornTheme.layout.space.dynamic200,
                    vertical = AcornTheme.layout.space.static100,
                ),
        verticalAlignment = CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AcornTheme.layout.space.static200),
    ) {
        MenuListItemIcon(icon, state)

        MenuListItemText(title, state, summary)

        MenuListItemNewIndicator(showNewIndicator, state)

        MenuListItemBadge(badge)

        ChevronBadge(actionButtonText?.value, isExpanded)
    }
}

/**
 * Animates showing or hiding sub-items.
 *
 * @param isExpanded Whether the sub-items should be shown.
 * @param initialHeight Height, in pixels, from which the sub-items start expanding.
 * @param content The sub-items to show.
 */
@Composable
private fun MenuItemAnimation(
    isExpanded: Boolean,
    initialHeight: Int,
    animateEntryOnMount: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    val enter =
        expandVertically(
            expandFrom = Alignment.Top,
            initialHeight = { fullHeight -> initialHeight.coerceAtMost(fullHeight) },
            animationSpec = ArfoxMotion.sizeSpring(),
        ) +
            fadeIn(
                animationSpec = ArfoxMotion.effectsSpring(),
            )
    val exit =
        shrinkVertically(
            shrinkTowards = Alignment.Top,
            animationSpec = ArfoxMotion.sizeSpring(),
        ) +
            fadeOut(
                animationSpec =
                    tween(
                        durationMillis = 160,
                        easing = ArfoxMotion.emphasizedAccelerate,
                    ),
            )
    val animatedContent: @Composable AnimatedVisibilityScope.() -> Unit = {
        // Impression tracking is disabled while animations are playing -
        // we start counting visible time only after the animation has finished.
        val impressionsEnabled =
            transition.currentState == EnterExitState.Visible && transition.targetState == EnterExitState.Visible
        CompositionLocalProvider(LocalMenuImpressionsEnabled provides impressionsEnabled) {
            val gap = if (LocalFloatingMenuChrome.current) 2.dp else AcornTheme.layout.space.static25
            Column(
                modifier = if (initialHeight == 0) Modifier.padding(top = gap) else Modifier,
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                content()
            }
        }
    }

    if (animateEntryOnMount) {
        // The retained header drops this animation on collapse, so a new mount must start collapsed
        // to preserve the original expansion animation.
        val visibility = remember { MutableTransitionState(false).apply { targetState = true } }
        AnimatedVisibility(visibleState = visibility, enter = enter, exit = exit, content = animatedContent)
    } else {
        AnimatedVisibility(visible = isExpanded, enter = enter, exit = exit, content = animatedContent)
    }
}

@Composable
private fun ChevronBadge(
    text: String?,
    isExpanded: Boolean,
) {
    val extraSmallPadding = dimensionResource(R.dimen.mozac_menu_extra_small_padding)
    Row(
        modifier =
            Modifier.background(
                    color =
                        if (LocalFloatingMenuChrome.current) {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                    shape = MaterialTheme.shapes.large,
                )
                .padding(
                    start = if (text != null) AcornTheme.layout.size.static100 else extraSmallPadding,
                    top = extraSmallPadding,
                    bottom = extraSmallPadding,
                    end = extraSmallPadding,
                ),
        horizontalArrangement = Arrangement.spacedBy(AcornTheme.layout.size.static100),
        verticalAlignment = CenterVertically,
    ) {
        if (text != null) {
            Text(
                text = text,
                color = MaterialTheme.colorScheme.onSurface,
                overflow = TextOverflow.Ellipsis,
                style = AcornTheme.typography.caption,
                maxLines = 1,
            )
        }

        val chevronRotation by animateFloatAsState(
            targetValue = if (isExpanded) 180f else 0f,
            animationSpec = ArfoxMotion.spatialQuick(),
            label = "menu_chevron_rotation",
        )
        Icon(
            painter = painterResource(id = iconsR.drawable.mozac_ic_chevron_down_20),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.graphicsLayer { rotationZ = chevronRotation },
        )
    }
}

@PreviewLightDark
@Composable
private fun ExpandableHeaderItemPreview() = AcornTheme {
    Surface {
        ExpandableHeaderItem(
            title = MenuItemTitle(Text.String("Title")),
            contentDescription = Text.String(""),
            subMenuItems = emptyList(),
            summary = MenuItemSummary(Text.String("Summary")),
            icon = MenuItemIconRes(iconsR.drawable.mozac_ic_extension_24),
            actionButtonText = Text.String("2"),
        )
    }
}
