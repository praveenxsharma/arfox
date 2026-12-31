/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import mozilla.components.compose.base.theme.AcornColors
import mozilla.components.compose.base.theme.AcornGradientScheme
import mozilla.components.compose.base.theme.AcornTheme
import mozilla.components.compose.base.theme.AcornTypography
import mozilla.components.compose.base.theme.ArfoxThemeState
import mozilla.components.compose.base.theme.Theme
import mozilla.components.compose.base.theme.ardiaColorSchemeFor
import mozilla.components.compose.base.theme.ardiaColorsFor
import mozilla.components.compose.base.theme.ardiaGradientsFor
import mozilla.components.compose.base.theme.arfoxCustomizedColorScheme
import mozilla.components.compose.base.theme.layout.AcornLayout
import mozilla.components.compose.base.theme.layout.AcornWindowSize

/**
 * The theme for Mozilla Firefox for Android (Fenix).
 *
 * @param theme The current [Theme] that is displayed.
 * @param content The children composables to be laid out.
 */
@Composable
fun FirefoxTheme(
    theme: Theme = getThemeProvider().provideTheme(),
    content: @Composable () -> Unit,
) {
    val tabGroupColors: TabGroupColorPalette =
        when (theme) {
            Theme.Light -> TabGroupColorPalette.lightPalette
            Theme.Dark -> TabGroupColorPalette.darkPalette
            Theme.Oled -> TabGroupColorPalette.oledPalette
            Theme.Private -> TabGroupColorPalette.privatePalette
        }

    val context = LocalContext.current
    val accent = ArfoxThemeState.accent
    val surfaceIntensity = ArfoxThemeState.surfaceIntensity
    val colorScheme = remember(theme, accent, surfaceIntensity, context) {
        arfoxCustomizedColorScheme(
            base = ardiaColorSchemeFor(theme),
            theme = theme,
            accent = accent,
            intensity = surfaceIntensity,
            context = context,
        )
    }

    ProvideFirefoxTokens(tabGroupColors = tabGroupColors) {
        AcornTheme(
            colors = ardiaColorsFor(theme),
            colorScheme = colorScheme,
            gradients = ardiaGradientsFor(theme),
            content = content,
        )
    }
}

@Composable
private fun ProvideFirefoxTokens(
    tabGroupColors: TabGroupColorPalette,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        localTabGroupColors provides tabGroupColors,
        content = content,
    )
}

/** Provides access to the Firefox design system tokens. */
object FirefoxTheme {
    val colors: AcornColors
        @Composable @ReadOnlyComposable get() = AcornTheme.colors

    val typography: AcornTypography
        get() = AcornTheme.typography

    val layout: AcornLayout
        @Composable @ReadOnlyComposable get() = AcornTheme.layout

    val windowSize: AcornWindowSize
        @Composable @ReadOnlyComposable get() = AcornTheme.windowSize

    val gradients: AcornGradientScheme
        @Composable @ReadOnlyComposable get() = AcornTheme.gradients

    val tabGroupColors: TabGroupColorPalette
        @Composable @ReadOnlyComposable get() = localTabGroupColors.current
}
