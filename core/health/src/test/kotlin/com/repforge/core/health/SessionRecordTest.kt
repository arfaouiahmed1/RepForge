package com.repforge.core.health

import androidx.health.connect.client.records.ExerciseSegment
import androidx.health.connect.client.records.ExerciseSessionRecord
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.Muscle
import com.repforge.core.model.SetType
import com.repforge.core.model.Weight
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutLift
import com.repforge.core.model.WorkoutSet
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private val START: Instant = Instant.parse("2026-03-29T00:30:00Z")

private fun at(minute: Long): Instant = START.plusSeconds(minute * 60)

private fun lift(exerciseId: String, vararg sets: Pair<Long, Int>) = WorkoutLift(
    id = "lift-$exerciseId",
    exercise = Exercise(exerciseId, exerciseId, EquipmentKind.Barbell, Muscle.Chest, emptySet(), 90, emptyList()),
    plannedSets = sets.size,
    reps = 5..8,
    targetRepsLeft = 1..2,
    restSeconds = 90,
    note = "",
    sets = sets.map { (minute, reps) ->
        WorkoutSet("$exerciseId-$minute", SetType.Working, Weight.kg(20.0), reps, null, at(minute))
    },
)

private fun workout(vararg lifts: WorkoutLift, endedAt: Instant? = at(60)) =
    Workout("workout-1", "Push", null, START, endedAt, null, "", lifts.toList())

private fun segment(from: Long, to: Long, type: Int, reps: Int) = ExerciseSegment(at(from), at(to), type, reps)

private fun record(workout: Workout) = sessionRecord(workout, ZoneOffset.UTC, 7)

class SessionRecordTest {
    @Test
    fun `a finished workout becomes a strength session that a second write replaces`() {
        val record = record(workout())!!

        assertEquals(ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING, record.exerciseType)
        assertEquals("Push", record.title)
        assertEquals("workout-1", record.metadata.clientRecordId)
        assertEquals(7L, record.metadata.clientRecordVersion)
        assertEquals(START, record.startTime)
        assertEquals(at(60), record.endTime)
    }

    @Test
    fun `each lift runs from the end of the one before to its last set`() {
        val record = record(workout(lift("bench", 5L to 8, 9L to 6), lift("own-lift", 15L to 10)))!!

        assertEquals(
            listOf(
                segment(0, 9, ExerciseSegment.EXERCISE_SEGMENT_TYPE_BENCH_PRESS, 14),
                segment(9, 15, ExerciseSegment.EXERCISE_SEGMENT_TYPE_WEIGHTLIFTING, 10),
            ),
            record.segments,
        )
    }

    @Test
    fun `a superset is split where the lifts alternate`() {
        val record = record(workout(lift("squat", 2L to 5, 6L to 5), lift("curl", 4L to 12)))!!

        assertEquals(
            listOf(
                segment(0, 2, ExerciseSegment.EXERCISE_SEGMENT_TYPE_SQUAT, 5),
                segment(2, 4, ExerciseSegment.EXERCISE_SEGMENT_TYPE_ARM_CURL, 12),
                segment(4, 6, ExerciseSegment.EXERCISE_SEGMENT_TYPE_SQUAT, 5),
            ),
            record.segments,
        )
    }

    @Test
    fun `sets outside the session or without any time are left out`() {
        val record = record(workout(lift("bench", 0L to 8, 10L to 6, 90L to 4), lift("dead", 10L to 5)))!!

        assertEquals(listOf(segment(0, 10, ExerciseSegment.EXERCISE_SEGMENT_TYPE_BENCH_PRESS, 6)), record.segments)
    }

    @Test
    fun `the offsets follow a clock change during the workout`() {
        val record = sessionRecord(workout(), ZoneId.of("Europe/Berlin"), 1)!!

        assertEquals(ZoneOffset.ofHours(1), record.startZoneOffset)
        assertEquals(ZoneOffset.ofHours(2), record.endZoneOffset)
    }

    @Test
    fun `a running or empty workout is not written`() {
        assertNull(record(workout(endedAt = null)))
        assertNull(record(workout(endedAt = START)))
    }
}
