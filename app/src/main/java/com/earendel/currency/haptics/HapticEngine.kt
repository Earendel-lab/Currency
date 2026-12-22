package com.earendel.currency.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

enum class HapticEvent { Key, Delete, Select, Toggle, Action, Swap, Success, Error }

class HapticEngine(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        legacyVibrator(context)
    }

    @Volatile
    private var enabled = true

    fun update(enabled: Boolean) {
        this.enabled = enabled
    }

    fun perform(event: HapticEvent) {
        if (enabled) play(levelFor(event))
    }

    private fun levelFor(event: HapticEvent): Int = when (event) {
        HapticEvent.Key, HapticEvent.Delete, HapticEvent.Select -> LEVEL_TICK
        HapticEvent.Error -> LEVEL_HEAVY
        else -> LEVEL_CLICK
    }

    private fun play(level: Int) {
        val device = vibrator ?: return
        if (!device.hasVibrator()) return
        val effect = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                VibrationEffect.createPredefined(
                    when (level) {
                        LEVEL_TICK -> VibrationEffect.EFFECT_TICK
                        LEVEL_CLICK -> VibrationEffect.EFFECT_CLICK
                        else -> VibrationEffect.EFFECT_HEAVY_CLICK
                    }
                )
            } else {
                VibrationEffect.createOneShot(DURATIONS_MS[level], VibrationEffect.DEFAULT_AMPLITUDE)
            }
        }.getOrNull() ?: return
        runCatching { device.vibrate(effect) }
    }

    @Suppress("DEPRECATION")
    private fun legacyVibrator(context: Context): Vibrator? =
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator

    private companion object {
        const val LEVEL_TICK = 0
        const val LEVEL_CLICK = 1
        const val LEVEL_HEAVY = 2
        val DURATIONS_MS = longArrayOf(10L, 20L, 35L)
    }
}
