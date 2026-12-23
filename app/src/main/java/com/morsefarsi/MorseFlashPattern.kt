package com.morsefarsi

/**
 * Converts canonical Morse text into the on/off intervals used by the camera torch.
 * Timing is based on the standard Morse unit: dot=1, dash=3, letter gap=3,
 * and word gap=7.
 */
internal object MorseFlashPattern {
    internal data class Interval(val torchOn: Boolean, val durationMs: Int)

    const val DEFAULT_UNIT_MS = 180
    const val MIN_UNIT_MS = 50
    const val MAX_UNIT_MS = 1000

    fun fromMorse(morse: String, unitMs: Int = DEFAULT_UNIT_MS): List<Interval> =
        fromMorse(morse, dotDurationMs = unitMs, dashDurationMs = unitMs * 3, gapUnitMs = unitMs)

    fun fromMorse(
        morse: String,
        dotDurationMs: Int,
        dashDurationMs: Int,
        gapUnitMs: Int = DEFAULT_UNIT_MS
    ): List<Interval> {
        require(dotDurationMs in MIN_UNIT_MS..MAX_UNIT_MS) { "Dot duration must be between $MIN_UNIT_MS and $MAX_UNIT_MS ms" }
        require(dashDurationMs in MIN_UNIT_MS..(MAX_UNIT_MS * 3)) { "Dash duration must be between $MIN_UNIT_MS and 3000 ms" }
        require(gapUnitMs in MIN_UNIT_MS..MAX_UNIT_MS) { "Gap unit duration must be between $MIN_UNIT_MS and $MAX_UNIT_MS ms" }
        val normalized = morse.trim()
        if (normalized.isEmpty()) return emptyList()

        val words = normalized.split(Regex("\\s*/\\s*")).filter { it.isNotBlank() }
        val intervals = mutableListOf<Interval>()

        words.forEachIndexed { wordIndex, word ->
            val letters = word.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            letters.forEachIndexed { letterIndex, letter ->
                letter.forEachIndexed { symbolIndex, symbol ->
                    val duration = when (symbol) {
                        '.' -> dotDurationMs
                        '-' -> dashDurationMs
                        else -> throw IllegalArgumentException("Unsupported Morse symbol: $symbol")
                    }
                    intervals += Interval(torchOn = true, durationMs = duration)

                    val isLastSymbol = symbolIndex == letter.lastIndex
                    val isLastLetter = letterIndex == letters.lastIndex
                    val isLastWord = wordIndex == words.lastIndex
                    if (!isLastSymbol) {
                        intervals += Interval(torchOn = false, durationMs = gapUnitMs)
                    } else if (!isLastLetter) {
                        intervals += Interval(torchOn = false, durationMs = gapUnitMs * 3)
                    } else if (!isLastWord) {
                        intervals += Interval(torchOn = false, durationMs = gapUnitMs * 7)
                    }
                }
            }
        }
        return intervals
    }
}
