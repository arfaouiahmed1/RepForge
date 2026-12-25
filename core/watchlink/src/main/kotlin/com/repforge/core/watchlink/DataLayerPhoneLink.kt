package com.repforge.core.watchlink

import android.content.Context
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.Wearable
import com.repforge.core.model.Workout
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.runningReduce
import kotlinx.coroutines.tasks.await

class DataLayerPhoneLink(context: Context) : PhoneLink {
    private val client = Wearable.getDataClient(context.applicationContext)

    override val plan: Flow<WatchPlan?> = changes()
        .conflate()
        .map { read() }
        // A plan this build cannot read leaves the last good one in place.
        .runningReduce { last, next -> next ?: last }
        .distinctUntilChanged()

    /** Throws [ApiException] if Play services cannot take the workout, so the caller still has to keep it. */
    override suspend fun send(workout: Workout) {
        client.put(WORKOUT_PATH + workout.id, encodeWorkout(workout))
    }

    /** Once at the start, then whenever the plan's item changes. */
    private fun changes(): Flow<Unit> = callbackFlow {
        val listener = DataClient.OnDataChangedListener { trySend(Unit) }
        try {
            client.addListener(listener, dataUri(PLAN_PATH), DataClient.FILTER_LITERAL).await()
        } catch (_: ApiException) {
            // Without the Wearable API nothing will change; the read below then finds nothing.
        }
        trySend(Unit)
        awaitClose { client.removeListener(listener) }
    }

    private suspend fun read(): WatchPlan? = try {
        client.items(PLAN_PATH, DataClient.FILTER_LITERAL).firstNotNullOfOrNull { item ->
            client.payload(item)?.let { decodePlan(it) }
        }
    } catch (_: ApiException) {
        null
    }
}
