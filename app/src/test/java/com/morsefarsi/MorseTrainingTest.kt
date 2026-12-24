package com.morsefarsi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MorseTrainingTest {
    @Test fun lessonCardsCoverLettersAndDigits() {
        assertEquals('E', MorseTraining.card(0).character)
        assertEquals('1', MorseTraining.card(10).character)
        assertEquals(MorseTraining.size(), (0 until MorseTraining.size()).map { MorseTraining.card(it).character }.distinct().size)
    }

    @Test fun wrapsAroundAtEnd() {
        assertEquals(MorseTraining.card(0), MorseTraining.card(MorseTraining.size()))
    }

    @Test fun checksAnswersIgnoringCaseAndWhitespace() {
        assertTrue(MorseTraining.check(0, " e "))
        assertFalse(MorseTraining.check(0, "T"))
        assertFalse(MorseTraining.check(0, "EE"))
        assertFalse(MorseTraining.check(0, ""))
    }

    @Test fun lessonExplainsCurrentCode() {
        assertTrue(MorseTraining.lesson(0).contains("E"))
        assertTrue(MorseTraining.lesson(0).contains("."))
    }
}
