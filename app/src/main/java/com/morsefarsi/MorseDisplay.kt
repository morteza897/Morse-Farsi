package com.morsefarsi

/**
 * Converts canonical International Morse characters into readable display glyphs.
 * The encoded value itself must remain unchanged for decoding and transmission.
 */
object MorseDisplay {
    private const val DISPLAY_DOT = "•"
    private const val DISPLAY_DASH = "━"

    fun format(encodedMorse: String): String = buildString(encodedMorse.length) {
        for (symbol in encodedMorse) {
            append(
                when (symbol) {
                    '.' -> DISPLAY_DOT
                    '-' -> DISPLAY_DASH
                    else -> symbol
                }
            )
        }
    }
}
