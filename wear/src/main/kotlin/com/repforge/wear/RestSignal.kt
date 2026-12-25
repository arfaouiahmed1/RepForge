package com.repforge.wear

import android.content.Context
import android.os.PowerManager
import androidx.core.content.getSystemService
import com.repforge.core.sound.AppVisibility
import com.repforge.core.sound.GymFeedback
import com.repforge.core.sound.GymSound
import com.repforge.core.sound.RestAlert
import java.time.Duration
import java.time.Instant

/** Tells the wrist when a rest is over. */
internal interface RestSignal {
    fun start(endsAt: Instant, next: String)

    fun over(next: String)

    fun cancel()
}

/**
 * Keeps the processor awake for the length of a rest. A dimmed watch sleeps otherwise, and without the
 * exact-alarm permission Android may deliver the alarm minutes late. The alarm stays as a second line for
 * when the process is gone.
 */
internal class DeviceRestSignal(context: Context, private val alert: RestAlert, private val feedback: GymFeedback) :
    RestSignal {
    private val wakeLock = checkNotNull(context.getSystemService<PowerManager>())
        .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RepForge:rest")
        .apply { setReferenceCounted(false) }

    override fun start(endsAt: Instant, next: String) {
        alert.start(endsAt, next)
        val left = Duration.between(Instant.now(), endsAt) + Margin
        if (left > Duration.ZERO) wakeLock.acquire(left.toMillis())
    }

    override fun over(next: String) {
        if (AppVisibility.isOnScreen) {
            alert.cancel()
            feedback.play(GymSound.RestOver, audible = false, vibrate = true)
        } else {
            alert.ring(next)
        }
        release()
    }

    override fun cancel() {
        alert.cancel()
        release()
    }

    private fun release() {
        if (wakeLock.isHeld) wakeLock.release()
    }

    private companion object {
        /** Long enough for the timer to fire before the lock runs out by itself. */
        val Margin: Duration = Duration.ofSeconds(5)
    }
}
