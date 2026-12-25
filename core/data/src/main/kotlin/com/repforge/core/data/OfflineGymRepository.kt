package com.repforge.core.data

import androidx.room3.withWriteTransaction
import com.repforge.core.database.GymDumbbellRow
import com.repforge.core.database.GymPlateRow
import com.repforge.core.database.GymRow
import com.repforge.core.database.UserDatabase
import com.repforge.core.model.Gym
import com.repforge.core.model.PlatePair
import com.repforge.core.model.Weight
import java.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull

internal class OfflineGymRepository(private val database: UserDatabase, private val clock: Clock) : GymRepository {
    private val dao = database.gymDao()

    override val gym: Flow<Gym> = database
        .observe("gym", "gym_plate", "gym_dumbbell") { dao.activeGym()?.let { load(it) } }
        .filterNotNull()

    override suspend fun save(gym: Gym) {
        database.withWriteTransaction {
            val now = clock.millis()
            val current = checkNotNull(dao.activeGym()) { "The database has no active gym" }
            dao.upsertGym(
                current.copy(
                    barGrams = gym.bar.grams,
                    stackStepGrams = gym.stackStep.grams,
                    stackMaxGrams = gym.stackMax.grams,
                    stackAddOnGrams = gym.stackAddOn?.grams,
                    updatedAt = now,
                ),
            )
            // Sizes still owned are revived by the upsert; the rest stay marked as removed.
            dao.deletePlates(current.id, now)
            dao.upsertPlates(gym.plates.map { GymPlateRow(current.id, it.weight.grams, it.pairs, now, null) })
            dao.deleteDumbbells(current.id, now)
            dao.upsertDumbbells(gym.dumbbells.map { GymDumbbellRow(current.id, it.grams, now, null) })
        }
    }

    private suspend fun load(row: GymRow) = Gym(
        bar = Weight(row.barGrams),
        plates = dao.plates(row.id).map { PlatePair(Weight(it.grams), it.pairs) },
        dumbbells = dao.dumbbells(row.id).map { Weight(it.grams) },
        stackStep = Weight(row.stackStepGrams),
        stackMax = Weight(row.stackMaxGrams),
        stackAddOn = row.stackAddOnGrams?.let { Weight(it) },
    )
}
