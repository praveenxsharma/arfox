/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

@file:Suppress("MagicNumber")

package mozilla.components.compose.base.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import mozilla.components.compose.base.utils.ColorStop

/**
 * Ardia design tokens used to derive the mobile color schemes and palettes.
 */
object ArdiaColors {
    val accentLight = Color(0xFF6395FC)
    val accentDark = Color(0xFF4A77D4)
    val tertiaryDark = Color(0xFF3F6BC8)
    val formAccentLight = Color(0xFF007AFF)
    val formAccentDark = Color(0xFF0A84FF)
    val primaryActionLight = Color(0xFF0F182C)
    val primaryActionDark = Color(0xFFDCCBD8)
    val onPrimaryActionLight = Color(0xFFFFFFFF)
    val onPrimaryActionDark = Color(0xFF0F182C)
    val successLight = Color(0xFF34C759)
    val successDark = Color(0xFF30D158)
    val panelLight = Color(0xFFFFFFFF)
    val panelDark = Color(0xFF2A2A2A)
    val panelBorderLight = Color(0x1A000000)
    val panelBorderDark = Color(0x1AFFFFFF)
    val toastLight = Color(0xEBFFFFFF)
    val toastDark = Color(0xE62C2A2B)
    val brandBlue = Color(0xFF0358F7)
    val brandSteel = Color(0xFF5092C7)
    val brandLavender = Color(0xFFE1E1FE)
    val brandYellow = Color(0xFFFFD400)
    val brandOrange = Color(0xFFFA3D1D)
    val brandMagenta = Color(0xFFFD02F5)
    val textPrimaryLight = Color(0xFF0F182C)
    val textSecondaryLight = Color(0xFF525764)
    val textPrimaryDark = Color(0xFFF5F5F7)
    val textSecondaryDark = Color(0xFFA1A1A6)
    val backgroundLight = Color(0xFFFFFFFF)
    val surfaceLight = Color(0xFFFFFFFF)
    val surfaceVariantLight = Color(0xFFF2F2F7)
    val surfaceContainerLight = Color(0xFFF2F2F7)
    val surfaceContainerHighLight = Color(0xFFECECF0)
    val surfaceContainerHighestLight = Color(0xFFE5E5EA)
    val surfaceContainerLowLight = Color(0xFFF9F9FB)
    val surfaceContainerLowestLight = Color(0xFFFFFFFF)
    val surfaceDimLight = Color(0xFFE5E5EA)
    val surfaceBrightLight = Color(0xFFFFFFFF)
    val outlineLight = Color(0xFFC7C7CC)
    val outlineVariantLight = Color(0xFFE5E5EA)
    val backgroundDark = Color(0xFF121214)
    val surfaceDark = Color(0xFF1C1C1E)
    val surfaceVariantDark = Color(0xFF2A2A2A)
    val surfaceContainerDark = Color(0xFF1C1C1E)
    val surfaceContainerHighDark = Color(0xFF242426)
    val surfaceContainerHighestDark = Color(0xFF2A2A2A)
    val surfaceContainerLowDark = Color(0xFF171719)
    val surfaceContainerLowestDark = Color(0xFF0E0E10)
    val surfaceBrightDark = Color(0xFF343436)
    val surfaceDimDark = Color(0xFF121214)
    val outlineDark = Color(0xFF545458)
    val outlineVariantDark = Color(0xFF3A3A3C)
    val errorLight = Color(0xFFB3261E)
    val errorDark = Color(0xFFFF453A)
    val errorContainerLight = Color(0xFFFFE5E3)
    val onErrorContainerLight = Color(0xFF410002)
    val errorContainerDark = Color(0xFF4A1210)
    val onErrorContainerDark = Color(0xFFFFDAD6)
    val privateBackground = Color(0xFF140D1C)
    val privateSurface = Color(0xFF1B1226)
    val privateSurfaceVariant = Color(0xFF271B36)
    val privateOnSurface = Color(0xFFF5F0FA)
    val privateOnSurfaceVariant = Color(0xFFB9AFCB)
    val privateOutline = Color(0xFF4A3A5F)
    val privateOutlineVariant = Color(0xFF33264A)
    val privateContainer = Color(0xFF2B1E3D)
    val privateContainerHigh = Color(0xFF362748)
    val privateContainerHighest = Color(0xFF402E55)
    val privateContainerLow = Color(0xFF211630)
    val privateContainerLowest = Color(0xFF160D22)
}

