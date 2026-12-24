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
        val supportedCount = normalized.count { it.isWhitespace() || it in supported }
        val ignoredCount = normalized.count { !it.isWhitespace() && it !in supported }
        return Result(
            morse = InternationalMorse.encode(text),
            supportedCharacters = normalized.count { !it.isWhitespace() && it in supported },
            ignoredCharacters = ignoredCount,
        )
    }
}
