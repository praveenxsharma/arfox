/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.settings

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.DrawableCompat
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceGroup
import androidx.preference.PreferenceGroupAdapter
import androidx.preference.PreferenceScreen
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.color.MaterialColors
import mozilla.components.ui.icons.R as iconsR
import org.mozilla.fenix.R

private const val CARD_OUTER_RADIUS_DP = 20f
private const val CARD_INNER_RADIUS_DP = 4f
private const val CARD_HORIZONTAL_INSET_DP = 12f
private const val CARD_GAP_DP = 2f
private const val ICON_TILE_SIZE_DP = 32f
private const val ICON_TILE_RADIUS_DP = 10f
private const val ICON_INNER_PADDING_DP = 7f
private const val SEARCH_PILL_HEIGHT_DP = 52f
private const val SEARCH_PILL_TAG = "arfox_settings_search_pill"

/** Tonal icon badge pairs matching Ardia's rounded-square Settings category tiles. */
private data class IconTilePalette(val background: Int, val foreground: Int)

private val TILE_GENERAL = IconTilePalette(0xFF344D78.toInt(), 0xFFB8D0FF.toInt())
private val TILE_PASSWORDS = IconTilePalette(0xFF2B4C38.toInt(), 0xFFA8E6BE.toInt())
private val TILE_TABS = IconTilePalette(0xFF4D3F22.toInt(), 0xFFF3D18A.toInt())
private val TILE_APPEARANCE = IconTilePalette(0xFF4D362A.toInt(), 0xFFF2C0A4.toInt())
private val TILE_SEARCH = IconTilePalette(0xFF234857.toInt(), 0xFF9AD8EE.toInt())
private val TILE_EXTENSIONS = IconTilePalette(0xFF333563.toInt(), 0xFFC0C4FF.toInt())
private val TILE_PRIVACY = IconTilePalette(0xFF23474D.toInt(), 0xFF9CE0EA.toInt())
private val TILE_DESTRUCTIVE = IconTilePalette(0xFF4E2A30.toInt(), 0xFFFFB4BC.toInt())
private val TILE_EXPERIMENTAL = IconTilePalette(0xFF432F5C.toInt(), 0xFFDEC2FF.toInt())
private val TILE_NEUTRAL = IconTilePalette(0xFF343942.toInt(), 0xFFD2D6DE.toInt())

/**
 * Draws M3 Expressive segmented tonal cards behind consecutive non-category [Preference] rows
 * without allocating objects inside [onDraw].
 */
internal class ArfoxSegmentedPreferenceDecoration(context: Context) : RecyclerView.ItemDecoration() {
    private val density = context.resources.displayMetrics.density
    private val outerRadius = CARD_OUTER_RADIUS_DP * density
    private val innerRadius = CARD_INNER_RADIUS_DP * density
    private val horizontalInset = (CARD_HORIZONTAL_INSET_DP * density).toInt()
    private val halfGap = (CARD_GAP_DP * density * 0.5f).toInt().coerceAtLeast(1)

