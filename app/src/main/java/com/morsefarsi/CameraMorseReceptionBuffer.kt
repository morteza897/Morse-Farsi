package com.morsefarsi

/**
 * Accumulates Morse symbols and standard letter/word separators decoded from camera light.
 */
internal class CameraMorseReceptionBuffer {
    private val buffer = MorseLiveBuffer()

    fun append(symbol: MorsePulseClassifier.Symbol) {
        buffer.append(symbol)
    }

    fun markGap(gap: MorseGapClassifier.Gap) {
        buffer.markGap(gap)
    }

    fun clear() {
        buffer.clear()
    }

    fun text(): String = buffer.text()
}
