package com.morsefarsi

/**
 * Builds standard Morse audio segments. A tone is one unit for a dot and
 * three units for a dash; element, letter, and word gaps are 1, 3, and 7 units.
 */
internal object MorseSoundPattern {
    internal data class Segment(val toneOn: Boolean, val durationMs: Int)

    const val DEFAULT_UNIT_MS = 180

    fun fromMorse(morse: String, unitMs: Int = DEFAULT_UNIT_MS): List<Segment> {
        require(unitMs in 1..1000) { "Morse audio unit must be between 1 and 1000 ms" }
        val normalized = morse.trim()
        if (normalized.isEmpty()) return emptyList()

        val words = normalized.split(Regex("\\s*/\\s*")).filter { it.isNotBlank() }
        val segments = mutableListOf<Segment>()
        words.forEachIndexed { wordIndex, word ->
            val letters = word.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            letters.forEachIndexed { letterIndex, letter ->
                letter.forEachIndexed { symbolIndex, symbol ->
                    val toneDuration = when (symbol) {
                        '.' -> unitMs
                        '-' -> unitMs * 3
                        else -> throw IllegalArgumentException("Unsupported Morse symbol: $symbol")
                    }
                    segments += Segment(toneOn = true, durationMs = toneDuration)
                    val isLastSymbol = symbolIndex == letter.lastIndex
                    val isLastLetter = letterIndex == letters.lastIndex
                    val isLastWord = wordIndex == words.lastIndex
                    when {
                        !isLastSymbol -> segments += Segment(false, unitMs)
                        !isLastLetter -> segments += Segment(false, unitMs * 3)
                        !isLastWord -> segments += Segment(false, unitMs * 7)
                    }
                }
            }
        }
        return segments
    }
}
