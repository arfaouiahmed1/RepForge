package com.repforge.core.watchlink

import android.util.AtomicFile
import com.repforge.core.model.Workout
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.time.Instant

/** What the watch keeps itself, so that a workout never depends on the phone being near. */
data class WatchLog(
    /** The last plan the phone sent. */
    val plan: WatchPlan? = null,
    val running: Workout? = null,
    val restEndsAt: Instant? = null,
    val lastFinished: Workout? = null,
    /** Finished workouts the link has not taken yet. */
    val unsent: List<Workout> = emptyList(),
)

/** Every write replaces the file as a whole, so a crash leaves the old log or the new one. */
class WatchLogFile(file: File) {
    private val file = AtomicFile(file)

    /** An empty log if there is none yet or it cannot be read. */
    fun read(): WatchLog = try {
        decodeLog(file.readFully())
    } catch (_: FileNotFoundException) {
        null
    } ?: WatchLog()

    fun write(log: WatchLog) {
        val stream = file.startWrite()
        try {
            stream.write(encodeLog(log))
            file.finishWrite(stream)
        } catch (error: IOException) {
            file.failWrite(stream)
            throw error
        }
    }
}
