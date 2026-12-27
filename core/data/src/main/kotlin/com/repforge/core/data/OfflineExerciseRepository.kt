package com.repforge.core.data

import androidx.room3.withWriteTransaction
import com.repforge.core.database.ExerciseMuscleRow
import com.repforge.core.database.ExerciseRow
import com.repforge.core.database.UserDatabase
import com.repforge.core.model.Exercise
import java.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

internal class OfflineExerciseRepository(private val database: UserDatabase, private val clock: Clock) :
    ExerciseRepository {
    private val dao = database.exerciseDao()

    override val exercises: Flow<List<Exercise>> = flow {
        database.addCatalogue(clock.millis())
        emitAll(database.observe("exercise", "exercise_muscle") { dao.toModels(dao.exercises()) })
    }

    override suspend fun save(exercise: Exercise) {
        require(exercise.isOwn) { "Only own exercises can be written" }
        database.withWriteTransaction {
            val current = dao.exerciseIncludingDeleted(exercise.id)
            require(current?.custom != false) { "A built-in exercise cannot be replaced" }
            val now = clock.millis()
            dao.upsert(
                ExerciseRow(
                    id = exercise.id,
                    name = exercise.name,
                    kind = exercise.kind.name,
                    restSeconds = exercise.restSeconds,
                    cues = exercise.cues.joinToString("\n"),
                    custom = true,
                    updatedAt = now,
                    deletedAt = null,
                ),
            )
            dao.deleteMuscles(exercise.id, now)
            val muscles = listOf(exercise.muscle to ExerciseMuscleRow.MAIN) +
                (exercise.helpers - exercise.muscle).map { it to ExerciseMuscleRow.HELPER }
            dao.upsertMuscles(
                muscles.map { (muscle, role) -> ExerciseMuscleRow(exercise.id, muscle.name, role, now, null) },
            )
        }
    }

    override suspend fun delete(exerciseId: String) {
        database.withWriteTransaction {
            val current = dao.exerciseIncludingDeleted(exerciseId) ?: return@withWriteTransaction
            require(current.custom) { "A built-in exercise cannot be deleted" }
            val now = clock.millis()
            database.planDao().deleteUsesOf(exerciseId, now)
            // The muscles stay: logged workouts still show this exercise.
            dao.delete(exerciseId, now)
        }
    }
}
