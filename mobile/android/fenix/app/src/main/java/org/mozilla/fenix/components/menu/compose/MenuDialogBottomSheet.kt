/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.components.menu.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.unit.dp
import mozilla.components.compose.base.BottomSheetHandle
import mozilla.components.compose.base.theme.ArdiaTokens
import mozilla.components.compose.base.theme.arfoxGlassPalette
import mozilla.components.compose.base.theme.arfoxGlassPlate

/**
 * The menu dialog bottom sheet.
 *
 * @param modifier [Modifier] to be applied to [BottomSheetHandle].
 * @param onRequestDismiss Invoked when accessibility services or UI automation requests dismissal of the bottom sheet.
 * @param menuHandleState Configuration of the handle to use for the menu layout.
 * @param snackbarHostState The [SnackbarHostState] to display snackbars in.
 * @param cornerShape The shape of the bottom sheet's top corners.
 * @param floatingChrome Draw an inset single panel rather than an opaque full-width sheet.
 * @param translucentChrome Whether the current known-normal window permits contrast-checked tint.
 *   This is independent of actual Android compositor blur availability.
 * @param content The children composable to be laid out.
 */
@Composable
fun MenuDialogBottomSheet(
    modifier: Modifier = Modifier,
    onRequestDismiss: () -> Unit,
    menuHandleState: MenuHandleState,
    snackbarHostState: SnackbarHostState,
    cornerShape: Shape =
        RoundedCornerShape(
            topStart = ArdiaTokens.Corners.sheet,
            topEnd = ArdiaTokens.Corners.sheet,
        ),
    floatingChrome: Boolean = false,
    translucentChrome: Boolean = false,
    onSheetDragStart: (() -> Unit)? = null,
    onSheetDrag: ((Float) -> Unit)? = null,
    onSheetDragEnd: ((Float) -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val panelShape = cornerShape
    val palette = if (floatingChrome) arfoxGlassPalette(translucent = false) else null
    Box {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .then(
                        if (palette != null) {
                            Modifier.clip(panelShape).arfoxGlassPlate(palette, panelShape)
                        } else {
                            Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow, panelShape)
                        }
                    )
                    .nestedScroll(rememberNestedScrollInteropConnection()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (menuHandleState.visible) {
                MenuBottomSheetHandle(
                    modifier = modifier,
                    onRequestDismiss = onRequestDismiss,
                    contentDescription = menuHandleState.contentDescription,
                    isMenuDragBarDark = menuHandleState.useDarkBackground && !floatingChrome,
                    cornerShape = panelShape,
                    onDragStart = onSheetDragStart,
                    onDrag = onSheetDrag,
                    onDragEnd = onSheetDragEnd,
                )
            }

            content()
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun MenuBottomSheetHandle(
    modifier: Modifier = Modifier,
    onRequestDismiss: () -> Unit,
    contentDescription: String,
    isMenuDragBarDark: Boolean = false,
    cornerShape: Shape =
        RoundedCornerShape(
            topStart = ArdiaTokens.Corners.sheet,
            topEnd = ArdiaTokens.Corners.sheet,
        ),
    onDragStart: (() -> Unit)? = null,
    onDrag: ((Float) -> Unit)? = null,
    onDragEnd: ((Float) -> Unit)? = null,
) {
    val dragModifier =
        if (onDrag != null) {
            Modifier.draggable(
                orientation = Orientation.Vertical,
                state = rememberDraggableState { delta -> onDrag(delta) },
                onDragStarted = { onDragStart?.invoke() },
                onDragStopped = { velocity -> onDragEnd?.invoke(velocity) },
            )
        } else {
            Modifier
        }
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .then(dragModifier)
                .background(
                    color =
                        if (isMenuDragBarDark) {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        } else {
                            Color.Transparent
                        },
                    shape = cornerShape,
                ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BottomSheetHandle(
            onRequestDismiss = onRequestDismiss,
            contentDescription = contentDescription,
            modifier = modifier,
        )
    }
}

/**
 * Configuration of the handle to use for the menu layout.
 *
 * @property contentDescription Custom content description for a11y services.
 * @property useDarkBackground Whether to use a dark background (screen wide) for the handle. Defaults to `false`.
 * @property visible Whether the handle should be visible. Defaults to `true`.
 */
data class MenuHandleState(
    val contentDescription: String,
    val useDarkBackground: Boolean = false,
    val visible: Boolean = true,
)
