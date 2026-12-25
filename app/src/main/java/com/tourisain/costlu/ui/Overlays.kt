package com.tourisain.costlu.ui

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Space
import android.widget.TextView

/** The only settings that need to exist: portability and provenance. */
class SettingsSheet(
    context: Context,
    private val onExport: () -> Unit,
    private val onImport: () -> Unit,
    private val onAbout: () -> Unit,
    private val onDismissed: () -> Unit,
) : FrameLayout(context) {
    private val scrim = View(context)
    private val sheet = LinearLayout(context)
    private var closing = false

    init {
        setBackgroundColor(android.graphics.Color.TRANSPARENT)
        scrim.setBackgroundColor(Ink.scrim)
        scrim.alpha = 0f
        scrim.isClickable = true
        scrim.setOnClickListener { dismiss() }
        addView(scrim, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        sheet.orientation = LinearLayout.VERTICAL
        sheet.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = floatArrayOf(
                context.dp(28f).toFloat(), context.dp(28f).toFloat(),
                context.dp(28f).toFloat(), context.dp(28f).toFloat(),
                0f, 0f, 0f, 0f,
            )
            setColor(Ink.paperTop)
        }
        sheet.setPadding(context.dp(26f), context.dp(18f), context.dp(26f), context.dp(16f))
        addView(
            sheet,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.BOTTOM
            },
        )

        val top = FrameLayout(context)
        sheet.addView(top, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, context.dp(50f)))
        top.addView(
            textView(context, "设置", 27f, Ink.text, Type.body()),
            FrameLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT).apply {
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
            },
        )
        val close = CircleButton(context, Glyph.CLOSE).apply {
            setOnAction { dismiss() }
        }
        top.addView(
            close,
            FrameLayout.LayoutParams(context.dp(42f), context.dp(42f)).apply {
                gravity = Gravity.END or Gravity.CENTER_VERTICAL
            },
        )

        addRow("导出备份", onExport)
        addRow("导入备份", onImport)
        addRow("关于 CostLu", onAbout)
    }

    private fun addRow(title: String, action: () -> Unit) {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, context.dp(21f), 0, context.dp(20f))
            isClickable = true
            isFocusable = true
            setOnClickListener {
                com.tourisain.costlu.Haptics.tap(this)
                action()
            }
        }
        row.addView(textView(context, title, 16f, Ink.text, Type.body()))
        sheet.addView(row, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    fun show() {
        scrim.animate().alpha(1f).setDuration(240L).start()
        sheet.translationY = context.dp(44f).toFloat()
        sheet.animate()
            .translationY(0f)
            .setDuration(300L)
            .setInterpolator(DecelerateInterpolator())
            .start()
    }

    fun dismiss() {
        if (closing) return
        closing = true
        scrim.animate().alpha(0f).setDuration(200L).start()
        sheet.animate()
            .translationY(context.dp(28f).toFloat())
            .alpha(0f)
            .setDuration(200L)
            .withEndAction {
                (parent as? ViewGroup)?.removeView(this)
                onDismissed()
            }
            .start()
    }
}

