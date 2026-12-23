package com.morsefarsi

/**
 * Converts canonical Morse text into the on/off intervals used by the camera torch.
 * Timing is based on the standard Morse unit: dot=1, dash=3, letter gap=3,
 * and word gap=7.
 */
internal object MorseFlashPattern {
    internal data class Interval(val torchOn: Boolean, val durationMs: Int)

    private const val UNIT_MS = 180

    fun fromMorse(morse: String): List<Interval> {
        val normalized = morse.trim()
        if (normalized.isEmpty()) return emptyList()

        val words = normalized.split(Regex("\\s*/\\s*")).filter { it.isNotBlank() }
        val intervals = mutableListOf<Interval>()

        words.forEachIndexed { wordIndex, word ->
            val letters = word.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            letters.forEachIndexed { letterIndex, letter ->
                letter.forEachIndexed { symbolIndex, symbol ->
                    val duration = when (symbol) {
                        '.' -> UNIT_MS
                        '-' -> UNIT_MS * 3
                        else -> throw IllegalArgumentException("Unsupported Morse symbol: $symbol")
                    }
                    intervals += Interval(torchOn = true, durationMs = duration)

                    val isLastSymbol = symbolIndex == letter.lastIndex
                    val isLastLetter = letterIndex == letters.lastIndex
                    val isLastWord = wordIndex == words.lastIndex
                    if (!isLastSymbol) {
                        intervals += Interval(torchOn = false, durationMs = UNIT_MS)
                    } else if (!isLastLetter) {
                        intervals += Interval(torchOn = false, durationMs = UNIT_MS * 3)
                    } else if (!isLastWord) {
                        intervals += Interval(torchOn = false, durationMs = UNIT_MS * 7)
                    }
                }
            }
        }
        return intervals
    }
}
