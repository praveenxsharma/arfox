/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.gecko

import mozilla.components.concept.engine.Engine
import mozilla.components.concept.engine.webextension.EnableSource
import mozilla.components.concept.engine.webextension.WebExtension
import mozilla.components.support.base.log.logger.Logger

/**
 * Manages ARFOX's built-in clean-room Page Visibility helper extension so media platforms keep
 * playing in the background alongside Fenix's existing MediaSession foreground service.
 */
object ArfoxBackgroundPlayExtension {
    private const val EXTENSION_ID = "background-audio@arfox.overengineer.com"
    private const val EXTENSION_URL = "resource://android/assets/extensions/arfox-background-play/"
    private val logger = Logger("ArfoxBackgroundPlay")

    @Volatile
    private var installedExtension: WebExtension? = null

    /** Installs the built-in extension when enabled or updates its enabled state cleanly. */
    fun sync(engine: Engine, enabled: Boolean) {
        val existing = installedExtension
        if (existing != null) {
            setEnabled(engine, existing, enabled)
            return
        }
        if (!enabled) return
        engine.installBuiltInWebExtension(
            id = EXTENSION_ID,
            url = EXTENSION_URL,
            onSuccess = { ext ->
                installedExtension = ext
                setEnabled(engine, ext, true)
            },
            onError = { error ->
                logger.warn("Failed to install background audio extension", error)
            },
        )
    }

    private fun setEnabled(engine: Engine, extension: WebExtension, enabled: Boolean) {
        val action = if (enabled) engine::enableWebExtension else engine::disableWebExtension
        action(
            extension,
            EnableSource.USER,
            { updated -> installedExtension = updated },
            { error -> logger.warn("Failed to toggle background audio extension", error) },
        )
    }
}
