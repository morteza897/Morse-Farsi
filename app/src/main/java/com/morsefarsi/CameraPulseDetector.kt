package com.morsefarsi

/**
 * Measures the duration of each camera-detected light pulse and classifies it
 * as a Morse dot or dash. Timestamps must be monotonic milliseconds.
 */
internal class CameraPulseDetector {
    private var currentLightState: Boolean? = null
    private var lightStartedAtMs: Long? = null

    fun update(
        lightOn: Boolean,
        timestampMs: Long,
        unitMs: Int = MorseSoundPattern.DEFAULT_UNIT_MS
    ): MorsePulseClassifier.Symbol? {
        if (timestampMs < 0L || unitMs !in 1..1000) return null
        val previous = currentLightState
        if (previous == null) {
            currentLightState = lightOn
            if (lightOn) lightStartedAtMs = timestampMs
            return null
        }
        if (previous == lightOn) return null

        currentLightState = lightOn
        return if (lightOn) {
            lightStartedAtMs = timestampMs
            null
        } else {
            val startedAt = lightStartedAtMs
            lightStartedAtMs = null
            val duration = startedAt?.let { timestampMs - it } ?: return null
            if (duration > Int.MAX_VALUE) null
            else MorsePulseClassifier.classify(duration.toInt(), unitMs)
        }
    }

    fun reset() {
        currentLightState = null
        lightStartedAtMs = null
    }
}
