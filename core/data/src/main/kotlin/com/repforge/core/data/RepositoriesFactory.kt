package com.repforge.core.data

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.repforge.core.database.createUserDatabase
import java.time.Clock

class Repositories(
    val exercises: ExerciseRepository,
    val gym: GymRepository,
    val plan: PlanRepository,
    val workouts: WorkoutRepository,
    val bodyWeight: BodyWeightRepository,
    val settings: SettingsRepository,
)

/** Call once per process: a second settings store on the same file fails. */
fun createRepositories(context: Context): Repositories {
    val application = context.applicationContext
    val clock = Clock.systemDefaultZone()
    val database = createUserDatabase(application, SeedCallback(clock))
    val settings = PreferenceDataStoreFactory.create(
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
    ) { application.preferencesDataStoreFile("settings") }
    return Repositories(
        exercises = OfflineExerciseRepository(database),
        gym = OfflineGymRepository(database, clock),
        plan = OfflinePlanRepository(database, clock),
        workouts = OfflineWorkoutRepository(database, clock),
        bodyWeight = OfflineBodyWeightRepository(database, clock),
        settings = DataStoreSettingsRepository(settings),
    )
}
