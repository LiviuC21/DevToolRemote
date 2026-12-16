package com.devtool.remote.utils

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator

class VibrationHelper(private val context: Context) {

    private var isCriticalState = false

    fun triggerCriticalTempVibration(currentTemp: Int) {
        if (currentTemp >= 85 && !isCriticalState) {
            isCriticalState = true
            vibrate()
        } else if (currentTemp < 85) {
            isCriticalState = false
        }
    }

    private fun vibrate() {
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                vibrator.vibrate(500)
            }
        }
    }
}
