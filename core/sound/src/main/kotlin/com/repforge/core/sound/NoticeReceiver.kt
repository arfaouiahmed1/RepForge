package com.repforge.core.sound

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** How much one tap adds to a rest, on the screen and in the notification. */
const val REST_STEP_SECONDS = 15

/** What the lifter can do to the notification of a running workout. */
enum class NoticeAction { SetDone, MoreRest, SkipRest, Dismiss }

/** Passes a tap on the notification to the [WorkoutHost], also when Android had stopped the app. */
class NoticeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val host = context.applicationContext as? WorkoutHost ?: return
        val action = NoticeAction.entries.find { it.name == intent.action } ?: return
        val result = goAsync()
        host.onNoticeAction(action) { result.finish() }
    }
}
