/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package mozilla.components.compose.base.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/**
 * Opaque tonal chrome paint matching Ardia's clean dark/light surfaces (no fake frosted sheen
 * or translucent haze).
 */
@Immutable
data class ArfoxGlassPalette(val fill: Color, val rim: Color, val sheen: Color)

/** Choose chrome paint using the active theme, including OLED and private palettes. */
@Composable
fun arfoxGlassPalette(translucent: Boolean = false): ArfoxGlassPalette {
    val colors = MaterialTheme.colorScheme
    return remember(colors.surface, colors.onSurface, colors.onSurfaceVariant, colors.secondary, translucent) {
        arfoxGlassPalette(colors.surface, colors.onSurface, colors.onSurfaceVariant, colors.secondary, translucent)
    }
}

/** Pure paint calculation shared by the dock, menu, and contrast tests. */
@Suppress("MagicNumber", "UNUSED_PARAMETER")
fun arfoxGlassPalette(
    surface: Color,
    primary: Color,
    secondary: Color,
    accent: Color,
    translucent: Boolean,
): ArfoxGlassPalette {
    val dark = surface.luminance() < 0.5f
    return ArfoxGlassPalette(
        fill = surface,
        rim = if (dark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
        sheen = Color.Transparent,
    )
}

/** Paint a crisp opaque tonal plate with a subtle hairline border (no vertical glossy sheen). */
fun Modifier.arfoxGlassPlate(palette: ArfoxGlassPalette, shape: Shape): Modifier =
    background(palette.fill, shape)
        .border(1.dp, palette.rim, shape)
