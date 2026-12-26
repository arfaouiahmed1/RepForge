package com.repforge.core.data

import androidx.room3.withWriteTransaction
import com.repforge.core.database.PlanDayRow
import com.repforge.core.database.PlanExerciseRow
import com.repforge.core.database.UserDatabase
import com.repforge.core.model.PlanDay
import com.repforge.core.model.PlannedExercise
import java.time.Clock
import java.time.DayOfWeek
import java.util.UUID
import kotlinx.coroutines.flow.Flow

internal class OfflinePlanRepository(private val database: UserDatabase, private val clock: Clock) : PlanRepository {
    private val dao = database.planDao()

    override val days: Flow<List<PlanDay>> =
        database.observe("plan_day", "plan_exercise", "exercise", "exercise_muscle") { load() }

    override suspend fun save(dayId: String, exercise: PlannedExercise) {
        database.withWriteTransaction {
            val position = dao.exercise(exercise.id)?.takeIf { it.dayId == dayId }?.position
                ?: dao.exercisesOf(dayId).lastOrNull()?.let { it.position + 1 }
                ?: 0
            dao.upsert(
                PlanExerciseRow(
                    id = exercise.id,
                    dayId = dayId,
                    exerciseId = exercise.exercise.id,
                    position = position,
                    sets = exercise.sets,
                    repMin = exercise.reps.first,
                    repMax = exercise.reps.last,
                    targetRepsLeft = exercise.targetRepsLeft.first,
                    targetRepsLeftMax = exercise.targetRepsLeft.last,
                    restSeconds = exercise.restSeconds,
                    restMinSeconds = exercise.minRestSeconds,
                    updatedAt = clock.millis(),
                    deletedAt = null,
                ),
            )
        }
    }

    override suspend fun remove(plannedExerciseId: String) {
        dao.delete(plannedExerciseId, clock.millis())
    }

    override suspend fun reorder(dayId: String, plannedExerciseIds: List<String>) {
        database.withWriteTransaction {
            val current = dao.exercisesOf(dayId).map { it.id }
            val requested = plannedExerciseIds.distinct().filter { it in current }
            val now = clock.millis()
            (requested + (current - requested.toSet())).forEachIndexed { position, id ->
                dao.setPosition(id, position, now)
            }
        }
    }

    override suspend fun addDay(name: String, weekday: DayOfWeek?): String = database.withWriteTransaction {
        val id = UUID.randomUUID().toString()
        dao.upsertDay(
            PlanDayRow(
                id = id,
                name = name,
                weekday = weekday?.value,
                position = dao.lastDayPosition()?.let { it + 1 } ?: 0,
                updatedAt = clock.millis(),
                deletedAt = null,
            ),
        )
        id
    }

    override suspend fun updateDay(dayId: String, name: String, weekday: DayOfWeek?) {
        dao.updateDay(dayId, name, weekday?.value, clock.millis())
    }

    override suspend fun removeDay(dayId: String) {
        database.withWriteTransaction {
            val now = clock.millis()
            dao.deleteExercisesOf(dayId, now)
            dao.deleteDay(dayId, now)
        }
    }

    private suspend fun load(): List<PlanDay> {
        val exerciseDao = database.exerciseDao()
        val catalog = exerciseDao.toModels(exerciseDao.referencedExercises()).associateBy { it.id }
        val planned = dao.exercises().groupBy { it.dayId }
        return dao.days().map { day ->
            PlanDay(
                id = day.id,
                name = day.name,
                weekday = day.weekday?.let { DayOfWeek.of(it) },
                exercises = planned[day.id].orEmpty().map { row ->
                    PlannedExercise(
                        id = row.id,
                        exercise = catalog.getValue(row.exerciseId),
                        sets = row.sets,
                        reps = row.repMin..row.repMax,
                        restSeconds = row.restSeconds,
                        targetRepsLeft = row.targetRepsLeft..(row.targetRepsLeftMax ?: row.targetRepsLeft),
                        minRestSeconds = row.restMinSeconds,
                    )
                },
            )
        }
    }
}
