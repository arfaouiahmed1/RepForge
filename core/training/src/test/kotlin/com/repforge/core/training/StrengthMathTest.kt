package com.repforge.core.training

import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.LoadType
import com.repforge.core.model.Muscle
import com.repforge.core.model.SetType
import com.repforge.core.model.Weight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StrengthMathTest {
    @Test
    fun estimatesWithEpley() {
        assertEquals(Weight(116_667), estimatedMax(kg(100.0), 5))
        assertEquals(kg(100.0), estimatedMax(kg(100.0), 1))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsZeroReps() {
        estimatedMax(kg(100.0), 0)
    }

    @Test
    fun estimatesOnlyFromReliableSets() {
        val barbell = EquipmentKind.Barbell

        assertEquals(Weight(133_333), set(100.0, 10).estimatedMax(barbell, null))
        assertEquals("Rough, but better than nothing", kg(150.0), set(100.0, 15).estimatedMax(barbell, null))
        assertNull(set(100.0, 16).estimatedMax(barbell, null))
        assertNull(set(100.0, 5, type = SetType.WarmUp).estimatedMax(barbell, null))
        assertNull(set(100.0, 5, type = SetType.Drop).estimatedMax(barbell, null))
        assertNull(set(0.0, 5).estimatedMax(barbell, null))
    }

    @Test
    fun addsBodyWeightToTheBelt() {
        val pullUp = set(10.0, 3)

        assertEquals(kg(99.0), pullUp.estimatedMax(EquipmentKind.BodyWeight, kg(80.0)))
        assertNull(pullUp.estimatedMax(EquipmentKind.BodyWeight, null))
        val exercise = lift(kind = EquipmentKind.BodyWeight).exercise
        assertEquals(kg(270.0), pullUp.tonnage(exercise, kg(80.0)))
        assertEquals(kg(30.0), pullUp.tonnage(exercise, null))
    }

    @Test
    fun countsOnlyTheAddedWeightOfAPartlySupportedLift() {
        val pushUp = lift(kind = EquipmentKind.BodyWeight).exercise.copy(loadType = LoadType.Single)

        assertEquals(kg(30.0), set(10.0, 3).tonnage(pushUp, kg(80.0)))
        assertNull(set(10.0, 3).estimatedMax(pushUp, kg(80.0)))
    }

    @Test
    fun countsBothDumbbellsAndNoWarmUps() {
        val workout =
            workout(
                lift(set(60.0, 10, type = SetType.WarmUp), set(100.0, 5)),
                lift(set(20.0, 10), kind = EquipmentKind.Dumbbell),
            )

        assertEquals(kg(900.0), workout.tonnage())
    }

    @Test
    fun celebratesOnlyABeatenBaseline() {
        assertFalse(isNewBest(kg(100.0), emptyList()))
        assertFalse(isNewBest(kg(100.0), listOf(kg(90.0), kg(100.0))))
        assertTrue(isNewBest(kg(101.0), listOf(kg(90.0), kg(100.0))))
    }

    @Test
    fun givesHelpersHalfASet() {
        val bench = lift(set(60.0, 8, type = SetType.WarmUp), set(100.0, 5), set(100.0, 5))

        val sets = setsPerMuscle(listOf(workout(bench), workout(bench)))

        assertEquals(mapOf(Muscle.Chest to 4.0, Muscle.Triceps to 2.0), sets)
    }
}
