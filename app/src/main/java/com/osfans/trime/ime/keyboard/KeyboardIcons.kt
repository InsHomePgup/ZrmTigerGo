/*
 * SPDX-FileCopyrightText: 2015 - 2026 Rime community
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.osfans.trime.ime.keyboard

import android.content.Context
import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import com.osfans.trime.R

/**
 * 统一的圆角线性矢量图标映射表（SF Symbols / Lucide 风格）。
 * 替代笨重的 Android-Iconics 字体图标库与键帽上的系统 Unicode 字符。
 */
object KeyboardIcons {
    @DrawableRes
    fun resolveIconTag(tag: String): Int? {
        val normalized = tag.removePrefix("ic@").replace('-', '_').lowercase()
        return when (normalized) {
            "arrow_up_bold_outline" -> R.drawable.ic_kb_shift
            "arrow_up_bold" -> R.drawable.ic_kb_shift_on
            "apple_keyboard_caps" -> R.drawable.ic_kb_shift_lock
            "backspace", "backspace_outline" -> R.drawable.ic_kb_backspace
            "keyboard_return" -> R.drawable.ic_kb_return
            "arrow_left" -> R.drawable.ic_kb_arrow_back
            "dots_horizontal", "menu", "view_grid" -> R.drawable.ic_kb_menu
            "keyboard_close", "keyboard_close_outline" -> R.drawable.ic_kb_hide
            "clipboard", "clipboard_text_outline" -> R.drawable.ic_kb_clipboard
            "star", "star_outline", "bookmark", "bookmark_outline" -> R.drawable.ic_kb_star
            "chevron_down" -> R.drawable.ic_kb_chevron_down
            "chevron_up" -> R.drawable.ic_kb_chevron_up
            "cog", "settings" -> R.drawable.ic_kb_settings
            else -> null
        }
    }

    @DrawableRes
    fun resolveKeyLabel(label: String): Int? = when (label) {
        "⇧" -> R.drawable.ic_kb_shift
        "⌫" -> R.drawable.ic_kb_backspace
        "↵" -> R.drawable.ic_kb_return
        "←" -> R.drawable.ic_kb_arrow_back
        else -> if (label.startsWith("ic@")) resolveIconTag(label) else null
    }

    @DrawableRes
    fun resolveToolbarButton(
        style: String,
        action: String,
    ): Int? {
        if (action == "collection_window" && (style == "常用" || style.isEmpty())) {
            return R.drawable.ic_kb_star
        }
        return if (style.startsWith("ic@")) resolveIconTag(style) else null
    }

    fun loadDrawable(
        context: Context,
        @DrawableRes resId: Int,
    ): Drawable? = ContextCompat.getDrawable(context, resId)?.mutate()
}
