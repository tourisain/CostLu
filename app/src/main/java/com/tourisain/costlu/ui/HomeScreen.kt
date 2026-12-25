package com.tourisain.costlu.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Typeface
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Space
import android.widget.TextView
import com.tourisain.costlu.Haptics
import com.tourisain.costlu.data.Kind
import com.tourisain.costlu.data.Record

/** The whole archive: a wordmark, a quiet index, and nothing else. */
class HomeScreen(
    context: Context,
    private val onOpen: (Record) -> Unit,
    private val onAdd: () -> Unit,
    private val onSettings: () -> Unit,
) : FrameLayout(context) {
    private val list = LinearLayout(context)
    private val scroll = ScrollView(context)

    init {
        setBackgroundColor(android.graphics.Color.TRANSPARENT)
        val column = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        addView(column, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        val header = FrameLayout(context).apply {
            setPadding(context.dp(26f), context.dp(10f), context.dp(26f), context.dp(4f))
        }
        column.addView(header, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, context.dp(72f)))

        val wordmark = textView(context, "CostLu", 31f, Ink.text, Type.displayBlack(context)).apply {
            letterSpacing = -0.035f
            gravity = Gravity.CENTER_VERTICAL
            includeFontPadding = false
        }
        header.addView(
            wordmark,
            FrameLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT).apply {
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
            },
        )

        val settings = CircleButton(context, Glyph.SETTINGS).apply {
            setOnAction(onSettings)
        }
        header.addView(
            settings,
            FrameLayout.LayoutParams(context.dp(46f), context.dp(46f)).apply {
                gravity = Gravity.END or Gravity.CENTER_VERTICAL
            },
        )

        scroll.isFillViewport = false
        scroll.overScrollMode = View.OVER_SCROLL_NEVER
        scroll.isVerticalScrollBarEnabled = false
        scroll.clipToPadding = false
        list.orientation = LinearLayout.VERTICAL
        list.setPadding(context.dp(26f), context.dp(24f), context.dp(26f), context.dp(116f))
        scroll.addView(list, ViewGroup.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        column.addView(scroll, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))

        val add = CircleButton(context, Glyph.PLUS).apply {
            contentDescription = "添加证件或收据"
            setOnAction(onAdd)
        }
        addView(
            add,
            LayoutParams(context.dp(58f), context.dp(58f)).apply {
                gravity = Gravity.END or Gravity.BOTTOM
                marginEnd = context.dp(26f)
                bottomMargin = context.dp(24f)
            },
        )
    }

    fun render(records: List<Record>) {
        list.removeAllViews()
        if (records.isEmpty()) {
            list.addView(emptyState())
            return
        }

        list.addView(
            labelView(context, "ARCHIVE  —  ${records.size}"),
            LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = context.dp(5f)
            },
        )

        records.forEachIndexed { index, record ->
            list.addView(recordRow(record))
            if (index != records.lastIndex) {
                list.addView(
                    Space(context),
                    LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, context.dp(12f)),
                )
            }
        }
    }

    private fun emptyState(): View {
        val box = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, context.dp(94f), 0, 0)
        }
        box.addView(labelView(context, "NOTHING YET"))
        box.addView(
            textView(context, "从第一件开始。", 25f, Ink.text, Type.body()).apply {
                setPadding(0, context.dp(16f), 0, 0)
                letterSpacing = 0.01f
            },
        )
        box.addView(
            textView(
                context,
                "收藏证件与收据，\n只留在这台手机里。",
                12.5f,
                Ink.secondary,
                Type.plain(),
            ).apply {
                setPadding(0, context.dp(12f), 0, 0)
                setLineSpacing(context.dp(4f).toFloat(), 1f)
            },
        )
        return box
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun recordRow(record: Record): View {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, context.dp(19f), 0, context.dp(18f))
            isClickable = true
            isFocusable = true
            contentDescription = "${record.kind.zh} ${record.title}"
            setOnClickListener {
                Haptics.tap(this)
                onOpen(record)
            }
        }

        val top = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row.addView(top, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        val overline = labelView(
            context,
            "${record.kind.en}  ·  ${record.category}",
        ).apply {
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        top.addView(overline, LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

        if (record.kind == Kind.RECEIPT) {
            val amount = textView(
                context,
                formatMoney(record.amountCents).ifBlank { "—" },
                15.5f,
                Ink.text,
                Type.display(context),
            ).apply { letterSpacing = -0.01f }
            top.addView(amount, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        } else {
            val expiry = textView(
                context,
                if (record.expiry != null) "有效至 ${formatDate(record.expiry)}" else "长期",
                9.5f,
                if (record.expiry != null) Ink.secondary else Ink.tertiary,
                Type.plain(),
            ).apply { letterSpacing = 0.02f }
            top.addView(expiry, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        }

        val title = textView(context, record.title.ifBlank { "未命名" }, 21f, Ink.text, Type.body()).apply {
            setPadding(0, context.dp(8f), 0, 0)
            setLineSpacing(context.dp(3f).toFloat(), 1f)
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        row.addView(title, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        val metaText = buildString {
            if (record.issuer.isNotBlank()) {
                append(record.issuer)
                append("  ·  ")
            }
            append(formatDate(record.date))
            if (record.photo != null || record.photoBack != null) append("  ·  影像")
        }
        val meta = textView(context, metaText, 11.5f, Ink.secondary, Type.plain()).apply {
            setPadding(0, context.dp(7f), 0, 0)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        row.addView(meta, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        row.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> v.animate().alpha(0.58f).setDuration(80L).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                    v.animate().alpha(1f).setDuration(220L).start()
            }
            false
        }
        return row
    }
}