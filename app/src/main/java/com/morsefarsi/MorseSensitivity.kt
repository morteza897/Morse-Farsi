package com.morsefarsi

/**
 * Maps the user-facing sensitivity level to local microphone tone-detection thresholds.
 * Higher sensitivity lowers both thresholds so quieter tones can be detected.
 */
internal object MorseSensitivity {
    const val MIN_LEVEL = 1
    const val MAX_LEVEL = 10
    const val DEFAULT_LEVEL = 5

    fun minimumRms(level: Int): Int {
        val safeLevel = level.coerceIn(MIN_LEVEL, MAX_LEVEL)
        return 900 - (safeLevel - MIN_LEVEL) * 80
    }

    fun minimumToneRatio(level: Int): Double {
        val safeLevel = level.coerceIn(MIN_LEVEL, MAX_LEVEL)
        return 0.45 - (safeLevel - MIN_LEVEL) * (0.23 / (MAX_LEVEL - MIN_LEVEL))
    }
}
