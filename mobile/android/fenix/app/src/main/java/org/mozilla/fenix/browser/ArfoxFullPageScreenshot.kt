/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.browser

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.view.View
import android.widget.Toast
import androidx.lifecycle.LifecycleCoroutineScope
import com.google.android.material.snackbar.Snackbar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mozilla.components.concept.engine.EngineView
import org.mozilla.fenix.R

/** Lightweight event channel between the browser `•••` menu and the active [BaseBrowserFragment]. */
internal object ArfoxScreenshotTrigger {
    val requests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
}

/**
 * Saves a full-page scrolling screenshot using GeckoView's built-in [EngineView.captureFullPage]
 * API, streaming PNG bytes straight to MediaStore and recycling the bitmap immediately.
 */
internal object ArfoxFullPageScreenshot {
    private const val MENU_DISMISS_SETTLE_MS = 220L

    fun captureAndSave(
        context: Context,
        anchorView: View,
        engineView: EngineView,
        scope: LifecycleCoroutineScope,
    ) {
        val appContext = context.applicationContext
        Toast.makeText(appContext, R.string.arfox_screenshot_capturing, Toast.LENGTH_SHORT).show()
        scope.launch(Dispatchers.Main) {
            delay(MENU_DISMISS_SETTLE_MS)
            engineView.captureFullPage { bitmap ->
                if (bitmap == null) {
                    Toast.makeText(appContext, R.string.arfox_screenshot_failed, Toast.LENGTH_SHORT).show()
                    return@captureFullPage
                }
                scope.launch {
                    val savedUri = withContext(Dispatchers.IO) { saveBitmapToPictures(appContext, bitmap) }
                    if (savedUri != null) {
                        Snackbar.make(anchorView, R.string.arfox_screenshot_saved, Snackbar.LENGTH_LONG)
                            .setAction(R.string.arfox_screenshot_share) {
                                shareScreenshot(anchorView.context, savedUri)
                            }
                            .show()
                    } else {
                        Toast.makeText(appContext, R.string.arfox_screenshot_failed, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun saveBitmapToPictures(context: Context, bitmap: Bitmap): Uri? {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "Arfox_$timestamp.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Arfox")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        return try {
            if (uri == null) return null
            val stream = resolver.openOutputStream(uri)
                ?: run {
                    try {
                        resolver.delete(uri, null, null)
                    } catch (_: Throwable) {
                        // Best-effort cleanup of the pending MediaStore row.
                    }
                    return null
                }
            stream.use { output ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                    throw IllegalStateException("PNG compression returned false")
                }
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        } catch (_: Throwable) {
            if (uri != null) {
                try {
                    resolver.delete(uri, null, null)
                } catch (_: Throwable) {
                    // Best-effort cleanup of the pending MediaStore row.
                }
            }
            null
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    private fun shareScreenshot(context: Context, uri: Uri) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.arfox_screenshot_share)))
        } catch (_: Throwable) {
            // Ignore if no share handler is available.
        }
    }
}
