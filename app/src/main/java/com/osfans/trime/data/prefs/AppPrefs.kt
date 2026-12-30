/*
 * SPDX-FileCopyrightText: 2015 - 2025 Rime community
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.osfans.trime.data.prefs

import android.content.SharedPreferences
import androidx.annotation.Keep

/**
 * Helper class for an organized access to the shared preferences.
 */
class AppPrefs(
    private val shared: SharedPreferences,
) {
    private val providers = mutableListOf<PreferenceDelegateProvider>()

    fun <T : PreferenceDelegateProvider> registerProvider(providerF: (SharedPreferences) -> T): T {
        val provider = providerF(shared)
        providers.add(provider)
        return provider
    }

    private fun <T : PreferenceDelegateProvider> T.register() = apply {
        registerProvider { this }
    }

    val internal = Internal(shared)
    val appearance = Appearance(shared).register()
    val keyboard = Keyboard(shared).register()
    val clipboard = Clipboard(shared).register()

    @Keep
    private val onSharedPreferenceChangeListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null) return@OnSharedPreferenceChangeListener
            providers.forEach {
                it.notifyChange(key)
            }
        }

    companion object {
        private var defaultInstance: AppPrefs? = null

        fun initDefault(sharedPreferences: SharedPreferences): AppPrefs {
            val instance = AppPrefs(sharedPreferences)
            defaultInstance = instance
            sharedPreferences.registerOnSharedPreferenceChangeListener(
                defaultInstance().onSharedPreferenceChangeListener,
            )
            return instance
        }

        fun defaultInstance(): AppPrefs = defaultInstance
            ?: throw UninitializedPropertyAccessException(
                """
                    Default preferences not initialized! Make sure to call initDefault()
                    before accessing the default preferences.
                """.trimIndent(),
            )
    }

    class Internal(
        shared: SharedPreferences,
    ) : PreferenceDelegateOwner(shared) {
        companion object {
            const val PID = "general__pid"
        }

        val pid = int(PID, 0)
    }

    class Appearance(
        shared: SharedPreferences,
    ) : PreferenceDelegateOwner(shared) {
        companion object {
            const val UI_MODE = "ui_mode"
            const val APP_LANGUAGE = "app_language"
            const val KEYBOARD_FONT = "keyboard_font"
        }

        enum class UiMode {
            AUTO,
            LIGHT,
            DARK,
        }

        enum class AppLanguage(val languageTag: String) {
            ZH("zh-CN"),
            EN("en"),
        }

        enum class KeyboardFont {
            SYSTEM,
            MISANS,
            LXGW_WENKAI,
            SOURCE_HAN_SERIF,
        }

        val uiMode = enum(UI_MODE, UiMode.AUTO)
        val appLanguage = enum(APP_LANGUAGE, AppLanguage.ZH)
        val keyboardFont = enum(KEYBOARD_FONT, KeyboardFont.SYSTEM)
    }

    class Keyboard(
        shared: SharedPreferences,
    ) : PreferenceDelegateOwner(shared) {
        companion object {
            const val KEYBOARD_HEIGHT_SCALE = "keyboard_height_scale"
            const val KEYBOARD_HEIGHT_SCALE_LAND = "keyboard_height_scale_land"
            const val VIBRATE_ON_KEY_PRESS = "vibrate_on_key_press"
            const val VIBRATION_DURATION = "vibration_duration"
            const val SOUND_ON_KEYPRESS = "sound_on_keypress"
            const val KEY_SOUND_VOLUME = "sound_volume"
            const val ASCII_SWITCH_TIPS = "ascii_switch_tips"
            const val INLINE_SUGGESTIONS = "inline_suggestions"

            const val KEYBOARD_HEIGHT_SCALE_MIN = 70
            const val KEYBOARD_HEIGHT_SCALE_MAX = 150
        }

        val keyboardHeightScale = int(KEYBOARD_HEIGHT_SCALE, 100)
        val keyboardHeightScaleLand = int(KEYBOARD_HEIGHT_SCALE_LAND, 100)
        val vibrateOnKeyPress = bool(VIBRATE_ON_KEY_PRESS, false)
        val vibrationDuration = int(VIBRATION_DURATION, 0)
        val soundOnKeyPress = bool(SOUND_ON_KEYPRESS, false)
        val soundVolume = int(KEY_SOUND_VOLUME, 10)
        val asciiSwitchTips = bool(ASCII_SWITCH_TIPS, true)
        val inlineSuggestions = bool(INLINE_SUGGESTIONS, true)
    }

    class Clipboard(
        shared: SharedPreferences,
    ) : PreferenceDelegateOwner(shared) {
        companion object {
            const val CLIPBOARD_LISTENING = "clipboard_listening"
            const val CLIPBOARD_LIMIT = "clipboard_clipboard_limit"
            const val CLIPBOARD_SUGGESTION = "clipboard_suggestion"
            const val CLIPBOARD_RETURN_AFTER_PASTE = "clipboard_return_after_paste"
        }

        val clipboardListening = bool(CLIPBOARD_LISTENING, true)
        val clipboardLimit = int(CLIPBOARD_LIMIT, 20)
        val clipboardSuggestion = bool(CLIPBOARD_SUGGESTION, true)
        val clipboardReturnAfterPaste = bool(CLIPBOARD_RETURN_AFTER_PASTE, true)
    }
}
