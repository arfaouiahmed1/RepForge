package com.repforge.feature.food

import com.repforge.core.model.Weight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TargetMathTest {
    @Test
    fun `carbs take what protein and fat leave`() {
        assertEquals(310, carbsFor(kcal = 2_600, protein = 160, fat = 80))
        assertEquals(0, carbsFor(kcal = 1_000, protein = 200, fat = 80))
    }

    @Test
    fun `filled up carbs always meet the calories`() {
        for (kcal in 1_500..1_520) {
            val macros = MacroGrams(protein = 120, carbs = carbsFor(kcal, protein = 120, fat = 51), fat = 51)

            assertTrue("$kcal against ${macros.kcal}", isFilledBy(kcal, macros))
        }
        assertFalse(isFilledBy(2_600, MacroGrams(protein = 160, carbs = 300, fat = 80)))
    }

    @Test
    fun `the plus button starts from the body weight`() {
        assertEquals(130, startingGrams(1.6, Weight.kg(82.4), step = 5))
        assertEquals(120, startingGrams(1.6, bodyWeight = null, step = 5))
    }
}
