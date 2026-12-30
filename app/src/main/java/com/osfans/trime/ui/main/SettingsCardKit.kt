/*
 * SPDX-FileCopyrightText: 2015 - 2026 Rime community
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.osfans.trime.ui.main

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.view.isVisible
import splitties.dimensions.dp

/**
 * 现代化卡片式设置页 UI 构建工具（浅/深纯色 + 圆角卡片 + 系统蓝强调色）。
 * 全部基于 AppCompat / AndroidX 原生控件与 Drawable 构建，零第三方主题依赖。
 */
object SettingsCardKit {
    fun Context.colorOf(@ColorRes id: Int): Int = ContextCompat.getColor(this, id)

    fun roundedBg(
        fillColor: Int,
        radiusPx: Float,
        strokeWidthPx: Int = 0,
        strokeColor: Int = Color.TRANSPARENT,
    ): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radiusPx
        setColor(fillColor)
        if (strokeWidthPx > 0) {
            setStroke(strokeWidthPx, strokeColor)
        }
    }

    fun Context.rippleBg(
        fillColor: Int,
        radiusDp: Float = 0f,
    ): RippleDrawable {
        val r = dp(radiusDp)
        val content = roundedBg(fillColor, r)
        val mask = roundedBg(Color.WHITE, r)
        return RippleDrawable(
            ColorStateList.valueOf(colorOf(com.osfans.trime.R.color.cardSurfacePressed)),
            content,
            mask,
        )
    }

    fun Context.sectionTitle(
        text: CharSequence,
        topMarginDp: Int = 20,
    ): TextView = TextView(this).apply {
        this.text = text
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        setTextColor(colorOf(com.osfans.trime.R.color.textSecondary))
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        ).apply {
            setMargins(dp(24), dp(topMarginDp), dp(24), dp(8))
        }
    }

    fun Context.settingsCard(
        block: LinearLayout.() -> Unit,
    ): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = roundedBg(
            fillColor = colorOf(com.osfans.trime.R.color.cardSurface),
            radiusPx = dp(16f),
        )
        clipToOutline = true
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        ).apply {
            setMargins(dp(16), 0, dp(16), 0)
        }
        block()
    }

    fun Context.cardDivider(
        startIndentDp: Int = 16,
    ): View = View(this).apply {
        setBackgroundColor(colorOf(com.osfans.trime.R.color.dividerColor))
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            maxOf(1, (resources.displayMetrics.density * 0.6f).toInt()),
        ).apply {
            marginStart = dp(startIndentDp)
        }
    }

    class ActionRowHandle(
        val root: LinearLayout,
        val titleView: TextView,
        val subtitleView: TextView,
        val trailingView: TextView,
    )

    fun Context.actionRow(
        @DrawableRes iconRes: Int,
        @ColorRes iconTintRes: Int,
        @ColorRes iconBgRes: Int,
        title: CharSequence,
        subtitle: CharSequence? = null,
        trailingText: CharSequence? = null,
        showChevron: Boolean = true,
        onClick: () -> Unit,
    ): ActionRowHandle {
        val iconBadge = ImageView(this).apply {
            val iconSize = dp(34)
            layoutParams = LinearLayout.LayoutParams(iconSize, iconSize).apply {
                marginEnd = dp(14)
            }
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            background = roundedBg(colorOf(iconBgRes), dp(10f))
            val pad = dp(7)
            setPadding(pad, pad, pad, pad)
            ContextCompat.getDrawable(this@actionRow, iconRes)?.mutate()?.let { d ->
                DrawableCompat.setTint(d, colorOf(iconTintRes))
                setImageDrawable(d)
            }
        }

        val titleView = TextView(this).apply {
            text = title
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
            setTextColor(colorOf(com.osfans.trime.R.color.textPrimary))
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }

        val subtitleView = TextView(this).apply {
            text = subtitle ?: ""
            isVisible = !subtitle.isNullOrEmpty()
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setTextColor(colorOf(com.osfans.trime.R.color.textSecondary))
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = dp(2)
            }
        }

        val textColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            addView(titleView)
            addView(subtitleView)
        }

        val trailingView = TextView(this).apply {
            text = trailingText ?: ""
            isVisible = !trailingText.isNullOrEmpty()
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            setTextColor(colorOf(com.osfans.trime.R.color.textSecondary))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                marginStart = dp(8)
            }
        }

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            isFocusable = true
            background = rippleBg(colorOf(com.osfans.trime.R.color.cardSurface), 0f)
            setPadding(dp(16), dp(13), dp(14), dp(13))
            minimumHeight = dp(56)
            addView(iconBadge)
            addView(textColumn)
            addView(trailingView)
            if (showChevron) {
                addView(
                    ImageView(this@actionRow).apply {
                        val size = dp(20)
                        layoutParams = LinearLayout.LayoutParams(size, size).apply {
                            marginStart = dp(4)
                        }
                        ContextCompat.getDrawable(
                            this@actionRow,
                            com.osfans.trime.R.drawable.ic_baseline_arrow_right_24,
                        )?.mutate()?.let { d ->
                            DrawableCompat.setTint(d, colorOf(com.osfans.trime.R.color.textTertiary))
                            setImageDrawable(d)
                        }
                    },
                )
            }
            setOnClickListener { onClick() }
        }

        return ActionRowHandle(row, titleView, subtitleView, trailingView)
    }

    fun Context.switchRow(
        title: CharSequence,
        subtitle: CharSequence? = null,
        checked: Boolean,
        startIndentDp: Int = 16,
        onChanged: (Boolean) -> Unit,
    ): LinearLayout {
        val accent = colorOf(com.osfans.trime.R.color.accentColor)
        val trackOff = colorOf(com.osfans.trime.R.color.segmentBg)

        val switchView = SwitchCompat(this).apply {
            isChecked = checked
            thumbTintList = ColorStateList.valueOf(Color.WHITE)
            trackTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(accent, trackOff),
            )
            setOnCheckedChangeListener { _, isChecked ->
                onChanged(isChecked)
            }
        }

        val titleView = TextView(this).apply {
            text = title
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
            setTextColor(colorOf(com.osfans.trime.R.color.textPrimary))
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }

        val textColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(12)
            }
            addView(titleView)
            if (!subtitle.isNullOrEmpty()) {
                addView(
                    TextView(this@switchRow).apply {
                        text = subtitle
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                        setTextColor(colorOf(com.osfans.trime.R.color.textSecondary))
                        layoutParams = LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                        ).apply {
                            topMargin = dp(2)
                        }
                    },
                )
            }
        }

        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            isFocusable = true
            background = rippleBg(colorOf(com.osfans.trime.R.color.cardSurface), 0f)
            setPadding(dp(startIndentDp), dp(12), dp(14), dp(12))
            minimumHeight = dp(52)
            addView(textColumn)
            addView(switchView)
            setOnClickListener {
                switchView.toggle()
            }
        }
    }

    fun Context.sliderRow(
        title: CharSequence,
        subtitle: CharSequence? = null,
        min: Int,
        max: Int,
        step: Int = 1,
        value: Int,
        startIndentDp: Int = 16,
        valueFormatter: (Int) -> String,
        onValueChanged: (Int) -> Unit,
    ): LinearLayout {
        val accent = colorOf(com.osfans.trime.R.color.accentColor)
        val clampedValue = value.coerceIn(min, max)
        val steps = ((max - min) / step).coerceAtLeast(1)

        val valueBadge = TextView(this).apply {
            text = valueFormatter(clampedValue)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(accent)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            background = roundedBg(colorOf(com.osfans.trime.R.color.accentTintBg), dp(8f))
            setPadding(dp(10), dp(3), dp(10), dp(3))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(
                LinearLayout(this@sliderRow).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginEnd = dp(8)
                    }
                    addView(
                        TextView(this@sliderRow).apply {
                            text = title
                            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
                            setTextColor(colorOf(com.osfans.trime.R.color.textPrimary))
                            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                        },
                    )
                    if (!subtitle.isNullOrEmpty()) {
                        addView(
                            TextView(this@sliderRow).apply {
                                text = subtitle
                                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                                setTextColor(colorOf(com.osfans.trime.R.color.textSecondary))
                                layoutParams = LinearLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.WRAP_CONTENT,
                                ).apply {
                                    topMargin = dp(2)
                                }
                            },
                        )
                    }
                },
            )
            addView(valueBadge)
        }

        val seekBar = SeekBar(this).apply {
            this.max = steps
            progress = ((clampedValue - min) / step).coerceIn(0, steps)
            progressTintList = ColorStateList.valueOf(accent)
            thumbTintList = ColorStateList.valueOf(accent)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = dp(6)
            }
            setOnSeekBarChangeListener(
                object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: SeekBar, prog: Int, fromUser: Boolean) {
                        valueBadge.text = valueFormatter(min + prog * step)
                    }

                    override fun onStartTrackingTouch(sb: SeekBar) {}

                    override fun onStopTrackingTouch(sb: SeekBar) {
                        onValueChanged(min + sb.progress * step)
                    }
                },
            )
        }

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(startIndentDp), dp(12), dp(16), dp(10))
            addView(header)
            addView(seekBar)
        }
    }

    fun Context.segmentedControl(
        options: List<String>,
        selectedIndex: Int,
        onSelected: (Int) -> Unit,
    ): LinearLayout {
        var current = selectedIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0))
        val buttons = mutableListOf<TextView>()

        fun updateStyles() {
            buttons.forEachIndexed { idx, tv ->
                val selected = idx == current
                tv.background = if (selected) {
                    roundedBg(colorOf(com.osfans.trime.R.color.segmentSelectedBg), dp(8f))
                } else {
                    null
                }
                tv.elevation = if (selected) dp(1f) else 0f
                tv.setTextColor(
                    colorOf(
                        if (selected) {
                            com.osfans.trime.R.color.textPrimary
                        } else {
                            com.osfans.trime.R.color.textSecondary
                        },
                    ),
                )
                tv.typeface = Typeface.create(
                    if (selected) "sans-serif-medium" else "sans-serif",
                    Typeface.NORMAL,
                )
            }
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = roundedBg(colorOf(com.osfans.trime.R.color.segmentBg), dp(10f))
            val pad = dp(3)
            setPadding(pad, pad, pad, pad)
            options.forEachIndexed { idx, label ->
                val tv = TextView(this@segmentedControl).apply {
                    text = label
                    gravity = Gravity.CENTER
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                    setPadding(dp(4), dp(8), dp(4), dp(8))
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    isClickable = true
                    isFocusable = true
                    setOnClickListener {
                        if (idx != current) {
                            current = idx
                            updateStyles()
                            onSelected(idx)
                        }
                    }
                }
                buttons.add(tv)
                addView(tv)
            }
        }
        updateStyles()
        return container
    }

    data class FontOptionItem(
        val title: String,
        val preview: String,
    )

    class FontGridHandle(
        val root: LinearLayout,
        val titleViews: List<TextView>,
        val previewViews: List<TextView>,
    )

    fun Context.fontGridSelector(
        options: List<FontOptionItem>,
        selectedIndex: Int,
        onSelected: (Int) -> Unit,
    ): FontGridHandle {
        var current = selectedIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0))
        val tiles = mutableListOf<LinearLayout>()
        val titleViews = mutableListOf<TextView>()
        val previewViews = mutableListOf<TextView>()

        fun updateStyles() {
            tiles.forEachIndexed { idx, tile ->
                val selected = idx == current
                val fill = colorOf(
                    if (selected) {
                        com.osfans.trime.R.color.accentTintBg
                    } else {
                        com.osfans.trime.R.color.appBackground
                    },
                )
                val stroke = colorOf(
                    if (selected) {
                        com.osfans.trime.R.color.accentColor
                    } else {
                        com.osfans.trime.R.color.dividerColor
                    },
                )
                val strokeWidth = if (selected) dp(1.5f).toInt().coerceAtLeast(2) else dp(1f).toInt().coerceAtLeast(1)
                tile.background = roundedBg(fill, dp(12f), strokeWidth, stroke)
                titleViews[idx].setTextColor(
                    colorOf(
                        if (selected) {
                            com.osfans.trime.R.color.accentColor
                        } else {
                            com.osfans.trime.R.color.textPrimary
                        },
                    ),
                )
                previewViews[idx].setTextColor(
                    colorOf(
                        if (selected) {
                            com.osfans.trime.R.color.textPrimary
                        } else {
                            com.osfans.trime.R.color.textSecondary
                        },
                    ),
                )
            }
        }

        val grid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            options.chunked(2).forEachIndexed { rowIdx, pair ->
                val row = LinearLayout(this@fontGridSelector).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                    ).apply {
                        if (rowIdx > 0) topMargin = dp(8)
                    }
                }
                pair.forEachIndexed { colIdx, item ->
                    val idx = rowIdx * 2 + colIdx
                    val titleTv = TextView(this@fontGridSelector).apply {
                        text = item.title
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                    }
                    val previewTv = TextView(this@fontGridSelector).apply {
                        text = item.preview
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                        layoutParams = LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                        ).apply {
                            topMargin = dp(4)
                        }
                    }
                    val tile = LinearLayout(this@fontGridSelector).apply {
                        orientation = LinearLayout.VERTICAL
                        isClickable = true
                        isFocusable = true
                        setPadding(dp(12), dp(11), dp(12), dp(11))
                        addView(titleTv)
                        addView(previewTv)
                        setOnClickListener {
                            if (idx != current) {
                                current = idx
                                updateStyles()
                                onSelected(idx)
                            }
                        }
                    }
                    tiles.add(tile)
                    titleViews.add(titleTv)
                    previewViews.add(previewTv)
                    row.addView(
                        tile,
                        LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                            if (colIdx == 0 && pair.size > 1) marginEnd = dp(4)
                            if (colIdx == 1) marginStart = dp(4)
                        },
                    )
                }
                addView(row)
            }
        }
        updateStyles()
        return FontGridHandle(grid, titleViews, previewViews)
    }

    fun Context.pillButton(
        @DrawableRes iconRes: Int,
        text: CharSequence,
        primary: Boolean,
        onClick: () -> Unit,
    ): LinearLayout {
        val accent = colorOf(com.osfans.trime.R.color.accentColor)
        val fgColor = if (primary) Color.WHITE else accent
        val bgColor = if (primary) accent else colorOf(com.osfans.trime.R.color.accentTintBg)

        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            background = rippleBg(bgColor, 12f)
            setPadding(dp(12), dp(11), dp(12), dp(11))
            addView(
                ImageView(this@pillButton).apply {
                    val size = dp(18)
                    layoutParams = LinearLayout.LayoutParams(size, size).apply {
                        marginEnd = dp(6)
                    }
                    ContextCompat.getDrawable(this@pillButton, iconRes)?.mutate()?.let { d ->
                        DrawableCompat.setTint(d, fgColor)
                        setImageDrawable(d)
                    }
                },
            )
            addView(
                TextView(this@pillButton).apply {
                    this.text = text
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    setTextColor(fgColor)
                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                },
            )
            setOnClickListener { onClick() }
        }
    }
}
