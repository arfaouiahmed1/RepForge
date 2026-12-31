package com.repforge.feature.settings

import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.Muscle
import com.repforge.core.model.SetType
import com.repforge.core.model.Weight
import com.repforge.core.training.parseWorkoutCsv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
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

    @Test
    fun keepsEquipmentQualifiersSeparateWhenMatchingAndInferring() {
        val barbellBench = Exercise(
            id = "bench",
            name = "Bench press",
            kind = EquipmentKind.Barbell,
            muscle = Muscle.Chest,
            helpers = setOf(Muscle.Triceps),
            restSeconds = 150,
            cues = emptyList(),
        )
        val dumbbellBench = Exercise(
            id = "db-bench",
            name = "Dumbbell bench press",
            kind = EquipmentKind.Dumbbell,
            muscle = Muscle.Chest,
            helpers = setOf(Muscle.Triceps),
            restSeconds = 90,
            cues = emptyList(),
        )
        val barbellOhp = Exercise(
            id = "ohp",
            name = "Overhead press",
            kind = EquipmentKind.Barbell,
            muscle = Muscle.Shoulders,
            helpers = setOf(Muscle.Triceps),
            restSeconds = 120,
            cues = emptyList(),
        )
        val csv = """
            Date,Workout Name,Duration,Exercise Name,Set Order,Weight,Reps,Distance,Seconds,Notes,Workout Notes,RPE
            2026-12-20 10:00:00,Upper,60m,Bench Press (Dumbbell),1,30,10,0,0,,,8
            2026-12-20 10:05:00,Upper,60m,Overhead Press (Dumbbell),1,20,10,0,0,,,8
            2026-12-20 10:10:00,Upper,60m,Bicep Curl (Barbell),1,35,10,0,0,,,8
            2026-12-20 10:15:00,Upper,60m,Bicep Curl (Dumbbell),1,14,12,0,0,,,8
        """.trimIndent()
        val parsed = checkNotNull(parseWorkoutCsv(csv))

        val workout = buildImportedWorkouts(parsed, listOf(barbellBench, dumbbellBench, barbellOhp)).single()

        assertEquals("db-bench", workout.lifts[0].exercise.id)
        assertNotEquals("ohp", workout.lifts[1].exercise.id)
        assertEquals(EquipmentKind.Dumbbell, workout.lifts[1].exercise.kind)
        assertTrue(workout.lifts[1].exercise.isOwn)
        assertNotEquals(workout.lifts[2].exercise.id, workout.lifts[3].exercise.id)
        assertEquals(EquipmentKind.Barbell, workout.lifts[2].exercise.kind)
        assertEquals(EquipmentKind.Dumbbell, workout.lifts[3].exercise.kind)
    }
}