    private val backgroundColor = resolveCardColor(context)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = backgroundColor
        style = Paint.Style.FILL
    }
    private val path = Path()
    private val rect = RectF()
    private val radii = FloatArray(8)

    override fun getItemOffsets(
        outRect: Rect,
        view: View,
        parent: RecyclerView,
        state: RecyclerView.State,
    ) {
        val adapter = parent.adapter as? PreferenceGroupAdapter ?: return
        val position = parent.getChildAdapterPosition(view)
        if (position == RecyclerView.NO_POSITION) return
        val pref = adapter.getItem(position)
        if (pref is PreferenceCategory) {
            outRect.set(horizontalInset, (10f * density).toInt(), horizontalInset, (2f * density).toInt())
            return
        }
        val isFirst = position == 0 || adapter.getItem(position - 1) is PreferenceCategory
        val isLast = position == adapter.itemCount - 1 || adapter.getItem(position + 1) is PreferenceCategory
        outRect.set(
            horizontalInset,
            if (isFirst) 0 else halfGap,
            horizontalInset,
            if (isLast) (8f * density).toInt() else halfGap,
        )
    }

    override fun onDraw(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        val adapter = parent.adapter as? PreferenceGroupAdapter ?: return
        for (index in 0 until parent.childCount) {
            val child = parent.getChildAt(index)
            val position = parent.getChildAdapterPosition(child)
            if (position == RecyclerView.NO_POSITION) continue
            val pref = adapter.getItem(position)
            if (pref is PreferenceCategory || pref?.isVisible == false) continue

            val isFirst = position == 0 || adapter.getItem(position - 1) is PreferenceCategory
            val isLast = position == adapter.itemCount - 1 || adapter.getItem(position + 1) is PreferenceCategory
            val topR = if (isFirst) outerRadius else innerRadius
            val bottomR = if (isLast) outerRadius else innerRadius

            radii[0] = topR
            radii[1] = topR
            radii[2] = topR
            radii[3] = topR
            radii[4] = bottomR
            radii[5] = bottomR
            radii[6] = bottomR
            radii[7] = bottomR

            rect.set(
                child.left.toFloat(),
                child.top.toFloat(),
                child.right.toFloat(),
                child.bottom.toFloat(),
            )
            path.reset()
            path.addRoundRect(rect, radii, Path.Direction.CW)
            canvas.drawPath(path, paint)
        }
    }

    private fun resolveCardColor(context: Context): Int {
        val bg = MaterialColors.getColor(
            context,
            android.R.attr.colorBackground,
            Color.rgb(0x12, 0x12, 0x14),
        )
        val isDark = ColorUtils.calculateLuminance(bg) < 0.5
        val fallback = if (isDark) Color.rgb(0x24, 0x24, 0x26) else Color.rgb(0xF2, 0xF2, 0xF7)
        return MaterialColors.getColor(
            context,
            com.google.android.material.R.attr.colorSurfaceContainerHigh,
            fallback,
        )
    }
}

/** Wraps top-level preference icons in rounded-square tinted tiles matching Ardia Settings. */
internal fun applyArfoxSettingsIconTiles(context: Context, screen: PreferenceScreen) {
    val density = context.resources.displayMetrics.density
    val tileSize = (ICON_TILE_SIZE_DP * density).toInt()
    val tileRadius = ICON_TILE_RADIUS_DP * density
    val inset = (ICON_INNER_PADDING_DP * density).toInt()
    val skipKeys = setOf(
        context.getString(R.string.pref_key_account),
        context.getString(R.string.pref_key_sign_in_promo),
        context.getString(R.string.pref_key_account_auth_error),
        context.getString(R.string.pref_key_account_error_card_auth),
    )

    fun walk(group: PreferenceGroup) {
        for (i in 0 until group.preferenceCount) {
            val pref = group.getPreference(i)
            if (pref is PreferenceGroup) {
                walk(pref)
                continue
            }
            val key = pref.key ?: continue
            if (key in skipKeys) continue
            val existing = pref.icon ?: continue
            if (existing is ArfoxIconTileDrawable) continue

            val palette = paletteForKey(context, key)
            val background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = tileRadius
                setColor(palette.background)
            }
            val fg = DrawableCompat.wrap(existing.mutate()).apply {
                DrawableCompat.setTint(this, palette.foreground)
            }
            pref.icon = ArfoxIconTileDrawable(arrayOf(background, fg), tileSize, inset)
        }
    }

    walk(screen)
}

private class ArfoxIconTileDrawable(
    layers: Array<android.graphics.drawable.Drawable>,
    private val tileSize: Int,
    private val iconInset: Int,
) : LayerDrawable(layers) {
    init {
        setLayerInset(1, iconInset, iconInset, iconInset, iconInset)
    }

    override fun getIntrinsicWidth(): Int = tileSize
    override fun getIntrinsicHeight(): Int = tileSize
}

