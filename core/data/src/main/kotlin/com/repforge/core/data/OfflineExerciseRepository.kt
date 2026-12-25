package com.repforge.core.data

import com.repforge.core.database.UserDatabase
import com.repforge.core.model.Exercise
import kotlinx.coroutines.flow.Flow

internal class OfflineExerciseRepository(private val database: UserDatabase) : ExerciseRepository {
    private val dao = database.exerciseDao()

    override val exercises: Flow<List<Exercise>> =
        database.observe("exercise", "exercise_muscle") { dao.toModels(dao.exercises()) }
}
