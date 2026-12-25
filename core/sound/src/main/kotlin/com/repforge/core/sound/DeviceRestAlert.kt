package com.repforge.core.sound

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.getSystemService
import java.time.Instant

class DeviceRestAlert(context: Context) : RestAlert {
    private val context = context.applicationContext
    private val alarms = checkNotNull(this.context.getSystemService<AlarmManager>())
    private val notifications = RestNotifications(this.context)

    override fun start(endsAt: Instant, next: String) {
        notifications.showCountdown(endsAt, next)
        val alarm = alarm(next)
        val time = endsAt.toEpochMilli()
        // Without the permission Android may ring late, which is still better than never.
        if (canBeExact(alarms)) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, alarm)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, alarm)
        }
    }

    override fun ring(next: String) {
        alarms.cancel(alarm(next = ""))
        notifications.showOver(next)
    }

    override fun cancel() {
        alarms.cancel(alarm(next = ""))
        notifications.clear()
    }

    private fun alarm(next: String) = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, RestOverReceiver::class.java).putExtra(RestOverReceiver.NEXT, next),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        /** Whether the end of a rest can ring on the second while the app is closed. */
        fun canBeExact(context: Context): Boolean = canBeExact(checkNotNull(context.getSystemService<AlarmManager>()))

        private fun canBeExact(alarms: AlarmManager): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
    }
}
