package com.repforge.core.watchlink

import android.content.Context
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await

/** Receives the watch's finished workouts. Only the phone app declares it. */
class WorkoutInboxService : WearableListenerService() {
    override fun onDataChanged(dataEvents: DataEventBuffer) {
        // Already off the main thread, and the service stays alive until this returns.
        runBlocking { collectWaiting(applicationContext) }
    }

    companion object {
        /**
         * Saves every workout that is waiting and removes each one once it is saved. Also call it when
         * the app starts, for those that arrived while the service could not run.
         */
        suspend fun collectWaiting(context: Context) {
            val inbox = context.applicationContext as? WatchInbox ?: return
            val client = Wearable.getDataClient(context.applicationContext)
            try {
                client.items(WORKOUT_PATH, DataClient.FILTER_PREFIX).forEach { item ->
                    // What cannot be read stays: a newer version of the app may understand it.
                    val workout = client.payload(item)?.let { decodeWorkout(it) } ?: return@forEach
                    inbox.save(workout)
                    client.deleteDataItems(item.uri).await()
                }
            } catch (_: ApiException) {
                // No Wearable API right now. What is waiting stays for the next call.
            }
        }
    }
}
