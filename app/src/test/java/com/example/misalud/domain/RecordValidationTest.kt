package com.example.misalud.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordValidationTest {
    @Test
    fun allMeasurementsAreRequired() {
        val errors = RecordValidation.validate("", "", "", "")
        assertEquals(setOf("systolic", "diastolic", "glucose", "oxygen"), errors.keys)
    }

    @Test
    fun acceptsDecimalCommaAndSpaces() {
        val errors = RecordValidation.validate(" 120 ", "80", " 102,5 ", "98")
        assertTrue(errors.isEmpty())
        assertEquals(102.5, RecordValidation.parseGlucose("102,5")!!, 0.001)
    }

    @Test
    fun rejectsNonFiniteAndOutOfRangeValues() {
        listOf("NaN", "Infinity", "-Infinity", "0", "-10", "2001").forEach { value ->
            assertTrue("Debe rechazar glucosa $value", RecordValidation.validate("120", "80", value, "98").containsKey("glucose"))
        }
        assertTrue(RecordValidation.validate("120", "80", "100", "101").containsKey("oxygen"))
        assertTrue(RecordValidation.validate("120", "80", "100", "98.5").containsKey("oxygen"))
    }

    @Test
    fun rejectsReversedOrEqualPressure() {
        assertTrue(RecordValidation.validate("80", "120", "100", "98").containsKey("systolic"))
        assertTrue(RecordValidation.validate("100", "100", "100", "98").containsKey("systolic"))
        assertFalse(RecordValidation.validate("120", "80", "100", "98").containsKey("systolic"))
    }

    @Test
    fun limitsNotesLengthWithoutRequiringNotes() {
        assertTrue(RecordValidation.validate("120", "80", "100", "98", "a".repeat(501)).containsKey("notes"))
        assertTrue(RecordValidation.validate("120", "80", "100", "98", "").isEmpty())
    }
}
