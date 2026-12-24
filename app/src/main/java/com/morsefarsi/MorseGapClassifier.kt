package com.morsefarsi

/**
 * Detects standard Morse spacing after a tone pulse.
 * A letter boundary is 3 units and a word boundary is 7 units.
 */
internal object MorseGapClassifier {
    enum class Gap { LETTER, WORD }

    fun classify(durationMs: Int, unitMs: Int = MorseSoundPattern.DEFAULT_UNIT_MS): Gap? {
        if (durationMs < 0 || unitMs !in 1..1000) return null
        return when {
            durationMs >= unitMs * 7 -> Gap.WORD
            durationMs >= unitMs * 3 -> Gap.LETTER
            else -> null
        }
    }
}
