package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CameraGapDetectorTest {
    @Test
    fun detectsLetterGapAfterTwoUnitsOfDarknessWithTimingTolerance() {
        val detector = CameraGapDetector()
        assertNull(detector.update(false, 0L, 180))
        assertNull(detector.update(true, 100L, 180))
        assertNull(detector.update(false, 280L, 180))
        assertNull(detector.update(false, 639L, 180))
        assertEquals(MorseGapClassifier.Gap.LETTER, detector.update(false, 640L, 180))
    }

    @Test
    fun detectsWordGapAndDoesNotEmitItTwice() {
        val detector = CameraGapDetector()
        detector.update(false, 0L)
        detector.update(true, 100L)
        detector.update(false, 280L)
        assertEquals(MorseGapClassifier.Gap.LETTER, detector.update(false, 640L))
        assertEquals(MorseGapClassifier.Gap.WORD, detector.update(false, 1180L))
        assertNull(detector.update(false, 1540L))
    }

    @Test
    fun resetsGapWhenLightTurnsOnAgain() {
        val detector = CameraGapDetector()
        detector.update(false, 0L)
        detector.update(true, 100L)
        detector.update(false, 280L)
        assertNull(detector.update(false, 600L))
        assertNull(detector.update(true, 610L))
        assertNull(detector.update(false, 700L))
        assertNull(detector.update(false, 1059L))
        assertEquals(MorseGapClassifier.Gap.LETTER, detector.update(false, 1060L))
    }

    @Test
    fun doesNotDetectGapBeforeAnObservedLightPulse() {
        val detector = CameraGapDetector()
        assertNull(detector.update(false, 0L))
        assertNull(detector.update(false, 2000L))
    }

    @Test
    fun resetDiscardsPreviousPulseAndGap() {
        val detector = CameraGapDetector()
        detector.update(false, 0L)
        detector.update(true, 100L)
        detector.update(false, 280L)
        detector.reset()
        assertNull(detector.update(false, 1000L))
        assertNull(detector.update(false, 2000L))
    }

    @Test
    fun rejectsInvalidTimeAndUnit() {
        val detector = CameraGapDetector()
        assertNull(detector.update(false, -1L))
        assertNull(detector.update(false, 0L, 0))
        assertNull(detector.update(false, 0L, 1001))
    }
}
