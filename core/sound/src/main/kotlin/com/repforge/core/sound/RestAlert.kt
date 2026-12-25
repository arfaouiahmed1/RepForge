package com.repforge.core.sound

import java.time.Instant

/** Shows the rest outside the app, and says when it is over if the app is not on screen then. */
interface RestAlert {
    /** [next] is the exercise that follows. Calling it again moves the end. */
    fun start(endsAt: Instant, next: String)

    /** Says that the rest is over now, instead of waiting for the alarm. */
    fun ring(next: String)

    fun cancel()
}
