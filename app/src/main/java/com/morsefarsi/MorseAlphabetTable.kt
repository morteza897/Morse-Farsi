package com.morsefarsi

/** Complete, searchable offline view of the encoder's supported International Morse symbols. */
internal object MorseAlphabetTable {
    private val codes = InternationalMorse.allCodes()

    fun render(query: String = ""): String {
        val normalized = query.trim().uppercase()
        val groups = listOf(
            "حروف انگلیسی" to ('A'..'Z').toList(),
            "اعداد" to ('0'..'9').toList(),
            "علائم نگارشی" to codes.keys.filter { !it.isLetterOrDigit() }.sorted()
        )
        return groups.mapNotNull { (title, characters) ->
            val rows = characters.filter { character ->
                val code = codes[character] ?: return@filter false
                normalized.isEmpty() || character.toString() == normalized ||
                    code.contains(normalized) || character.toString().contains(normalized)
            }
            if (rows.isEmpty()) null else buildString {
                append(title).append('\n')
                rows.forEach { character ->
                    append(character).append("    ").append(codes[character]).append('\n')
                }
            }.trimEnd()
        }.joinToString("\n\n").ifEmpty { "موردی با این جست‌وجو پیدا نشد." }
    }

    fun symbolCount(): Int = codes.size
}
