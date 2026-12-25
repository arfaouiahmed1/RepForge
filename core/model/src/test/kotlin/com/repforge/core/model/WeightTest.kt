package com.repforge.core.model

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class WeightTest {
    @Test
    fun `pounds survive being stored as whole grams`() {
        val weight = Weight.of(45.0, WeightUnit.Pounds)

        assertEquals(20_412, weight.grams)
        assertEquals("45", weight.format(WeightUnit.Pounds, Locale.US))
    }

    @Test
    fun `text drops trailing zeros and follows the locale`() {
        assertEquals("82.5", Weight.kg(82.5).format(WeightUnit.Kilograms, Locale.US))
        assertEquals("1.25", Weight.kg(1.25).format(WeightUnit.Kilograms, Locale.US))
        assertEquals("82,5", Weight.kg(82.5).format(WeightUnit.Kilograms, Locale.FRANCE))
    }
}
