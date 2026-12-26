package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MorseSignalReceptionTrackerTest {
    @Test
    fun decodesSosWithLetterBoundaries() {
        val tracker = MorseSignalReceptionTracker()
        val buffer = MorseLiveBuffer()
        var time = 0L

        fun signal(on: Boolean, duration: Long) {
            val end = time + duration
            while (time <= end) {
                tracker.update(on, time, 180).forEach { event ->
                    event.symbol?.let(buffer::append)
                    event.gap?.let(buffer::markGap)
                }
                time += 16L
            }
            time = end
        }

        // S: three dots, O: three dashes, S: three dots.
        repeat(3) { signal(true, 180); signal(false, 180) }
        signal(false, 360) // complete the 3-unit letter gap (including prior 1-unit tail)
        repeat(3) { signal(true, 540); signal(false, 180) }
        signal(false, 360)
        repeat(3) { signal(true, 180); signal(false, 180) }
        signal(false, 600)

        assertEquals("... --- ...", buffer.text())
        assertEquals("SOS", InternationalMorseDecoder.decode(buffer.text()))
    }

    @Test
    fun ignoresBriefDropoutInsideTone() {
        val tracker = MorseSignalReceptionTracker()
        val events = mutableListOf<MorseSignalReceptionTracker.Event>()
        events += tracker.update(true, 0)
        events += tracker.update(false, 80)
        events += tracker.update(true, 96)
        events += tracker.update(false, 180)
        events += tracker.update(false, 212)

        assertTrue(events.none { it.symbol == MorsePulseClassifier.Symbol.DOT })
        assertEquals(1, events.count { it.symbol == MorsePulseClassifier.Symbol.DOT })
    }

    @Test
    fun distinguishesLetterAndWordGaps() {
        val tracker = MorseSignalReceptionTracker()
        val events = mutableListOf<MorseSignalReceptionTracker.Event>()
        tracker.update(true, 0)
        events += tracker.update(false, 180)
        events += tracker.update(false, 204)
        events += tracker.update(false, 1440)
        events += tracker.update(false, 1464)
        assertTrue(events.any { it.gap == MorseGapClassifier.Gap.LETTER })
        assertTrue(events.any { it.gap == MorseGapClassifier.Gap.WORD })
    }
}
