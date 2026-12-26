package com.repforge.feature.settings

import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.Muscle
import com.repforge.core.model.SetType
import com.repforge.core.model.Weight
import com.repforge.core.training.parseWorkoutCsv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvWorkoutImportTest {
    @Test
    fun groupsRowsMatchesExistingExercisesAndIsIdempotent() {
        val bench = Exercise(
            id = "bench",
            name = "Bench press",
            kind = EquipmentKind.Barbell,
            muscle = Muscle.Chest,
            helpers = setOf(Muscle.Triceps),
            restSeconds = 180,
            cues = emptyList(),
        )
        val csv = """
            Date,Workout Name,Duration,Exercise Name,Set Order,Weight,Reps,Distance,Seconds,Notes,Workout Notes,RPE
            2026-12-20 10:00:00,Push,45m,Bench Press (Barbell),1,80,5,0,0,,,8
            2026-12-20 10:05:00,Push,45m,Cable Fly,1,15,12,0,0,,,9
        """.trimIndent()
        val parsed = checkNotNull(parseWorkoutCsv(csv))

        val first = buildImportedWorkouts(parsed, listOf(bench))
        val second = buildImportedWorkouts(parsed, listOf(bench))

        assertEquals(1, first.size)
        assertEquals(first.single().id, second.single().id)
        assertEquals("bench", first.single().lifts[0].exercise.id)
        assertEquals(EquipmentKind.Stack, first.single().lifts[1].exercise.kind)
        assertEquals(2, first.single().lifts[0].sets.single().repsLeft)
        assertEquals(SetType.Working, first.single().lifts[0].sets.single().type)
        assertEquals(Weight.kg(80.0), first.single().lifts[0].sets.single().weight)
        assertTrue(first.single().note.contains("Strong"))
    }
}
