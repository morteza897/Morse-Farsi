package com.morsefarsi

/** Stores a bounded, on-device list of starred Morse messages. */
internal class MorseFavorites {
    companion object { const val MAX_ENTRIES = 50 }

    fun toggle(entries: List<MorseMessageHistory.Entry>, entry: MorseMessageHistory.Entry): List<MorseMessageHistory.Entry> {
        val exists = entries.any { it.direction == entry.direction && it.text == entry.text && it.morse == entry.morse }
        return if (exists) {
            entries.filterNot { it.direction == entry.direction && it.text == entry.text && it.morse == entry.morse }
        } else {
            (listOf(entry) + entries).take(MAX_ENTRIES)
        }
    }
}
