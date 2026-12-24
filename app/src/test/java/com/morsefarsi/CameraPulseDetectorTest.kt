package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CameraPulseDetectorTest {
    @Test
    fun classifiesOneUnitLightPulseAsDot() {
        val detector = CameraPulseDetector()
        assertNull(detector.update(false, 0L, 180))
        assertNull(detector.update(true, 100L, 180))
        assertEquals(MorsePulseClassifier.Symbol.DOT, detector.update(false, 280L, 180))
    }

    @Test
    fun classifiesThreeUnitLightPulseAsDash() {
        val detector = CameraPulseDetector()
        detector.update(false, 0L)
        detector.update(true, 100L)
        assertEquals(MorsePulseClassifier.Symbol.DASH, detector.update(false, 640L))
    }

    @Test
    fun ignoresRepeatedFramesWithoutStateChange() {
        val detector = CameraPulseDetector()
        detector.update(false, 0L)
        detector.update(true, 100L)
        assertNull(detector.update(true, 200L))
        assertEquals(MorsePulseClassifier.Symbol.DOT, detector.update(false, 280L))
    }

    @Test
    fun ignoresPulseWhenNoStartWasObserved() {
        val detector = CameraPulseDetector()
        assertNull(detector.update(false, 10L))
        assertNull(detector.update(false, 200L))
    }

    @Test
    fun resetDiscardsAnIncompletePulse() {
        val detector = CameraPulseDetector()
        detector.update(false, 0L)
        detector.update(true, 100L)
        detector.reset()
        assertNull(detector.update(false, 280L))
    }

    @Test
    fun rejectsInvalidTimeAndUnit() {
        val detector = CameraPulseDetector()
        assertNull(detector.update(true, -1L))
        assertNull(detector.update(false, 0L, 0))
    }
}
