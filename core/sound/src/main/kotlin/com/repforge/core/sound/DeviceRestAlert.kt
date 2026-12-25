package com.repforge.core.sound

import android.app.AlarmManager
import android.content.Context
import androidx.core.content.getSystemService
import java.time.Instant

class DeviceRestAlert(context: Context) : RestAlert {
    private val alarm = RestAlarm(context.applicationContext)
    private val notifications = RestNotifications(context.applicationContext)

    override fun start(endsAt: Instant, next: String) {
        notifications.showCountdown(endsAt, next)
        alarm.set(endsAt, next)
    }

    override fun ring(next: String) {
        alarm.cancel()
        notifications.showOver(next)
    }

    override fun cancel() {
        alarm.cancel()
        notifications.clear()
    }

    companion object {
        /** Whether the end of a rest can ring on the second while the app is closed. */
        fun canBeExact(context: Context): Boolean =
            RestAlarm.canBeExact(checkNotNull(context.getSystemService<AlarmManager>()))
    }
}
