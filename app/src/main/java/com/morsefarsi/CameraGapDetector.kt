package com.morsefarsi

/**
 * Measures the dark interval after a camera-detected light pulse.
 * Emits a letter gap at 3 Morse units and a word gap at 7 units.
 * Timestamps must be monotonic milliseconds.
 */
internal class CameraGapDetector {
    private var previousLightOn: Boolean? = null
    private var darkStartedAtMs: Long? = null
    private var emittedLevel = 0

    fun update(
        lightOn: Boolean,
        timestampMs: Long,
        unitMs: Int = MorseSoundPattern.DEFAULT_UNIT_MS
    ): MorseGapClassifier.Gap? {
        if (timestampMs < 0L || unitMs !in 1..1000) return null

        val previous = previousLightOn
        if (previous == null) {
            previousLightOn = lightOn
            return null
        }

        if (lightOn) {
            previousLightOn = true
            darkStartedAtMs = null
            emittedLevel = 0
            return null
        }

        if (previous) {
            darkStartedAtMs = timestampMs
            emittedLevel = 0
        }
        previousLightOn = false

        val darkStart = darkStartedAtMs ?: return null
        val durationMs = timestampMs - darkStart
        if (durationMs < 0L) {
            reset()
            previousLightOn = false
            darkStartedAtMs = timestampMs
            return null
        }

        val gap = MorseGapClassifier.classify(
            durationMs.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            unitMs
        ) ?: return null

        val level = if (gap == MorseGapClassifier.Gap.WORD) 2 else 1
        if (level <= emittedLevel) return null
        emittedLevel = level
        return gap
    }

    fun reset() {
        previousLightOn = null
        darkStartedAtMs = null
        emittedLevel = 0
    }
}
