package com.repforge.core.training

import com.repforge.core.model.EquipmentKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LoadableWeightsTest {
    private val belt = gym(plates = listOf(pairs(10.0, 1), pairs(5.0, 1)))

    @Test
    fun stepsABarbellByTheSmallestPairOfPlates() {
        assertEquals(kg(102.5), nextLoadable(kg(100.0), EquipmentKind.Barbell, gym()))
        assertEquals(kg(97.5), previousLoadable(kg(100.0), EquipmentKind.Barbell, gym()))
    }

    @Test
    fun hasNothingBelowTheEmptyBar() {
        assertNull(previousLoadable(kg(20.0), EquipmentKind.Barbell, gym()))
    }

    @Test
    fun doesNotOfferTheSamePoundLoadAgain() {
        val pounds = gym(bar = lb(45.0), plates = listOf(pairs(20.412, 4), pairs(11.34, 1)))

        // 45 lb bar with a 45 and a 25 on each side.
        assertEquals(kg(83.916), nextLoadable(lb(135.0), EquipmentKind.Barbell, pounds))
    }

    @Test
    fun stopsAtTheEndsOfTheDumbbellRack() {
        assertNull(nextLoadable(kg(14.0), EquipmentKind.Dumbbell, gym()))
        assertNull(previousLoadable(kg(10.0), EquipmentKind.Dumbbell, gym()))
        assertEquals(kg(12.0), nextLoadable(kg(10.0), EquipmentKind.Dumbbell, gym()))
    }

    @Test
    fun usesTheAddOnForHalfStackSteps() {
        assertEquals(kg(42.5), nextLoadable(kg(40.0), EquipmentKind.Stack, gym()))
        assertEquals(kg(7.5), previousLoadable(kg(10.0), EquipmentKind.Stack, gym()))
        assertEquals(kg(102.5), nextLoadable(kg(100.0), EquipmentKind.Stack, gym()))
        assertNull(nextLoadable(kg(102.5), EquipmentKind.Stack, gym()))
    }

    @Test
    fun hangsBothPlatesOfAPairFromTheBelt() {
        assertEquals(kg(5.0), nextLoadable(kg(0.0), EquipmentKind.BodyWeight, belt))
        assertEquals(kg(15.0), nextLoadable(kg(10.0), EquipmentKind.BodyWeight, belt))
        assertEquals(kg(30.0), nextLoadable(kg(25.0), EquipmentKind.BodyWeight, belt))
        assertNull(nextLoadable(kg(30.0), EquipmentKind.BodyWeight, belt))
        assertNull(previousLoadable(kg(0.0), EquipmentKind.BodyWeight, belt))
    }
}
