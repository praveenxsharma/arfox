/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.onboarding.view

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import mozilla.components.browser.state.search.SearchEngine
import mozilla.components.browser.state.state.searchEngines
import mozilla.components.browser.state.state.selectedOrDefaultSearchEngine
import mozilla.components.compose.base.theme.ArfoxAccentPreset
import mozilla.components.compose.base.theme.ArfoxMotion
import mozilla.components.compose.base.theme.ArfoxSurfaceIntensity
import mozilla.components.compose.base.theme.ArfoxThemeState
import mozilla.components.compose.base.theme.arfoxPressScale
import mozilla.components.lib.state.ext.observeAsComposableState
import mozilla.components.ui.icons.R as iconsR
import org.mozilla.fenix.R
import org.mozilla.fenix.components.components
import org.mozilla.fenix.ext.components
import org.mozilla.fenix.gecko.ArfoxBackgroundPlayExtension
import org.mozilla.fenix.settings.ArfoxAppearancePicker

private const val TOTAL_STEPS = 5

/**
 * Material You / M3 Expressive 5-step onboarding for ARFOX:
 * Welcome -> Appearance (live Material You & presets) -> Bar & Search -> Sync & Media -> Ready.
 */
@Composable
fun ArfoxOnboardingScreen(
    isDefaultBrowser: Boolean,
    isSignedIn: Boolean,
    onSignInClick: () -> Unit,
    onPairScanClick: () -> Unit,
    onSetDefaultBrowserClick: () -> Unit,
    onModeChanged: (String) -> Unit,
    onComplete: () -> Unit,
) {
    val context = LocalContext.current
    val settings = context.components.settings
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { TOTAL_STEPS })
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme

    var selectedMode by remember {
        mutableStateOf(
            when {
                settings.shouldUseLightTheme -> "light"
                settings.shouldUseOledTheme -> "oled"
                settings.shouldUseDarkTheme -> "dark"
                else -> "system"
            }
        )
    }
    var useBottomToolbar by remember { mutableStateOf(settings.shouldUseBottomToolbar) }
    var dynamicToolbar by remember { mutableStateOf(settings.isDynamicToolbarEnabled) }
    var backgroundAudio by remember { mutableStateOf(settings.arfoxBackgroundAudioEnabled) }

    BackHandler(enabled = pagerState.currentPage > 0) {
        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .systemBarsPadding(),
    ) {
        // Clean Material You top header: back arrow, segmented progress bars, skip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (pagerState.currentPage > 0) {
                IconButton(
                    onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        painter = painterResource(iconsR.drawable.mozac_ic_back_24),
                        contentDescription = "Back",
                        tint = colors.onSurface,
                    )
                }
            } else {
                Spacer(Modifier.size(40.dp))
            }

            // Expressive segmented step indicator
            Row(
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(TOTAL_STEPS) { idx ->
                    val filled = idx <= pagerState.currentPage
                    val barColor by animateColorAsState(
                        targetValue = if (filled) colors.primary else colors.surfaceContainerHighest,
                        animationSpec = ArfoxMotion.effectsSpring(),
                        label = "step_bar",
                    )
                    Box(
                        Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(barColor),
                    )
                }
            }

            if (pagerState.currentPage < TOTAL_STEPS - 1) {
                TextButton(
                    onClick = onComplete,
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) {
                    Text(
                        text = "Skip",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurfaceVariant,
                    )
                }
            } else {
                Spacer(Modifier.width(56.dp))
            }
        }

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { page ->
            val pageModifier = Modifier.graphicsLayer {
                val offset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).coerceIn(-1f, 1f)
                val absOffset = kotlin.math.abs(offset)
                val pageScale = 1f - (absOffset * 0.05f)
                scaleX = pageScale
                scaleY = pageScale
                alpha = 1f - (absOffset * 0.42f)
                translationX = offset * -24.dp.toPx()
            }
            Box(modifier = pageModifier.fillMaxSize()) {
                when (page) {
                    0 -> WelcomeStep()
                    1 -> AppearanceStep(
                        selectedMode = selectedMode,
                        onModeSelected = { mode ->
                            selectedMode = mode
                            applyThemeMode(mode, settings)
                            onModeChanged(mode)
                        },
                        onAccentSelected = { preset ->
                            settings.arfoxAccentPreset = preset.id
                            ArfoxThemeState.accent = preset
                        },
                        onIntensitySelected = { intensity ->
                            settings.arfoxSurfaceIntensity = intensity.id
                            ArfoxThemeState.surfaceIntensity = intensity
                        },
                    )
                    2 -> BarAndSearchStep(
                        useBottomToolbar = useBottomToolbar,
                        dynamicToolbar = dynamicToolbar,
                        onPositionSelected = { bottom ->
                            useBottomToolbar = bottom
                            settings.shouldUseBottomToolbar = bottom
                        },
                        onDynamicToggle = { enabled ->
                            dynamicToolbar = enabled
                            settings.isDynamicToolbarEnabled = enabled
                        },
                    )
                    3 -> SyncAndMediaStep(
                        isSignedIn = isSignedIn,
                        backgroundAudio = backgroundAudio,
                        onSignInClick = onSignInClick,
                        onPairScanClick = onPairScanClick,
                        onBackgroundAudioToggle = { enabled ->
                            backgroundAudio = enabled
                            settings.arfoxBackgroundAudioEnabled = enabled
                            ArfoxBackgroundPlayExtension.sync(context.components.core.engine, enabled)
                        },
                    )
                    else -> ReadyStep(
                        isDefaultBrowser = isDefaultBrowser,
                        useBottomToolbar = useBottomToolbar,
                        backgroundAudio = backgroundAudio,
                        onSetDefaultBrowserClick = onSetDefaultBrowserClick,
                    )
                }
            }
        }

        // Spacious Material You bottom action bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = {
                    if (pagerState.currentPage < TOTAL_STEPS - 1) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    } else {
                        onComplete()
                    }
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                ),
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 15.dp),
                modifier = if (pagerState.currentPage == 0 || pagerState.currentPage == TOTAL_STEPS - 1) {
                    Modifier.fillMaxWidth()
                } else {
                    Modifier
                },
            ) {
                Text(
                    text = when (pagerState.currentPage) {
                        0 -> "Get started"
                        TOTAL_STEPS - 1 -> "Start browsing"
                        else -> "Continue"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.sp,
                    ),
                )
            }
        }
    }
}

