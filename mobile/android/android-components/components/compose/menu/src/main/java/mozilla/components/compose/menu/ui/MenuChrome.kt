/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package mozilla.components.compose.menu.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Opt-in original layered surfaces for Arfox; item state and events remain native. */
internal val LocalLayeredMenuChrome = staticCompositionLocalOf { false }

/** Opt-in single floating sheet; the enclosing dialog provides the actual readable glass paint. */
internal val LocalFloatingMenuChrome = staticCompositionLocalOf { false }

/** Scope primary-action tile paint to the explicitly named group. */
internal val LocalArfoxPrimaryActions = staticCompositionLocalOf { false }

/** Optional single-word display labels matching Ardia's four primary tiles while preserving full accessibility labels. */
internal val LocalArfoxPrimaryActionLabels = staticCompositionLocalOf<List<String>> { emptyList() }

@Composable
internal fun menuItemSurfaceColor(): Color =
    when {
        LocalFloatingMenuChrome.current -> MaterialTheme.colorScheme.surfaceContainerHigh
        LocalLayeredMenuChrome.current -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> MaterialTheme.colorScheme.surfaceBright
    }
