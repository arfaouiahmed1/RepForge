package com.repforge.core.sound

import android.content.Context
import java.time.Instant

/** A tap on the notification opens the app with [openAction]. */
class DeviceSetNotice(context: Context, openAction: String) : SetNotice {
    private val alarm = RestAlarm(context.applicationContext)
    private val notifications = SetNotifications(context.applicationContext, openAction)

    override fun showSet(set: SetCard) {
        alarm.cancel()
        notifications.showSet(set)
    }

    override fun showRest(endsAt: Instant, next: SetCard) {
        notifications.showRest(endsAt, next)
        alarm.set(endsAt, next.exercise)
    }

    override fun setAlarm(endsAt: Instant, next: SetCard) {
        notifications.clear()
        alarm.set(endsAt, next.exercise)
    }

    override fun showOver(next: SetCard) {
        alarm.cancel()
        notifications.showOver(next)
    }

    override fun clear() {
        alarm.cancel()
        notifications.clear()
    }
}
