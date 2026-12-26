package com.repforge.core.database

import android.content.Context
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.withReadTransaction
import androidx.sqlite.driver.AndroidSQLiteDriver
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Everything the lifter typed or logged. */
@Database(
    entities = [
        ExerciseRow::class,
        ExerciseMuscleRow::class,
        GymRow::class,
        GymPlateRow::class,
        GymDumbbellRow::class,
        PlanDayRow::class,
        PlanExerciseRow::class,
        WorkoutRow::class,
        WorkoutExerciseRow::class,
        WorkoutSetRow::class,
        BodyMeasureRow::class,
        FoodCustomRow::class,
        MealEntryRow::class,
        FoodTargetRow::class,
        FoodDayRow::class,
        LiveSessionRow::class,
    ],
    version = 3,
)
abstract class UserDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao

    abstract fun gymDao(): GymDao

    abstract fun planDao(): PlanDao

    abstract fun workoutDao(): WorkoutDao

    abstract fun liveSessionDao(): LiveSessionDao

    abstract fun bodyMeasureDao(): BodyMeasureDao

    abstract fun foodDao(): FoodDao

    abstract fun backupDao(): BackupDao

    /**
     * Runs [read] now and again after any of [tables] changes. One transaction covers the whole
     * read, so rows from different tables always belong together.
     */
    fun <T> observe(vararg tables: String, read: suspend () -> T): Flow<T> = invalidationTracker
        .createFlow(*tables)
        .conflate()
        .map { withReadTransaction { read() } }
        .distinctUntilChanged()
}

/** [onCreate] runs inside the transaction that creates the tables, so its rows are all or nothing. */
fun createUserDatabase(context: Context, onCreate: RoomDatabase.Callback, name: String = "user.db"): UserDatabase =
    Room.databaseBuilder<UserDatabase>(context, name)
        .setDriver(AndroidSQLiteDriver())
        .addCallback(onCreate)
        .addMigrations(From1To2, From2To3)
        .build()
