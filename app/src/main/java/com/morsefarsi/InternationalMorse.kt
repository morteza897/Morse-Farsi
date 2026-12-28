package com.morsefarsi

/**
 * International Morse Code (ITU-R M.1677-1) encoder.
 *
 * Encodes International Morse letters, digits and standard punctuation.
 * One space separates encoded characters; " / " separates input words.
 * Unsupported non-whitespace characters are omitted.
 */
object InternationalMorse {
    private const val CHARACTER_SEPARATOR = " "
    private const val WORD_SEPARATOR = " / "

    private val codes: Map<Char, String> = mapOf(
        'A' to ".-",       'B' to "-...",     'C' to "-.-.",     'D' to "-..",
        'E' to ".",        'F' to "..-.",     'G' to "--.",      'H' to "....",
        'I' to "..",       'J' to ".---",     'K' to "-.-",      'L' to ".-..",
        'M' to "--",       'N' to "-.",       'O' to "---",      'P' to ".--.",
        'Q' to "--.-",     'R' to ".-.",      'S' to "...",      'T' to "-",
        'U' to "..-",      'V' to "...-",     'W' to ".--",      'X' to "-..-",
        'Y' to "-.--",     'Z' to "--..",

        '0' to "-----",    '1' to ".----",    '2' to "..---",    '3' to "...--",
        '4' to "....-",    '5' to ".....",    '6' to "-....",    '7' to "--...",
        '8' to "---..",    '9' to "----.",

        '.' to ".-.-.-", ',' to "--..--", '?' to "..--..",
        '\'' to ".----.", '!' to "-.-.--", '/' to "-..-.",
        '(' to "-.--.-", ')' to "-.--.-", '&' to ".-...",
        ':' to "---...", ';' to "-.-.-.", '=' to "-...-",
        '+' to ".-.-.", '-' to "-....-", '_' to "..--.-",
        '"' to ".-..-.", '

    /** Encodes text while preserving normalized character and word spacing. */
    fun encode(text: String): String {
        val encodedWords = mutableListOf<String>()
        val currentWord = mutableListOf<String>()

        fun finishWord() {
            if (currentWord.isNotEmpty()) {
                encodedWords += currentWord.joinToString(CHARACTER_SEPARATOR)
                currentWord.clear()
            }
        }

        for (character in normalize(text)) {
            if (character.isWhitespace()) {
                finishWord()
            } else {
                codes[character]?.let(currentWord::add)
            }
        }
        finishWord()

        return encodedWords.joinToString(WORD_SEPARATOR)
    }

    /** Exposes a read-only snapshot for validation and future receive/decode features. */
    fun supportedCharacters(): Set<Char> = codes.keys.toSet()

    /** Internal immutable-by-copy view used by the reverse decoder. */
    internal fun allCodes(): Map<Char, String> = codes.toMap()

    private fun normalize(text: String): String = buildString(text.length) {
        for (character in text.uppercase()) {
            append(
                when (character) {
                    '’', '‘', '＇' -> '\''
                    '“', '”', '＂' -> '"'
                    '–', '—', '−' -> '-'
                    '。' -> '.'
                    '，' -> ','
                    '？' -> '?'
                    '！' -> '!'
                    '：' -> ':'
                    '；' -> ';'
                    '／' -> '/'
                    else -> character
                }
            )
        }
    }
}
 to "...-..-", '@' to ".--.-.",

    )

    /** Encodes text while preserving normalized character and word spacing. */
    fun encode(text: String): String {
        val encodedWords = mutableListOf<String>()
        val currentWord = mutableListOf<String>()

        fun finishWord() {
            if (currentWord.isNotEmpty()) {
                encodedWords += currentWord.joinToString(CHARACTER_SEPARATOR)
                currentWord.clear()
            }
        }

        for (character in normalize(text)) {
            if (character.isWhitespace()) {
                finishWord()
            } else {
                codes[character]?.let(currentWord::add)
            }
        }
        finishWord()

        return encodedWords.joinToString(WORD_SEPARATOR)
    }

    /** Exposes a read-only snapshot for validation and future receive/decode features. */
    fun supportedCharacters(): Set<Char> = codes.keys.toSet()

    /** Internal immutable-by-copy view used by the reverse decoder. */
    internal fun allCodes(): Map<Char, String> = codes.toMap()

    private fun normalize(text: String): String = buildString(text.length) {
        for (character in text.uppercase()) {
            append(
                when (character) {
                    '’', '‘', '＇' -> '\''
                    '“', '”', '＂' -> '"'
                    '–', '—', '−' -> '-'
                    '。' -> '.'
                    '，' -> ','
                    '？' -> '?'
                    '！' -> '!'
                    '：' -> ':'
                    '；' -> ';'
                    '／' -> '/'
                    '！' -> '!'
                    else -> character
                }
            )
        }
    }
}