private fun applyThemeMode(mode: String, settings: org.mozilla.fenix.utils.Settings) {
    when (mode) {
        "light" -> {
            settings.shouldUseLightTheme = true
            settings.shouldUseDarkTheme = false
            settings.shouldUseOledTheme = false
            settings.shouldFollowDeviceTheme = false
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }
        "dark" -> {
            settings.shouldUseLightTheme = false
            settings.shouldUseDarkTheme = true
            settings.shouldUseOledTheme = false
            settings.shouldFollowDeviceTheme = false
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        }
        "oled" -> {
            settings.shouldUseLightTheme = false
            settings.shouldUseDarkTheme = false
            settings.shouldUseOledTheme = true
            settings.shouldFollowDeviceTheme = false
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        }
        else -> {
            settings.shouldUseLightTheme = false
            settings.shouldUseDarkTheme = false
            settings.shouldUseOledTheme = false
            settings.shouldFollowDeviceTheme = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        }
    }
}

@Composable
private fun WelcomeStep() {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Spacer(Modifier.height(16.dp))
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surfaceContainerHigh,
            modifier = Modifier.size(72.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(R.drawable.ic_splash_logo),
                    contentDescription = null,
                    modifier = Modifier.size(52.dp),
                )
            }
        }
        Spacer(Modifier.height(28.dp))
        Text(
            text = "Welcome to\nArfox",
            style = MaterialTheme.typography.displaySmall.copy(
                fontFamily = FontFamily.SansSerif,
                fontSize = 40.sp,
                lineHeight = 44.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = (-1.2).sp,
            ),
            color = colors.onSurface,
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = "A calm, one-handed browser built on Firefox — with Sync, full extension support, and Material You surfaces.",
            style = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = FontFamily.SansSerif,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                letterSpacing = 0.sp,
            ),
            color = colors.onSurfaceVariant,
        )
        Spacer(Modifier.height(36.dp))

        // Material 3 Expressive grouped feature rows (borderless, tonal wells)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            GroupedFeatureRow(
                iconRes = iconsR.drawable.mozac_ic_sync_24,
                iconContainerColor = colors.primaryContainer,
                iconTint = colors.onPrimaryContainer,
                title = "Firefox & Zen Sync",
                subtitle = "Keep tabs, bookmarks, and logins aligned across devices.",
                shape = groupedShape(0, 3),
            )
            GroupedFeatureRow(
                iconRes = iconsR.drawable.mozac_ic_extension_24,
                iconContainerColor = colors.secondaryContainer,
                iconTint = colors.onSecondaryContainer,
                title = "Full add-ons",
                subtitle = "Run uBlock Origin and other Firefox extensions natively.",
                shape = groupedShape(1, 3),
            )
            GroupedFeatureRow(
                iconRes = iconsR.drawable.mozac_ic_shield_checkmark_24,
                iconContainerColor = colors.tertiaryContainer,
                iconTint = colors.onTertiaryContainer,
                title = "Quiet by default",
                subtitle = "Telemetry, crash uploads, and sponsored shortcuts start off.",
                shape = groupedShape(2, 3),
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun AppearanceStep(
    selectedMode: String,
    onModeSelected: (String) -> Unit,
    onAccentSelected: (ArfoxAccentPreset) -> Unit,
    onIntensitySelected: (ArfoxSurfaceIntensity) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
    ) {
        StepHeader(
            title = "Make it yours",
            subtitle = "Colors adapt to your wallpaper with Material You, or pick a curated palette below.",
        )
        Spacer(Modifier.height(12.dp))
        ArfoxAppearancePicker(
            selectedMode = selectedMode,
            onModeSelected = onModeSelected,
            onAccentSelected = onAccentSelected,
            onIntensitySelected = onIntensitySelected,
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun BarAndSearchStep(
    useBottomToolbar: Boolean,
    dynamicToolbar: Boolean,
    onPositionSelected: (Boolean) -> Unit,
    onDynamicToggle: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val browserStore = components.core.store
    val searchState = browserStore.observeAsComposableState { it.search }.value
    // Use searchEngines (region + additional + custom) rather than availableSearchEngines (hidden shortcuts only).
    val engines = remember(searchState) {
        searchState.searchEngines.filter { engine ->
            engine.type != SearchEngine.Type.APPLICATION
        }
    }
    val selectedId = searchState.selectedOrDefaultSearchEngine?.id

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        StepHeader(
            title = "Bar & search",
            subtitle = "Pick where your dock sits and which engine handles searches.",
        )

        // Visual borderless toolbar layout cards
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel("Address bar")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ToolbarLayoutCard(
                    title = "Bottom dock",
                    subtitle = "Easy thumb reach",
                    isBottom = true,
                    selected = useBottomToolbar,
                    modifier = Modifier.weight(1f),
                    onClick = { onPositionSelected(true) },
                )
                ToolbarLayoutCard(
                    title = "Top bar",
                    subtitle = "Classic layout",
                    isBottom = false,
                    selected = !useBottomToolbar,
                    modifier = Modifier.weight(1f),
                    onClick = { onPositionSelected(false) },
                )
            }
        }

        // Borderless tonal switch row
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onDynamicToggle(!dynamicToolbar) }
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                    Text(
                        text = "Compact pill on scroll",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                        color = colors.onSurface,
                    )
                    Text(
                        text = "Tucks the bar into a minimal domain pill while reading.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
                Switch(checked = dynamicToolbar, onCheckedChange = onDynamicToggle)
            }
        }

        // Full search engine list with real icons (grouped M3 Expressive radio rows)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel("Default search engine")
            if (engines.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colors.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (searchState.complete) {
                            "No search engines available yet."
                        } else {
                            "Loading search engines…"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    engines.forEachIndexed { index, engine ->
                        val selected = engine.id == selectedId
                        val rowBg by animateColorAsState(
                            targetValue = if (selected) colors.secondaryContainer else colors.surfaceContainerLow,
                            animationSpec = ArfoxMotion.effectsSpring(),
                            label = "engine_bg",
                        )
                        val iconBitmap = remember(engine.icon) { engine.icon.asImageBitmap() }
                        val rowInteraction = remember { MutableInteractionSource() }

                        Surface(
                            shape = groupedShape(index, engines.size),
                            color = rowBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .arfoxPressScale(rowInteraction, pressedScale = 0.975f)
                                .clip(groupedShape(index, engines.size))
                                .clickable(
                                    interactionSource = rowInteraction,
                                    indication = null,
                                ) {
                                    context.components.useCases.searchUseCases.selectSearchEngine(engine)
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Image(
                                            bitmap = iconBitmap,
                                            contentDescription = null,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = engine.name,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    color = if (selected) colors.onSecondaryContainer else colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                RadioButton(
                                    selected = selected,
                                    onClick = null,
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = colors.primary,
                                        unselectedColor = colors.onSurfaceVariant,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SyncAndMediaStep(
    isSignedIn: Boolean,
    backgroundAudio: Boolean,
    onSignInClick: () -> Unit,
    onPairScanClick: () -> Unit,
    onBackgroundAudioToggle: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        StepHeader(
            title = "Sync & media",
            subtitle = "Bring your Zen or Firefox setup over, and keep audio alive in the background.",
        )

        // Hero tonal card for Firefox / Zen Sync
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = if (isSignedIn) colors.secondaryContainer else colors.primaryContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isSignedIn) colors.onSecondaryContainer.copy(alpha = 0.12f) else colors.onPrimaryContainer.copy(alpha = 0.12f),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(
                                    if (isSignedIn) iconsR.drawable.mozac_ic_checkmark_24 else iconsR.drawable.mozac_ic_sync_24,
                                ),
                                contentDescription = null,
                                tint = if (isSignedIn) colors.onSecondaryContainer else colors.onPrimaryContainer,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isSignedIn) "Sync connected" else "Firefox & Zen Sync",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Medium,
                                letterSpacing = (-0.3).sp,
                            ),
                            color = if (isSignedIn) colors.onSecondaryContainer else colors.onPrimaryContainer,
                        )
                        Text(
                            text = if (isSignedIn) {
                                "Tabs, bookmarks, and passwords are ready."
                            } else {
                                "Sign in or pair using a QR code from desktop."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = (if (isSignedIn) colors.onSecondaryContainer else colors.onPrimaryContainer)
                                .copy(alpha = 0.8f),
                        )
                    }
                }
                if (!isSignedIn) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onSignInClick,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary,
                            ),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Sign in", fontWeight = FontWeight.Medium)
                        }
                        FilledTonalButton(
                            onClick = onPairScanClick,
                            shape = CircleShape,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = colors.surface.copy(alpha = 0.72f),
                                contentColor = colors.onSurface,
                            ),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                painter = painterResource(iconsR.drawable.mozac_ic_qr_code_24),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Scan QR", fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            // Background audio switch row
            Surface(
                shape = groupedShape(0, 2),
                color = colors.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(groupedShape(0, 2))
                    .clickable { onBackgroundAudioToggle(!backgroundAudio) },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    TonalIconWell(
                        iconRes = iconsR.drawable.mozac_ic_reader_view_headphones_24,
                        containerColor = colors.secondaryContainer,
                        iconTint = colors.onSecondaryContainer,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Background audio",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                            color = colors.onSurface,
                        )
                        Text(
                            text = "Keep media playing when you lock your screen or switch apps.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    Switch(checked = backgroundAudio, onCheckedChange = onBackgroundAudioToggle)
                }
            }

            // Quiet telemetry summary row
            GroupedFeatureRow(
                iconRes = iconsR.drawable.mozac_ic_shield_checkmark_24,
                iconContainerColor = colors.tertiaryContainer,
                iconTint = colors.onTertiaryContainer,
                title = "Tracking & telemetry off",
                subtitle = "No usage pings, crash uploads, rollouts, or sponsored Home links by default.",
                shape = groupedShape(1, 2),
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun ReadyStep(
    isDefaultBrowser: Boolean,
    useBottomToolbar: Boolean,
    backgroundAudio: Boolean,
    onSetDefaultBrowserClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val paletteLabel = if (ArfoxThemeState.accent == ArfoxAccentPreset.Dynamic) {
        "Material You"
    } else {
        ArfoxThemeState.accent.label
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = colors.secondaryContainer,
            modifier = Modifier.size(64.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(iconsR.drawable.mozac_ic_checkmark_24),
                    contentDescription = null,
                    tint = colors.onSecondaryContainer,
                    modifier = Modifier.size(30.dp),
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = "You're all set",
            style = MaterialTheme.typography.displaySmall.copy(
                fontFamily = FontFamily.SansSerif,
                fontSize = 36.sp,
                lineHeight = 42.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = (-1.0).sp,
            ),
            color = colors.onSurface,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Change any preference later in Settings → Customize.",
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
        )
        Spacer(Modifier.height(28.dp))

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SummaryRow("Palette", "$paletteLabel · ${ArfoxThemeState.surfaceIntensity.label}", groupedShape(0, 3))
            SummaryRow("Address bar", if (useBottomToolbar) "Bottom dock" else "Top bar", groupedShape(1, 3))
            SummaryRow("Background audio", if (backgroundAudio) "Enabled" else "Off", groupedShape(2, 3))
        }

        Spacer(Modifier.height(24.dp))
        if (!isDefaultBrowser) {
            FilledTonalButton(
                onClick = onSetDefaultBrowserClick,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    painter = painterResource(iconsR.drawable.mozac_ic_globe_24),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Set Arfox as default browser",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                )
            }
        } else {
            Surface(
                shape = CircleShape,
                color = colors.secondaryContainer,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        painter = painterResource(iconsR.drawable.mozac_ic_checkmark_24),
                        contentDescription = null,
                        tint = colors.onSecondaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Arfox is your default browser",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSecondaryContainer,
                    )
                }
            }
        }
    }
}

