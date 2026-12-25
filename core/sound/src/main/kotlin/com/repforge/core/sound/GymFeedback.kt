package com.repforge.core.sound

/** Plays the sound and the matching vibration. Call from the main thread. */
interface GymFeedback {
    fun play(sound: GymSound, audible: Boolean, vibrate: Boolean)

    fun release()
}
