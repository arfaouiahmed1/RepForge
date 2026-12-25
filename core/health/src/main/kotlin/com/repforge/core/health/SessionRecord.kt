package com.repforge.core.health

import androidx.health.connect.client.records.ExerciseSegment
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.metadata.Metadata
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutLift
import com.repforge.core.model.WorkoutSet
import java.time.Instant
import java.time.ZoneId

/** By the fixed ids of the built-in exercises; any other lift counts as weightlifting. */
private val SEGMENT_TYPES = mapOf(
    "bench" to ExerciseSegment.EXERCISE_SEGMENT_TYPE_BENCH_PRESS,
    "incline" to ExerciseSegment.EXERCISE_SEGMENT_TYPE_BENCH_PRESS,
    "ohp" to ExerciseSegment.EXERCISE_SEGMENT_TYPE_BARBELL_SHOULDER_PRESS,
    "raise" to ExerciseSegment.EXERCISE_SEGMENT_TYPE_LATERAL_RAISE,
    "push" to ExerciseSegment.EXERCISE_SEGMENT_TYPE_DOUBLE_ARM_TRICEPS_EXTENSION,
    "dead" to ExerciseSegment.EXERCISE_SEGMENT_TYPE_DEADLIFT,
    "pullup" to ExerciseSegment.EXERCISE_SEGMENT_TYPE_PULL_UP,
    "curl" to ExerciseSegment.EXERCISE_SEGMENT_TYPE_ARM_CURL,
    "squat" to ExerciseSegment.EXERCISE_SEGMENT_TYPE_SQUAT,
    "legcurl" to ExerciseSegment.EXERCISE_SEGMENT_TYPE_LEG_CURL,
)

/** Null for a workout that is still running or has no length. */
internal fun sessionRecord(workout: Workout, zone: ZoneId, version: Long): ExerciseSessionRecord? {
    val end = workout.endedAt ?: return null
    if (end <= workout.startedAt) return null
    return ExerciseSessionRecord(
        startTime = workout.startedAt,
        startZoneOffset = zone.rules.getOffset(workout.startedAt),
        endTime = end,
        endZoneOffset = zone.rules.getOffset(end),
        metadata = Metadata.manualEntry(clientRecordId = workout.id, clientRecordVersion = version),
        exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING,
        title = workout.name,
        segments = segments(workout, end),
    )
}

/**
 * One segment for each unbroken run of sets of one lift, from where the run before it ended to its
 * last set. Only the end of a set is known, and this way supersets cannot overlap.
 */
private fun segments(workout: Workout, end: Instant): List<ExerciseSegment> {
    val done = workout.lifts
        .flatMap { lift -> lift.sets.map { lift to it } }
        .filter { (_, set) -> set.completedAt > workout.startedAt && set.completedAt <= end }
        .sortedBy { (_, set) -> set.completedAt }
    val runs = mutableListOf<MutableList<Pair<WorkoutLift, WorkoutSet>>>()
    for (entry in done) {
        if (runs.lastOrNull()?.last()?.first?.id != entry.first.id) runs.add(mutableListOf())
        runs.last().add(entry)
    }
    var from = workout.startedAt
    return runs.mapNotNull { run ->
        val (lift, last) = run.last()
        if (last.completedAt <= from) return@mapNotNull null
        ExerciseSegment(
            startTime = from,
            endTime = last.completedAt,
            segmentType = SEGMENT_TYPES[lift.exercise.id] ?: ExerciseSegment.EXERCISE_SEGMENT_TYPE_WEIGHTLIFTING,
            repetitions = run.sumOf { (_, set) -> set.reps },
        ).also { from = last.completedAt }
    }
}
