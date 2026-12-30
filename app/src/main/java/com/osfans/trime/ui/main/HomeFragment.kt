/*
 * SPDX-FileCopyrightText: 2015 - 2026 Rime community
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.osfans.trime.ui.main

import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.osfans.trime.BuildConfig
import com.osfans.trime.R
import com.osfans.trime.core.RimeMessage
import com.osfans.trime.daemon.launchOnReady
import com.osfans.trime.data.prefs.AppPrefs
import com.osfans.trime.data.theme.FontManager
import com.osfans.trime.data.userdict.UserDictManager
import com.osfans.trime.ui.common.AppAppearanceHelper
import com.osfans.trime.ui.common.withLoadingDialog
import com.osfans.trime.ui.main.SettingsCardKit.actionRow
import com.osfans.trime.ui.main.SettingsCardKit.cardDivider
import com.osfans.trime.ui.main.SettingsCardKit.colorOf
import com.osfans.trime.ui.main.SettingsCardKit.fontGridSelector
import com.osfans.trime.ui.main.SettingsCardKit.pillButton
import com.osfans.trime.ui.main.SettingsCardKit.roundedBg
import com.osfans.trime.ui.main.SettingsCardKit.sectionTitle
import com.osfans.trime.ui.main.SettingsCardKit.segmentedControl
import com.osfans.trime.ui.main.SettingsCardKit.settingsCard
import com.osfans.trime.ui.main.SettingsCardKit.sliderRow
import com.osfans.trime.ui.main.SettingsCardKit.switchRow
import com.osfans.trime.util.AppUtils
import com.osfans.trime.util.Const
import com.osfans.trime.util.InputMethodUtils
import com.osfans.trime.util.formatDateTime
import com.osfans.trime.util.navigateWithAnim
import com.osfans.trime.util.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import splitties.dimensions.dp

class HomeFragment : Fragment() {
    private val viewModel: MainViewModel by activityViewModels()
    private val prefs = AppPrefs.defaultInstance()

    private var statusDot: View? = null
    private var statusTitle: TextView? = null
    private var statusSubtitle: TextView? = null
    private var setupCtaContainer: LinearLayout? = null
    private var deployButtonLabel: TextView? = null
    private var schemaRowSubtitle: TextView? = null
    private var fontGridHandle: SettingsCardKit.FontGridHandle? = null

    private val presetFonts = listOf(
        AppPrefs.Appearance.KeyboardFont.SYSTEM,
        AppPrefs.Appearance.KeyboardFont.MISANS,
        AppPrefs.Appearance.KeyboardFont.LXGW_WENKAI,
        AppPrefs.Appearance.KeyboardFont.SOURCE_HAN_SERIF,
    )

    private var pendingDictName: String? = null
    private var isDeploying = false

    private val exportDictLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
            val dictName = pendingDictName ?: return@registerForActivityResult
            uri ?: return@registerForActivityResult
            val ctx = requireContext()
            lifecycleScope.withLoadingDialog(ctx) {
                val res =
                    withContext(Dispatchers.IO) {
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            UserDictManager.exportUserDict(out, dictName, "$dictName.txt")
                        } ?: Result.failure(Exception("Cannot open output stream"))
                    }
                res.onSuccess { count ->
                    ctx.toast(getString(R.string.exported_n_entries, count))
                }.onFailure { err ->
                    ctx.toast(err)
                }
            }
        }

    private val importDictLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            val dictName = pendingDictName ?: return@registerForActivityResult
            uri ?: return@registerForActivityResult
            val ctx = requireContext()
            lifecycleScope.withLoadingDialog(ctx) {
                val res =
                    withContext(Dispatchers.IO) {
                        ctx.contentResolver.openInputStream(uri)?.use { input ->
                            UserDictManager.importUserDict(input, dictName, "$dictName.txt")
                        } ?: Result.failure(Exception("Cannot open input stream"))
                    }
                res.onSuccess { count ->
                    ctx.toast(getString(R.string.import_n_entries, count))
                }.onFailure { err ->
                    ctx.toast(err)
                }
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val ctx = requireContext()
        val content = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, ctx.dp(4), 0, ctx.dp(28))

            // 1. Hero 状态与快捷操作卡片
            addView(buildHeroCard())

            // 2. 输入与方案
            addView(ctx.sectionTitle(getString(R.string.section_input_schema)))
            addView(
                ctx.settingsCard {
                    val schemaRow = ctx.actionRow(
                        iconRes = R.drawable.ic_round_view_list_24,
                        iconTintRes = R.color.accentColor,
                        iconBgRes = R.color.accentTintBg,
                        title = getString(R.string.schemata),
                        subtitle = getString(R.string.loading),
                    ) {
                        findNavController().navigateWithAnim(NavigationRoute.SchemaList)
                    }
                    schemaRowSubtitle = schemaRow.subtitleView
                    addView(schemaRow.root)

                    addView(ctx.cardDivider())
                    addView(
                        ctx.switchRow(
                            title = getString(R.string.ascii_switch_tips),
                            checked = prefs.keyboard.asciiSwitchTips.getValue(),
                        ) { enabled ->
                            prefs.keyboard.asciiSwitchTips.setValue(enabled)
                        },
                    )

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        addView(ctx.cardDivider())
                        addView(
                            ctx.switchRow(
                                title = getString(R.string.inline_suggestions),
                                checked = prefs.keyboard.inlineSuggestions.getValue(),
                            ) { enabled ->
                                prefs.keyboard.inlineSuggestions.setValue(enabled)
                            },
                        )
                    }
                },
            )

            // 3. 外观与手感
            addView(ctx.sectionTitle(getString(R.string.section_keyboard_appearance)))
            addView(
                ctx.settingsCard {
                    // 外观深浅色（同时作用于 App 和 MyRime 键盘）
                    addView(
                        LinearLayout(ctx).apply {
                            orientation = LinearLayout.VERTICAL
                            setPadding(ctx.dp(16), ctx.dp(14), ctx.dp(16), ctx.dp(14))
                            addView(
                                TextView(ctx).apply {
                                    text = getString(R.string.ui_mode)
                                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
                                    setTextColor(ctx.colorOf(R.color.textPrimary))
                                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                                },
                            )
                            addView(
                                TextView(ctx).apply {
                                    text = getString(R.string.ui_mode_hint)
                                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                                    setTextColor(ctx.colorOf(R.color.textSecondary))
                                    layoutParams = LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT,
                                    ).apply {
                                        topMargin = ctx.dp(2)
                                        bottomMargin = ctx.dp(10)
                                    }
                                },
                            )
                            val modes = listOf(
                                AppPrefs.Appearance.UiMode.AUTO,
                                AppPrefs.Appearance.UiMode.LIGHT,
                                AppPrefs.Appearance.UiMode.DARK,
                            )
                            val labels = listOf(
                                getString(R.string.ui_mode_auto),
                                getString(R.string.light),
                                getString(R.string.dark),
                            )
                            val currentIdx = modes.indexOf(prefs.appearance.uiMode.getValue()).coerceAtLeast(0)
                            addView(
                                ctx.segmentedControl(labels, currentIdx) { selectedIdx ->
                                    val selectedMode = modes[selectedIdx]
                                    prefs.appearance.uiMode.setValue(selectedMode)
                                    AppAppearanceHelper.applyNightMode(selectedMode)
                                },
                            )
                        },
                    )

                    addView(ctx.cardDivider())
                    // 语言切换（默认中文 + English）
                    addView(
                        LinearLayout(ctx).apply {
                            orientation = LinearLayout.VERTICAL
                            setPadding(ctx.dp(16), ctx.dp(14), ctx.dp(16), ctx.dp(14))
                            addView(
                                TextView(ctx).apply {
                                    text = getString(R.string.app_language)
                                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
                                    setTextColor(ctx.colorOf(R.color.textPrimary))
                                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                                    layoutParams = LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT,
                                    ).apply {
                                        bottomMargin = ctx.dp(10)
                                    }
                                },
                            )
                            val langs = listOf(
                                AppPrefs.Appearance.AppLanguage.ZH,
                                AppPrefs.Appearance.AppLanguage.EN,
                            )
                            val langLabels = listOf("中文", "English")
                            val currentLangIdx = langs.indexOf(prefs.appearance.appLanguage.getValue()).coerceAtLeast(0)
                            addView(
                                ctx.segmentedControl(langLabels, currentLangIdx) { selectedIdx ->
                                    val selectedLang = langs[selectedIdx]
                                    prefs.appearance.appLanguage.setValue(selectedLang)
                                    AppAppearanceHelper.setLanguage(ctx, selectedLang)
                                },
                            )
                        },
                    )

                    addView(ctx.cardDivider())
                    // 键盘字体（内置预设：系统默认 / MiSans / 霞鹜文楷 / 思源宋体）
                    addView(
                        LinearLayout(ctx).apply {
                            orientation = LinearLayout.VERTICAL
                            setPadding(ctx.dp(16), ctx.dp(14), ctx.dp(16), ctx.dp(14))
                            addView(
                                TextView(ctx).apply {
                                    text = getString(R.string.keyboard_font)
                                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
                                    setTextColor(ctx.colorOf(R.color.textPrimary))
                                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                                },
                            )
                            addView(
                                TextView(ctx).apply {
                                    text = getString(R.string.keyboard_font_hint)
                                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                                    setTextColor(ctx.colorOf(R.color.textSecondary))
                                    layoutParams = LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT,
                                    ).apply {
                                        topMargin = ctx.dp(2)
                                        bottomMargin = ctx.dp(10)
                                    }
                                },
                            )
                            val sample = getString(R.string.font_preview_sample)
                            val fontItems = listOf(
                                SettingsCardKit.FontOptionItem(getString(R.string.font_system), sample),
                                SettingsCardKit.FontOptionItem(getString(R.string.font_misans), sample),
                                SettingsCardKit.FontOptionItem(getString(R.string.font_lxgw_wenkai), sample),
                                SettingsCardKit.FontOptionItem(getString(R.string.font_source_han_serif), sample),
                            )
                            val currentFontIdx = presetFonts.indexOf(prefs.appearance.keyboardFont.getValue()).coerceAtLeast(0)
                            val handle = ctx.fontGridSelector(fontItems, currentFontIdx) { selectedIdx ->
                                prefs.appearance.keyboardFont.setValue(presetFonts[selectedIdx])
                            }
                            fontGridHandle = handle
                            addView(handle.root)
                        },
                    )

                    addView(ctx.cardDivider())
                    // 键盘高度滑块
                    addView(
                        ctx.sliderRow(
                            title = getString(R.string.keyboard_height_scale),
                            subtitle = getString(R.string.keyboard_height_hint),
                            min = AppPrefs.Keyboard.KEYBOARD_HEIGHT_SCALE_MIN,
                            max = AppPrefs.Keyboard.KEYBOARD_HEIGHT_SCALE_MAX,
                            step = 1,
                            value = prefs.keyboard.keyboardHeightScale.getValue(),
                            valueFormatter = { "$it%" },
                        ) { scale ->
                            prefs.keyboard.keyboardHeightScale.setValue(scale)
                        },
                    )

                    addView(ctx.cardDivider())
                    // 按键振动 + 条件展开振动时长
                    val vibrateDurationRow = ctx.sliderRow(
                        title = getString(R.string.vibration_duration),
                        min = 0,
                        max = 60,
                        step = 5,
                        value = prefs.keyboard.vibrationDuration.getValue(),
                        startIndentDp = 28,
                        valueFormatter = { if (it == 0) getString(R.string.system_default) else "${it}ms" },
                    ) { ms ->
                        prefs.keyboard.vibrationDuration.setValue(ms)
                    }
                    val vibrateDurationDivider = ctx.cardDivider(startIndentDp = 28)
                    val vibrateOn = prefs.keyboard.vibrateOnKeyPress.getValue()
                    vibrateDurationRow.isVisible = vibrateOn
                    vibrateDurationDivider.isVisible = vibrateOn
                    addView(
                        ctx.switchRow(
                            title = getString(R.string.vibrate_on_key_press),
                            checked = vibrateOn,
                        ) { enabled ->
                            prefs.keyboard.vibrateOnKeyPress.setValue(enabled)
                            vibrateDurationDivider.isVisible = enabled
                            vibrateDurationRow.isVisible = enabled
                        },
                    )
                    addView(vibrateDurationDivider)
                    addView(vibrateDurationRow)

                    addView(ctx.cardDivider())
                    // 按键音效 + 条件展开音量
                    val soundVolumeRow = ctx.sliderRow(
                        title = getString(R.string.sound_volume),
                        min = 0,
                        max = 100,
                        step = 5,
                        value = prefs.keyboard.soundVolume.getValue(),
                        startIndentDp = 28,
                        valueFormatter = { if (it == 0) getString(R.string.system_default) else "$it%" },
                    ) { vol ->
                        prefs.keyboard.soundVolume.setValue(vol)
                    }
                    val soundVolumeDivider = ctx.cardDivider(startIndentDp = 28)
                    val soundOn = prefs.keyboard.soundOnKeyPress.getValue()
                    soundVolumeRow.isVisible = soundOn
                    soundVolumeDivider.isVisible = soundOn
                    addView(
                        ctx.switchRow(
                            title = getString(R.string.sound_on_keypress),
                            checked = soundOn,
                        ) { enabled ->
                            prefs.keyboard.soundOnKeyPress.setValue(enabled)
                            soundVolumeDivider.isVisible = enabled
                            soundVolumeRow.isVisible = enabled
                        },
                    )
                    addView(soundVolumeDivider)
                    addView(soundVolumeRow)
                },
            )

            // 4. 剪贴板与常用语
            addView(ctx.sectionTitle(getString(R.string.section_clipboard)))
            addView(
                ctx.settingsCard {
                    val clipOn = prefs.clipboard.clipboardListening.getValue()
                    val suggestionDivider = ctx.cardDivider(startIndentDp = 28)
                    val suggestionRow = ctx.switchRow(
                        title = getString(R.string.clipboard_suggestion),
                        checked = prefs.clipboard.clipboardSuggestion.getValue(),
                        startIndentDp = 28,
                    ) { enabled ->
                        prefs.clipboard.clipboardSuggestion.setValue(enabled)
                    }
                    val returnDivider = ctx.cardDivider(startIndentDp = 28)
                    val returnRow = ctx.switchRow(
                        title = getString(R.string.clipboard_return_after_paste),
                        checked = prefs.clipboard.clipboardReturnAfterPaste.getValue(),
                        startIndentDp = 28,
                    ) { enabled ->
                        prefs.clipboard.clipboardReturnAfterPaste.setValue(enabled)
                    }
                    val limitDivider = ctx.cardDivider(startIndentDp = 28)
                    lateinit var limitHandle: SettingsCardKit.ActionRowHandle
                    limitHandle = ctx.actionRow(
                        iconRes = R.drawable.ic_clipboard_24,
                        iconTintRes = R.color.accentColor,
                        iconBgRes = R.color.accentTintBg,
                        title = getString(R.string.clipboard_limit),
                        trailingText = getString(R.string.clipboard_limit_format, prefs.clipboard.clipboardLimit.getValue()),
                    ) {
                        showClipboardLimitDialog { newLimit ->
                            prefs.clipboard.clipboardLimit.setValue(newLimit)
                            limitHandle.trailingView.text = getString(R.string.clipboard_limit_format, newLimit)
                        }
                    }

                    fun updateClipChildrenVisibility(enabled: Boolean) {
                        suggestionDivider.isVisible = enabled
                        suggestionRow.isVisible = enabled
                        returnDivider.isVisible = enabled
                        returnRow.isVisible = enabled
                        limitDivider.isVisible = enabled
                        limitHandle.root.isVisible = enabled
                    }

                    updateClipChildrenVisibility(clipOn)
                    addView(
                        ctx.switchRow(
                            title = getString(R.string.clipboard_listening),
                            subtitle = getString(R.string.clipboard_hint),
                            checked = clipOn,
                        ) { enabled ->
                            prefs.clipboard.clipboardListening.setValue(enabled)
                            updateClipChildrenVisibility(enabled)
                        },
                    )
                    addView(suggestionDivider)
                    addView(suggestionRow)
                    addView(returnDivider)
                    addView(returnRow)
                    addView(limitDivider)
                    addView(limitHandle.root)
                },
            )

            // 5. 数据与排错
            addView(ctx.sectionTitle(getString(R.string.section_data_debug)))
            addView(
                ctx.settingsCard {
                    val backupRow = ctx.actionRow(
                        iconRes = R.drawable.ic_baseline_book_24,
                        iconTintRes = R.color.successColor,
                        iconBgRes = R.color.successTintBg,
                        title = getString(R.string.user_dict_backup),
                        subtitle = getString(R.string.user_dict_backup_hint),
                    ) {
                        showUserDictBackupMenu()
                    }
                    addView(backupRow.root)

                    addView(ctx.cardDivider())
                    val logRow = ctx.actionRow(
                        iconRes = R.drawable.ic_baseline_list_alt_24,
                        iconTintRes = R.color.warningColor,
                        iconBgRes = R.color.warningTintBg,
                        title = getString(R.string.real_time_logs),
                        subtitle = getString(R.string.real_time_logs_hint),
                    ) {
                        AppUtils.launchLogActivity(ctx)
                    }
                    addView(logRow.root)
                },
            )

            // 6. 极简页脚
            addView(
                TextView(ctx).apply {
                    text = "${getString(R.string.trime_app_name)} · v${BuildConfig.BUILD_VERSION_NAME} · MyRimeConfig"
                    gravity = Gravity.CENTER
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                    setTextColor(ctx.colorOf(R.color.textTertiary))
                    setPadding(ctx.dp(16), ctx.dp(24), ctx.dp(16), ctx.dp(8))
                    setOnClickListener { showBuildInfoDialog() }
                },
            )
        }

        return ScrollView(ctx).apply {
            id = R.id.home_scroll_view
            isVerticalScrollBarEnabled = false
            clipToPadding = false
            addView(content)
            ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
                val nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
                v.setPadding(0, 0, 0, nav.bottom)
                insets
            }
        }
    }

    private fun buildHeroCard(): LinearLayout {
        val ctx = requireContext()
        val dot = View(ctx).apply {
            val size = ctx.dp(10)
            layoutParams = LinearLayout.LayoutParams(size, size).apply {
                marginEnd = ctx.dp(8)
            }
        }
        val title = TextView(ctx).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setTextColor(ctx.colorOf(R.color.textPrimary))
            paint.isFakeBoldText = true
        }
        val subtitle = TextView(ctx).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(ctx.colorOf(R.color.textSecondary))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = ctx.dp(4)
            }
        }
        val ctaContainer = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = ctx.dp(14)
            }
        }

        statusDot = dot
        statusTitle = title
        statusSubtitle = subtitle
        setupCtaContainer = ctaContainer

        val deployBtn = ctx.pillButton(
            iconRes = R.drawable.ic_baseline_refresh_reversed_24,
            text = getString(R.string.redeploy),
            primary = false,
        ) {
            if (isDeploying) return@pillButton
            isDeploying = true
            deployButtonLabel?.text = getString(R.string.deploy_progress)
            viewModel.rime.launchOnReady { it.deploy() }
        }.also { btn ->
            deployButtonLabel = btn.getChildAt(1) as? TextView
        }

        val testBtn = ctx.pillButton(
            iconRes = R.drawable.ic_baseline_keyboard_24,
            text = getString(R.string.test_input),
            primary = false,
        ) {
            (activity as? MainActivity)?.showTestInputPanel()
        }

        return LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBg(ctx.colorOf(R.color.cardSurface), ctx.dp(20f))
            setPadding(ctx.dp(18), ctx.dp(18), ctx.dp(18), ctx.dp(18))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                setMargins(ctx.dp(16), ctx.dp(8), ctx.dp(16), 0)
            }

            addView(
                LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    addView(dot)
                    addView(title)
                },
            )
            addView(subtitle)
            addView(ctaContainer)

            addView(
                LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                    ).apply {
                        topMargin = ctx.dp(14)
                    }
                    addView(
                        testBtn,
                        LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                            marginEnd = ctx.dp(6)
                        },
                    )
                    addView(
                        deployBtn,
                        LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                            marginStart = ctx.dp(6)
                        },
                    )
                },
            )
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        refreshStatus()
        fontGridHandle?.let { handle ->
            viewLifecycleOwner.lifecycleScope.launch {
                val typefaces = withContext(Dispatchers.IO) {
                    presetFonts.map { FontManager.getPresetTypeface(it) }
                }
                typefaces.forEachIndexed { idx, tf ->
                    handle.titleViews.getOrNull(idx)?.typeface = tf
                    handle.previewViews.getOrNull(idx)?.typeface = tf
                }
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.rime.run { messageFlow }.collect { msg ->
                if (msg is RimeMessage.DeployMessage) {
                    when (msg.data) {
                        RimeMessage.DeployMessage.State.Start -> {
                            isDeploying = true
                            deployButtonLabel?.text = getString(R.string.deploy_progress)
                        }
                        RimeMessage.DeployMessage.State.Success -> {
                            isDeploying = false
                            deployButtonLabel?.text = getString(R.string.redeploy)
                            refreshSchemaSummary()
                            context?.toast(R.string.deploy_finish)
                        }
                        RimeMessage.DeployMessage.State.Failure -> {
                            isDeploying = false
                            deployButtonLabel?.text = getString(R.string.redeploy)
                            context?.toast(R.string.deploy_failure)
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    fun refreshStatus() {
        val ctx = context ?: return
        val enabled = InputMethodUtils.checkIsTrimeEnabled()
        val selected = InputMethodUtils.checkIsTrimeSelected()

        setupCtaContainer?.removeAllViews()
        when {
            !enabled -> {
                statusDot?.background = roundedBg(ctx.colorOf(R.color.warningColor), ctx.dp(5f))
                statusTitle?.text = getString(R.string.status_not_enabled)
                statusSubtitle?.text = getString(R.string.status_not_enabled_hint)
                setupCtaContainer?.isVisible = true
                setupCtaContainer?.addView(
                    ctx.pillButton(R.drawable.ic_baseline_settings_24, getString(R.string.action_enable_ime), primary = true) {
                        InputMethodUtils.showImeEnablerActivity(ctx)
                    },
                )
            }
            !selected -> {
                statusDot?.background = roundedBg(ctx.colorOf(R.color.accentColor), ctx.dp(5f))
                statusTitle?.text = getString(R.string.status_not_selected)
                statusSubtitle?.text = getString(R.string.status_not_selected_hint)
                setupCtaContainer?.isVisible = true
                setupCtaContainer?.addView(
                    ctx.pillButton(R.drawable.ic_baseline_keyboard_24, getString(R.string.action_select_ime), primary = true) {
                        InputMethodUtils.showImePicker()
                    },
                )
            }
            else -> {
                statusDot?.background = roundedBg(ctx.colorOf(R.color.successColor), ctx.dp(5f))
                statusTitle?.text = getString(R.string.status_ready)
                setupCtaContainer?.isVisible = false
            }
        }
        refreshSchemaSummary()
    }

    private fun refreshSchemaSummary() {
        viewLifecycleOwner.lifecycleScope.launch {
            val (enabledNames, currentName) =
                viewModel.rime.runOnReady {
                    val availableById = availableSchemata().associateBy { it.id }
                    val enabled = enabledSchemata().map { item ->
                        availableById[item.id]?.name?.ifEmpty { item.id }
                            ?: item.name.ifEmpty { item.id }
                    }
                    val current = statusCached.schemaName.ifEmpty { enabled.firstOrNull().orEmpty() }
                    enabled to current
                }
            schemaRowSubtitle?.text =
                if (enabledNames.isEmpty()) {
                    getString(R.string.no_schema_to_select)
                } else {
                    enabledNames.joinToString(getString(R.string.schema_list_separator))
                }
            if (InputMethodUtils.checkIsTrimeSelected() && currentName.isNotEmpty()) {
                statusSubtitle?.text = getString(R.string.status_current_schema, currentName)
            }
        }
    }

    private fun showClipboardLimitDialog(onPicked: (Int) -> Unit) {
        val ctx = requireContext()
        val options = intArrayOf(10, 20, 50, 100)
        val labels = options.map { getString(R.string.clipboard_limit_format, it) }.toTypedArray()
        val current = prefs.clipboard.clipboardLimit.getValue()
        val checkedIdx = options.indexOf(current).coerceAtLeast(0)
        AlertDialog.Builder(ctx)
            .setTitle(R.string.clipboard_limit)
            .setSingleChoiceItems(labels, checkedIdx) { dialog, which ->
                onPicked(options[which])
                dialog.dismiss()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showUserDictBackupMenu() {
        val ctx = requireContext()
        val actions = arrayOf(
            getString(R.string.export_user_dict),
            getString(R.string.import_user_dict),
            getString(R.string.sync_user_data_immediately),
        )
        AlertDialog.Builder(ctx)
            .setTitle(R.string.user_dict_backup)
            .setItems(actions) { _, which ->
                when (which) {
                    0 -> pickUserDict { dictName ->
                        pendingDictName = dictName
                        exportDictLauncher.launch("$dictName.txt")
                    }
                    1 -> pickUserDict { dictName ->
                        pendingDictName = dictName
                        importDictLauncher.launch(arrayOf("text/plain", "*/*"))
                    }
                    2 -> {
                        viewModel.rime.launchOnReady { api ->
                            val ok = api.syncUserData()
                            withContext(Dispatchers.Main) {
                                ctx.toast(if (ok) R.string.success else R.string.failure)
                            }
                        }
                    }
                }
            }
            .show()
    }

    private fun pickUserDict(onPicked: (String) -> Unit) {
        val ctx = requireContext()
        lifecycleScope.launch {
            val dicts = withContext(Dispatchers.IO) {
                viewModel.rime.runOnReady { UserDictManager.getUserDictList() }
            }
            if (dicts.isEmpty()) {
                ctx.toast(R.string.no_user_dict_found)
                return@launch
            }
            if (dicts.size == 1) {
                onPicked(dicts[0])
                return@launch
            }
            AlertDialog.Builder(ctx)
                .setTitle(R.string.select_user_dict)
                .setItems(dicts) { _, which ->
                    onPicked(dicts[which])
                }
                .show()
        }
    }

    private fun showBuildInfoDialog() {
        val ctx = requireContext()
        val message = buildString {
            appendLine("${getString(R.string.current_version)}: ${Const.VERSION_NAME}")
            appendLine("${getString(R.string.librime_version)}: ${BuildConfig.LIBRIME_VERSION}")
            appendLine("${getString(R.string.opencc_version)}: ${BuildConfig.OPENCC_VERSION}")
            append(
                getString(
                    R.string.build_info_format,
                    BuildConfig.BUILDER,
                    BuildConfig.BUILD_COMMIT_HASH,
                    formatDateTime(BuildConfig.BUILD_TIMESTAMP),
                ),
            )
        }
        AlertDialog.Builder(ctx)
            .setTitle(R.string.trime_app_name)
            .setMessage(message)
            .setPositiveButton(R.string.ok, null)
            .show()
    }
}