private fun paletteForKey(context: Context, key: String): IconTilePalette = when (key) {
    context.getString(R.string.pref_key_make_default_browser),
    context.getString(R.string.pref_key_language),
    context.getString(R.string.pref_key_accessibility),
    context.getString(R.string.pref_key_translation),
    context.getString(R.string.pref_key_downloads),
    -> TILE_GENERAL

    context.getString(R.string.pref_key_passwords),
    context.getString(R.string.pref_key_credit_cards),
    context.getString(R.string.pref_key_email_masks),
    -> TILE_PASSWORDS

    context.getString(R.string.pref_key_tabs),
    -> TILE_TABS

    context.getString(R.string.pref_key_customize),
    context.getString(R.string.pref_key_home),
    -> TILE_APPEARANCE

    context.getString(R.string.pref_key_search_settings),
    -> TILE_SEARCH

    context.getString(R.string.pref_key_addons),
    context.getString(R.string.pref_key_install_local_addon),
    context.getString(R.string.pref_key_override_amo_collection),
    -> TILE_EXTENSIONS

    context.getString(R.string.pref_key_site_permissions),
    context.getString(R.string.pref_key_tracking_protection_settings),
    context.getString(R.string.pref_key_private_browsing),
    context.getString(R.string.pref_key_https_only_settings),
    context.getString(R.string.pref_key_doh_settings),
    context.getString(R.string.pref_key_ip_protection_settings),
    context.getString(R.string.pref_key_notifications),
    context.getString(R.string.pref_key_local_network_access),
    context.getString(R.string.pref_key_data_choices),
    -> TILE_PRIVACY

    context.getString(R.string.pref_key_delete_browsing_data),
    context.getString(R.string.pref_key_delete_browsing_data_on_quit_preference),
    -> TILE_DESTRUCTIVE

    context.getString(R.string.pref_key_firefox_labs),
    context.getString(R.string.pref_key_page_summaries),
    context.getString(R.string.pref_key_ai_controls),
    context.getString(R.string.pref_key_nimbus_experiments),
    -> TILE_EXPERIMENTAL

    else -> TILE_NEUTRAL
}

/**
 * Attaches Ardia's bottom pill search bar to [SettingsFragment]'s root [ViewGroup], keeping the
 * native RecyclerView unobstructed and launching the existing SettingsSearch destination.
 */
internal fun attachArfoxSettingsSearchPill(rootView: View, onSearchClick: () -> Unit) {
    val container = rootView as? LinearLayout ?: return
    if (container.findViewWithTag<View>(SEARCH_PILL_TAG) != null) return

    val context = container.context
    val density = context.resources.displayMetrics.density
    val bg = MaterialColors.getColor(
        context,
        android.R.attr.colorBackground,
        Color.rgb(0x12, 0x12, 0x14),
    )
    val isDark = ColorUtils.calculateLuminance(bg) < 0.5
    val fillColor = MaterialColors.getColor(
        context,
        com.google.android.material.R.attr.colorSurfaceContainerHigh,
        if (isDark) Color.rgb(0x24, 0x24, 0x26) else Color.rgb(0xF2, 0xF2, 0xF7),
    )
    val borderColor = if (isDark) 0x1AFFFFFF else 0x1A000000
    val contentColor = MaterialColors.getColor(
        context,
        com.google.android.material.R.attr.colorOnSurfaceVariant,
        if (isDark) Color.rgb(0xA1, 0xA1, 0xA6) else Color.rgb(0x52, 0x57, 0x64),
    )

    val pill = LinearLayout(context).apply {
        tag = SEARCH_PILL_TAG
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        isClickable = true
        isFocusable = true
        contentDescription = context.getString(R.string.settings_search_button_content_description)
        val hPad = (18f * density).toInt()
        setPadding(hPad, 0, hPad, 0)
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = SEARCH_PILL_HEIGHT_DP * density * 0.5f
            setColor(fillColor)
            setStroke((1f * density).toInt().coerceAtLeast(1), borderColor)
        }
        setOnClickListener { onSearchClick() }
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            (SEARCH_PILL_HEIGHT_DP * density).toInt(),
        ).apply {
            val hMargin = (16f * density).toInt()
            setMargins(hMargin, (8f * density).toInt(), hMargin, (12f * density).toInt())
        }
    }

    val icon = ImageView(context).apply {
        setImageResource(iconsR.drawable.mozac_ic_search_24)
        setColorFilter(contentColor)
        val size = (20f * density).toInt()
        layoutParams = LinearLayout.LayoutParams(size, size).apply {
            marginEnd = (12f * density).toInt()
        }
    }
    val label = TextView(context).apply {
        text = context.getString(R.string.settings_search_button_content_description)
        setTextColor(contentColor)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        maxLines = 1
    }

    pill.addView(icon)
    pill.addView(label)
    container.addView(pill)
}
