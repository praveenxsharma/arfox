/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package mozilla.components.compose.base.theme

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/**
 * Curated expressive accent presets layered cleanly on top of Ardia's base geometry.
 * [Western] preserves ARFOX's default Mystical Western terracotta/brass brand palette.
 */
enum class ArfoxAccentPreset(
    val id: String,
    val label: String,
    val lightPrimary: Color,
    val darkPrimary: Color,
    val lightSecondary: Color,
    val darkSecondary: Color,
) {
    Dynamic(
        id = "dynamic",
        label = "You",
        lightPrimary = Color(0xFFB9502E),
        darkPrimary = Color(0xFFE8AE5C),
        lightSecondary = Color(0xFF146E66),
        darkSecondary = Color(0xFF36B5A8),
    ),
    Western(
        id = "western",
        label = "Brass",
        lightPrimary = Color(0xFFB9502E),
        darkPrimary = Color(0xFFE8AE5C),
        lightSecondary = Color(0xFF146E66),
        darkSecondary = Color(0xFF36B5A8),
    ),
    Teal(
        id = "teal",
        label = "Teal",
        lightPrimary = Color(0xFF0D7377),
        darkPrimary = Color(0xFF4CD4C8),
        lightSecondary = Color(0xFF285E61),
        darkSecondary = Color(0xFF81E6D9),
    ),
    Cobalt(
        id = "cobalt",
        label = "Cobalt",
        lightPrimary = Color(0xFF2456B8),
        darkPrimary = Color(0xFF82ADFF),
        lightSecondary = Color(0xFF3E5F8A),
        darkSecondary = Color(0xFFA2C4F5),
    ),
    Indigo(
        id = "indigo",
        label = "Indigo",
        lightPrimary = Color(0xFF4348B8),
        darkPrimary = Color(0xFFA3A9FF),
        lightSecondary = Color(0xFF5A4E8C),
        darkSecondary = Color(0xFFC3B8F2),
    ),
    Amethyst(
        id = "amethyst",
        label = "Amethyst",
        lightPrimary = Color(0xFF7A3EB1),
        darkPrimary = Color(0xFFCFA8FF),
        lightSecondary = Color(0xFF6B3E8C),
        darkSecondary = Color(0xFFDDBDF5),
    ),
    Emerald(
        id = "emerald",
        label = "Emerald",
        lightPrimary = Color(0xFF1D7A4C),
        darkPrimary = Color(0xFF66D69B),
        lightSecondary = Color(0xFF2A6F62),
        darkSecondary = Color(0xFF7DD9C8),
    ),
    Crimson(
        id = "crimson",
        label = "Crimson",
        lightPrimary = Color(0xFFB42B3E),
        darkPrimary = Color(0xFFFF8C9A),
        lightSecondary = Color(0xFF8C3B2B),
        darkSecondary = Color(0xFFF2A594),
    ),
    Amber(
        id = "amber",
        label = "Amber",
        lightPrimary = Color(0xFF9E5D08),
        darkPrimary = Color(0xFFF5BC61),
        lightSecondary = Color(0xFF7D5A2A),
        darkSecondary = Color(0xFFE0BE88),
    ),
    Rose(
        id = "rose",
        label = "Rose",
        lightPrimary = Color(0xFFA63567),
        darkPrimary = Color(0xFFFF98C1),
        lightSecondary = Color(0xFF7A3D6B),
        darkSecondary = Color(0xFFE8B0DA),
    ),
    Slate(
        id = "slate",
        label = "Slate",
        lightPrimary = Color(0xFF3B4A5A),
        darkPrimary = Color(0xFFB8C7D6),
        lightSecondary = Color(0xFF4F5D6B),
        darkSecondary = Color(0xFFC9D4DF),
    );

    companion object {
        fun fromId(id: String?): ArfoxAccentPreset =
            entries.firstOrNull { it.id == id } ?: Western
    }
}

/** Surface tinting intensity controlling how strongly the chosen accent colors backgrounds and cards. */
enum class ArfoxSurfaceIntensity(val id: String, val label: String) {
    Standard("standard", "Standard"),
    Soft("soft", "Soft tint"),
    Strong("strong", "Rich tint"),
    Amoled("amoled", "AMOLED");

    companion object {
        fun fromId(id: String?): ArfoxSurfaceIntensity =
            entries.firstOrNull { it.id == id } ?: Standard
    }
}

/**
 * Process-wide reactive Compose holder synced from Fenix Settings so changing accent color or
 * surface intensity re-themes every visible Compose screen immediately without Activity flicker.
 */
object ArfoxThemeState {
    var accent: ArfoxAccentPreset by mutableStateOf(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ArfoxAccentPreset.Dynamic
        } else {
            ArfoxAccentPreset.Western
        },
    )
    var surfaceIntensity: ArfoxSurfaceIntensity by mutableStateOf(ArfoxSurfaceIntensity.Standard)
}

/**
 * Derives an expressive ARFOX [ColorScheme] while preserving contrast and private-mode isolation.
 */
