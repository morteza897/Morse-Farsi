package com.morsefarsi

/**
 * Fast, fully offline English-to-Morse conversion.
 *
 * The standard encoder is the single source of truth, so spacing and supported
 * punctuation stay identical to the main conversion workflow.
 */
object MorseQuickConverter {
    const val MAX_INPUT_LENGTH = 2000

    data class Result(
        val morse: String,
        val supportedCharacters: Int,
        val ignoredCharacters: Int,
    ) {
        val hasOutput: Boolean get() = morse.isNotEmpty()
    }

    fun convert(text: String): Result {
        require(text.length <= MAX_INPUT_LENGTH) { "متن نباید بیشتر از ۲۰۰۰ نویسه باشد." }
        val normalized = text.uppercase()
        val supported = InternationalMorse.supportedCharacters()
        // Count Unicode code points, not UTF-16 code units, so a supplementary
        // character such as an emoji is reported as one unsupported symbol.
        val codePoints = normalized.codePoints().toArray()
        val supportedCount = codePoints.count { codePoint ->
            !Character.isWhitespace(codePoint) &&
                codePoint <= Char.MAX_VALUE.code &&
                codePoint.toChar() in supported
        }
        val ignoredCount = codePoints.count { codePoint ->
            !Character.isWhitespace(codePoint) &&
                (codePoint > Char.MAX_VALUE.code || codePoint.toChar() !in supported)
        }
        return Result(
            morse = InternationalMorse.encode(text),
            supportedCharacters = supportedCount,
            ignoredCharacters = ignoredCount,
        )
    }
}
