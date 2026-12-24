package com.morsefarsi

/** Seven-unit pause between consecutive Morse messages. */
internal object MorseRepeatSettings {
    fun messageGapMs(unitMs: Int): Int {
        require(unitMs in 1..1000) { "Morse unit must be between 1 and 1000 ms" }
        return unitMs * 7
    }
}