fun arfoxCustomizedColorScheme(
    base: ColorScheme,
    theme: Theme,
    accent: ArfoxAccentPreset,
    intensity: ArfoxSurfaceIntensity,
    context: Context? = null,
): ColorScheme {
    // Keep private browsing unmistakably midnight-purple while honoring user AMOLED preference.
    if (theme == Theme.Private) {
        return if (intensity == ArfoxSurfaceIntensity.Amoled) {
            base.copy(
                background = Color(0xFF000000),
                surface = Color(0xFF09060E),
                surfaceContainerLowest = Color(0xFF000000),
                surfaceContainerLow = Color(0xFF0E0916),
                surfaceContainer = Color(0xFF150E20),
                surfaceContainerHigh = Color(0xFF1D142B),
                surfaceContainerHighest = Color(0xFF251A36),
                surfaceDim = Color(0xFF000000),
            )
        } else {
            base
        }
    }

    val isLight = theme == Theme.Light
    val useDynamic = accent == ArfoxAccentPreset.Dynamic &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        context != null

    val accented = when {
        useDynamic -> {
            if (isLight) {
                dynamicLightColorScheme(context)
            } else {
                dynamicDarkColorScheme(context)
            }
        }
        accent == ArfoxAccentPreset.Western && theme != Theme.Oled -> {
            val isDark = !isLight
            val surfaceTint = base.primary
            base.copy(
                background = lerp(base.background, surfaceTint, if (isDark) 0.025f else 0.015f),
                surface = lerp(base.surface, surfaceTint, if (isDark) 0.025f else 0.015f),
                surfaceContainerLowest = lerp(base.surfaceContainerLowest, surfaceTint, 0.01f),
                surfaceContainerLow = lerp(base.surfaceContainerLow, surfaceTint, if (isDark) 0.035f else 0.025f),
                surfaceContainer = lerp(base.surfaceContainer, surfaceTint, if (isDark) 0.045f else 0.035f),
                surfaceContainerHigh = lerp(base.surfaceContainerHigh, surfaceTint, if (isDark) 0.06f else 0.045f),
                surfaceContainerHighest = lerp(base.surfaceContainerHighest, surfaceTint, if (isDark) 0.075f else 0.055f),
            )
        }
        accent == ArfoxAccentPreset.Western -> base
        else -> {
            val primary = if (isLight) accent.lightPrimary else accent.darkPrimary
            val secondary = if (isLight) accent.lightSecondary else accent.darkSecondary
            val onPrimary = if (primary.luminance() > 0.4f) Color(0xFF141210) else Color(0xFFFFFFFF)
            val onSecondary = if (secondary.luminance() > 0.4f) Color(0xFF101414) else Color(0xFFFFFFFF)
            val primaryContainer = if (isLight) {
                lerp(Color(0xFFFFFFFF), primary, 0.16f)
            } else {
                lerp(Color(0xFF141416), primary, 0.24f)
            }
            val onPrimaryContainer = if (isLight) {
                lerp(Color(0xFF121012), primary, 0.35f)
            } else {
                lerp(Color(0xFFFFFFFF), primary, 0.30f)
            }
            val secondaryContainer = if (isLight) {
                lerp(Color(0xFFFFFFFF), secondary, 0.16f)
            } else {
                lerp(Color(0xFF141416), secondary, 0.22f)
            }
            val onSecondaryContainer = if (isLight) {
                lerp(Color(0xFF101414), secondary, 0.35f)
            } else {
                lerp(Color(0xFFFFFFFF), secondary, 0.28f)
            }
            base.copy(
                primary = primary,
                onPrimary = onPrimary,
                primaryContainer = primaryContainer,
                onPrimaryContainer = onPrimaryContainer,
                secondary = secondary,
                onSecondary = onSecondary,
                secondaryContainer = secondaryContainer,
                onSecondaryContainer = onSecondaryContainer,
                tertiary = primary,
                surfaceTint = primary,
            )
        }
    }

    val tint = accented.primary
    return when {
        intensity == ArfoxSurfaceIntensity.Standard -> accented
        intensity == ArfoxSurfaceIntensity.Amoled && !isLight -> accented.copy(
            background = Color(0xFF000000),
            surface = Color(0xFF000000),
            surfaceContainerLowest = Color(0xFF000000),
            surfaceContainerLow = Color(0xFF0A0A0C),
            surfaceContainer = Color(0xFF121215),
            surfaceContainerHigh = Color(0xFF1A1A1E),
            surfaceContainerHighest = Color(0xFF222227),
            surfaceVariant = Color(0xFF1F1F24),
            surfaceDim = Color(0xFF000000),
            surfaceBright = Color(0xFF26262C),
        )
        intensity == ArfoxSurfaceIntensity.Amoled && isLight -> accented.copy(
            background = Color(0xFFFFFFFF),
            surface = Color(0xFFFFFFFF),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF8F8FA),
            surfaceContainer = Color(0xFFF2F2F5),
            surfaceContainerHigh = Color(0xFFECECF0),
            surfaceContainerHighest = Color(0xFFE4E4EA),
        )
        else -> {
            val strength = when {
                intensity == ArfoxSurfaceIntensity.Soft && isLight -> 0.03f
                intensity == ArfoxSurfaceIntensity.Soft -> 0.045f
                intensity == ArfoxSurfaceIntensity.Strong && isLight -> 0.075f
                else -> 0.11f
            }
            accented.copy(
                background = lerp(accented.background, tint, strength),
                surface = lerp(accented.surface, tint, strength),
                surfaceContainerLowest = lerp(accented.surfaceContainerLowest, tint, strength * 0.6f),
                surfaceContainerLow = lerp(accented.surfaceContainerLow, tint, strength * 0.9f),
                surfaceContainer = lerp(accented.surfaceContainer, tint, strength * 1.1f),
                surfaceContainerHigh = lerp(accented.surfaceContainerHigh, tint, strength * 1.25f),
                surfaceContainerHighest = lerp(accented.surfaceContainerHighest, tint, strength * 1.4f),
                surfaceVariant = lerp(accented.surfaceVariant, tint, strength * 1.3f),
                surfaceDim = lerp(accented.surfaceDim, tint, strength),
            )
        }
    }
}
