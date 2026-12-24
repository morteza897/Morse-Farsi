package com.morsefarsi

/**
 * Decodes only complete Morse characters from the live stream.
 * A character becomes complete after a letter/word gap is detected.
 */
internal object MorseReceptionDecoder {
    fun decodeCompleted(encoded: String): String {
        if (encoded.isBlank()) return ""
        val trimmed = encoded.trimEnd()
        val hasTrailingBoundary = encoded.lastOrNull()?.isWhitespace() == true || trimmed.endsWith("/")
        val complete = if (hasTrailingBoundary) {
            trimmed
        } else {
            trimmed.substringBeforeLast(' ', "").trimEnd()
        }
        return if (complete.isBlank()) "" else InternationalMorseDecoder.decode(complete)
    }
}
