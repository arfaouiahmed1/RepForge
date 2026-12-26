package com.repforge.core.watchlink

import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.Gym
import com.repforge.core.model.Muscle
import com.repforge.core.model.PlanDay
import com.repforge.core.model.PlannedExercise
import com.repforge.core.model.PlatePair
import com.repforge.core.model.SetType
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutLift
import com.repforge.core.model.WorkoutSet
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WireFormatTest {
    private val exercise = Exercise(
        id = "bench",
        name = "Bench press",
        kind = EquipmentKind.Barbell,
        muscle = Muscle.Chest,
        helpers = setOf(Muscle.Triceps, Muscle.Shoulders),
        restSeconds = 150,
        cues = listOf("Plant both feet."),
    )

    private val plan = WatchPlan(
        days = listOf(
            PlanDay("push", "Push", DayOfWeek.FRIDAY, listOf(PlannedExercise("p1", exercise, 4, 4..6, 150, 1..2, 90))),
            PlanDay("free", "Free", null, emptyList()),
        ),
        trained = mapOf("push" to LocalDate.of(2026, 1, 5)),
        starts = mapOf("bench" to SetStart(Weight.kg(60.0), 5)),
        gym = Gym(
            bar = Weight.kg(20.0),
            plates = listOf(PlatePair(Weight.kg(10.0), 2)),
            dumbbells = listOf(Weight.kg(12.0)),
            stackStep = Weight.kg(5.0),
            stackMax = Weight.kg(100.0),
            stackAddOn = null,
        ),
        unit = WeightUnit.Pounds,
    )

    private val workout = Workout(
        id = "w1",
        name = "Push",
        planDayId = "push",
        startedAt = Instant.parse("2026-01-05T17:00:00Z"),
        endedAt = Instant.parse("2026-01-05T18:00:00Z"),
        bodyWeight = null,
        note = "Felt \"heavy\"",
        lifts = listOf(
            WorkoutLift(
                id = "l1",
                exercise = exercise,
                plannedSets = 4,
                reps = 4..6,
                targetRepsLeft = 1..2,
                restSeconds = 150,
                note = "",
                sets = listOf(
                    WorkoutSet("s1", SetType.WarmUp, Weight.kg(40.0), 8, null, Instant.parse("2026-01-05T17:05:00Z")),
                    WorkoutSet("s2", SetType.Working, Weight.kg(60.0), 5, 2, Instant.parse("2026-01-05T17:10:00Z")),
                ),
                minRestSeconds = 90,
            ),
        ),
    )

    private fun changed(from: String, to: String): ByteArray {
        val text = encodeWorkout(workout).decodeToString()
        check(from in text) { "Nothing to change: $from" }
        return text.replaceFirst(from, to).encodeToByteArray()
    }

    @Test
    fun planSurvivesTheTrip() {
        assertEquals(plan, decodePlan(encodePlan(plan)))
    }

    @Test
    fun workoutSurvivesTheTrip() {
        assertEquals(workout, decodeWorkout(encodeWorkout(workout)))
    }

    @Test
    fun logSurvivesARestart() {
        val running = workout.copy(endedAt = null)
        val log = WatchLog(plan, running, Instant.parse("2026-01-05T17:12:30Z"), workout, listOf(workout))

        assertEquals(log, decodeLog(encodeLog(log)))
        assertEquals(WatchLog(), decodeLog(encodeLog(WatchLog())))
    }

    @Test
    fun unfinishedWorkoutIsIgnored() {
        val finished = "\"endedAt\":${workout.endedAt?.toEpochMilli()}"

        assertNull(decodeWorkout(changed(finished, "\"endedAt\":null")))
    }

    @Test
    fun newerVersionIsIgnoredEvenWithUnknownContent() {
        assertNull(decodeWorkout("""{"version":3,"something":[]}""".encodeToByteArray()))
        assertNull(decodeWorkout(changed("\"version\":2", "\"version\":3")))
        assertNull(decodePlan("""{"version":3}""".encodeToByteArray()))
    }

    /** A watch keeps the sets it could not send yet, also when it is updated in between. */
    @Test
    fun olderVersionIsStillRead() {
        val old = changed("\"version\":2", "\"version\":1").decodeToString()
            .replace(",\"targetRepsLeftMax\":2", "")
            .replace(",\"minRestSeconds\":90", "")
        check("targetRepsLeftMax" !in old && "minRestSeconds" !in old) { "Version 1 had no such fields" }

        val lift = workout.lifts.single().copy(targetRepsLeft = 1..1, minRestSeconds = null)
        assertEquals(workout.copy(lifts = listOf(lift)), decodeWorkout(old.encodeToByteArray()))
    }

    @Test
    fun damagedDataIsIgnored() {
        val bytes = encodeWorkout(workout)

        assertNull(decodeWorkout(bytes.copyOf(bytes.size / 2)))
        assertNull(decodeWorkout(ByteArray(0)))
        assertNull(decodePlan(byteArrayOf(-1, 0, 7)))
        assertNull(decodePlan(bytes))
    }

    @Test
    fun impossibleValuesAreIgnored() {
        val broken = listOf(
            "\"type\":\"WarmUp\"" to "\"type\":\"Superset\"",
            "\"muscle\":\"Chest\"" to "\"muscle\":\"Neck\"",
            "\"grams\":40000" to "\"grams\":-1",
            "\"reps\":8" to "\"reps\":-8",
            "\"repMin\":4" to "\"repMin\":7",
            "\"id\":\"s2\"" to "\"id\":\"s1\"",
            "\"id\":\"w1\"" to "\"id\":\"w/1\"",
            "\"endedAt\":${workout.endedAt?.toEpochMilli()}" to "\"endedAt\":0",
        )

        broken.forEach { (from, to) -> assertNull(to, decodeWorkout(changed(from, to))) }
    }
}
