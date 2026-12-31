package com.repforge.core.data

import androidx.room3.withWriteTransaction
import com.repforge.core.database.BodyMeasureRow
import com.repforge.core.database.ExerciseMuscleRow
import com.repforge.core.database.ExerciseRow
import com.repforge.core.database.UserDatabase
import com.repforge.core.database.WorkoutExerciseRow
import com.repforge.core.database.WorkoutRow
import com.repforge.core.database.WorkoutSetRow
import com.repforge.core.model.Exercise
import com.repforge.core.model.PlanDay
import com.repforge.core.model.PlannedExercise
import com.repforge.core.model.SetType
import com.repforge.core.model.SuggestedSet
import com.repforge.core.model.Weight
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutCondition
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

    /** A workout whose last set was taken out is left out, and is back as soon as that set is. */
    override val history: Flow<List<Workout>> = database.observe(*WORKOUT_TABLES) {
        assemble(dao.history(), dao.historyLifts(), dao.historySets())
            .filter { workout -> workout.lifts.any { it.sets.isNotEmpty() } }
    }

    override suspend fun start(day: PlanDay): Workout = saveToDisk {
        database.withWriteTransaction {
            // The check and the insert share one write transaction, so two starts cannot both insert.
            loadActive() ?: insert(day.name, day.id, day.exercises)
        }
    }

    override suspend fun startUnplanned(name: String): Workout = saveToDisk {
        database.withWriteTransaction {
            loadActive() ?: insert(name, planDayId = null, exercises = emptyList())
        }
    }

    override suspend fun addLift(workoutId: String, lift: PlannedExercise): String = saveToDisk {
        database.withWriteTransaction {
            check(dao.active()?.id == workoutId) { "Only the workout in progress can get another lift" }
            val position = dao.lastLiftPosition(workoutId)?.let { it + 1 } ?: 0
            val row = lift.toRow(workoutId, position, clock.millis())
            dao.upsertLift(row)
            row.id
        }
    }

    override suspend fun addPlannedSet(liftId: String) = saveToDisk {
        database.withWriteTransaction {
            val lift = checkNotNull(dao.lift(liftId)) { "No such lift" }
            val done = dao.setCountWithout(liftId, SetType.WarmUp.name)
            dao.upsertLift(lift.copy(plannedSets = maxOf(lift.plannedSets, done) + 1, updatedAt = clock.millis()))
        }
    }

    override suspend fun setGoal(liftId: String, reps: IntRange, repsLeft: IntRange) = saveToDisk {
        database.withWriteTransaction {
            val lift = checkNotNull(dao.lift(liftId)) { "No such lift" }
            dao.upsertLift(
                lift.copy(
                    repMin = reps.first,
                    repMax = reps.last,
                    targetRepsLeft = repsLeft.first,
                    targetRepsLeftMax = repsLeft.last,
                    updatedAt = clock.millis(),
                ),
            )
        }
    }

    override suspend fun saveSet(liftId: String, set: WorkoutSet) = saveToDisk {
        database.withWriteTransaction {
            checkNotNull(dao.lift(liftId)) { "No such lift" }
            val position = dao.setIncludingDeleted(set.id)?.takeIf { it.workoutExerciseId == liftId }?.position
                ?: dao.lastSetPosition(liftId)?.let { it + 1 }
                ?: 0
            dao.upsertSet(set.toRow(liftId, position, clock.millis()))
        }
    }

    override suspend fun removeSet(setId: String) = saveToDisk {
        dao.deleteSet(setId, clock.millis())
    }

    override suspend fun setLiftNote(liftId: String, note: String) = saveToDisk {
        dao.setLiftNote(liftId, note, clock.millis())
    }

    override suspend fun swapExercise(liftId: String, exercise: Exercise) = saveToDisk {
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

    override suspend fun finish(workoutId: String, note: String, condition: WorkoutCondition?) = saveToDisk {
        dao.finish(workoutId, note, condition?.name, clock.millis())
    }

    override suspend fun discard(workoutId: String) = saveToDisk {
        database.withWriteTransaction {
            val now = clock.millis()
            // Children first: they are matched through a workout that is still unfinished.
            dao.discardSets(workoutId, now)
            dao.discardLifts(workoutId, now)
            dao.discardWorkout(workoutId, now)
        }
    }

    override suspend fun import(workout: Workout) {
        val endedAt = requireNotNull(workout.endedAt) { "Only a finished workout can be imported" }
        saveToDisk {
            database.withWriteTransaction {
                val liftIds = workout.lifts.map { it.id }
                val setIds = workout.lifts.flatMap { lift -> lift.sets.map { it.id } }
                if (dao.isAnyIdUsed(workout.id, liftIds, setIds)) return@withWriteTransaction
                val now = clock.millis()
                workout.lifts.forEach { keepExercise(it.exercise, now) }
                dao.upsertWorkout(
                    WorkoutRow(
                        id = workout.id,
                        planDayId = workout.planDayId?.takeIf { database.planDao().dayIncludingDeleted(it) != null },
                        name = workout.name,
                        startedAt = workout.startedAt.toEpochMilli(),
                        endedAt = endedAt.toEpochMilli(),
                        utcOffsetSeconds = clock.zone.rules.getOffset(workout.startedAt).totalSeconds,
                        note = workout.note,
                        // The watch does not know it, but body-weight lifts are judged by it.
                        bodyWeightGrams = workout.bodyWeight?.grams
                            ?: database.bodyMeasureDao().latest(BodyMeasureRow.WEIGHT)?.value,
                        condition = workout.condition?.name,
                        updatedAt = now,
                        deletedAt = null,
                    ),
                )
                workout.lifts.forEachIndexed { position, lift ->
                    dao.upsertLift(
                        WorkoutExerciseRow(
                            id = lift.id,
                            workoutId = workout.id,
                            exerciseId = lift.exercise.id,
                            position = position,
                            plannedSets = lift.plannedSets,
                            repMin = lift.reps.first,
                            repMax = lift.reps.last,
                            targetRepsLeft = lift.targetRepsLeft.first,
                            targetRepsLeftMax = lift.targetRepsLeft.last,
                            restSeconds = lift.restSeconds,
                            restMinSeconds = lift.minRestSeconds,
                            note = lift.note,
                            swappedFromId = null,
                            updatedAt = now,
                            deletedAt = null,
                        ),
                    )
                    lift.sets.forEachIndexed { setPosition, set ->
                        dao.upsertSet(set.toRow(lift.id, setPosition, now))
                    }
                }
            }
        }
    }

    override suspend fun delete(workoutId: String) = saveToDisk {
        database.withWriteTransaction {
            val now = clock.millis()
            // Children first: they are matched through a workout that is finished and not yet removed.
            dao.deleteFinishedSets(workoutId, now)
            dao.deleteFinishedLifts(workoutId, now)
            dao.deleteFinishedWorkout(workoutId, now)
        }
    }

    /**
     * A watch can log an exercise this phone no longer has, after a restore or a reset. It comes back
     * hidden, as a deleted exercise does, so the history can name it without adding it to the library.
     */
    private suspend fun keepExercise(exercise: Exercise, now: Long) {
        val exerciseDao = database.exerciseDao()
        if (exerciseDao.exerciseIncludingDeleted(exercise.id) != null) return
        exerciseDao.upsert(
            ExerciseRow(
                id = exercise.id,
                name = exercise.name,
                kind = exercise.kind.name,
                restSeconds = exercise.restSeconds,
                cues = exercise.cues.joinToString("\n"),
                custom = exercise.isOwn,
                updatedAt = now,
                deletedAt = now,
            ),
        )
        val muscles = listOf(exercise.muscle to ExerciseMuscleRow.MAIN) +
            (exercise.helpers - exercise.muscle).map { it to ExerciseMuscleRow.HELPER }
        exerciseDao.upsertMuscles(
            muscles.map { (muscle, role) -> ExerciseMuscleRow(exercise.id, muscle.name, role, now, null) },
        )
    }

    private suspend fun loadActive(): Workout? = dao.active()?.let {
        assemble(listOf(it), dao.liftsOf(it.id), dao.setsOf(it.id)).single()
    }

    private suspend fun insert(name: String, planDayId: String?, exercises: List<PlannedExercise>): Workout {
        val now = clock.instant()
        val millis = now.toEpochMilli()
        val workout = WorkoutRow(
            id = UUID.randomUUID().toString(),
            planDayId = planDayId,
            name = name,
            startedAt = millis,
            endedAt = null,
            utcOffsetSeconds = clock.zone.rules.getOffset(now).totalSeconds,
            note = "",
            bodyWeightGrams = database.bodyMeasureDao().latest(BodyMeasureRow.WEIGHT)?.value,
            condition = null,
            updatedAt = millis,
            deletedAt = null,
        )
        val lifts = exercises.mapIndexed { position, planned -> planned.toRow(workout.id, position, millis) }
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
                        targetRepsLeft = lift.targetRepsLeft..(lift.targetRepsLeftMax ?: lift.targetRepsLeft),
                        restSeconds = lift.restSeconds,
                        note = lift.note,
                        sets = setsByLift[lift.id].orEmpty().map { it.toModel() },
                        minRestSeconds = lift.restMinSeconds,
                    )
                },
                condition = workout.condition?.let { WorkoutCondition.valueOf(it) },
            )
        }
    }
}

