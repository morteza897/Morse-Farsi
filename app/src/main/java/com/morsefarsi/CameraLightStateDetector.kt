package com.morsefarsi

/** Detects bright and dark frames with hysteresis using average luma (0..255). */
class CameraLightStateDetector(
    private val onThreshold: Int = DEFAULT_ON_THRESHOLD,
    private val offThreshold: Int = DEFAULT_OFF_THRESHOLD
) {
    var isLightOn: Boolean? = null
        private set

    init {
        require(onThreshold in 1..255)
        require(offThreshold in 0 until onThreshold)
    }

    fun update(averageLuma: Int): Boolean? {
        if (averageLuma !in 0..255) return isLightOn
        isLightOn = when {
            averageLuma >= onThreshold -> true
            averageLuma <= offThreshold -> false
            else -> isLightOn
        }
        return isLightOn
    }

    fun reset() {
        isLightOn = null
    }

    companion object {
        const val DEFAULT_ON_THRESHOLD = 120
        const val DEFAULT_OFF_THRESHOLD = 85
    }
}
