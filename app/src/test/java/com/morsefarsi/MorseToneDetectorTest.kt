package com.morsefarsi

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class MorseToneDetectorTest {
    private val sampleRate = 16000
    private val targetFrequency = 760

    private fun tone(frequency: Int, amplitude: Int = 9000): ShortArray =
        ShortArray(1024) { index ->
            (sin(2.0 * PI * frequency * index / sampleRate) * amplitude).toInt().toShort()
        }

    @Test
    fun detectsConfiguredMorseTone() {
        assertTrue(MorseToneDetector.detect(tone(targetFrequency), 1024, sampleRate, targetFrequency))
    }

    @Test
    fun rejectsSilence() {
        assertFalse(MorseToneDetector.detect(ShortArray(1024), 1024, sampleRate, targetFrequency))
    }

    @Test
    fun rejectsToneAtDifferentFrequency() {
        assertFalse(MorseToneDetector.detect(tone(1250), 1024, sampleRate, targetFrequency))
    }

    @Test
    fun rejectsVeryQuietSignal() {
        assertFalse(MorseToneDetector.detect(tone(targetFrequency, 100), 1024, sampleRate, targetFrequency))
    }

    @Test
    fun rejectsInvalidInput() {
        assertFalse(MorseToneDetector.detect(ShortArray(16), 16, sampleRate, targetFrequency))
    }
    @Test
    fun detectsAQuieterToneAtTheDefaultReceptionSensitivity() {
        val quietTone = tone(targetFrequency, 600)
        assertTrue(
            MorseToneDetector.detect(
                quietTone,
                quietTone.size,
                sampleRate,
                targetFrequency,
                minimumRms = MorseSensitivity.minimumRms(MorseSensitivity.DEFAULT_LEVEL),
                minimumToneRatio = MorseSensitivity.minimumToneRatio(MorseSensitivity.DEFAULT_LEVEL)
            )
        )
    }
}
