package com.repforge.core.sound

import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CuesTest {
    @Test
    fun `plates are banded at 5 and 15 kg`() {
        assertEquals(PlateBand.Light, PlateBand.of(Weight.kg(1.25)))
        assertEquals(PlateBand.Light, PlateBand.of(Weight.kg(4.999)))
        assertEquals(PlateBand.Medium, PlateBand.of(Weight.kg(5.0)))
        assertEquals(PlateBand.Medium, PlateBand.of(Weight.kg(14.999)))
        assertEquals(PlateBand.Heavy, PlateBand.of(Weight.kg(15.0)))
        assertEquals(PlateBand.Heavy, PlateBand.of(Weight.of(45.0, WeightUnit.Pounds)))
    }

    @Test
    fun `the heavier of two plates in a band plays slower`() {
        assertTrue(plateRate(Weight.kg(25.0)) < plateRate(Weight.kg(20.0)))
        assertTrue(plateRate(Weight.kg(10.0)) < plateRate(Weight.kg(5.0)))
        assertTrue(plateRate(Weight.kg(2.5)) < plateRate(Weight.kg(1.25)))
        assertTrue(plateOffRate(Weight.kg(25.0)) < plateOffRate(Weight.kg(5.0)))
    }

    @Test
    fun `rates stay close to natural for unusual weights`() {
        assertEquals(0.95f, plateRate(Weight.kg(100.0)), 0.001f)
        assertEquals(1.05f, plateRate(Weight.Zero), 0.001f)
        assertEquals(0.9f, plateOffRate(Weight.kg(100.0)), 0.001f)
    }

    @Test
    fun `a take is never repeated straight away and every take gets used`() {
        val picker = TakePicker(Random(1))
        val played = List(200) { picker.next("plate", 3) }

        played.zipWithNext().forEach { (first, second) -> assertNotEquals(first, second) }
        assertEquals(setOf(0, 1, 2), played.toSet())
    }

    @Test
    fun `each sound remembers its own last take`() {
        val picker = TakePicker(Random(1))
        var previous = picker.next("rack", 2)
        repeat(20) {
            picker.next("pin", 3)
            val take = picker.next("rack", 2)
            assertNotEquals(previous, take)
            previous = take
        }
    }

    @Test
    fun `a sound with one take keeps playing it`() {
        val picker = TakePicker(Random(1))

        assertEquals(listOf(0, 0, 0), List(3) { picker.next("rest", 1) })
    }
}
