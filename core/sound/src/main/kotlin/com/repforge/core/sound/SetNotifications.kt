package com.repforge.core.sound

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.repforge.core.brand.R as BrandR
import com.repforge.core.designsystem.component.repBallBitmap
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.format
import java.time.Instant

/**
 * The phone's workout: orange with the set to do, blue while resting. Android 16 and up promotes only the standard
 * layout, so all of them keep to it, and the chip in the status bar stays while sets and rests take turns.
 */
internal class SetNotifications(private val context: Context, private val openAction: String) {
    private val post = NotificationPost(context)

    fun showSet(set: SetCard) = post.show(
        lift(COUNTDOWN_CHANNEL, set)
            .setContentTitle(describe(set))
            .setContentText(context.getString(R.string.rest_set_of, set.setsDone + 1, set.sets))
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setSilent(true)
            .build(),
    )

    /** The system counts down, here and in the chip. A time in the title would stand still. */
    fun showRest(endsAt: Instant, next: SetCard) = post.show(
        builder(COUNTDOWN_CHANNEL, Look.Rest, next)
            .setContentTitle(context.getString(R.string.rest_title))
            .setContentText(
                context.getString(R.string.rest_next_set, describe(next), next.setsDone + 1, next.sets),
            )
            .countDownTo(endsAt)
            .setSilent(true)
            .addAction(0, context.getString(R.string.rest_more, REST_STEP_SECONDS), send(NoticeAction.MoreRest))
            .addAction(0, context.getString(R.string.rest_skip), send(NoticeAction.SkipRest))
            .build(),
    )

    fun showOver(next: SetCard) = post.show(
        lift(OVER_CHANNEL, next)
            .setContentTitle(context.getString(R.string.rest_over_title))
            .setContentText(describe(next))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build(),
    )

    fun clear() = post.clear()

    private fun lift(channel: String, set: SetCard) = builder(channel, Look.Lift, set)
        .setShortCriticalText(context.getString(R.string.rest_set_chip, set.setsDone + 1, set.sets))
        .setShowWhen(false)
        .addAction(0, context.getString(R.string.rest_done), send(NoticeAction.SetDone))
        .addAction(0, context.getString(R.string.rest_open), post.openApp(openAction))

    private fun builder(channel: String, look: Look, set: SetCard) = post.builder(channel)
        .setContentIntent(post.openApp(openAction))
        .setDeleteIntent(send(NoticeAction.Dismiss))
        .setColor(color(look.paper))
        .setLargeIcon(ball(look, set))
        .setStyle(setsOf(look, set))
        .setOngoing(true)
        .setRequestPromotedOngoing(true)

    /** One stretch of the bar per set. */
    private fun setsOf(look: Look, set: SetCard): NotificationCompat.Style {
        val sets = maxOf(set.sets, set.setsDone, 1)
        val color = color(look.paper)
        return NotificationCompat.ProgressStyle()
            .setProgressSegments(List(sets) { NotificationCompat.ProgressStyle.Segment(1).setColor(color) })
            .setProgress(set.setsDone)
    }

    private fun ball(look: Look, set: SetCard) = repBallBitmap(
        context = context,
        reps = set.reps,
        sets = set.sets,
        setsDone = set.setsDone,
        sizePx = context.resources.getDimensionPixelSize(android.R.dimen.notification_large_icon_width),
        color = Color(color(look.paper)),
        contentColor = Color(color(look.ink)),
    )

    private fun send(action: NoticeAction): PendingIntent {
        // In the foreground queue, because a finger is waiting for it.
        val intent = Intent(context, NoticeReceiver::class.java)
            .setAction(action.name)
            .addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }

    private fun describe(set: SetCard): String {
        val reps = context.resources.getQuantityString(R.plurals.rest_reps, set.reps, set.reps)
        val load = if (set.weight == Weight.Zero) {
            reps
        } else {
            context.getString(R.string.rest_weight_by_reps, weight(set), set.reps)
        }
        return context.getString(R.string.rest_lift, set.exercise, load)
    }

    private fun weight(set: SetCard): String {
        val text = when (set.unit) {
            WeightUnit.Kilograms -> R.string.rest_kilograms
            WeightUnit.Pounds -> R.string.rest_pounds
        }
        return context.getString(text, set.weight.format(set.unit))
    }

    private fun color(id: Int) = ContextCompat.getColor(context, id)

    private enum class Look(val paper: Int, val ink: Int) {
        Lift(BrandR.color.repforge_lift, BrandR.color.repforge_on_lift),
        Rest(BrandR.color.repforge_rest, BrandR.color.repforge_on_rest),
    }
}
