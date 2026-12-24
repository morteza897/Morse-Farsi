package com.morsefarsi

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Lightweight Goertzel detector for the configured Morse tone.
 * Operates on microphone PCM samples entirely on-device.
 */
internal object MorseToneDetector {
    fun detect(
        samples: ShortArray,
        count: Int,
        sampleRate: Int,
        targetFrequencyHz: Int,
        minimumRms: Int = 350,
        minimumToneRatio: Double = 0.30
    ): Boolean {
        if (count < 32 || count > samples.size || sampleRate <= 0) return false
        if (targetFrequencyHz <= 0 || targetFrequencyHz >= sampleRate / 2) return false

        var sumSquares = 0.0
        for (i in 0 until count) {
            val value = samples[i].toDouble()
            sumSquares += value * value
        }
        val rms = sqrt(sumSquares / count)
        if (rms < minimumRms) return false

        val omega = 2.0 * PI * targetFrequencyHz / sampleRate
        val coefficient = 2.0 * cos(omega)
        var previous = 0.0
        var previousPrevious = 0.0
        for (i in 0 until count) {
            val window = 0.5 - 0.5 * cos(2.0 * PI * i / (count - 1))
            val current = samples[i].toDouble() * window + coefficient * previous - previousPrevious
            previousPrevious = previous
            previous = current
        }
        val power = previous * previous + previousPrevious * previousPrevious -
            coefficient * previous * previousPrevious
        val toneAmplitude = sqrt(power.coerceAtLeast(0.0)) * 2.0 / count
        return toneAmplitude >= maxOf(minimumRms.toDouble(), rms * minimumToneRatio)
    }
}
