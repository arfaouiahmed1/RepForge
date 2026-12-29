package com.repforge.core.training

import com.repforge.core.model.SetType
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WorkoutCsvImportTest {
    @Test
    fun parsesStrongCsvWithQuotedNamesAndSetTypes() {
        val csv = """
            Date,Workout Name,Duration,Exercise Name,Set Order,Weight,Reps,Distance,Seconds,Notes,Workout Notes,RPE
            2026-12-20 10:00:00,"Push, Heavy",45m,Bench Press (Barbell),W,40,10,0,0,,,
            2026-12-20 10:05:00,"Push, Heavy",45m,Bench Press (Barbell),1,80,5,0,0,,,8.5
            2026-12-20 10:08:00,"Push, Heavy",45m,Bench Press (Barbell),F,80,4,0,0,,,10
        """.trimIndent()

        val result = checkNotNull(parseWorkoutCsv(csv))

        assertEquals(CsvSource.Strong, result.source)
        assertEquals(3, result.sets.size)
        assertEquals(0, result.skippedRows.size)
        assertEquals(LocalDate.of(2026, 12, 20), result.sets[0].date)
        assertEquals("Push, Heavy", result.sets[0].workoutName)
        assertEquals(SetType.WarmUp, result.sets[0].type)
        assertEquals(SetType.Working, result.sets[1].type)
        assertEquals(Weight.kg(80.0), result.sets[1].weight)
        assertEquals(8.5, checkNotNull(result.sets[1].rpe), 0.01)
        assertEquals(SetType.Failure, result.sets[2].type)
    }

    @Test
    fun parsesHevyCsvInPoundsAndSkipsBadRows() {
        val header = "title,start_time,end_time,description,exercise_title,superset_id," +
            "exercise_notes,set_index,set_type,weight_lbs,reps,distance_miles,duration_seconds,rpe"
        val csv = """
            $header
            Legs,"21 Dec 2026, 18:00","21 Dec 2026, 18:50",,Squat (Barbell),,deep,0,warmup,135,5,,,
            Legs,"21 Dec 2026, 18:00","21 Dec 2026, 18:50",,Squat (Barbell),,deep,1,normal,225,5,,,9
            Legs,not-a-date,,,Squat (Barbell),,,2,normal,bad,5,,,
        """.trimIndent()

        val result = checkNotNull(parseWorkoutCsv(csv))

        assertEquals(CsvSource.Hevy, result.source)
        assertEquals(2, result.sets.size)
        assertEquals(1, result.skippedRows.size)
        assertEquals(WeightUnit.Pounds, result.sets[1].unit)
        assertEquals(Weight.of(225.0, WeightUnit.Pounds), result.sets[1].weight)
        assertEquals(SetType.WarmUp, result.sets[0].type)
    }

    @Test
    fun usesDefaultUnitForBareWeightColumnAndExplicitHeaderOrCellUnits() {
        val bareStrong = """
            Date,Workout Name,Duration,Exercise Name,Set Order,Weight,Reps,Distance,Seconds,Notes,Workout Notes,RPE
            2026-12-20 10:00:00,Push,45m,Bench Press (Barbell),1,225,5,0,0,,,8
            2026-12-20 10:05:00,Push,45m,Bench Press (Barbell),2,100 kg,5,0,0,,,8
            2026-12-20 10:10:00,Push,45m,Bench Press (Barbell),3,135 lbs,8,0,0,,,7
        """.trimIndent()

        val result = checkNotNull(parseWorkoutCsv(bareStrong, defaultUnit = WeightUnit.Pounds))

        assertEquals(3, result.sets.size)
        assertEquals(0, result.skippedRows.size)
        assertEquals(WeightUnit.Pounds, result.sets[0].unit)
        assertEquals(Weight.of(225.0, WeightUnit.Pounds), result.sets[0].weight)
        assertEquals(WeightUnit.Kilograms, result.sets[1].unit)
        assertEquals(Weight.kg(100.0), result.sets[1].weight)
        assertEquals(WeightUnit.Pounds, result.sets[2].unit)
        assertEquals(Weight.of(135.0, WeightUnit.Pounds), result.sets[2].weight)
    }

    @Test
    fun parsesStrongExplicitWeightHeaderAndUtf8Bom() {
        val header = "Date,Workout Name,Duration,Exercise Name,Set Order,Weight (lbs),Reps,RPE"
        val csv = "\uFEFF" + """
            $header
            2026-12-20 10:00:00,Pull,50m,Deadlift (Barbell),1,315,5,9
        """.trimIndent()

        val result = checkNotNull(parseWorkoutCsv(csv, defaultUnit = WeightUnit.Kilograms))

        assertEquals(1, result.sets.size)
        assertEquals(WeightUnit.Pounds, result.sets.single().unit)
        assertEquals(Weight.of(315.0, WeightUnit.Pounds), result.sets.single().weight)
    }

    @Test
    fun rejectsUnknownHeaders() {
        assertNull(parseWorkoutCsv("foo,bar\n1,2"))
        assertNull(parseWorkoutCsv(""))
    }
}