/**
 * Ardia spacing, corner and motion tokens.
 */
object ArdiaTokens {
    /** Corner radius tokens by UI role. */
    object Corners {
        val control = 4.dp
        val tile = 12.dp
        val field = 16.dp
        val card = 20.dp
        val panel = 28.dp
        val sheet = 32.dp
        val capsule = 1000.dp

        /** Returns the inner radius that stays concentric with a rounded [outer] container inset by [inset]. */
        fun concentric(
            outer: Dp,
            inset: Dp,
        ): Dp = (outer - inset).coerceAtLeast(0.dp)
    }

    /** Spacing tokens for layout insets and gaps. */
    object Spacing {
        val none = 0.dp
        val micro = 2.dp
        val hairline = 4.dp
        val tight = 8.dp
        val small = 12.dp
        val page = 16.dp
        val medium = 20.dp
        val large = 24.dp
        val section = 32.dp
    }

    /** Motion duration and easing tokens. */
    object Motion {
        const val HOVER_IN_MS = 50
        const val DOCK_MS = 100
        const val HOVER_OUT_MS = 200
        const val PEEK_MS = 150
        const val PROFILE_SETTLE_MS = 250

        val easeOutCubic: Easing = CubicBezierEasing(0.215f, 0.61f, 0.355f, 1f)
        val easeInOut: Easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
        val hoverCard: Easing = CubicBezierEasing(0.25f, 0.46f, 0.45f, 0.94f)
    }
}

/** Elevated chrome surface. Retain distinct OLED and private palettes instead of forcing neutral dark. */
@Composable
@ReadOnlyComposable
fun ardiaPanelColor(): Color =
    if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surface
    }

/** Hairline border for Ardia panels, tuned per light/dark theme. */
@Composable
@ReadOnlyComposable
fun ardiaPanelBorderColor(): Color =
    if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
        ArdiaColors.panelBorderDark
    } else {
        ArdiaColors.panelBorderLight
    }

/** Opaque elevated toast keeps text contrast independent of the underlying page. */
@Composable
@ReadOnlyComposable
fun ardiaToastColor(): Color = ardiaPanelColor()

/** Text/icon color paired with [ardiaToastColor]. */
@Composable
@ReadOnlyComposable
fun ardiaToastContentColor(): Color = MaterialTheme.colorScheme.onSurface

/** Returns the Ardia light Material color scheme. */
fun ardiaLightColorScheme(): ColorScheme = ardiaLightScheme

