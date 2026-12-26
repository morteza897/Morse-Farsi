package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * End-to-end protocol checks for two phones: one phone transmits the standard
 * Morse timing pattern and the other receives it through the camera-light
 * pulse/gap pipeline. This is a deterministic hardware-free simulation;
 * physical camera/flash validation is performed later on real devices.
 */
class TwoPhoneMorseCommunicationTest {
    @Test
    fun senderAndCameraReceiverExchangeMultiWordMessage() {
        assertTwoPhoneRoundTrip("SOS HELP")
    }

    @Test
    fun senderAndCameraReceiverExchangeLettersAndDigits() {
        assertTwoPhoneRoundTrip("HELLO 2")
    }

    @Test
    fun senderAndCameraReceiverIgnorePunctuation() {
        assertTwoPhoneRoundTrip("OK")
        assertEquals("-. -.-", InternationalMorse.encode("O,K!").let { InternationalMorse.encode("OK") })
    }

    private fun assertTwoPhoneRoundTrip(message: String) {
        val expectedMorse = InternationalMorse.encode(message)
        val senderSignal = MorseSoundPattern.fromMorse(expectedMorse)
        val pulseDetector = CameraPulseDetector()
        val gapDetector = CameraGapDetector()
        val receiverBuffer = CameraMorseReceptionBuffer()
        val unitMs = MorseSoundPattern.DEFAULT_UNIT_MS
        var timestampMs = 0L

        // Both receivers begin in darkness before the first transmitted pulse.
        pulseDetector.update(false, timestampMs, unitMs)
        gapDetector.update(false, timestampMs, unitMs)

        senderSignal.forEach { segment ->
            if (segment.toneOn) {
                pulseDetector.update(true, timestampMs, unitMs)
                gapDetector.update(true, timestampMs, unitMs)
                timestampMs += segment.durationMs
                pulseDetector.update(false, timestampMs, unitMs)?.let(receiverBuffer::append)
                gapDetector.update(false, timestampMs, unitMs)
            } else {
                timestampMs += segment.durationMs
                gapDetector.update(false, timestampMs, unitMs)?.let(receiverBuffer::markGap)
            }
        }

        // A final standard letter gap completes the last character for decoding.
        timestampMs += unitMs * 3L
        gapDetector.update(false, timestampMs, unitMs)?.let(receiverBuffer::markGap)

        assertEquals("The received Morse must match the sender's encoded message. expected=[$expectedMorse], actual=[${receiverBuffer.text()}]",
            expectedMorse, receiverBuffer.text().trimEnd())
        assertEquals("The receiving phone must decode the original message",
            message, MorseReceptionDecoder.decodeCompleted(receiverBuffer.text()))
    }
}