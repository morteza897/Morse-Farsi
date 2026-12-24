package com.morsefarsi

/** Maps the user-facing sensitivity level to camera luma hysteresis thresholds. */
internal object CameraLightSensitivity {
    const val MIN_LEVEL = 1
    const val MAX_LEVEL = 10

    data class Thresholds(val onThreshold: Int, val offThreshold: Int)

    fun thresholds(level: Int): Thresholds {
        val safeLevel = level.coerceIn(MIN_LEVEL, MAX_LEVEL)
        val on = if (safeLevel <= 5) {
            180 - (safeLevel - 1) * 15
        } else {
            120 - (safeLevel - 5) * 10
        }
        return Thresholds(onThreshold = on, offThreshold = (on - 35).coerceAtLeast(0))
    }

    fun description(level: Int): String = when (level.coerceIn(MIN_LEVEL, MAX_LEVEL)) {
        in 1..3 -> "کم"
        in 4..7 -> "متوسط"
        else -> "زیاد"
    }
}
