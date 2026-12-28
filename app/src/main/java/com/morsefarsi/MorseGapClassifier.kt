package com.morsefarsi

/**
 * Detects Morse separators using the midpoint between adjacent standard gaps.
 * Intra-character gaps are 1 unit, letter gaps 3 units, and word gaps 7 units.
 * The midpoint thresholds (2 and 5 units) tolerate timing loss from camera frames
 * and microphone buffering without confusing a normal 1-unit element gap.
 */
internal object MorseGapClassifier {
    enum class Gap { LETTER, WORD }

    fun classify(durationMs: Int, unitMs: Int = MorseSoundPattern.DEFAULT_UNIT_MS): Gap? {
        if (durationMs < 0 || unitMs !in 1..1000) return null
        return when {
            durationMs >= unitMs * 5 -> Gap.WORD
            durationMs >= unitMs * 2 -> Gap.LETTER
            else -> null
        }
    }
}
