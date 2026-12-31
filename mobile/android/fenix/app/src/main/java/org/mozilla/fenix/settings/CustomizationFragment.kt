/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.settings

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.navigation.fragment.navArgs
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SwitchPreferenceCompat
import org.mozilla.fenix.FeatureFlags
import org.mozilla.fenix.GleanMetrics.AppTheme
import org.mozilla.fenix.GleanMetrics.CustomizationSettings
import org.mozilla.fenix.GleanMetrics.CustomizeMenu
import org.mozilla.fenix.GleanMetrics.PullToRefreshInBrowser
import org.mozilla.fenix.GleanMetrics.ToolbarSettings
import org.mozilla.fenix.R
import org.mozilla.fenix.components.toolbar.ToolbarPosition
import org.mozilla.fenix.e2e.SystemInsetsPaddedFragment
import org.mozilla.fenix.ext.components
import org.mozilla.fenix.ext.nav
import org.mozilla.fenix.ext.requireComponents
import org.mozilla.fenix.ext.showToolbar
import org.mozilla.fenix.gecko.ArfoxBackgroundPlayExtension
import org.mozilla.fenix.gecko.ArfoxPerformancePrefs
import org.mozilla.fenix.settings.settingssearch.SettingsSearchItem
import org.mozilla.fenix.settings.settingssearch.SettingsSearchProvider
import org.mozilla.fenix.utils.view.addToRadioGroup

/**
 * Revamped ARFOX Customization screen containing only features ARFOX supports:
 * expressive theming (mode, accents, Material You, surface tint), bottom/top bar placement,
 * dock gestures, menu customization, background audio playback, and Gecko performance toggles.
 */