private val ardiaLightScheme: ColorScheme =
    lightColorScheme(
        primary = Color(0xFFB9502E),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFF3DDD0),
        onPrimaryContainer = Color(0xFF3E160A),
        inversePrimary = Color(0xFFE8AE5C),
        secondary = Color(0xFF146E66),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFCBE6E2),
        onSecondaryContainer = Color(0xFF0E3C37),
        tertiary = Color(0xFF8C5319),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFF5E1C2),
        onTertiaryContainer = Color(0xFF331B04),
        background = Color(0xFFF6EEDC),
        onBackground = Color(0xFF2A1B2D),
        surface = Color(0xFFFBF5E8),
        onSurface = Color(0xFF2A1B2D),
        surfaceVariant = Color(0xFFEADBBE),
        onSurfaceVariant = Color(0xFF5B4A58),
        surfaceTint = Color(0xFFB9502E),
        inverseSurface = ArdiaColors.surfaceDark,
        inverseOnSurface = Color(0xFFF6EEDC),
        error = ArdiaColors.errorLight,
        onError = Color(0xFFFFFFFF),
        errorContainer = ArdiaColors.errorContainerLight,
        onErrorContainer = ArdiaColors.onErrorContainerLight,
        outline = Color(0xFFB8A98E),
        outlineVariant = Color(0xFFDCD0B8),
        scrim = Color(0x80000000),
        surfaceBright = Color(0xFFFFFFFF),
        surfaceDim = Color(0xFFE2D4B8),
        surfaceContainer = Color(0xFFF4EAD5),
        surfaceContainerHigh = Color(0xFFEFE4CC),
        surfaceContainerHighest = Color(0xFFEADBBE),
        surfaceContainerLow = Color(0xFFF9F2E3),
        surfaceContainerLowest = Color(0xFFFFFFFF),
    )

/** Returns the Ardia dark Material color scheme. */
fun ardiaDarkColorScheme(): ColorScheme = ardiaDarkScheme

private val ardiaDarkScheme: ColorScheme =
    darkColorScheme(
        primary = Color(0xFFE8AE5C),
        onPrimary = Color(0xFF1C1408),
        primaryContainer = Color(0xFF3B2B14),
        onPrimaryContainer = Color(0xFFF4C275),
        inversePrimary = Color(0xFFB9502E),
        secondary = Color(0xFF36B5A8),
        onSecondary = Color(0xFF072623),
        secondaryContainer = Color(0xFF1F3B39),
        onSecondaryContainer = Color(0xFFD5F2EE),
        tertiary = Color(0xFFF4C275),
        onTertiary = Color(0xFF1C1408),
        tertiaryContainer = Color(0xFF3E241C),
        onTertiaryContainer = Color(0xFFF4C275),
        background = ArdiaColors.backgroundDark,
        onBackground = ArdiaColors.textPrimaryDark,
        surface = ArdiaColors.surfaceDark,
        onSurface = ArdiaColors.textPrimaryDark,
        surfaceVariant = Color(0xFF2E2B34),
        onSurfaceVariant = Color(0xFFB5AEB8),
        surfaceTint = Color(0xFFE8AE5C),
        inverseSurface = Color(0xFFF4E7CC),
        inverseOnSurface = ArdiaColors.surfaceDark,
        error = ArdiaColors.errorDark,
        onError = Color(0xFF1A0000),
        errorContainer = ArdiaColors.errorContainerDark,
        onErrorContainer = ArdiaColors.onErrorContainerDark,
        outline = ArdiaColors.outlineDark,
        outlineVariant = ArdiaColors.outlineVariantDark,
        scrim = Color(0xCC000000),
        surfaceBright = ArdiaColors.surfaceBrightDark,
        surfaceDim = ArdiaColors.surfaceDimDark,
        surfaceContainer = ArdiaColors.surfaceContainerDark,
        surfaceContainerHigh = ArdiaColors.surfaceContainerHighDark,
        surfaceContainerHighest = ArdiaColors.surfaceContainerHighestDark,
        surfaceContainerLow = ArdiaColors.surfaceContainerLowDark,
        surfaceContainerLowest = ArdiaColors.surfaceContainerLowestDark,
    )

/** Returns the Ardia OLED Material color scheme. */
fun ardiaOledColorScheme(): ColorScheme = ardiaOledScheme

private val ardiaOledScheme: ColorScheme =
    ardiaDarkScheme.copy(
        background = Color(0xFF000000),
        surface = Color(0xFF000000),
        surfaceContainerLowest = Color(0xFF000000),
        surfaceContainerLow = Color(0xFF0A0A0B),
        surfaceContainer = Color(0xFF111113),
        surfaceContainerHigh = Color(0xFF18181A),
        surfaceContainerHighest = Color(0xFF1C1C1E),
        surfaceVariant = Color(0xFF1C1C1E),
        surfaceDim = Color(0xFF000000),
        surfaceBright = Color(0xFF242426),
    )

