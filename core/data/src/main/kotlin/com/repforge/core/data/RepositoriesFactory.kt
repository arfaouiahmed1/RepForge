package com.repforge.core.data

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.repforge.core.database.createUserDatabase
import java.time.Clock

/** Call once per process: a second settings store on the same file fails. */
fun createRepositories(context: Context): Repositories {
    val application = context.applicationContext
    val clock = Clock.systemDefaultZone()
    val database = createUserDatabase(application, SeedCallback(clock))
    val settings = PreferenceDataStoreFactory.create(
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
    ) { application.preferencesDataStoreFile("settings") }
    val settingsRepository = DataStoreSettingsRepository(settings)
    return Repositories(
        exercises = OfflineExerciseRepository(database, clock),
        gym = OfflineGymRepository(database, clock),
        plan = OfflinePlanRepository(database, clock),
        workouts = OfflineWorkoutRepository(database, clock),
        liveSession = OfflineLiveSessionRepository(database),
        bodyWeight = OfflineBodyWeightRepository(database, clock),
        settings = settingsRepository,
        foodDiary = OfflineFoodDiaryRepository(database, clock),
        backup = OfflineBackupRepository(database, settingsRepository, clock),
    )
}
