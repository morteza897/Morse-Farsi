package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MorseGapClassifierTest {
    @Test
    fun doesNotClassifyAnIntraCharacterGapAsLetterOrWord() {
        assertNull(MorseGapClassifier.classify(0))
        assertNull(MorseGapClassifier.classify(179, 180))
        assertNull(MorseGapClassifier.classify(359, 180))
    }

    @Test
    fun detectsLetterGapBeforeFullThreeUnitsToAllowRealWorldTimingLoss() {
        assertEquals(MorseGapClassifier.Gap.LETTER, MorseGapClassifier.classify(360, 180))
        assertEquals(MorseGapClassifier.Gap.LETTER, MorseGapClassifier.classify(539, 180))
    }

    @Test
    fun detectsWordGapBeforeFullSevenUnitsToAllowRealWorldTimingLoss() {
        assertEquals(MorseGapClassifier.Gap.WORD, MorseGapClassifier.classify(900, 180))
        assertEquals(MorseGapClassifier.Gap.WORD, MorseGapClassifier.classify(1260, 180))
    }

    @Test
    fun rejectsInvalidDurationAndUnit() {
        assertNull(MorseGapClassifier.classify(-1, 180))
        assertNull(MorseGapClassifier.classify(500, 0))
        assertNull(MorseGapClassifier.classify(500, 1001))
    }
}
