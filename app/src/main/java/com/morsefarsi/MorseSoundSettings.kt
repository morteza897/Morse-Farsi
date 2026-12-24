package com.morsefarsi

/** Validates and converts the user-selected tone settings to PCM amplitude. */
internal object MorseSoundSettings {
    const val MIN_FREQUENCY_HZ = 200
    const val MAX_FREQUENCY_HZ = 2000
    const val MIN_VOLUME_PERCENT = 0
    const val MAX_VOLUME_PERCENT = 100
    private const val MAX_PCM_AMPLITUDE = 9000

    fun amplitude(volumePercent: Int): Int {
        require(volumePercent in MIN_VOLUME_PERCENT..MAX_VOLUME_PERCENT) {
            "Volume must be between 0 and 100 percent"
        }
        return MAX_PCM_AMPLITUDE * volumePercent / 100
    }
}