/** Returns the Ardia private-browsing Material color scheme. */
fun ardiaPrivateColorScheme(): ColorScheme = ardiaPrivateScheme

private val ardiaPrivateScheme: ColorScheme =
    darkColorScheme(
        primary = Color(0xFFCFC2EA),
        onPrimary = Color(0xFF140D1C),
        primaryContainer = Color(0xFF2B1B3D),
        onPrimaryContainer = Color(0xFFEDE6F7),
        inversePrimary = Color(0xFFE8AE5C),
        secondary = Color(0xFF3FD0C0),
        onSecondary = Color(0xFF072421),
        secondaryContainer = Color(0xFF203B42),
        onSecondaryContainer = Color(0xFFD4F7F2),
        tertiary = Color(0xFFE8AE5C),
        onTertiary = Color(0xFF1C1408),
        tertiaryContainer = Color(0xFF2B1B3D),
        onTertiaryContainer = Color(0xFFF4C275),
        background = Color(0xFF140D1C),
        onBackground = Color(0xFFEDE6F7),
        surface = Color(0xFF1E1530),
        onSurface = Color(0xFFEDE6F7),
        surfaceVariant = Color(0xFF2B1B3D),
        onSurfaceVariant = ArdiaColors.privateOnSurfaceVariant,
        surfaceTint = Color(0xFFE8AE5C),
        inverseSurface = Color(0xFFEDE6F7),
        inverseOnSurface = Color(0xFF1E1530),
        error = ArdiaColors.errorDark,
        onError = Color(0xFF1A0000),
        errorContainer = ArdiaColors.errorContainerDark,
        onErrorContainer = ArdiaColors.onErrorContainerDark,
        outline = ArdiaColors.privateOutline,
        outlineVariant = ArdiaColors.privateOutlineVariant,
        scrim = Color(0xCC000000),
        surfaceBright = ArdiaColors.privateContainerHighest,
        surfaceDim = Color(0xFF140D1C),
        surfaceContainer = Color(0xFF221833),
        surfaceContainerHigh = Color(0xFF2B1B3D),
        surfaceContainerHighest = ArdiaColors.privateContainerHighest,
        surfaceContainerLow = ArdiaColors.privateContainerLow,
        surfaceContainerLowest = ArdiaColors.privateContainerLowest,
    )

val ardiaLightColorPalette: AcornColors =
    lightColorPalette.copy(
        information = ArdiaColors.brandBlue,
        onInformation = Color(0xFFFFFFFF),
        informationContainer = ArdiaColors.brandLavender,
        onInformationContainer = ArdiaColors.primaryActionLight,
        success = ArdiaColors.successLight,
        onSuccess = Color(0xFF0B3B14),
        successContainer = Color(0xFFDDF6E0),
        onSuccessContainer = Color(0xFF0B3B14),
        warning = ArdiaColors.brandYellow,
        onWarning = ArdiaColors.primaryActionLight,
        warningContainer = Color(0xFFFFF3B0),
        onWarningContainer = Color(0xFF3B2F00),
        surfaceDimVariant = ArdiaColors.surfaceDimLight,
        surfaceContainerSelected = Color(0xFFD1D1D6),
        autofillText = ArdiaColors.brandLavender,
        selectedText = ArdiaColors.outlineLight,
        iconPrivate = Color(0xFF7B5DD6),
        sheetOutline = ArdiaColors.surfaceContainerHighestLight,
    )

