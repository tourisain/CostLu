package com.tourisain.costlu.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun Context.dp(value: Float): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics).toInt()

fun Context.sp(value: Float): Float =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, resources.displayMetrics)

/** Editorial type: Playfair for Latin display, Noto Serif for Chinese, quiet sans for labels. */
object Type {
    private var black: Typeface? = null
    private var semi: Typeface? = null
    private val serif: Typeface = Typeface.create("serif", Typeface.NORMAL)
    private val serifMedium: Typeface = Typeface.create("serif", Typeface.BOLD)
    private val sans: Typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    private val sansMedium: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)

    fun displayBlack(context: Context): Typeface {
        black?.let { return it }
        val face = runCatching {
            Typeface.createFromAsset(context.assets, "fonts/PlayfairDisplay-Black.ttf")
        }.getOrDefault(Typeface.create("serif", Typeface.BOLD))
        black = face
        return face
    }

    fun display(context: Context): Typeface {
        semi?.let { return it }
        val face = runCatching {
            Typeface.createFromAsset(context.assets, "fonts/PlayfairDisplay-SemiBold.ttf")
        }.getOrDefault(serif)
        semi = face
        return face
    }

    fun body(): Typeface = serif
    fun bodyStrong(): Typeface = serifMedium
    fun label(): Typeface = sansMedium
    fun plain(): Typeface = sans
}

fun roundedBackground(
    color: Int,
    radiusPx: Float,
    strokeColor: Int? = null,
    strokeWidthPx: Int = 0,
): GradientDrawable = GradientDrawable().apply {
    shape = GradientDrawable.RECTANGLE
    setColor(color)
    cornerRadius = radiusPx
    if (strokeColor != null && strokeWidthPx > 0) {
        setStroke(strokeWidthPx, strokeColor)
    }
    setPadding(0, 0, 0, 0)
}

fun textView(
    context: Context,
    value: String,
    sizeSp: Float,
    color: Int,
    typeface: Typeface = Type.plain(),
): TextView = TextView(context).apply {
    text = value
    setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
    setTextColor(color)
    this.typeface = typeface
    includeFontPadding = false
    background = null
}

fun labelView(context: Context, value: String, color: Int = Ink.secondary): TextView =
    textView(context, value.uppercase(Locale.US), 9.5f, color, Type.label()).apply {
        letterSpacing = 0.19f
        isAllCaps = false
    }

fun hairline(context: Context, color: Int = Ink.hairline): View = View(context).apply {
    setBackgroundColor(color)
    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, context.dp(0.7f).coerceAtLeast(1))
}

fun input(
    context: Context,
    hint: String,
    sizeSp: Float = 17f,
    multiline: Boolean = false,
): EditText = EditText(context).apply {
    this.hint = hint
    setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
    setTextColor(Ink.text)
    setHintTextColor(Ink.tertiary)
    typeface = Type.body()
    includeFontPadding = false
    background = null
    setPadding(0, 0, 0, context.dp(8f))
    inputType = if (multiline) {
        InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
            InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
    } else {
        InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
    }
    if (multiline) {
        minLines = 2
        gravity = android.view.Gravity.TOP
    }
    setSingleLine(!multiline)
}

fun formatDate(millis: Long?): String {
    if (millis == null || millis <= 0L) return ""
    return SimpleDateFormat("yyyy.MM.dd", Locale.US).format(Date(millis))
}

fun formatMonth(millis: Long): String =
    SimpleDateFormat("yyyy · MM", Locale.US).format(Date(millis))

fun formatMoney(cents: Long?): String {
    if (cents == null) return ""
    val format = DecimalFormat("#,##0.00", java.text.DecimalFormatSymbols(Locale.US))
    return "¥ " + format.format(cents / 100.0)
}

fun parseMoneyToCents(raw: String): Long? {
    val cleaned = raw.replace("¥", "").replace(",", "").replace(" ", "").trim()
    if (cleaned.isEmpty()) return null
    return runCatching {
        java.math.BigDecimal(cleaned).movePointRight(2).setScale(0, java.math.RoundingMode.HALF_UP).longValueExact()
    }.getOrNull()
}

fun withAlpha(color: Int, alpha: Int): Int =
    Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

fun paint(sizeSp: Float, color: Int, context: Context): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    this.color = color
    textSize = context.sp(sizeSp)
}