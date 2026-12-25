package com.tourisain.costlu

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * A deliberately small haptic vocabulary. Controls use the system's dry clock
 * tick; completion uses one restrained two-stage waveform. No API-31-only
 * classes are referenced, so the app runs cleanly from Android 8.
 */
object Haptics {
    fun success(context: Context) {
        @Suppress("DEPRECATION")
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        if (!vibrator.hasVibrator()) return
        val effect = VibrationEffect.createWaveform(
            longArrayOf(0L, 20L, 62L, 26L),
            intArrayOf(0, 72, 0, 118),
            -1,
        )
        runCatching { vibrator.vibrate(effect) }
    }

    fun tap(view: View) {
        if (!view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }
}
