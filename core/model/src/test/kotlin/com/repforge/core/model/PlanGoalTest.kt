package com.repforge.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class PlanGoalTest {
    private val bench = Exercise(
        id = "bench",
        name = "Bench press",
        kind = EquipmentKind.Barbell,
        muscle = Muscle.Chest,
        helpers = setOf(Muscle.Triceps),
        restSeconds = 120,
        cues = emptyList(),
    )

    @Test
    fun `toPlanned picks sets, reps and reps left for each goal`() {
        val default = bench.toPlanned("p0")
        val strength = bench.toPlanned("p1", Goal.Strength)
        val muscle = bench.toPlanned("p2", Goal.Muscle)
        val fitness = bench.toPlanned("p3", Goal.Fitness)

        assertEquals(3, default.sets)
        assertEquals(8..12, default.reps)
        assertEquals(1..2, default.targetRepsLeft)

        assertEquals(4, strength.sets)
        assertEquals(4..6, strength.reps)
        assertEquals(1..2, strength.targetRepsLeft)
        assertEquals(120, strength.restSeconds)

        assertEquals(3, muscle.sets)
        assertEquals(8..12, muscle.reps)
        assertEquals(1..2, muscle.targetRepsLeft)

        assertEquals(3, fitness.sets)
        assertEquals(10..15, fitness.reps)
        assertEquals(2..3, fitness.targetRepsLeft)
    }
}
