package com.repforge.core.sound

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.Color
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import com.repforge.core.brand.R as BrandR
import com.repforge.core.designsystem.component.repBallBitmap
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.format
import java.time.Instant

/** Android 17 brings the layout made of a few large values. */
private const val METRICS_API = 37

/**
 * The phone's workout: orange with the set to do, blue while resting. Android promotes only its own layouts to a
 * Live Update, so the chip in the status bar stays while sets and rests take turns. From Android 17 the card shows
 * the numbers themselves; before that it shows the rep ball and a bar with one stretch per lift.
 */
internal class SetNotifications(private val context: Context, private val openAction: String) {
    private val post = NotificationPost(context)

    fun showSet(set: SetCard) = post.show(
        lift(COUNTDOWN_CHANNEL, set)
            .setContentTitle(set.exercise)
            .setContentText(context.getString(R.string.rest_set_line, load(set), set.setsDone + 1, set.sets))
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setSilent(true)
            .apply {
                if (Build.VERSION.SDK_INT >= METRICS_API) setStyle(Metrics.ofSet(context, set))
            }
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
            .apply {
                if (Build.VERSION.SDK_INT >= METRICS_API) setStyle(Metrics.ofRest(context, endsAt, next))
            }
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
        .setStyle(progressOf(look, set))
        .setOngoing(true)
        .setRequestPromotedOngoing(true)

    /** The whole workout: a stretch per lift, as long as its sets, filled as they are done. */
    private fun progressOf(look: Look, set: SetCard): NotificationCompat.Style {
        val lifts = set.lifts.ifEmpty { listOf(LiftSets(set.setsDone, set.sets)) }
        val color = color(look.paper)
        return NotificationCompat.ProgressStyle()
            .setProgressSegments(
                lifts.map { NotificationCompat.ProgressStyle.Segment(maxOf(it.planned, it.done, 1)).setColor(color) },
            )
            .setProgress(lifts.sumOf { it.done })
            .setProgressTrackerIcon(IconCompat.createWithResource(context, BrandR.drawable.ic_repforge_small))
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

    private fun describe(set: SetCard) = context.getString(R.string.rest_lift, set.exercise, load(set))

    /** "82.5 kg × 4", or only the reps with nothing on the bar. */
    private fun load(set: SetCard) = if (set.weight == Weight.Zero) {
        context.resources.getQuantityString(R.plurals.rest_reps, set.reps, set.reps)
    } else {
        context.getString(R.string.rest_weight_by_reps, weight(set), set.reps)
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

/** Android 17's large values. A label there fits about ten characters. */
@RequiresApi(METRICS_API)
private object Metrics {
    fun ofSet(context: Context, set: SetCard): NotificationCompat.Style {
        val style = NotificationCompat.MetricStyle()
        if (set.weight != Weight.Zero) {
            val unit = context.getString(
                when (set.unit) {
                    WeightUnit.Kilograms -> R.string.rest_unit_kilograms
                    WeightUnit.Pounds -> R.string.rest_unit_pounds
                },
            )
            style.addMetric(
                metric(
                    context,
                    NotificationCompat.Metric.FixedText(set.weight.format(set.unit), unit),
                    R.string.rest_metric_weight,
                ),
            )
        }
        return style
            .addMetric(metric(context, NotificationCompat.Metric.FixedInt(set.reps), R.string.rest_metric_reps))
            .addMetric(metric(context, setOf(context, set), R.string.rest_metric_set))
    }

    /** The countdown comes first, which also puts it in the status chip. */
    fun ofRest(context: Context, endsAt: Instant, next: SetCard): NotificationCompat.Style {
        val countdown = NotificationCompat.Metric.TimeDifference.forTimer(
            endsAt,
            NotificationCompat.Metric.TimeDifference.FORMAT_CHRONOMETER,
        )
        val load = if (next.weight == Weight.Zero) {
            next.reps.toString()
        } else {
            context.getString(R.string.rest_weight_times, next.weight.format(next.unit), next.reps)
        }
        return NotificationCompat.MetricStyle()
            .addMetric(metric(context, countdown, R.string.rest_title))
            .addMetric(metric(context, NotificationCompat.Metric.FixedText(load), R.string.rest_metric_next))
            .addMetric(metric(context, setOf(context, next), R.string.rest_metric_set))
    }

    private fun setOf(context: Context, set: SetCard) = NotificationCompat.Metric.FixedText(
        context.getString(R.string.rest_fraction, set.setsDone + 1, set.sets),
    )

    private fun metric(context: Context, value: NotificationCompat.Metric.MetricValue, label: Int) =
        NotificationCompat.Metric(value, context.getString(label))
}
