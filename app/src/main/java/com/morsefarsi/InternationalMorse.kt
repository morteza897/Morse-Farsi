package com.morsefarsi

/**
 * International Morse Code (ITU-R M.1677-1) encoder.
 *
 * A single space separates encoded characters and "/" separates words.
 * Unsupported characters are omitted; supported punctuation is encoded
 * using the internationally standardized patterns.
 */
object InternationalMorse {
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

        '.' to ".-.-.-",   ',' to "--..--",   ':' to "---...",   '?' to "..--..",
        '\'' to ".----.", '!' to "-.-.--",   '-' to "-....-",   '/' to "-..-.",
        '(' to "-.--.-",   ')' to "-.--.-",   '"' to ".-..-.",   '=' to "-...-",
        '+' to ".-.-.",    '@' to ".--.-.",   '&' to ".-...",    '_' to "..--.-",
        '$' to "...-..-",  ';' to "-.-.-."
    )

    /** Returns the standard Morse representation of supported text. */
    fun encode(text: String): String {
        val normalized = normalize(text)
        return buildString {
            var previousWasWhitespace = true
            for (character in normalized) {
                if (character.isWhitespace()) {
                    if (isNotEmpty() && last() != '/') append(" /")
                    previousWasWhitespace = true
                    continue
                }
                val code = codes[character]
                if (code != null) {
                    if (isNotEmpty() && last() != '/') append(' ')
                    append(code)
                    previousWasWhitespace = false
                }
            }
        }
    }

    /** Exposes a read-only snapshot for validation and future receive/decode features. */
    fun supportedCharacters(): Set<Char> = codes.keys.toSet()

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
                    '／', '\\' -> '/'
                    else -> character
                }
            )
        }
    }
}
