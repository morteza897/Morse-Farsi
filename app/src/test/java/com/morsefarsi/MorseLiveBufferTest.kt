package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Test

class MorseLiveBufferTest {
    @Test
    fun clearsPreviouslyReceivedSymbolsAndSeparators() {
        val buffer = MorseLiveBuffer()
        buffer.append(MorsePulseClassifier.Symbol.DOT)
        buffer.markGap(MorseGapClassifier.Gap.WORD)
        buffer.append(MorsePulseClassifier.Symbol.DASH)

        buffer.clear()

        assertEquals("", buffer.text())
        buffer.append(MorsePulseClassifier.Symbol.DOT)
        assertEquals(".", buffer.text())
    }

    @Test
    fun appendsDotsAndDashesInArrivalOrder() {
        val buffer = MorseLiveBuffer()
        buffer.append(MorsePulseClassifier.Symbol.DOT)
        buffer.append(MorsePulseClassifier.Symbol.DASH)
        buffer.append(MorsePulseClassifier.Symbol.DOT)
        assertEquals(".-.", buffer.text())
    }

    @Test
    fun insertsSingleSeparatorBetweenLetters() {
        val buffer = MorseLiveBuffer()
        buffer.append(MorsePulseClassifier.Symbol.DOT)
        buffer.markGap(MorseGapClassifier.Gap.LETTER)
        buffer.markGap(MorseGapClassifier.Gap.LETTER)
        buffer.append(MorsePulseClassifier.Symbol.DASH)
        assertEquals(". -", buffer.text())
    }

    @Test
    fun upgradesLetterSeparatorToWordSeparator() {
        val buffer = MorseLiveBuffer()
        buffer.append(MorsePulseClassifier.Symbol.DOT)
        buffer.markGap(MorseGapClassifier.Gap.LETTER)
        buffer.markGap(MorseGapClassifier.Gap.WORD)
        buffer.append(MorsePulseClassifier.Symbol.DASH)
        assertEquals(". / -", buffer.text())
    }

    @Test
    fun ignoresGapsBeforeAnyReceivedSymbol() {
        val buffer = MorseLiveBuffer()
        buffer.markGap(MorseGapClassifier.Gap.LETTER)
        buffer.markGap(MorseGapClassifier.Gap.WORD)
        assertEquals("", buffer.text())
    }
}
