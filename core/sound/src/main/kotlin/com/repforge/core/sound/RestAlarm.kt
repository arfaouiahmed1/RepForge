package com.repforge.core.sound

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.getSystemService
import java.time.Instant

/** Wakes [RestOverReceiver] at the end of a rest. */
internal class RestAlarm(private val context: Context) {
    private val alarms = checkNotNull(context.getSystemService<AlarmManager>())

    fun set(at: Instant, next: String, card: SetCard? = null) {
        val intent = Intent(context, RestOverReceiver::class.java).putExtra(RestOverReceiver.NEXT, next)
        card?.let(intent::putCard)
        val time = at.toEpochMilli()
        // Without the permission Android may ring late, which is still better than never.
        if (canBeExact(alarms)) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pending(intent))
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pending(intent))
        }
    }

    fun cancel() = alarms.cancel(pending(Intent(context, RestOverReceiver::class.java)))

    private fun pending(intent: Intent) = PendingIntent.getBroadcast(
        context,
        0,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        fun canBeExact(alarms: AlarmManager): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
    }
}
