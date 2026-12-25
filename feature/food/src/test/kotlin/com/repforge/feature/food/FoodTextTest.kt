package com.repforge.feature.food

import com.repforge.core.model.Food
import com.repforge.core.model.FoodSource
import com.repforge.core.model.Nutrients
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodTextTest {
    private val skyr =
        Food("1", FoodSource.Custom, "Skyr, plain", "Isey", Nutrients(62.0, 11.0, null, 0.2), servingGrams = 170)

    @Test
    fun `an unknown number stays unknown for any weight`() {
        val portion = skyr.per100g.forGrams(200)

        assertEquals(124.0, checkNotNull(portion.kcal), 0.001)
        assertNull(portion.carbs)
        assertFalse(portion.isComplete)
    }

    @Test
    fun `a sum counts unknown as nothing`() {
        val total = listOf(skyr.per100g, Nutrients(100.0, 5.0, 10.0, null)).sum()

        assertEquals(162.0, checkNotNull(total.kcal), 0.001)
        assertEquals(10.0, checkNotNull(total.carbs), 0.001)
    }

    @Test
    fun `amounts take a comma and refuse nonsense`() {
        assertEquals(12.5, checkNotNull(parseAmount(" 12,5 ")), 0.0)
        assertNull(parseAmount("-1"))
        assertNull(parseAmount("NaN"))
        assertNull(parseAmount(""))
    }

    @Test
    fun `search matches the start of words in name and brand`() {
        assertTrue(matches("sky ise", skyr))
        assertFalse(matches("lain", skyr))
    }
}
