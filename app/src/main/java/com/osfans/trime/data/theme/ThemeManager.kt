/*
 * SPDX-FileCopyrightText: 2015 - 2026 Rime community
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.osfans.trime.data.theme

import android.content.res.Configuration
import com.osfans.trime.core.Rime
import com.osfans.trime.data.base.DataManager
import com.osfans.trime.util.WeakHashSet
import com.osfans.trime.util.yaml.Yaml
import com.osfans.trime.util.yaml.mapping
import timber.log.Timber
import java.io.File

object ThemeManager {
    const val THEME_ID = "myrime.trime"

    fun interface OnThemeChangeListener {
        fun onThemeChange(theme: Theme)
    }

    private lateinit var _activeTheme: Theme

    /** 主题要等 Rime 就绪后才初始化，在此之前不能访问 [activeTheme] */
    val isInitialized: Boolean
        get() = ::_activeTheme.isInitialized

    var activeTheme: Theme
        get() = _activeTheme
        private set(value) {
            if (::_activeTheme.isInitialized && _activeTheme == value) return
            _activeTheme = value
            fireChange()
        }

    private val onChangeListeners = WeakHashSet<OnThemeChangeListener>()

    fun addOnChangedListener(listener: OnThemeChangeListener) {
        onChangeListeners.add(listener)
    }

    fun removeOnChangedListener(listener: OnThemeChangeListener) {
        onChangeListeners.remove(listener)
    }

    private fun fireChange() {
        onChangeListeners.forEach { it.onThemeChange(_activeTheme) }
    }

    private fun loadTheme(): Theme {
        if (!Rime.deployRimeConfigFile(THEME_ID, "config_version")) {
            Timber.w("Failed to deploy theme config file '$THEME_ID.yaml'")
        }
        val file = File(DataManager.resolveDeployedResourcePath(THEME_ID))
        check(file.exists()) { "Theme file not found for '$THEME_ID': ${file.absolutePath}" }
        val node = Yaml.parseToYamlNode(file.readText())
        val mapping = node.mapping ?: error("Failed to load theme '$THEME_ID': YAML root is not a mapping")
        return Theme.decode(mapping)
    }

    private fun applyTheme(theme: Theme) {
        KeyActionManager.resetCache()
        FontManager.resetCache(theme)
        ColorManager.switchTheme(theme)
    }

    fun init(configuration: Configuration) {
        val theme = loadTheme()
        applyTheme(theme)
        _activeTheme = theme
        ColorManager.init(configuration)
    }

    fun reloadTheme() {
        val theme = loadTheme()
        applyTheme(theme)
        activeTheme = theme
    }
}
