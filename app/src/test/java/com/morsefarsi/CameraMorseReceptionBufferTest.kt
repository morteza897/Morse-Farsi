package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Test

class CameraMorseReceptionBufferTest {
    @Test
    fun buildsMorseCodeFromReceivedLightPulses() {
        val buffer = CameraMorseReceptionBuffer()
        buffer.append(MorsePulseClassifier.Symbol.DOT)
        buffer.append(MorsePulseClassifier.Symbol.DASH)
        assertEquals(".-", buffer.text())
    }

    @Test
    fun insertsLetterSeparatorAfterLetterGap() {
        val buffer = CameraMorseReceptionBuffer()
        buffer.append(MorsePulseClassifier.Symbol.DOT)
        buffer.markGap(MorseGapClassifier.Gap.LETTER)
        buffer.append(MorsePulseClassifier.Symbol.DASH)
        assertEquals(". -", buffer.text())
    }

    @Test
    fun insertsWordSeparatorAfterWordGap() {
        val buffer = CameraMorseReceptionBuffer()
        buffer.append(MorsePulseClassifier.Symbol.DOT)
        buffer.markGap(MorseGapClassifier.Gap.WORD)
        buffer.append(MorsePulseClassifier.Symbol.DASH)
        assertEquals(". / -", buffer.text())
    }

    @Test
    fun upgradesLetterGapToWordGapWithoutDuplicateSeparators() {
        val buffer = CameraMorseReceptionBuffer()
        buffer.append(MorsePulseClassifier.Symbol.DOT)
        buffer.markGap(MorseGapClassifier.Gap.LETTER)
        buffer.markGap(MorseGapClassifier.Gap.WORD)
        buffer.append(MorsePulseClassifier.Symbol.DASH)
        assertEquals(". / -", buffer.text())
    }

    @Test
    fun clearRemovesPreviouslyReceivedMorse() {
        val buffer = CameraMorseReceptionBuffer()
        buffer.append(MorsePulseClassifier.Symbol.DOT)
        buffer.markGap(MorseGapClassifier.Gap.WORD)
        buffer.clear()
        assertEquals("", buffer.text())
    }
    @Test
    fun decodesCompletedCameraReceivedLettersIntoEnglish() {
        val buffer = CameraMorseReceptionBuffer()
        buffer.append(MorsePulseClassifier.Symbol.DOT)
        buffer.markGap(MorseGapClassifier.Gap.LETTER)
        assertEquals("E", MorseReceptionDecoder.decodeCompleted(buffer.text()))

        buffer.append(MorsePulseClassifier.Symbol.DASH)
        buffer.markGap(MorseGapClassifier.Gap.WORD)
        assertEquals("E T", MorseReceptionDecoder.decodeCompleted(buffer.text()))
    }

    @Test
    fun doesNotDecodeAnIncompleteCameraReceivedLetter() {
        val buffer = CameraMorseReceptionBuffer()
        buffer.append(MorsePulseClassifier.Symbol.DOT)
        assertEquals("", MorseReceptionDecoder.decodeCompleted(buffer.text()))
    }

}
