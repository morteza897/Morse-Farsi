package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CameraLightStateDetectorTest {
    @Test
    fun detectsBrightFrameAsLightOn() {
        assertEquals(true, CameraLightStateDetector().update(180))
    }

    @Test
    fun detectsDarkFrameAsLightOff() {
        val detector = CameraLightStateDetector()
        detector.update(180)
        assertEquals(false, detector.update(40))
    }

    @Test
    fun keepsPreviousStateInsideHysteresisBand() {
        val detector = CameraLightStateDetector()
        assertEquals(true, detector.update(130))
        assertEquals(true, detector.update(100))
        assertEquals(false, detector.update(80))
        assertEquals(false, detector.update(100))
    }

    @Test
    fun waitsForClearSignalAndResets() {
        val detector = CameraLightStateDetector()
        assertNull(detector.update(100))
        detector.update(150)
        detector.reset()
        assertNull(detector.isLightOn)
        assertNull(detector.update(100))
    }

    @Test
    fun ignoresOutOfRangeBrightness() {
        val detector = CameraLightStateDetector()
        assertNull(detector.update(-1))
        assertNull(detector.update(256))
    }
}
