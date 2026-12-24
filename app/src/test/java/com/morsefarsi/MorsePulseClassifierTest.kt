package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MorsePulseClassifierTest {
    @Test
    fun classifiesOneUnitPulseAsDot() {
        assertEquals(MorsePulseClassifier.Symbol.DOT, MorsePulseClassifier.classify(180))
    }

    @Test
    fun classifiesThreeUnitPulseAsDash() {
        assertEquals(MorsePulseClassifier.Symbol.DASH, MorsePulseClassifier.classify(540))
    }

    @Test
    fun classifiesValuesBelowTwoUnitsAsDot() {
        assertEquals(MorsePulseClassifier.Symbol.DOT, MorsePulseClassifier.classify(359, 180))
    }

    @Test
    fun classifiesTwoUnitsAndAboveAsDash() {
        assertEquals(MorsePulseClassifier.Symbol.DASH, MorsePulseClassifier.classify(360, 180))
        assertEquals(MorsePulseClassifier.Symbol.DASH, MorsePulseClassifier.classify(361, 180))
    }

    @Test
    fun rejectsInvalidDurationsAndUnits() {
        assertNull(MorsePulseClassifier.classify(0))
        assertNull(MorsePulseClassifier.classify(-10))
        assertNull(MorsePulseClassifier.classify(100, 0))
        assertNull(MorsePulseClassifier.classify(100, 1001))
    }
}