class CustomizationFragment : PreferenceFragmentCompat(), SystemInsetsPaddedFragment {
    private val args by navArgs<CustomizationFragmentArgs>()

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.customization_preferences, rootKey)
        setupAppearancePicker()
        setupToolbarCategory()
        setupGesturesCategory()
        setupMenuCategory()
        setupPlaybackCategory()
        setupPerformanceCategory()
    }

    override fun onResume() {
        super.onResume()
        showToolbar(getString(R.string.preferences_customize))
        args.preferenceToScrollTo?.let { scrollToPreferenceWithHighlight(it) }
    }

    private fun setupAppearancePicker() {
        val picker = findPreference<ArfoxAppearancePreference>("arfox_appearance_picker") ?: return
        picker.onModeSelected = { modeKey ->
            val settings = requireComponents.settings
            val nightMode = when (modeKey) {
                "light" -> {
                    settings.shouldUseLightTheme = true
                    settings.shouldUseDarkTheme = false
                    settings.shouldUseOledTheme = false
                    settings.shouldFollowDeviceTheme = false
                    AppCompatDelegate.MODE_NIGHT_NO
                }
                "dark" -> {
                    settings.shouldUseLightTheme = false
                    settings.shouldUseDarkTheme = true
                    settings.shouldUseOledTheme = false
                    settings.shouldFollowDeviceTheme = false
                    AppTheme.darkThemeSelected.record(AppTheme.DarkThemeSelectedExtra("SETTINGS"))
                    AppCompatDelegate.MODE_NIGHT_YES
                }
                "oled" -> {
                    settings.shouldUseLightTheme = false
                    settings.shouldUseDarkTheme = false
                    settings.shouldUseOledTheme = true
                    settings.shouldFollowDeviceTheme = false
                    AppTheme.oledThemeSelected.record(AppTheme.OledThemeSelectedExtra("SETTINGS"))
                    AppCompatDelegate.MODE_NIGHT_YES
                }
                else -> {
                    settings.shouldUseLightTheme = false
                    settings.shouldUseDarkTheme = false
                    settings.shouldUseOledTheme = false
                    settings.shouldFollowDeviceTheme = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                    AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                }
            }
            AppCompatDelegate.setDefaultNightMode(nightMode)
            with(requireComponents.core) {
                engine.settings.preferredColorScheme = getPreferredColorScheme()
            }
            requireComponents.useCases.sessionUseCases.reload.invoke()
            activity?.recreate()
        }
    }

    private fun setupToolbarCategory() {
        val topPreference = requirePreference<RadioButtonPreference>(R.string.pref_key_toolbar_top)
        topPreference.onClickListener {
            ToolbarSettings.changedPosition.record(ToolbarSettings.ChangedPositionExtra(Position.TOP.name))
        }
        val bottomPreference = requirePreference<RadioButtonPreference>(R.string.pref_key_toolbar_bottom)
        bottomPreference.onClickListener {
            ToolbarSettings.changedPosition.record(ToolbarSettings.ChangedPositionExtra(Position.BOTTOM.name))
        }
        val toolbarPosition = requireComponents.settings.toolbarPosition
        topPreference.setCheckedWithoutClickListener(toolbarPosition == ToolbarPosition.TOP)
        bottomPreference.setCheckedWithoutClickListener(toolbarPosition == ToolbarPosition.BOTTOM)
        addToRadioGroup(topPreference, bottomPreference)
    }

    private fun setupGesturesCategory() {
        requirePreference<SwitchPreferenceCompat>(R.string.pref_key_dynamic_toolbar).apply {
            isChecked = context.components.settings.isDynamicToolbarEnabled
            onPreferenceChangeListener = SharedPreferenceUpdater()
        }
        requirePreference<SwitchPreferenceCompat>(R.string.pref_key_swipe_toolbar_switch_tabs).apply {
            isChecked = context.components.settings.isSwipeToolbarToSwitchTabsEnabled
            onPreferenceChangeListener = SharedPreferenceUpdater()
        }
        requirePreference<SwitchPreferenceCompat>(R.string.pref_key_swipe_toolbar_show_tabs).apply {
            isChecked = context.components.settings.isSwipeToolbarToShowTabsEnabled
            onPreferenceChangeListener = SharedPreferenceUpdater()
        }
        requirePreference<SwitchPreferenceCompat>(R.string.pref_key_website_pull_to_refresh).apply {
            isVisible = FeatureFlags.PULL_TO_REFRESH_ENABLED
            isChecked = context.components.settings.isPullToRefreshEnabledInBrowser
            onPreferenceChangeListener = SharedPreferenceUpdater()
        }
    }

    private fun setupMenuCategory() {
        val isEnabled = requireComponents.settings.isMenuCustomizationScreenEnabled
        requirePreference<PreferenceCategory>(R.string.pref_key_customization_category_menu).isVisible = isEnabled
    }

    private fun setupPlaybackCategory() {
        findPreference<SwitchPreferenceCompat>("arfox_background_audio_enabled")?.apply {
            isChecked = requireComponents.settings.arfoxBackgroundAudioEnabled
            setOnPreferenceChangeListener { _, newValue ->
                val enabled = newValue as? Boolean ?: return@setOnPreferenceChangeListener false
                requireComponents.settings.arfoxBackgroundAudioEnabled = enabled
                ArfoxBackgroundPlayExtension.sync(requireComponents.core.engine, enabled)
                true
            }
        }
    }

    private fun setupPerformanceCategory() {
        val settings = requireComponents.settings
        findPreference<SwitchPreferenceCompat>("arfox_perf_reduce_blur")?.apply {
            isChecked = settings.arfoxPerfReduceBlur
            setOnPreferenceChangeListener { _, newValue ->
                val enabled = newValue as? Boolean ?: return@setOnPreferenceChangeListener false
                settings.arfoxPerfReduceBlur = enabled
                ArfoxPerformancePrefs.applyReduceBlur(enabled)
                true
            }
        }
        findPreference<SwitchPreferenceCompat>("arfox_perf_stop_animated_images")?.apply {
            isChecked = settings.arfoxPerfStopAnimatedImages
            setOnPreferenceChangeListener { _, newValue ->
                val enabled = newValue as? Boolean ?: return@setOnPreferenceChangeListener false
                settings.arfoxPerfStopAnimatedImages = enabled
                ArfoxPerformancePrefs.applyStopAnimatedImages(enabled)
                true
            }
        }
        findPreference<SwitchPreferenceCompat>("arfox_perf_reduce_motion")?.apply {
            isChecked = settings.arfoxPerfReduceMotion
            setOnPreferenceChangeListener { _, newValue ->
                val enabled = newValue as? Boolean ?: return@setOnPreferenceChangeListener false
                settings.arfoxPerfReduceMotion = enabled
                ArfoxPerformancePrefs.applyReduceMotion(enabled)
                true
            }
        }
        findPreference<SwitchPreferenceCompat>("arfox_perf_disable_webgl")?.apply {
            isChecked = settings.arfoxPerfDisableWebgl
            setOnPreferenceChangeListener { _, newValue ->
                val enabled = newValue as? Boolean ?: return@setOnPreferenceChangeListener false
                settings.arfoxPerfDisableWebgl = enabled
                ArfoxPerformancePrefs.applyDisableWebgl(enabled)
                true
            }
        }
        findPreference<SwitchPreferenceCompat>("arfox_perf_cap_frame_rate")?.apply {
            isChecked = settings.arfoxPerfCapFrameRate
            setOnPreferenceChangeListener { _, newValue ->
                val enabled = newValue as? Boolean ?: return@setOnPreferenceChangeListener false
                settings.arfoxPerfCapFrameRate = enabled
                ArfoxPerformancePrefs.applyCapFrameRate(enabled)
                true
            }
        }
        findPreference<SwitchPreferenceCompat>("arfox_perf_fission_disabled")?.apply {
            isChecked = settings.arfoxPerfFissionDisabled
            setOnPreferenceChangeListener { _, newValue ->
                val disabled = newValue as? Boolean ?: return@setOnPreferenceChangeListener false
                settings.arfoxPerfFissionDisabled = disabled
                Toast.makeText(
                    requireContext(),
                    R.string.arfox_pref_restart_required_toast,
                    Toast.LENGTH_SHORT,
                ).show()
                true
            }
        }
    }

    override fun onPreferenceTreeClick(preference: Preference): Boolean {
        when (preference.key) {
            resources.getString(R.string.pref_key_website_pull_to_refresh) -> {
                PullToRefreshInBrowser.enabled.set(requireComponents.settings.isPullToRefreshEnabledInBrowser)
            }
            resources.getString(R.string.pref_key_dynamic_toolbar) -> {
                CustomizationSettings.dynamicToolbar.set(requireComponents.settings.isDynamicToolbarEnabled)
            }
            resources.getString(R.string.pref_key_customize_menu) -> {
                CustomizeMenu.launched.record(CustomizeMenu.LaunchedExtra(source = "settings"))
                nav(
                    id = R.id.customizationFragment,
                    directions = CustomizationFragmentDirections.actionCustomizationFragmentToCustomizeMenuFragment(),
                )
            }
        }
        return super.onPreferenceTreeClick(preference)
    }

    companion object {
        enum class Position {
            TOP,
            BOTTOM,
        }
    }
}

/** Retained as an empty provider because stock toolbar shortcut pickers were removed for Ardia's dock. */
object ToolbarShortcutSettingsSearchProvider : SettingsSearchProvider {
    override fun getSearchItems(context: Context): List<SettingsSearchItem> = emptyList()
}