@Composable
private fun StepHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge.copy(
                fontFamily = FontFamily.SansSerif,
                fontSize = 32.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = (-0.8).sp,
            ),
            color = colors.onSurface,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.sp,
                lineHeight = 22.sp,
            ),
            color = colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.1.sp,
        ),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp),
    )
}

@Composable
private fun TonalIconWell(
    iconRes: Int,
    containerColor: Color,
    iconTint: Color,
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        modifier = Modifier.size(40.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun GroupedFeatureRow(
    iconRes: Int,
    iconContainerColor: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    shape: Shape,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = shape,
        color = colors.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            TonalIconWell(iconRes = iconRes, containerColor = iconContainerColor, iconTint = iconTint)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                    color = colors.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, shape: Shape) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = shape,
        color = colors.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                color = colors.onSurface,
            )
        }
    }
}

@Composable
private fun ToolbarLayoutCard(
    title: String,
    subtitle: String,
    isBottom: Boolean,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val cardBg by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else colors.surfaceContainerLow,
        animationSpec = ArfoxMotion.effectsSpring(),
        label = "layout_card_bg",
    )
    val contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface
    val barColor = if (selected) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.45f)
    val cardInteraction = remember { MutableInteractionSource() }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cardBg,
        modifier = modifier
            .arfoxPressScale(cardInteraction, pressedScale = 0.955f)
            .clip(RoundedCornerShape(24.dp))
            .clickable(
                interactionSource = cardInteraction,
                indication = null,
                onClick = onClick,
            ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Minimal wireframe phone showing dock position
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.surface.copy(alpha = if (selected) 0.7f else 0.55f),
                modifier = Modifier.fillMaxWidth().height(64.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(8.dp),
                    verticalArrangement = if (isBottom) Arrangement.Bottom else Arrangement.Top,
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(barColor),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = contentColor,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.78f),
                )
            }
        }
    }
}

private fun groupedShape(index: Int, count: Int): Shape = when {
    count <= 1 -> RoundedCornerShape(24.dp)
    index == 0 -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
    index == count - 1 -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
    else -> RoundedCornerShape(4.dp)
}
