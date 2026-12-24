package com.morsefarsi

/**
 * Classifies a detected tone pulse by its duration relative to one Morse unit.
 * The midpoint between a dot (1 unit) and dash (3 units) is 2 units.
 */
internal object MorsePulseClassifier {
    enum class Symbol { DOT, DASH }

    fun classify(durationMs: Int, unitMs: Int = MorseSoundPattern.DEFAULT_UNIT_MS): Symbol? {
        if (durationMs <= 0 || unitMs !in 1..1000) return null
        return if (durationMs < unitMs * 2) Symbol.DOT else Symbol.DASH
    }
}
