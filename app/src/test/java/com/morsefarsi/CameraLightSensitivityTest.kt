package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraLightSensitivityTest {
    @Test
    fun defaultLevelPreservesExistingDetectorThresholds() {
        val thresholds = CameraLightSensitivity.thresholds(5)
        assertEquals(120, thresholds.onThreshold)
        assertEquals(85, thresholds.offThreshold)
    }

    @Test
    fun higherSensitivityLowersBothBrightnessThresholds() {
        val low = CameraLightSensitivity.thresholds(1)
        val high = CameraLightSensitivity.thresholds(10)
        assertTrue(high.onThreshold < low.onThreshold)
        assertTrue(high.offThreshold < low.offThreshold)
    }

    @Test
    fun thresholdsAlwaysKeepHysteresisAndValidLumaValues() {
        for (level in CameraLightSensitivity.MIN_LEVEL..CameraLightSensitivity.MAX_LEVEL) {
            val thresholds = CameraLightSensitivity.thresholds(level)
            assertTrue(thresholds.onThreshold in 1..255)
            assertTrue(thresholds.offThreshold in 0 until thresholds.onThreshold)
        }
    }

    @Test
    fun outOfRangeLevelsAreClamped() {
        assertEquals(CameraLightSensitivity.thresholds(1), CameraLightSensitivity.thresholds(0))
        assertEquals(CameraLightSensitivity.thresholds(10), CameraLightSensitivity.thresholds(11))
    }

    @Test
    fun providesPersianSensitivityDescriptions() {
        assertEquals("کم", CameraLightSensitivity.description(1))
        assertEquals("متوسط", CameraLightSensitivity.description(5))
        assertEquals("زیاد", CameraLightSensitivity.description(10))
    }
}
