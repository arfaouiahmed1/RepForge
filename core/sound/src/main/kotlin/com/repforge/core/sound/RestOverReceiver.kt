package com.repforge.core.sound

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Runs at the end of a rest. While the app is on screen it plays its own sound, so this stays quiet. */
class RestOverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (AppVisibility.isOnScreen) return
        RestNotifications(context).showOver(intent.getStringExtra(NEXT).orEmpty())
    }

    internal companion object {
        const val NEXT = "next"
    }
}
