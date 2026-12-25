package com.repforge.wear

import android.Manifest
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.wear.ongoing.OngoingActivity
import androidx.wear.ongoing.Status
import androidx.wear.tiles.TileService
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import com.repforge.core.brand.R as BrandR
import com.repforge.core.model.Workout
import com.repforge.core.watchlink.WatchLog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private const val CHANNEL = "workout"

/** Not 1, which the rest countdown uses. */
private const val NOTIFICATION_ID = 2

/** Updates everything outside the app: the tile, the complication and the way back to a running workout. */
internal suspend fun keepSurfacesFresh(context: Context, log: Flow<WatchLog>) {
    log.map { Triple(it.running?.id, it.lastFinished?.id, it.plan) to it.running }
        .distinctUntilChanged { old, new -> old.first == new.first }
        .collect { (_, running) ->
            showOngoing(context, running)
            TileService.getUpdater(context).requestUpdate(NextWorkoutTileService::class.java)
            ComplicationDataSourceUpdateRequester
                .create(context, ComponentName(context, NextWorkoutComplicationService::class.java))
                .requestUpdateAll()
        }
}

/** Puts the running workout on the watch face and in the app list, one tap away. */
internal fun showOngoing(context: Context, running: Workout?) {
    val manager = NotificationManagerCompat.from(context)
    if (running == null) {
        manager.cancel(NOTIFICATION_ID)
        return
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val permission = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
        if (permission != PackageManager.PERMISSION_GRANTED) return
    }
    manager.createNotificationChannel(
        NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_LOW)
            .setName(context.getString(R.string.ongoing_channel))
            .build(),
    )
    val open = PendingIntent.getActivity(
        context,
        0,
        Intent(context, WearMainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE,
    )
    val notification = NotificationCompat.Builder(context, CHANNEL)
        .setSmallIcon(BrandR.drawable.ic_repforge_small)
        .setContentTitle(running.name)
        .setCategory(NotificationCompat.CATEGORY_WORKOUT)
        .setContentIntent(open)
        .setOngoing(true)
        .setSilent(true)
    OngoingActivity.Builder(context, NOTIFICATION_ID, notification)
        .setStaticIcon(BrandR.drawable.ic_repforge_small)
        .setTouchIntent(open)
        .setStatus(Status.forPart(Status.TextPart(running.name)))
        .build()
        .apply(context)
    manager.notify(NOTIFICATION_ID, notification.build())
}
