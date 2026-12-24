package com.morsefarsi

/** Creates plain-text payloads for Android's system share sheet. */
internal object MorseShareFormatter {
    fun format(direction: String, text: String, morse: String): String {
        val cleanText = text.trim()
        val cleanMorse = morse.trim()
        if (cleanText.isEmpty() && cleanMorse.isEmpty()) return ""
        return buildList {
            if (direction.isNotBlank()) add(direction.trim())
            if (cleanText.isNotEmpty()) add("متن: $cleanText")
            if (cleanMorse.isNotEmpty()) add("کد مورس: $cleanMorse")
        }.joinToString("\n")
    }
}
