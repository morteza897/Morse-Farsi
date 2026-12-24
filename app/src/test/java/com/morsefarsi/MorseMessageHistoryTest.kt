package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MorseMessageHistoryTest {
    private val history = MorseMessageHistory()

    @Test
    fun encodesAndRestoresEntriesIncludingPersianText() {
        val entries = listOf(
            MorseMessageHistory.Entry("ارسالی", "سلام", ".... . .-.. .-.. ---", 1234L),
            MorseMessageHistory.Entry("دریافتی", "SOS", "... --- ...", 5678L)
        )
        assertEquals(entries, history.decode(history.encode(entries)))
    }

    @Test
    fun newestEntryIsFirstAndHistoryIsBounded() {
        var entries = emptyList<MorseMessageHistory.Entry>()
        repeat(60) { index ->
            entries = history.add(entries, MorseMessageHistory.Entry("ارسالی", "message $index", ".", index.toLong()))
        }
        assertEquals(MorseMessageHistory.MAX_ENTRIES, entries.size)
        assertEquals("message 59", entries.first().text)
        assertEquals("message 10", entries.last().text)
    }

    @Test
    fun duplicateLatestMessageIsReplacedRatherThanRepeated() {
        val first = MorseMessageHistory.Entry("دریافتی", "SOS", "... --- ...", 1L)
        val updated = first.copy(timestampMs = 2L)
        val entries = history.add(history.add(emptyList(), first), updated)
        assertEquals(1, entries.size)
        assertEquals(2L, entries.first().timestampMs)
    }

    @Test
    fun ignoresEmptyEntriesAndMalformedStoredLines() {
        assertTrue(history.add(emptyList(), MorseMessageHistory.Entry("دریافتی", "", "", 1L)).isEmpty())
        assertTrue(history.decode("not-a-valid-record").isEmpty())
    }
}