val ardiaDarkColorPalette: AcornColors =
    darkColorPalette.copy(
        information = ArdiaColors.accentLight,
        onInformation = ArdiaColors.primaryActionLight,
        informationContainer = Color(0xFF24324F),
        onInformationContainer = ArdiaColors.brandLavender,
        success = ArdiaColors.successDark,
        onSuccess = Color(0xFF0B3B14),
        successContainer = Color(0xFF1E4A26),
        onSuccessContainer = Color(0xFFDDF6E0),
        warning = ArdiaColors.brandYellow,
        onWarning = ArdiaColors.primaryActionLight,
        warningContainer = Color(0xFF4A3F00),
        onWarningContainer = Color(0xFFFFF3B0),
        surfaceDimVariant = Color(0xFF2C2C2E),
        surfaceContainerSelected = Color(0xFF3A3A3C),
        autofillText = Color(0xFF2A3A5C),
        selectedText = Color(0xFF636366),
        iconPrivate = Color(0xFF9F86E0),
        sheetOutline = Color(0xFF2C2C2E),
    )

val ardiaOledColorPalette: AcornColors =
    ardiaDarkColorPalette.copy(
        surfaceDimVariant = Color(0xFF0A0A0B),
        surfaceContainerSelected = Color(0xFF2C2C2E),
        selectedText = Color(0xFF48484A),
        sheetOutline = Color(0xFF1C1C1E),
    )

val ardiaPrivateColorPalette: AcornColors =
    privateColorPalette.copy(
        information = ArdiaColors.accentLight,
        onInformation = ArdiaColors.primaryActionLight,
        informationContainer = Color(0xFF24324F),
        onInformationContainer = ArdiaColors.brandLavender,
        success = ArdiaColors.successDark,
        onSuccess = Color(0xFF0B3B14),
        successContainer = Color(0xFF1E4A26),
        onSuccessContainer = Color(0xFFDDF6E0),
        warning = ArdiaColors.brandYellow,
        onWarning = ArdiaColors.primaryActionLight,
        warningContainer = Color(0xFF4A3F00),
        onWarningContainer = Color(0xFFFFF3B0),
        surfaceDimVariant = ArdiaColors.privateBackground,
        surfaceContainerSelected = Color(0xFF3A2B50),
        autofillText = Color(0xFF2A3A5C),
        selectedText = ArdiaColors.privateOutline,
        iconPrivate = ArdiaColors.brandLavender,
        sheetOutline = ArdiaColors.privateContainerLow,
    )

private val ardiaLightAccentGradient =
    AcornGradient(
        type = AcornGradientType.Linear(angleInDegrees = 96f),
        colorStops =
            listOf(
                ColorStop(0f, ArdiaColors.brandBlue),
                ColorStop(0.71f, ArdiaColors.accentLight),
            ),
    )

private val ardiaDarkAccentGradient =
    AcornGradient(
        type = AcornGradientType.Linear(angleInDegrees = 96f),
        colorStops =
            listOf(
                ColorStop(0f, ArdiaColors.accentDark),
                ColorStop(0.71f, ArdiaColors.brandBlue),
            ),
    )

val ardiaLightGradientScheme: AcornGradientScheme =
    AcornGradientScheme(
        cfr =
            AcornGradient(
                type = AcornGradientType.Linear(angleInDegrees = 135f),
                colorStops =
                    listOf(
                        ColorStop(0f, ArdiaColors.brandBlue),
                        ColorStop(1f, ArdiaColors.brandSteel),
                    ),
            ),
        accent = ardiaLightAccentGradient,
        accentSubtle =
            AcornGradient(
                type = AcornGradientType.Linear(angleInDegrees = 96f),
                colorStops =
                    listOf(
                        ColorStop(0.4f, ArdiaColors.brandLavender),
                        ColorStop(1f, ArdiaColors.accentLight),
                    ),
            ),
        tabOutline = ardiaLightAccentGradient,
        privacyMask =
            AcornGradient(
                type = AcornGradientType.Vertical,
                colorStops =
                    listOf(
                        ColorStop(0f, ArdiaColors.accentLight),
                        ColorStop(1f, ArdiaColors.brandLavender),
                    ),
            ),
    )

