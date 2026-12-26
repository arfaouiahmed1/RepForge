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

internal const val COUNTDOWN_CHANNEL = "rest_countdown"
internal const val OVER_CHANNEL = "rest_over"

/** One id for all, so each notification takes the place of the one before. */
private const val NOTIFICATION_ID = 1

internal class NotificationPost(private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)

    fun builder(channel: String) = NotificationCompat.Builder(context, channel)
        .setSmallIcon(BrandR.drawable.ic_repforge_small)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setContentIntent(openApp())

    fun show(notification: Notification) {
        val permission = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
        if (permission != PackageManager.PERMISSION_GRANTED) return
        createChannels()
        manager.notify(NOTIFICATION_ID, notification)
    }

    fun clear() = manager.cancel(NOTIFICATION_ID)

    /** With an [action] the app can tell that it has to open more than its first screen. */
    fun openApp(action: String? = null): PendingIntent? =
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { launch ->
            if (action != null) launch.action = action
            PendingIntent.getActivity(context, 0, launch, PendingIntent.FLAG_IMMUTABLE)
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
