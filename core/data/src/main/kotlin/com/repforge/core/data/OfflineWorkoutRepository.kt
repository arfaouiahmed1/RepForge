package com.repforge.core.data

import androidx.room3.withWriteTransaction
import com.repforge.core.database.BodyMeasureRow
import com.repforge.core.database.UserDatabase
import com.repforge.core.database.WorkoutExerciseRow
import com.repforge.core.database.WorkoutRow
import com.repforge.core.database.WorkoutSetRow
import com.repforge.core.model.Exercise
import com.repforge.core.model.PlanDay
import com.repforge.core.model.SetType
import com.repforge.core.model.Weight
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutLift
import com.repforge.core.model.WorkoutSet
import java.time.Clock
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow

private val WORKOUT_TABLES =
    arrayOf("workout", "workout_exercise", "workout_set", "exercise", "exercise_muscle")

internal class OfflineWorkoutRepository(private val database: UserDatabase, private val clock: Clock) :
    WorkoutRepository {
    private val dao = database.workoutDao()

    override val active: Flow<Workout?> = database.observe(*WORKOUT_TABLES) { loadActive() }

    override val history: Flow<List<Workout>> = database.observe(*WORKOUT_TABLES) {
        assemble(dao.history(), dao.historyLifts(), dao.historySets())
    }

    override suspend fun start(day: PlanDay): Workout = database.withWriteTransaction {
        // The check and the insert share one write transaction, so two starts cannot both insert.
        loadActive() ?: insert(day)
    }

    override suspend fun saveSet(liftId: String, set: WorkoutSet) {
        database.withWriteTransaction {
            checkNotNull(dao.lift(liftId)) { "No such lift" }
            val position = dao.setIncludingDeleted(set.id)?.takeIf { it.workoutExerciseId == liftId }?.position
                ?: dao.lastSetPosition(liftId)?.let { it + 1 }
                ?: 0
            dao.upsertSet(
                WorkoutSetRow(
                    id = set.id,
                    workoutExerciseId = liftId,
                    position = position,
                    type = set.type.name,
                    grams = set.weight.grams,
                    reps = set.reps,
                    repsLeft = set.repsLeft,
                    completedAt = set.completedAt.toEpochMilli(),
                    updatedAt = clock.millis(),
                    deletedAt = null,
                ),
            )
        }
    }

    override suspend fun removeSet(setId: String) {
        dao.deleteSet(setId, clock.millis())
    }

    override suspend fun setLiftNote(liftId: String, note: String) {
        dao.setLiftNote(liftId, note, clock.millis())
    }

    override suspend fun swapExercise(liftId: String, exercise: Exercise) {
        database.withWriteTransaction {
            val lift = checkNotNull(dao.lift(liftId)) { "No such lift" }
            check(dao.setCount(liftId) == 0) { "A lift with sets keeps its exercise" }
            dao.upsertLift(
                lift.copy(
                    exerciseId = exercise.id,
                    swappedFromId = lift.swappedFromId ?: lift.exerciseId,
                    updatedAt = clock.millis(),
                ),
            )
        }
    }

    override suspend fun finish(workoutId: String, note: String) {
        dao.finish(workoutId, note, clock.millis())
    }

    override suspend fun discard(workoutId: String) {
        database.withWriteTransaction {
            val now = clock.millis()
            // Children first: they are matched through a workout that is still unfinished.
            dao.discardSets(workoutId, now)
            dao.discardLifts(workoutId, now)
            dao.discardWorkout(workoutId, now)
        }
    }

    override suspend fun delete(workoutId: String) {
        database.withWriteTransaction {
            val now = clock.millis()
            // Children first: they are matched through a workout that is finished and not yet removed.
            dao.deleteFinishedSets(workoutId, now)
            dao.deleteFinishedLifts(workoutId, now)
            dao.deleteFinishedWorkout(workoutId, now)
        }
    }

    private suspend fun loadActive(): Workout? = dao.active()?.let {
        assemble(listOf(it), dao.liftsOf(it.id), dao.setsOf(it.id)).single()
    }

    private suspend fun insert(day: PlanDay): Workout {
        val now = clock.instant()
        val millis = now.toEpochMilli()
        val workout = WorkoutRow(
            id = UUID.randomUUID().toString(),
            planDayId = day.id,
            name = day.name,
            startedAt = millis,
            endedAt = null,
            utcOffsetSeconds = clock.zone.rules.getOffset(now).totalSeconds,
            note = "",
            bodyWeightGrams = database.bodyMeasureDao().latest(BodyMeasureRow.WEIGHT)?.value,
            updatedAt = millis,
            deletedAt = null,
        )
        val lifts = day.exercises.mapIndexed { position, planned ->
            WorkoutExerciseRow(
                id = UUID.randomUUID().toString(),
                workoutId = workout.id,
                exerciseId = planned.exercise.id,
                position = position,
                plannedSets = planned.sets,
                repMin = planned.reps.first,
                repMax = planned.reps.last,
                targetRepsLeft = planned.targetRepsLeft,
                restSeconds = planned.restSeconds,
                note = "",
                swappedFromId = null,
                updatedAt = millis,
                deletedAt = null,
            )
        }
        dao.upsertWorkout(workout)
        dao.upsertLifts(lifts)
        return assemble(listOf(workout), lifts, emptyList()).single()
    }

    private suspend fun assemble(
        workouts: List<WorkoutRow>,
        lifts: List<WorkoutExerciseRow>,
        sets: List<WorkoutSetRow>,
    ): List<Workout> {
        val exerciseDao = database.exerciseDao()
        val catalog = exerciseDao.toModels(exerciseDao.referencedExercises()).associateBy { it.id }
        val liftsByWorkout = lifts.groupBy { it.workoutId }
        val setsByLift = sets.groupBy { it.workoutExerciseId }
        return workouts.map { workout ->
            Workout(
                id = workout.id,
                name = workout.name,
                planDayId = workout.planDayId,
                startedAt = Instant.ofEpochMilli(workout.startedAt),
                endedAt = workout.endedAt?.let { Instant.ofEpochMilli(it) },
                bodyWeight = workout.bodyWeightGrams?.let { Weight(it) },
                note = workout.note,
                lifts = liftsByWorkout[workout.id].orEmpty().map { lift ->
                    WorkoutLift(
                        id = lift.id,
                        exercise = catalog.getValue(lift.exerciseId),
                        plannedSets = lift.plannedSets,
                        reps = lift.repMin..lift.repMax,
                        targetRepsLeft = lift.targetRepsLeft,
                        restSeconds = lift.restSeconds,
                        note = lift.note,
                        sets = setsByLift[lift.id].orEmpty().map { it.toModel() },
                    )
                },
            )
        }
    }
}

private fun WorkoutSetRow.toModel() = WorkoutSet(
    id = id,
    type = SetType.valueOf(type),
    weight = Weight(grams),
    reps = reps,
    repsLeft = repsLeft,
    completedAt = Instant.ofEpochMilli(completedAt),
)
