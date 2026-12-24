package com.morsefarsi

/**
 * Builds the combined live result shown while receiving Morse from camera light.
 * Incomplete Morse symbols remain visible as Morse but are not presented as decoded text.
 */
internal object CameraLiveReceptionResult {
    fun format(morse: String, decoded: String): String {
        val cleanMorse = morse.trim()
        val cleanDecoded = decoded.trim()
        return when {
            cleanDecoded.isNotEmpty() -> buildString {
                append("متن دریافت‌شده:\n")
                append(cleanDecoded)
                if (cleanMorse.isNotEmpty()) {
                    append("\n\nکد مورس دریافتی:\n")
                    append(cleanMorse)
                }
            }
            cleanMorse.isNotEmpty() -> "در حال دریافت پیام…\nکد مورس:\n$cleanMorse"
            else -> "در انتظار دریافت نور مورس…"
        }
    }
}