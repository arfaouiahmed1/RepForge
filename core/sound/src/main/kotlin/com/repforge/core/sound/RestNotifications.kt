package com.repforge.core.sound

import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.repforge.core.brand.R as BrandR
import java.time.Instant

/** The watch's rest: a plain countdown, and an alert that takes its place. */
internal class RestNotifications(private val context: Context) {
    private val post = NotificationPost(context)

    fun showCountdown(endsAt: Instant, next: String) = post.show(
        builder(COUNTDOWN_CHANNEL, next)
            .setContentTitle(context.getString(R.string.rest_title))
            .countDownTo(endsAt)
            .setSilent(true)
            .build(),
    )

    fun showOver(next: String) = post.show(
        builder(OVER_CHANNEL, next)
            .setContentTitle(context.getString(R.string.rest_over_title))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build(),
    )

    fun clear() = post.clear()

    private fun builder(channel: String, next: String) = post.builder(channel)
        .setColor(ContextCompat.getColor(context, BrandR.color.repforge_forest))
        .setContentText(next.takeIf { it.isNotEmpty() }?.let { context.getString(R.string.rest_next, it) })
}

/** Android draws the clock itself, so nothing has to run while the screen is off. */
internal fun NotificationCompat.Builder.countDownTo(end: Instant) = setCategory(NotificationCompat.CATEGORY_STOPWATCH)
    .setWhen(end.toEpochMilli())
    .setShowWhen(true)
    .setUsesChronometer(true)
    .setChronometerCountDown(true)
    .setOngoing(true)
