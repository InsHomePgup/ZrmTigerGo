/*
 * SPDX-FileCopyrightText: 2015 - 2025 Rime community
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.osfans.trime.ime.core

import android.graphics.Color
import android.os.Build
import android.view.Window
import androidx.annotation.ColorInt
import androidx.core.view.WindowCompat
import com.osfans.trime.data.theme.ColorManager
import com.osfans.trime.util.ColorUtils
import com.osfans.trime.util.DeviceUtils

class NavigationBarManager {
    private var shouldUpdateNavbarForeground = false
    private var shouldUpdateNavbarBackground = false

    private fun Window.useSystemNavbarBackground(enabled: Boolean) {
        // 35+ enforces edge to edge and we must draw behind navbar
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            WindowCompat.setDecorFitsSystemWindows(this, enabled)
        }
    }

    private fun Window.setNavbarBackgroundColor(
        @ColorInt color: Int,
    ) {
        @Suppress("DEPRECATION")
        navigationBarColor = color
    }

    private fun Window.enforceNavbarContrast(enforced: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            isNavigationBarContrastEnforced = enforced
        }
    }

    fun evaluate(window: Window) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            shouldUpdateNavbarForeground = true
            shouldUpdateNavbarBackground = false
            window.useSystemNavbarBackground(false)
            window.setNavbarBackgroundColor(Color.TRANSPARENT)
            window.enforceNavbarContrast(false)
            // One UI 7.0 (Android 15) does not allow drawing behind navbar
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM && DeviceUtils.isSamsungOneUI) {
                shouldUpdateNavbarBackground = true
            }
        } else {
            shouldUpdateNavbarForeground = true
            shouldUpdateNavbarBackground = true
            window.useSystemNavbarBackground(true)
            window.enforceNavbarContrast(false)
        }
        update(window)
    }

    private fun update(window: Window) {
        val backColor =
            runCatching {
                ColorManager.getColor("back_color")
            }.getOrDefault(Color.BLACK)
        if (shouldUpdateNavbarForeground) {
            WindowCompat
                .getInsetsController(window, window.decorView)
                .isAppearanceLightNavigationBars = !ColorUtils.isContrastedDark(backColor)
        }
        if (shouldUpdateNavbarBackground) {
            window.setNavbarBackgroundColor(backColor)
        }
    }
}
