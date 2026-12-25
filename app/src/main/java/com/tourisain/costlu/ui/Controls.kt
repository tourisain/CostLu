package com.tourisain.costlu.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.tourisain.costlu.Haptics

enum class Glyph { SETTINGS, PLUS, BACK, CLOSE, EDIT }

/**
 * A solid, borderless circle. No glass, no outline, no shadow — the surface is
 * a single quiet cream tone, except for the one black add action.
 */
class CircleButton(
    context: Context,
    private val glyph: Glyph,
) : View(context) {
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = context.dp(1.45f).toFloat()
    }
    private val path = Path()
    private var down = false
    private var onAction: (() -> Unit)? = null
    private val primary = glyph == Glyph.PLUS

    init {
        isClickable = true
        isFocusable = true
        contentDescription = when (glyph) {
            Glyph.SETTINGS -> "设置"
            Glyph.PLUS -> "添加"
            Glyph.BACK -> "返回"
            Glyph.CLOSE -> "关闭"
            Glyph.EDIT -> "编辑"
        }
        setOnClickListener {
            Haptics.tap(this)
            onAction?.invoke()
        }
    }

    fun setOnAction(listener: () -> Unit) {
        onAction = listener
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val radius = minOf(width, height) / 2f
        fillPaint.color = when {
            down && primary -> Ink.inversePressed
            down -> Ink.surfacePressed
            primary -> Ink.inverse
            else -> Ink.surface
        }
        canvas.drawCircle(cx, cy, radius, fillPaint)

        val ink = if (primary) Ink.onInverse else Ink.text
        stroke.color = ink
        path.reset()
        val u = width / 18f
        when (glyph) {
            Glyph.SETTINGS -> drawSliders(canvas, cx, cy, u, ink)
            Glyph.PLUS -> {
                canvas.drawLine(cx - u * 3.6f, cy, cx + u * 3.6f, cy, stroke)
                canvas.drawLine(cx, cy - u * 3.6f, cx, cy + u * 3.6f, stroke)
            }
            Glyph.BACK -> {
                path.moveTo(cx + u * 1.4f, cy - u * 3.8f)
                path.lineTo(cx - u * 2.2f, cy)
                path.lineTo(cx + u * 1.4f, cy + u * 3.8f)
                canvas.drawPath(path, stroke)
            }
            Glyph.CLOSE -> {
                canvas.drawLine(cx - u * 2.9f, cy - u * 2.9f, cx + u * 2.9f, cy + u * 2.9f, stroke)
                canvas.drawLine(cx + u * 2.9f, cy - u * 2.9f, cx - u * 2.9f, cy + u * 2.9f, stroke)
            }
            Glyph.EDIT -> {
                canvas.save()
                canvas.rotate(-45f, cx, cy)
                path.addRoundRect(
                    cx - u * 1.1f, cy - u * 5.0f, cx + u * 1.1f, cy + u * 3.0f,
                    u * 0.5f, u * 0.5f, Path.Direction.CW,
                )
                canvas.drawPath(path, stroke)
                path.reset()
                path.moveTo(cx - u * 1.1f, cy + u * 2.8f)
                path.lineTo(cx, cy + u * 5.3f)
                path.lineTo(cx + u * 1.1f, cy + u * 2.8f)
                fillPaint.color = ink
                canvas.drawPath(path, fillPaint)
                canvas.restore()
            }
        }
    }

    private fun drawSliders(canvas: Canvas, cx: Float, cy: Float, u: Float, ink: Int) {
        val left = cx - u * 3.4f
        val right = cx + u * 3.4f
        val ys = floatArrayOf(cy - u * 2.9f, cy, cy + u * 2.9f)
        val knobs = floatArrayOf(cx + u * 1.2f, cx - u * 1.5f, cx + u * 1.9f)
        for (i in 0 until 3) {
            canvas.drawLine(left, ys[i], right, ys[i], stroke)
            fillPaint.color = Ink.paperTop
            canvas.drawCircle(knobs[i], ys[i], u * 1.25f, fillPaint)
            fillPaint.color = ink
            canvas.drawCircle(knobs[i], ys[i], u * 0.68f, fillPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                down = true
                animate().scaleX(0.93f).scaleY(0.93f).setDuration(90L).start()
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP -> {
                down = false
                animate().scaleX(1f).scaleY(1f).setDuration(170L).start()
                invalidate()
                if (event.x >= 0f && event.x <= width && event.y >= 0f && event.y <= height) {
                    performClick()
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                down = false
                animate().scaleX(1f).scaleY(1f).setDuration(170L).start()
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun getAccessibilityClassName(): CharSequence = "android.widget.Button"
}

/**
 * A solid borderless pill. The primary save action is black; compact actions
 * use the same quiet cream surface as the circles.
 */
class PillButton(
    context: Context,
    private var label: String,
    private val compact: Boolean = false,
) : View(context) {
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Type.label()
        textSize = context.sp(if (compact) 12.5f else 14f)
        letterSpacing = 0.10f
    }
    private var down = false
    private var onAction: (() -> Unit)? = null
    private val primary = !compact

    init {
        isClickable = true
        isFocusable = true
        contentDescription = label
        setOnClickListener {
            Haptics.tap(this)
            onAction?.invoke()
        }
    }

    fun setOnAction(listener: () -> Unit) {
        onAction = listener
    }

    fun setLabel(next: String) {
        if (label == next) return
        label = next
        contentDescription = next
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desiredHeight = context.dp(if (compact) 40f else 55f)
        super.onMeasure(
            widthMeasureSpec,
            MeasureSpec.makeMeasureSpec(desiredHeight, MeasureSpec.EXACTLY),
        )
    }

    override fun onDraw(canvas: Canvas) {
        val radius = height / 2f
        fillPaint.color = when {
            down && primary -> Ink.inversePressed
            down -> Ink.surfacePressed
            primary -> Ink.inverse
            else -> Ink.surface
        }
        canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), radius, radius, fillPaint)
        textPaint.color = if (primary) Ink.onInverse else Ink.text
        val baseline = height / 2f - (textPaint.ascent() + textPaint.descent()) / 2f
        canvas.drawText(label, width / 2f, baseline, textPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                down = true
                animate().scaleX(0.985f).scaleY(0.97f).setDuration(100L).start()
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP -> {
                down = false
                animate().scaleX(1f).scaleY(1f).setDuration(180L).start()
                invalidate()
                if (event.x >= 0f && event.x <= width && event.y >= 0f && event.y <= height) {
                    performClick()
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                down = false
                animate().scaleX(1f).scaleY(1f).setDuration(180L).start()
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun getAccessibilityClassName(): CharSequence = "android.widget.Button"
}

/**
 * A solid two-position rail with no outline and no underline. The selected
 * word, set in ink and a slightly heavier weight, is the only state.
 */
class SegmentedControl(
    context: Context,
    private val labels: List<String>,
) : FrameLayout(context) {
    private val row = LinearLayout(context)
    private val textViews = mutableListOf<android.widget.TextView>()
    private val railPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Ink.surface
    }
    private var selected = 0
    private var onSelected: ((Int) -> Unit)? = null

    init {
        setWillNotDraw(false)
        clipToPadding = false
        setPadding(context.dp(7f), context.dp(4f), context.dp(7f), context.dp(4f))
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        labels.forEachIndexed { i, text ->
            val label = textView(this.context, text, 13f, Ink.secondary, Type.plain()).apply {
                gravity = Gravity.CENTER
                letterSpacing = 0.08f
                isClickable = true
                isFocusable = true
                contentDescription = text
                setOnClickListener {
                    Haptics.tap(this)
                    select(i, notify = true)
                }
            }
            textViews.add(label)
            row.addView(label, LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
        }
        select(0, notify = false)
    }

    fun setOnSelectedListener(listener: (Int) -> Unit) {
        onSelected = listener
    }

    fun setSelected(index: Int, notify: Boolean = false) {
        select(index.coerceIn(0, labels.lastIndex), notify = notify)
    }

    private fun select(index: Int, notify: Boolean) {
        val changed = selected != index
        selected = index
        textViews.forEachIndexed { i, tv ->
            tv.setTextColor(if (i == selected) Ink.text else Ink.secondary)
            tv.typeface = if (i == selected) Type.label() else Type.plain()
            tv.isSelected = i == selected
        }
        if (notify && changed) onSelected?.invoke(selected)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(
            widthMeasureSpec,
            MeasureSpec.makeMeasureSpec(context.dp(46f), MeasureSpec.EXACTLY),
        )
    }

    override fun dispatchDraw(canvas: Canvas) {
        val radius = height / 2f
        canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), radius, radius, railPaint)
        super.dispatchDraw(canvas)
    }
}
