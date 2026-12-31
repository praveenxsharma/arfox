/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.gecko

import android.net.Uri
import java.util.Locale
import org.mozilla.fenix.utils.Settings
import org.mozilla.geckoview.GeckoPreferenceController

/**
 * Clean-room GeckoView preference helpers for ARFOX's telemetry opt-out defaults,
 * optional Performance Boost toggles, and short-video pull-to-refresh guards.
 */
object ArfoxPerformancePrefs {
    private const val CAP_FRAME_RATE_FPS = 30

    private val telemetryOffBooleans =
        listOf(
            "datareporting.healthreport.service.enabled",
            "datareporting.healthreport.uploadEnabled",
            "datareporting.policy.dataSubmissionEnabled",
            "datareporting.usage.uploadEnabled",
            "toolkit.telemetry.enabled",
            "toolkit.telemetry.unified",
            "toolkit.telemetry.archive.enabled",
            "toolkit.telemetry.newProfilePing.enabled",
            "toolkit.telemetry.shutdownPingSender.enabled",
            "toolkit.telemetry.updatePing.enabled",
            "toolkit.telemetry.bhrPing.enabled",
            "toolkit.telemetry.firstShutdownPing.enabled",
            "toolkit.telemetry.reportingpolicy.firstRun",
            "browser.ping-centre.telemetry",
            "browser.discovery.enabled",
            "browser.search.serpEventTelemetryCategorization.enabled",
            "browser.newtabpage.activity-stream.feeds.telemetry",
            "browser.newtabpage.activity-stream.telemetry",
            "browser.crashReports.unsubmittedCheck.enabled",
            "browser.crashReports.unsubmittedCheck.autoSubmit2",
            "app.shield.optoutstudies.enabled",
            "app.normandy.enabled",
            "nimbus.rollouts.enabled",
            "messaging-system.rsexperimentloader.enabled",
            "security.app_menu.recordEventTelemetry",
        )

    private val telemetryOptOutBooleans =
        listOf(
            "toolkit.telemetry.coverage.opt-out",
            "toolkit.coverage.opt-out",
        )

    private val telemetryOffStrings =
        mapOf(
            "toolkit.telemetry.server" to "data:,",
            "toolkit.telemetry.server_owner" to "",
            "toolkit.coverage.endpoint.base" to "",
            "datareporting.healthreport.about.reportUrl" to "",
        )

    /** Applies quiet telemetry defaults and any enabled user performance switches. */
    fun applyAll(settings: Settings) {
        applyTelemetryDefaults()
        applyReduceBlur(settings.arfoxPerfReduceBlur)
        applyStopAnimatedImages(settings.arfoxPerfStopAnimatedImages)
        applyReduceMotion(settings.arfoxPerfReduceMotion)
        applyDisableWebgl(settings.arfoxPerfDisableWebgl)
        applyCapFrameRate(settings.arfoxPerfCapFrameRate)
    }

    /** Disables optional Mozilla background telemetry and experiment loaders. */
    fun applyTelemetryDefaults() {
        telemetryOffBooleans.forEach { setBool(it, false) }
        telemetryOptOutBooleans.forEach { setBool(it, true) }
        telemetryOffStrings.forEach { (pref, value) -> setString(pref, value) }
    }

    fun applyReduceBlur(disabled: Boolean) =
        if (disabled) setBool("layout.css.backdrop-filter.enabled", false)
        else clear("layout.css.backdrop-filter.enabled")

    fun applyStopAnimatedImages(disabled: Boolean) =
        if (disabled) setString("image.animation_mode", "none")
        else clear("image.animation_mode")

    fun applyReduceMotion(enabled: Boolean) =
        if (enabled) setInt("ui.prefersReducedMotion", 1)
        else clear("ui.prefersReducedMotion")

    fun applyDisableWebgl(disabled: Boolean) =
        if (disabled) setBool("webgl.disabled", true)
        else clear("webgl.disabled")

    fun applyCapFrameRate(capped: Boolean) =
        if (capped) setInt("layout.frame_rate", CAP_FRAME_RATE_FPS)
        else clear("layout.frame_rate")

    /** Returns true on vertical short-video feeds where pull-to-refresh fights swipe navigation. */
    fun isShortVideoFeed(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        val path = uri.path.orEmpty().lowercase(Locale.ROOT)
        fun onHost(domain: String) = host == domain || host.endsWith(".$domain")
        return when {
            onHost("youtube.com") -> path.startsWith("/shorts")
            onHost("instagram.com") || onHost("facebook.com") -> path.startsWith("/reel")
            onHost("tiktok.com") ->
                path == "/" ||
                    path.startsWith("/foryou") ||
                    path.startsWith("/following") ||
                    path.startsWith("/explore") ||
                    path.contains("/video/") ||
                    path.contains("/photo/")
            else -> false
        }
    }

    private fun setBool(pref: String, value: Boolean) {
        try {
            GeckoPreferenceController.setGeckoPref(pref, value, GeckoPreferenceController.PREF_BRANCH_USER)
        } catch (_: Throwable) {
            // Ignore unsupported prefs on this GeckoView build.
        }
    }

    private fun setInt(pref: String, value: Int) {
        try {
            GeckoPreferenceController.setGeckoPref(pref, value, GeckoPreferenceController.PREF_BRANCH_USER)
        } catch (_: Throwable) {
            // Ignore unsupported prefs on this GeckoView build.
        }
    }

    private fun setString(pref: String, value: String) {
        try {
            GeckoPreferenceController.setGeckoPref(pref, value, GeckoPreferenceController.PREF_BRANCH_USER)
        } catch (_: Throwable) {
            // Ignore unsupported prefs on this GeckoView build.
        }
    }

    private fun clear(pref: String) {
        try {
            GeckoPreferenceController.clearGeckoUserPref(pref)
        } catch (_: Throwable) {
            // Ignore unsupported prefs on this GeckoView build.
        }
    }
}
