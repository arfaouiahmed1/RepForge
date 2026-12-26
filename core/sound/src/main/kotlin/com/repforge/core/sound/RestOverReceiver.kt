package com.repforge.core.sound

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Implemented by an Application that keeps the running workout on disk. */
interface WorkoutHost {
    /** The alarm went off. The process may have been started just for this, and has to live until [done]. */
    fun onRestAlarm(done: () -> Unit)

    /** The same goes for a tap on the notification. */
    fun onNoticeAction(action: NoticeAction, done: () -> Unit)
}

/**
 * Runs at the end of a rest. The phone app looks up whether that rest is still on, and rings. The watch app has
 * no [WorkoutHost]: its screen plays its own sound, and off screen the notification says it all.
 */
class RestOverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val host = context.applicationContext as? WorkoutHost
        if (host != null) {
            val result = goAsync()
            host.onRestAlarm { result.finish() }
        } else if (!AppVisibility.isOnScreen) {
            RestNotifications(context).showOver(intent.getStringExtra(NEXT).orEmpty())
        }
    }

    internal companion object {
        const val NEXT = "next"
    }
}
