package com.morsefarsi

import java.util.Base64

/** Local, bounded history of translated and received Morse messages. */
internal class MorseMessageHistory {
    data class Entry(
        val direction: String,
        val text: String,
        val morse: String,
        val timestampMs: Long
    )

    companion object {
        const val MAX_ENTRIES = 50
        private const val FIELD_SEPARATOR = "|"
        private const val RECORD_SEPARATOR = "\n"
    }

    fun add(entries: List<Entry>, entry: Entry): List<Entry> {
        if (entry.text.isBlank() && entry.morse.isBlank()) return entries
        val latest = entries.firstOrNull()
        val isGrowingReception = latest != null &&
            latest.direction == entry.direction &&
            entry.text.startsWith(latest.text) &&
            entry.morse.startsWith(latest.morse)
        val normalized = if (isGrowingReception) entries.drop(1) else entries.filterNot {
            it.direction == entry.direction && it.text == entry.text && it.morse == entry.morse
        }
        return (listOf(entry) + normalized).take(MAX_ENTRIES)
    }

    fun encode(entries: List<Entry>): String = entries.take(MAX_ENTRIES).joinToString(RECORD_SEPARATOR) { entry ->
        listOf(entry.direction, entry.text, entry.morse).joinToString(FIELD_SEPARATOR) {
            Base64.getUrlEncoder().withoutPadding().encodeToString(it.toByteArray(Charsets.UTF_8))
        } + FIELD_SEPARATOR + entry.timestampMs
    }

    fun decode(value: String?): List<Entry> {
        if (value.isNullOrBlank()) return emptyList()
        return value.lineSequence().mapNotNull { line ->
            val fields = line.split(FIELD_SEPARATOR)
            if (fields.size != 4) return@mapNotNull null
            try {
                Entry(
                    direction = decodeField(fields[0]),
                    text = decodeField(fields[1]),
                    morse = decodeField(fields[2]),
                    timestampMs = fields[3].toLong()
                )
            } catch (_: Exception) {
                null
            }
        }.take(MAX_ENTRIES).toList()
    }

    private fun decodeField(value: String): String =
        String(Base64.getUrlDecoder().decode(value), Charsets.UTF_8)
}
