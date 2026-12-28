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
            while (time < end) {
                tracker.update(on, time, 180).forEach { event ->
                    event.symbol?.let(buffer::append)
                    event.gap?.let(buffer::markGap)
                }
                time = minOf(time + 16L, end)
            }
            tracker.update(on, time, 180).forEach { event ->
                event.symbol?.let(buffer::append)
                event.gap?.let(buffer::markGap)
            }
        }

        // S: three dots, O: three dashes, S: three dots.
        repeat(3) { signal(true, 180); signal(false, 180) }
        signal(false, 360) // completes the 3-unit letter gap
        repeat(3) { signal(true, 540); signal(false, 180) }
        signal(false, 360)
        repeat(2) { signal(true, 180); signal(false, 180) }
        signal(true, 180); signal(false, 180) // final dot; leave only its 1-unit intra-character tail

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

        assertEquals(1, events.count { it.symbol == MorsePulseClassifier.Symbol.DOT })
    }

    @Test
    fun distinguishesLetterAndWordGaps() {
        val tracker = MorseSignalReceptionTracker()
        val events = mutableListOf<MorseSignalReceptionTracker.Event>()
        tracker.update(true, 0)
        events += tracker.update(false, 180)
        events += tracker.update(false, 204)
        events += tracker.update(false, 720)
        events += tracker.update(false, 744)
        events += tracker.update(false, 1440)
        events += tracker.update(false, 1464)
        assertTrue(events.any { it.gap == MorseGapClassifier.Gap.LETTER })
        assertTrue(events.any { it.gap == MorseGapClassifier.Gap.WORD })
    }

    @Test
    fun adaptsToSlowerAndFasterSenderTiming() {
        val tracker = MorseSignalReceptionTracker()
        val buffer = MorseLiveBuffer()
        var time = 0L
        fun sample(on: Boolean, duration: Long, unit: Int) {
            val end = time + duration
            while (time < end) {
                tracker.update(on, time, 180).forEach { event ->
                    event.symbol?.let(buffer::append)
                    event.gap?.let(buffer::markGap)
                }
                time = minOf(time + 12L, end)
            }
            tracker.update(on, time, 180).forEach { event ->
                event.symbol?.let(buffer::append)
                event.gap?.let(buffer::markGap)
            }
        }
        // A 150 ms sender unit remains readable even though the receiver starts at 180 ms.
        repeat(3) { sample(true, 150, 150); sample(false, 150, 150) }
        sample(false, 300, 150)
        repeat(3) { sample(true, 450, 150); sample(false, 150, 150) }
        sample(false, 300, 150)
        repeat(2) { sample(true, 150, 150); sample(false, 150, 150) }
        sample(true, 150, 150); sample(false, 150, 150)
        assertEquals("... --- ...", buffer.text())
    }
    @Test
    fun keepsLetterAndWordSeparatorsInReceivedStream() {
        val tracker = MorseSignalReceptionTracker()
        val buffer = MorseLiveBuffer()
        var time = 0L

        fun signal(on: Boolean, duration: Long) {
            val end = time + duration
            while (time < end) {
                tracker.update(on, time, 180).forEach { event ->
                    event.symbol?.let(buffer::append)
                    event.gap?.let(buffer::markGap)
                }
                time = minOf(time + 12L, end)
            }
            tracker.update(on, time, 180).forEach { event ->
                event.symbol?.let(buffer::append)
                event.gap?.let(buffer::markGap)
            }
        }

        signal(true, 180)
        signal(false, 540)   // letter separator
        signal(true, 540)
        signal(false, 1260)  // word separator
        signal(true, 180)
        signal(false, 180)

        assertEquals(". - / .", buffer.text())
    }

}
