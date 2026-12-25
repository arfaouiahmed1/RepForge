package com.repforge.core.watchlink

import com.repforge.core.model.Workout

/** Implemented by the phone's Application, so that [WorkoutInboxService] can reach the log. */
interface WatchInbox {
    /** Returns once the workout is stored. It may be handed the same workout again. */
    suspend fun save(workout: Workout)
}
