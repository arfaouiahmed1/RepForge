package com.repforge.core.sound

/** Set by the activity. False in a process that was only started for a broadcast. */
object AppVisibility {
    @Volatile
    var isOnScreen = false
}
