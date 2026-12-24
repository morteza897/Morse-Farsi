package com.morsefarsi

/** Validates and bounds plain text read from the device clipboard. */
internal object MorseClipboardText {
    fun prepare(text: String, maxCharacters: Int = 2000): String? {
        if (maxCharacters <= 0) return null
        val cleaned = text.replace("\u0000", "").trim()
        if (cleaned.isEmpty()) return null
        return cleaned.take(maxCharacters).takeIf { it.isNotBlank() }
    }
}
