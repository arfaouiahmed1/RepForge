package com.repforge.core.training

import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.LoadType
import com.repforge.core.model.MovementPattern
import com.repforge.core.model.Muscle
import com.repforge.core.model.SetType
import com.repforge.core.model.Weight
import com.repforge.core.model.WorkoutSet
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class LoadTypeTonnageTest {
    @Test
    fun singleDumbbellDoesNotDoubleTonnage() {
        val goblet = Exercise(
            id = "goblet",
            name = "Goblet squat",
            kind = EquipmentKind.Dumbbell,
            muscle = Muscle.Quads,
            helpers = setOf(Muscle.Glutes),
            restSeconds = 120,
            cues = emptyList(),
            loadType = LoadType.Single,
            pattern = MovementPattern.Squat,
        )
        val set = set(weight = kg(24.0), reps = 10)

        assertEquals(kg(240.0), set.tonnage(goblet, bodyWeight = kg(80.0)))
    }

    @Test
    fun assistedLiftSubtractsAssistanceWithoutGoingNegative() {
        val assisted = Exercise(
            id = "assisted_pull",
            name = "Assisted pull-up",
            kind = EquipmentKind.BodyWeight,
            muscle = Muscle.Lats,
            helpers = setOf(Muscle.Biceps),
            restSeconds = 120,
            cues = emptyList(),
            loadType = LoadType.Assisted,
            pattern = MovementPattern.VerticalPull,
        )

        assertEquals(kg(500.0), set(kg(30.0), 10).tonnage(assisted, bodyWeight = kg(80.0)))
        assertEquals(Weight.Zero, set(kg(100.0), 5).tonnage(assisted, bodyWeight = kg(80.0)))
    }

    @Test
    fun bandAndNoneProduceZeroWeightTonnage() {
        val band = Exercise(
            id = "band_pull",
            name = "Band pull-apart",
            kind = EquipmentKind.Stack,
            muscle = Muscle.UpperBack,
            helpers = emptySet(),
            restSeconds = 60,
            cues = emptyList(),
            loadType = LoadType.Band,
        )

        assertEquals(Weight.Zero, set(kg(10.0), 15).tonnage(band, bodyWeight = null))
    }

    private fun set(weight: Weight, reps: Int, type: SetType = SetType.Working) = WorkoutSet(
        id = "s",
        type = type,
        weight = weight,
        reps = reps,
        repsLeft = null,
        completedAt = Instant.EPOCH,
    )
}
