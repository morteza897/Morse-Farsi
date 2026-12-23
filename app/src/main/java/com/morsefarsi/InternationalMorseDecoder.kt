package com.morsefarsi

/**
 * Decodes International Morse (ITU-R M.1677-1) into uppercase English text.
 *
 * A single space separates characters and "/" separates words. Readable display
 * glyphs (• and ━) are accepted as aliases for canonical dots and dashes.
 * The standard assigns the same pattern to both parentheses; decoding that
 * inherently ambiguous pattern deterministically returns "(".
 */
object InternationalMorseDecoder {
    private val reverseCodes: Map<String, Char> = buildMap {
        for ((character, code) in InternationalMorse.allCodes()) {
            if (!containsKey(code)) put(code, character)
        }
    }

    fun decode(encoded: String): String {
        val normalized = encoded.replace('•', '.').replace('━', '-').trim()
        if (normalized.isEmpty()) return ""

        val words = mutableListOf<String>()
        val currentWord = StringBuilder()
        for (token in normalized.split(Regex("\\s+"))) {
            if (token == "/") {
                if (currentWord.isNotEmpty()) {
                    words += currentWord.toString()
                    currentWord.setLength(0)
                }
            } else {
                currentWord.append(reverseCodes[token] ?: '�')
            }
        }
        if (currentWord.isNotEmpty()) words += currentWord.toString()
        return words.joinToString(" ")
    }
}
