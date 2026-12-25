package com.repforge.core.sound

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.repforge.core.brand.R as BrandR
import java.time.Instant

private const val COUNTDOWN_CHANNEL = "rest_countdown"
private const val OVER_CHANNEL = "rest_over"
private const val NOTIFICATION_ID = 1

/** The countdown and the alert share one id, so the alert takes the countdown's place. */
internal class RestNotifications(private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)

    fun showCountdown(endsAt: Instant, next: String) {
        // Android draws the clock itself, so nothing has to run while the screen is off. From Android 16
        // on, a promoted notification also stands in the status bar and on the lock screen.
        val notification = builder(COUNTDOWN_CHANNEL, next)
            .setContentTitle(context.getString(R.string.rest_title))
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setWhen(endsAt.toEpochMilli())
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setRequestPromotedOngoing(true)
            .setSilent(true)
            .build()
        show(notification)
    }

    fun showOver(next: String) {
        val notification = builder(OVER_CHANNEL, next)
            .setContentTitle(context.getString(R.string.rest_over_title))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        show(notification)
    }

    fun clear() = manager.cancel(NOTIFICATION_ID)

    private fun builder(channel: String, next: String) = NotificationCompat.Builder(context, channel)
        .setSmallIcon(BrandR.drawable.ic_repforge_small)
        .setColor(ContextCompat.getColor(context, BrandR.color.repforge_forest))
        .setContentText(next.takeIf { it.isNotEmpty() }?.let { context.getString(R.string.rest_next, it) })
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setContentIntent(openApp())

    private fun openApp(): PendingIntent? = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
        PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE)
    }

    private fun show(notification: Notification) {
        val permission = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
        if (permission != PackageManager.PERMISSION_GRANTED) return
        createChannels()
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun createChannels() {
        val sound = Uri.parse("android.resource://${context.packageName}/${R.raw.rest_over_1}")
        val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build()
        manager.createNotificationChannelsCompat(
            listOf(
                NotificationChannelCompat.Builder(COUNTDOWN_CHANNEL, NotificationManagerCompat.IMPORTANCE_LOW)
                    .setName(context.getString(R.string.rest_channel_countdown))
                    .build(),
                NotificationChannelCompat.Builder(OVER_CHANNEL, NotificationManagerCompat.IMPORTANCE_HIGH)
                    .setName(context.getString(R.string.rest_channel_over))
                    .setSound(sound, attributes)
                    .setVibrationEnabled(true)
                    .build(),
            ),
        )
    }
}