val ardiaDarkGradientScheme: AcornGradientScheme =
    AcornGradientScheme(
        cfr =
            AcornGradient(
                type = AcornGradientType.Linear(angleInDegrees = 135f),
                colorStops =
                    listOf(
                        ColorStop(0f, ArdiaColors.brandBlue),
                        ColorStop(1f, ArdiaColors.accentDark),
                    ),
            ),
        accent = ardiaDarkAccentGradient,
        accentSubtle =
            AcornGradient(
                type = AcornGradientType.Linear(angleInDegrees = 96f),
                colorStops =
                    listOf(
                        ColorStop(0.4f, Color(0xFF24324F)),
                        ColorStop(1f, Color(0xFF1F3557)),
                    ),
            ),
        tabOutline = ardiaDarkAccentGradient,
        privacyMask =
            AcornGradient(
                type = AcornGradientType.Vertical,
                colorStops =
                    listOf(
                        ColorStop(0f, ArdiaColors.accentLight),
                        ColorStop(1f, ArdiaColors.accentDark),
                    ),
            ),
    )

val ardiaPrivateGradientScheme: AcornGradientScheme =
    AcornGradientScheme(
        cfr =
            AcornGradient(
                type = AcornGradientType.Linear(angleInDegrees = 135f),
                colorStops =
                    listOf(
                        ColorStop(0f, ArdiaColors.accentDark),
                        ColorStop(1f, ArdiaColors.brandLavender),
                    ),
            ),
        accent =
            AcornGradient(
                type = AcornGradientType.Linear(angleInDegrees = 96f),
                colorStops =
                    listOf(
                        ColorStop(0f, ArdiaColors.tertiaryDark),
                        ColorStop(0.71f, ArdiaColors.accentLight),
                    ),
            ),
        accentSubtle =
            AcornGradient(
                type = AcornGradientType.Linear(angleInDegrees = 96f),
                colorStops =
                    listOf(
                        ColorStop(0.4f, ArdiaColors.privateContainerHigh),
                        ColorStop(1f, ArdiaColors.privateContainerHighest),
                    ),
            ),
        tabOutline =
            AcornGradient(
                type = AcornGradientType.Linear(angleInDegrees = 96f),
                colorStops =
                    listOf(
                        ColorStop(0f, ArdiaColors.tertiaryDark),
                        ColorStop(0.71f, ArdiaColors.accentLight),
                    ),
            ),
        privacyMask =
            AcornGradient(
                type = AcornGradientType.Vertical,
                colorStops =
                    listOf(
                        ColorStop(0f, ArdiaColors.accentLight),
                        ColorStop(1f, ArdiaColors.brandLavender),
                    ),
            ),
    )

/** Returns the Ardia [AcornColors] palette for the given [theme]. */
fun ardiaColorsFor(theme: Theme): AcornColors =
    when (theme) {
        Theme.Light -> ardiaLightColorPalette
        Theme.Dark -> ardiaDarkColorPalette
        Theme.Oled -> ardiaOledColorPalette
        Theme.Private -> ardiaPrivateColorPalette
    }

/** Returns the Ardia [ColorScheme] for the given [theme]. */
fun ardiaColorSchemeFor(theme: Theme): ColorScheme =
    when (theme) {
        Theme.Light -> ardiaLightColorScheme()
        Theme.Dark -> ardiaDarkColorScheme()
        Theme.Oled -> ardiaOledColorScheme()
        Theme.Private -> ardiaPrivateColorScheme()
    }

/** Returns the Ardia [AcornGradientScheme] for the given [theme]. */
fun ardiaGradientsFor(theme: Theme): AcornGradientScheme =
    when (theme) {
        Theme.Light -> ardiaLightGradientScheme
        Theme.Dark,
        Theme.Oled,
        -> ardiaDarkGradientScheme
        Theme.Private -> ardiaPrivateGradientScheme
    }
