package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MorseGapClassifierTest {
    @Test
    fun doesNotClassifyAnIntraCharacterGapAsLetterOrWord() {
        assertNull(MorseGapClassifier.classify(0))
        assertNull(MorseGapClassifier.classify(179, 180))
        assertNull(MorseGapClassifier.classify(539, 180))
    }

    @Test
    fun classifiesThreeUnitsAsLetterGap() {
        assertEquals(MorseGapClassifier.Gap.LETTER, MorseGapClassifier.classify(540, 180))
        assertEquals(MorseGapClassifier.Gap.LETTER, MorseGapClassifier.classify(1259, 180))
    }

    @Test
    fun classifiesSevenUnitsAsWordGap() {
        assertEquals(MorseGapClassifier.Gap.WORD, MorseGapClassifier.classify(1260, 180))
        assertEquals(MorseGapClassifier.Gap.WORD, MorseGapClassifier.classify(1400, 180))
    }

    @Test
    fun rejectsInvalidDurationAndUnit() {
        assertNull(MorseGapClassifier.classify(-1, 180))
        assertNull(MorseGapClassifier.classify(500, 0))
        assertNull(MorseGapClassifier.classify(500, 1001))
    }
}