/** A small editorial card for provenance, not a marketing page. */
class AboutDialog(
    context: Context,
    versionName: String,
    private val onDismissed: () -> Unit,
) : FrameLayout(context) {
    private val card = LinearLayout(context)
    private val scrim = View(context)
    private var closing = false

    init {
        scrim.setBackgroundColor(Ink.scrim)
        scrim.alpha = 0f
        scrim.isClickable = true
        scrim.setOnClickListener { dismiss() }
        addView(scrim, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        card.orientation = LinearLayout.VERTICAL
        card.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = context.dp(22f).toFloat()
            setColor(Ink.paperTop)
            setStroke(context.dp(0.8f), Ink.hairlineStrong)
        }
        card.setPadding(context.dp(26f), context.dp(24f), context.dp(26f), context.dp(24f))
        val cardWidth = (resources.displayMetrics.widthPixels - context.dp(56f)).coerceAtMost(context.dp(380f))
        addView(
            card,
            LayoutParams(cardWidth, LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER
            },
        )

        val titleRow = FrameLayout(context)
        card.addView(titleRow, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, context.dp(40f)))
        titleRow.addView(
            textView(context, "CostLu", 29f, Ink.text, Type.displayBlack(context)).apply {
                letterSpacing = -0.02f
            },
            FrameLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT).apply {
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
            },
        )
        val close = CircleButton(context, Glyph.CLOSE).apply {
            setOnAction { dismiss() }
        }
        titleRow.addView(
            close,
            FrameLayout.LayoutParams(context.dp(38f), context.dp(38f)).apply {
                gravity = Gravity.END or Gravity.CENTER_VERTICAL
            },
        )

        card.addView(
            labelView(context, "VERSION  $versionName").apply {
                setPadding(0, context.dp(10f), 0, 0)
            },
        )
        card.addView(
            hairline(context, Ink.hairlineStrong),
            LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, context.dp(0.8f)).apply {
                topMargin = context.dp(18f)
                bottomMargin = context.dp(18f)
            },
        )
        card.addView(
            textView(
                context,
                "一件一件，收好。\n本地证件与收据档案，无账户，无网络，无广告。",
                14f,
                Ink.text,
                Type.body(),
            ).apply { setLineSpacing(context.dp(5f).toFloat(), 1f) },
        )
        card.addView(
            textView(
                context,
                "tourisain@163.com",
                9.5f,
                Ink.tertiary,
                Type.plain(),
            ).apply {
                setPadding(0, context.dp(20f), 0, 0)
            },
        )
    }

    fun show() {
        scrim.animate().alpha(1f).setDuration(220L).start()
        card.alpha = 0f
        card.scaleX = 0.97f
        card.scaleY = 0.97f
        card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(260L)
            .setInterpolator(DecelerateInterpolator()).start()
    }

    fun dismiss() {
        if (closing) return
        closing = true
        scrim.animate().alpha(0f).setDuration(180L).start()
        card.animate().alpha(0f).scaleX(0.98f).scaleY(0.98f).setDuration(180L)
            .withEndAction {
                (parent as? ViewGroup)?.removeView(this)
                onDismissed()
            }
            .start()
    }
}

/** One quiet confirmation, used for destructive or unsaved changes. */
class ConfirmDialog(
    context: Context,
    title: String,
    message: String,
    confirmLabel: String,
    private val danger: Boolean = false,
    private val onConfirm: () -> Unit,
    private val onCancel: () -> Unit,
) : FrameLayout(context) {
    private val card = LinearLayout(context)
    private var closing = false

    init {
        val scrim = View(context).apply {
            setBackgroundColor(Ink.scrim)
            isClickable = true
            setOnClickListener {
                if (!closing) close(cancel = true)
            }
        }
        addView(scrim, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        card.orientation = LinearLayout.VERTICAL
        card.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = context.dp(22f).toFloat()
            setColor(Ink.paperTop)
            setStroke(context.dp(0.8f), Ink.hairlineStrong)
        }
        card.setPadding(context.dp(26f), context.dp(26f), context.dp(26f), context.dp(22f))
        val cardWidth = (resources.displayMetrics.widthPixels - context.dp(64f)).coerceAtMost(context.dp(360f))
        addView(
            card,
            LayoutParams(cardWidth, LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.CENTER },
        )

        card.addView(
            textView(context, title, 25f, Ink.text, Type.body()).apply { letterSpacing = 0.01f },
        )
        card.addView(
            textView(context, message, 12.5f, Ink.secondary, Type.plain()).apply {
                setPadding(0, context.dp(14f), 0, 0)
                setLineSpacing(context.dp(4f).toFloat(), 1f)
            },
        )

        val actions = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, context.dp(24f), 0, 0)
        }
        val cancel = textView(context, "取消", 13f, Ink.secondary, Type.plain()).apply {
            setPadding(context.dp(6f), context.dp(12f), context.dp(24f), context.dp(12f))
            isClickable = true
            setOnClickListener { if (!closing) close(cancel = true) }
        }
        actions.addView(cancel, LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        val confirm = PillButton(context, confirmLabel, compact = true)
        confirm.setOnAction {
            if (!closing) {
                close(cancel = false)
                onConfirm()
            }
        }
        actions.addView(confirm, LinearLayout.LayoutParams(context.dp(132f), context.dp(42f)))
        card.addView(actions, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        if (danger) {
            // The action itself stays glass; the intent is carried by the word.
            val note = textView(context, "此操作不可撤销", 9.5f, Ink.tertiary, Type.plain()).apply {
                gravity = Gravity.CENTER
                setPadding(0, context.dp(14f), 0, 0)
            }
            card.addView(note)
        }
    }

    fun dismiss() {
        if (!closing) close(cancel = true)
    }

    private fun close(cancel: Boolean) {
        closing = true
        card.animate().alpha(0f).scaleX(0.98f).scaleY(0.98f).setDuration(170L)
            .withEndAction {
                (parent as? ViewGroup)?.removeView(this)
                if (cancel) onCancel()
            }
            .start()
    }
}