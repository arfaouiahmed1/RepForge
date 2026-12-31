package com.repforge.core.data

import com.repforge.core.database.LiveSessionRow
import com.repforge.core.database.UserDatabase
import com.repforge.core.model.LiveSession
import com.repforge.core.model.Rest
import com.repforge.core.model.SessionPhase
import com.repforge.core.model.SetType
import com.repforge.core.model.Weight
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Loading a bar takes many quick taps, so memory answers at once and the database follows. */
internal class OfflineLiveSessionRepository(database: UserDatabase) : LiveSessionRepository {
    private val dao = database.liveSessionDao()
    private val current = MutableStateFlow<LiveSession?>(null)
    private val disk = Mutex()
    private var isLoaded = false

    override val session: StateFlow<LiveSession?> = current.asStateFlow()

    override suspend fun load() = disk.withLock {
        if (isLoaded) return@withLock
        current.value = dao.session()?.toModel()
        isLoaded = true
    }

    override suspend fun update(change: (LiveSession?) -> LiveSession?) {
        current.update(change)
        // Memory has it already, so a screen that closes now must not keep it from the disk.
        withContext(NonCancellable) {
            disk.withLock {
                val latest = current.value
                saveToDisk { if (latest == null) dao.clear() else dao.upsert(latest.toRow()) }
            }
        }
    }
}

private fun LiveSession.toRow() = LiveSessionRow(
    workoutId = workoutId,
    phase = phase.name,
    liftId = liftId,
    setType = setType.name,
    grams = weight?.grams,
    reps = reps,
    plates = plates?.joinToString(",") { it.grams.toString() },
    setStartedAt = setStartedAt?.toEpochMilli(),
    restEndsAt = rest?.endsAt?.toEpochMilli(),
    restTotalMillis = rest?.total?.toMillis(),
    restHasRung = rest?.hasRung == true,
    noticeDismissed = isNoticeDismissed,
)

private fun LiveSessionRow.toModel() = LiveSession(
    workoutId = workoutId,
    phase = SessionPhase.valueOf(phase),
    liftId = liftId,
    setType = SetType.valueOf(setType),
    weight = grams?.let { Weight(it) },
    reps = reps,
    plates = plates?.split(',')?.filter { it.isNotEmpty() }?.map { Weight(it.toInt()) },
    setStartedAt = setStartedAt?.let { Instant.ofEpochMilli(it) },
    rest = restEndsAt?.let {
        Rest(Instant.ofEpochMilli(it), Duration.ofMillis(restTotalMillis ?: 0), restHasRung)
    },
    isNoticeDismissed = noticeDismissed,
)