private fun PlannedExercise.toRow(workoutId: String, position: Int, now: Long) = WorkoutExerciseRow(
    id = UUID.randomUUID().toString(),
    workoutId = workoutId,
    exerciseId = exercise.id,
    position = position,
    plannedSets = sets,
    repMin = reps.first,
    repMax = reps.last,
    targetRepsLeft = targetRepsLeft.first,
    targetRepsLeftMax = targetRepsLeft.last,
    restSeconds = restSeconds,
    restMinSeconds = minRestSeconds,
    note = "",
    swappedFromId = null,
    updatedAt = now,
    deletedAt = null,
)

private fun WorkoutSet.toRow(liftId: String, position: Int, now: Long) = WorkoutSetRow(
    id = id,
    workoutExerciseId = liftId,
    position = position,
    type = type.name,
    grams = weight.grams,
    reps = reps,
    repsLeft = repsLeft,
    suggestedGrams = suggested?.weight?.grams,
    suggestedReps = suggested?.reps,
    startedAt = startedAt?.toEpochMilli(),
    completedAt = completedAt.toEpochMilli(),
    updatedAt = now,
    deletedAt = null,
)

private fun WorkoutSetRow.toModel(): WorkoutSet {
    val proposedGrams = suggestedGrams
    val proposedReps = suggestedReps
    return WorkoutSet(
        id = id,
        type = SetType.valueOf(type),
        weight = Weight(grams),
        reps = reps,
        repsLeft = repsLeft,
        completedAt = Instant.ofEpochMilli(completedAt),
        startedAt = startedAt?.let { Instant.ofEpochMilli(it) },
        suggested = if (proposedGrams != null && proposedReps != null) {
            SuggestedSet(Weight(proposedGrams), proposedReps)
        } else {
            null
        },
    )
}
