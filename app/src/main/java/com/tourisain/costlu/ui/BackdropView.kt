package com.tourisain.costlu.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View
import kotlin.random.Random

/**
 * Lime-washed paper with soft daylight and a fine archival grain.
 * A quiet material backdrop for the flat, borderless controls.
 */
class BackdropView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var needsShaders = true
    private var baseShader: LinearGradient? = null
    private var glowTop: RadialGradient? = null
    private var glowBottom: RadialGradient? = null

    private val grainBitmap: Bitmap by lazy {
        val size = 144
        val pixels = IntArray(size * size)
        val random = Random(1979)
        for (i in pixels.indices) {
            val v = if (random.nextBoolean()) 18 else 0
            pixels[i] = Color.argb(random.nextInt(4, 14), v, v, v)
        }
        Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = BitmapShader(grainBitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        alpha = 155
    }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        needsShaders = true
    }

    private fun buildShaders(w: Int, h: Int) {
        baseShader = LinearGradient(
            0f, 0f, w * 0.18f, h.toFloat(),
            Ink.paperTop, Ink.paperBottom,
            Shader.TileMode.CLAMP,
        )
        glowTop = RadialGradient(
            w * 0.92f, -h * 0.08f, w * 1.02f,
            intArrayOf(0x30FFFFFF, Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
        glowBottom = RadialGradient(
            -w * 0.10f, h * 0.88f, w * 0.95f,
            intArrayOf(0x12B9B2A2, Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
        needsShaders = false
    }

    private fun drawScene(canvas: Canvas, w: Float, h: Float) {
        if (w <= 0f || h <= 0f) return
        if (needsShaders) buildShaders(w.toInt(), h.toInt())

        paint.shader = baseShader
        paint.alpha = 255
        canvas.drawRect(0f, 0f, w, h, paint)

        paint.shader = glowTop
        canvas.drawCircle(w * 0.92f, -h * 0.08f, w * 1.02f, paint)

        paint.shader = glowBottom
        canvas.drawCircle(-w * 0.10f, h * 0.88f, w * 0.95f, paint)

        paint.shader = null
        paint.alpha = 255
        canvas.drawRect(0f, 0f, w, h, grainPaint)
    }

    override fun onDraw(canvas: Canvas) {
        drawScene(canvas, width.toFloat(), height.toFloat())
    }
}