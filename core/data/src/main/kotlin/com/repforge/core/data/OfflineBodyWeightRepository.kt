package com.repforge.core.data

import com.repforge.core.database.BodyMeasureRow
import com.repforge.core.database.UserDatabase
import com.repforge.core.model.BodyWeightEntry
import com.repforge.core.model.Weight
import java.time.Clock
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow

internal class OfflineBodyWeightRepository(database: UserDatabase, private val clock: Clock) : BodyWeightRepository {
    private val dao = database.bodyMeasureDao()

    override val entries: Flow<List<BodyWeightEntry>> = database.observe("body_measure") {
        dao.entries(BodyMeasureRow.WEIGHT).map {
            BodyWeightEntry(it.id, Instant.ofEpochMilli(it.measuredAt), Weight(it.value))
        }
    }

    override suspend fun log(weight: Weight) =
        restore(BodyWeightEntry(UUID.randomUUID().toString(), clock.instant(), weight))

    override suspend fun remove(entryId: String) {
        dao.delete(entryId, clock.millis())
    }

    override suspend fun restore(entry: BodyWeightEntry) = dao.upsert(
        BodyMeasureRow(
            id = entry.id,
            measuredAt = entry.measuredAt.toEpochMilli(),
            type = BodyMeasureRow.WEIGHT,
            value = entry.weight.grams,
            updatedAt = clock.millis(),
            deletedAt = null,
        ),
    )
}
