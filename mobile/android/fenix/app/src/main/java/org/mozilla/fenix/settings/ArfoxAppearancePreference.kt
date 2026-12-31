/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.settings

import android.content.Context
import android.os.Build
import android.util.AttributeSet
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mozilla.components.compose.base.theme.ArfoxAccentPreset
import mozilla.components.compose.base.theme.ArfoxMotion
import mozilla.components.compose.base.theme.ArfoxSurfaceIntensity
import mozilla.components.compose.base.theme.ArfoxThemeState
import mozilla.components.compose.base.theme.arfoxPressScale
import mozilla.components.ui.icons.R as iconsR
import org.mozilla.fenix.ext.components

/**
 * Interactive Compose appearance card embedded inside Customization settings.
 * Extends [ComposePreference] (FrameLayout host + DisposeOnViewTreeLifecycleDestroyed) so the
 * picker always measures and stays alive inside PreferenceFragmentCompat's RecyclerView.
 */
class ArfoxAppearancePreference
@JvmOverloads
constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : ComposePreference(context, attrs) {

    var onModeSelected: ((modeKey: String) -> Unit)? = null

    init {
        isSelectable = false
    }

    @Composable
    override fun Content() {
        val settings = context.components.settings
        ArfoxAppearancePicker(
            selectedMode = when {
                settings.shouldUseLightTheme -> "light"
                settings.shouldUseOledTheme -> "oled"
                settings.shouldUseDarkTheme -> "dark"
                else -> "system"
            },
            onModeSelected = { mode -> onModeSelected?.invoke(mode) },
            onAccentSelected = { preset ->
                settings.arfoxAccentPreset = preset.id
                ArfoxThemeState.accent = preset
            },
            onIntensitySelected = { intensity ->
                settings.arfoxSurfaceIntensity = intensity.id
                ArfoxThemeState.surfaceIntensity = intensity
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

@Composable
internal fun ArfoxAppearancePicker(
    selectedMode: String,
    onModeSelected: (String) -> Unit,
    onAccentSelected: (ArfoxAccentPreset) -> Unit,
    onIntensitySelected: (ArfoxSurfaceIntensity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.background.luminance() < 0.5f
    val currentAccent = ArfoxThemeState.accent
    val currentIntensity = ArfoxThemeState.surfaceIntensity
    val accents = ArfoxAccentPreset.entries.filter {
        it != ArfoxAccentPreset.Dynamic || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    }
    val activeAccentLabel = if (currentAccent == ArfoxAccentPreset.Dynamic) "Material You" else currentAccent.label

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Borderless tonal browser dock preview
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Preview",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant,
                        )
                        Text(
                            text = activeAccentLabel,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Medium,
                                letterSpacing = (-0.2).sp,
                            ),
                            color = colors.onSurface,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = colors.secondaryContainer,
                    ) {
                        Text(
                            text = currentIntensity.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }

                // Miniature 3-part floating dock preview
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceContainerHighest,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "4",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onSurface,
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceContainerHighest,
                        modifier = Modifier.weight(1f).height(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "over-engineer-org.github.io/arfox-pages",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                            Box(
                                Modifier.align(Alignment.BottomCenter)
                                    .padding(horizontal = 18.dp, vertical = 3.dp)
                                    .fillMaxWidth(0.5f)
                                    .height(2.dp)
                                    .clip(CircleShape)
                                    .background(colors.primary),
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = colors.primary,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(iconsR.drawable.mozac_ic_plus_24),
                                contentDescription = null,
                                tint = colors.onPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        // Theme mode segmented track
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PickerSectionLabel("Theme")
            SegmentedTrack(
                items = listOf(
                    "system" to "System",
                    "light" to "Light",
                    "dark" to "Dark",
                    "oled" to "Black",
                ),
                selectedKey = selectedMode,
                onSelect = onModeSelected,
            )
        }

        // Wallpaper Material You + expressive accent swatches
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PickerSectionLabel("Color palette")
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                accents.forEach { preset ->
                    val selected = currentAccent == preset
                    val isDynamic = preset == ArfoxAccentPreset.Dynamic
                    val primarySwatch = if (isDark) preset.darkPrimary else preset.lightPrimary
                    val secondarySwatch = if (isDark) preset.darkSecondary else preset.lightSecondary
                    val containerBg by animateColorAsState(
                        targetValue = if (selected) colors.secondaryContainer else colors.surfaceContainerLow,
                        animationSpec = ArfoxMotion.effectsSpring(),
                        label = "swatch_bg",
                    )
                    val swatchScale by animateFloatAsState(
                        targetValue = if (selected) 1.08f else 1f,
                        animationSpec = ArfoxMotion.spatialBouncy(),
                        label = "swatch_scale",
                    )
                    val interactionSource = remember { MutableInteractionSource() }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .arfoxPressScale(interactionSource, pressedScale = 0.93f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(containerBg)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                            ) { onAccentSelected(preset) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .graphicsLayer {
                                    scaleX = swatchScale
                                    scaleY = swatchScale
                                }
                                .clip(CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isDynamic) {
                                // Material You 4-quadrant wallpaper swatch (mirrors Android Settings)
                                Column(Modifier.fillMaxSize()) {
                                    Row(Modifier.weight(1f).fillMaxWidth()) {
                                        Box(Modifier.weight(1f).fillMaxHeight().background(colors.primary))
                                        Box(Modifier.weight(1f).fillMaxHeight().background(colors.secondary))
                                    }
                                    Row(Modifier.weight(1f).fillMaxWidth()) {
                                        Box(Modifier.weight(1f).fillMaxHeight().background(colors.tertiary))
                                        Box(Modifier.weight(1f).fillMaxHeight().background(colors.primaryContainer))
                                    }
                                }
                            } else {
                                Column(Modifier.fillMaxSize()) {
                                    Box(Modifier.weight(1.25f).fillMaxWidth().background(primarySwatch))
                                    Box(Modifier.weight(0.75f).fillMaxWidth().background(secondarySwatch))
                                }
                            }
                            androidx.compose.animation.AnimatedVisibility(
                                visible = selected,
                                enter = scaleIn(ArfoxMotion.spatialBouncy()) + fadeIn(ArfoxMotion.effectsSpring()),
                                exit = scaleOut(ArfoxMotion.spatialQuick()) + fadeOut(ArfoxMotion.effectsSpring()),
                            ) {
                                val badgeColor = if (isDynamic) colors.surface else primarySwatch
                                val iconTint = if (badgeColor.luminance() > 0.4f) Color(0xFF141210) else Color.White
                                Box(
                                    modifier = Modifier.size(22.dp).clip(CircleShape).background(badgeColor),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(iconsR.drawable.mozac_ic_checkmark_24),
                                        contentDescription = null,
                                        tint = iconTint,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Surface tint segmented track
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PickerSectionLabel("Surface style")
            SegmentedTrack(
                items = ArfoxSurfaceIntensity.entries.map { it.id to it.label.replace(" tint", "") },
                selectedKey = currentIntensity.id,
                onSelect = { id -> onIntensitySelected(ArfoxSurfaceIntensity.fromId(id)) },
            )
        }
    }
}

@Composable
private fun PickerSectionLabel(text: String) {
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
private fun SegmentedTrack(
    items: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = colors.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items.forEach { (key, label) ->
                val selected = selectedKey == key
                val bg by animateColorAsState(
                    targetValue = if (selected) colors.primaryContainer else Color.Transparent,
                    animationSpec = ArfoxMotion.effectsSpring(),
                    label = "seg_bg",
                )
                val fg by animateColorAsState(
                    targetValue = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    animationSpec = ArfoxMotion.effectsSpring(),
                    label = "seg_fg",
                )
                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .arfoxPressScale(interactionSource, pressedScale = 0.94f)
                        .clip(CircleShape)
                        .background(bg)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                        ) { onSelect(key) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
