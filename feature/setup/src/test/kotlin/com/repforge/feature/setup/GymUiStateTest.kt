package com.repforge.feature.setup

import com.repforge.core.model.Goal
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GymUiStateTest {
    @Test
    fun `body weight accepts a comma and rejects nonsense`() {
        assertEquals(Weight.kg(78.4), typed("78,4").parsedBodyWeight)
        listOf("abc", "-5", "0", "NaN", "5000").forEach { text ->
            assertNull(text, typed(text).parsedBodyWeight)
            assertTrue(text, typed(text).isBodyWeightWrong)
        }
    }

    @Test
    fun `an empty body weight is fine`() {
        assertNull(typed(" ").parsedBodyWeight)
        assertFalse(typed(" ").isBodyWeightWrong)
    }

    @Test
    fun `dumbbells run up to the chosen weight in both units`() {
        val pounds = GymPreset.Pounds

        assertEquals(25, GymPreset.Kilograms.gym().dumbbells.size)
        assertEquals(Weight.of(35.0, WeightUnit.Pounds), pounds.dumbbellsUpTo(Weight.of(35.0, pounds.unit)).last())
    }

    @Test
    fun `defaults keep strength goal and three days per week`() {
        assertEquals(Goal.Strength, typed("").goal)
        assertEquals(3, typed("").daysPerWeek)
    }

    private fun typed(text: String) = GymUiState(GymPreset.Kilograms.gym(), WeightUnit.Kilograms, text)
}
