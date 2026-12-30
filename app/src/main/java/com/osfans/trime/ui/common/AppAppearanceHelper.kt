/*
 * SPDX-FileCopyrightText: 2015 - 2026 Rime community
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.osfans.trime.ui.common

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.osfans.trime.data.prefs.AppPrefs
import java.util.Locale

object AppAppearanceHelper {
    fun applyNightMode(mode: AppPrefs.Appearance.UiMode) {
        val target = when (mode) {
            AppPrefs.Appearance.UiMode.AUTO -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            AppPrefs.Appearance.UiMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            AppPrefs.Appearance.UiMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
        }
        if (AppCompatDelegate.getDefaultNightMode() != target) {
            AppCompatDelegate.setDefaultNightMode(target)
        }
    }

    /**
     * Initialize per-app locale on startup.
     * On API 33+, if no per-app locale is set yet, default to [AppPrefs.Appearance.appLanguage] (ZH).
     * If the user already chose a locale via system settings or in-app, sync AppPrefs to match.
     */
    fun initLanguage(context: Context, prefs: AppPrefs.Appearance) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            val current = localeManager.applicationLocales
            if (current.isEmpty) {
                localeManager.applicationLocales =
                    LocaleList.forLanguageTags(prefs.appLanguage.getValue().languageTag)
            } else {
                val primaryLang = current[0]?.language
                val synced = if (primaryLang.equals("en", ignoreCase = true)) {
                    AppPrefs.Appearance.AppLanguage.EN
                } else {
                    AppPrefs.Appearance.AppLanguage.ZH
                }
                if (prefs.appLanguage.getValue() != synced) {
                    prefs.appLanguage.setValue(synced)
                }
            }
        } else {
            val desired = LocaleListCompat.forLanguageTags(prefs.appLanguage.getValue().languageTag)
            if (AppCompatDelegate.getApplicationLocales().toLanguageTags() != desired.toLanguageTags()) {
                AppCompatDelegate.setApplicationLocales(desired)
            }
        }
    }

    /**
     * Build a context honoring in-app language and appearance mode for IME views and dialogs.
     */
    fun localizedImeContext(base: Context): Context {
        val prefs = AppPrefs.defaultInstance().appearance
        val locale = Locale.forLanguageTag(prefs.appLanguage.getValue().languageTag)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        when (prefs.uiMode.getValue()) {
            AppPrefs.Appearance.UiMode.LIGHT ->
                config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_NO
            AppPrefs.Appearance.UiMode.DARK ->
                config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_YES
            AppPrefs.Appearance.UiMode.AUTO -> Unit
        }
        return base.createConfigurationContext(config)
    }

    /**
     * Explicitly switch app language from in-app settings.
     */
    fun setLanguage(context: Context, language: AppPrefs.Appearance.AppLanguage) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            val desired = LocaleList.forLanguageTags(language.languageTag)
            if (localeManager.applicationLocales != desired) {
                localeManager.applicationLocales = desired
            }
        } else {
            val desired = LocaleListCompat.forLanguageTags(language.languageTag)
            if (AppCompatDelegate.getApplicationLocales().toLanguageTags() != desired.toLanguageTags()) {
                AppCompatDelegate.setApplicationLocales(desired)
            }
        }
    }
}
