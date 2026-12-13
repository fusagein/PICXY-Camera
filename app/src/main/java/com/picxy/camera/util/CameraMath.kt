package com.picxy.camera.util

import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2

object CameraMath {

    fun computeRollDegrees(ax: Float, ay: Float): Float {
        val rad = atan2(ax.toDouble(), ay.toDouble())
        val deg = Math.toDegrees(rad).toFloat()
        return deg.coerceIn(-45f, 45f)
    }

    fun isLevel(rollDegrees: Float, toleranceDeg: Float = 1.5f): Boolean {
        return abs(rollDegrees) <= toleranceDeg
    }

    fun formatZoom(ratio: Float): String {
        return if (ratio < 1f) {
            String.format(Locale.US, ".%dx", (ratio * 10).toInt().coerceAtLeast(1))
        } else if (abs(ratio - ratio.toInt()) < 0.05f) {
            "${ratio.toInt()}x"
        } else {
            String.format(Locale.US, "%.1fx", ratio)
        }
    }

    fun formatExposureEv(index: Int, stepEv: Float): String {
        val ev = index * stepEv
        val sign = if (ev > 0.01f) "+" else ""
        return String.format(Locale.US, "%s%.1f EV", sign, ev)
    }

    fun formatVideoDuration(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0L)
        val m = safe / 60L
        val s = safe % 60L
        return String.format(Locale.US, "%02d:%02d", m, s)
    }
}
