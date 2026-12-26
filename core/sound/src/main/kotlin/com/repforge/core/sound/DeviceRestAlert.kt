package com.repforge.core.sound

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.content.getSystemService
import androidx.core.net.toUri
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

        /** Opens the page of the system settings where the lifter can allow that. */
        fun askForExact(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
            val app = "package:${context.packageName}".toUri()
            context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, app))
        }
    }
}
