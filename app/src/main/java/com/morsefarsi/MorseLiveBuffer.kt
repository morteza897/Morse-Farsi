package com.morsefarsi

/**
 * Builds a readable live Morse stream, keeping letter and word separators distinct.
 */
internal class MorseLiveBuffer {
    private val value = StringBuilder()
    private val maxLength = 2000

    fun append(symbol: MorsePulseClassifier.Symbol) {
        if (value.length >= maxLength) return
        value.append(if (symbol == MorsePulseClassifier.Symbol.DOT) '.' else '-')
    }

    fun markGap(gap: MorseGapClassifier.Gap) {
        if (value.isEmpty()) return
        when (gap) {
            MorseGapClassifier.Gap.LETTER -> {
                if (value.last() != ' ' && value.last() != '/') {
                    if (value.length < maxLength) value.append(' ')
                }
            }
            MorseGapClassifier.Gap.WORD -> {
                while (value.isNotEmpty() && value.last() == ' ') value.deleteCharAt(value.lastIndex)
                if (value.isNotEmpty() && value.last() != '/') {
                    if (value.length + 3 <= maxLength) value.append(" / ")
                }
            }
        }
    }

    fun clear() {
        value.clear()
    }

    fun text(): String = value.toString()
}
