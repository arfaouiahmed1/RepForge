package com.repforge.core.training

import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Gym
import com.repforge.core.model.PlatePair
import com.repforge.core.model.Weight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DropWeightTest {
    private val gym = Gym(
        bar = Weight.kg(20.0),
        plates = listOf(PlatePair(Weight.kg(20.0), 2), PlatePair(Weight.kg(5.0), 1), PlatePair(Weight.kg(2.5), 1)),
        dumbbells = listOf(Weight.kg(10.0), Weight.kg(20.0), Weight.kg(22.5)),
        stackStep = Weight.kg(5.0),
        stackMax = Weight.kg(100.0),
        stackAddOn = null,
    )

    @Test
    fun takesAboutAFifthOff() {
        assertEquals(Weight.kg(80.0), dropWeight(Weight.kg(100.0), EquipmentKind.Stack, gym))
        assertEquals(Weight.kg(75.0), dropWeight(Weight.kg(100.0), EquipmentKind.Barbell, gym))
    }

    @Test
    fun takesTheNearestLoadWhenAFifthCannotBeMade() {
        assertEquals(Weight.kg(20.0), dropWeight(Weight.kg(22.5), EquipmentKind.Dumbbell, gym))
    }

    @Test
    fun hasNothingBelowTheLightestLoad() {
        assertNull(dropWeight(Weight.kg(20.0), EquipmentKind.Barbell, gym))
        assertNull(dropWeight(Weight.kg(10.0), EquipmentKind.Dumbbell, gym))
    }
}
