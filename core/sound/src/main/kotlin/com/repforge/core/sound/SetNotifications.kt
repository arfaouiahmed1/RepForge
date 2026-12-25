package com.repforge.core.sound

import android.content.Context
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.DimenRes
import androidx.annotation.LayoutRes
import androidx.compose.ui.graphics.Color
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.repforge.core.brand.R as BrandR
import com.repforge.core.designsystem.component.repBallBitmap
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.format
import java.time.Instant

/** The phone's workout: orange with the set to do, blue while resting, the ball on both. */
internal class SetNotifications(private val context: Context) {
    private val post = NotificationPost(context)

    fun showSet(set: SetCard) = post.show(
        builder(COUNTDOWN_CHANNEL, set)
            .setContentTitle(set.exercise)
            .setContentText(describe(set))
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setOngoing(true)
            .setSilent(true)
            .setCard(Look.Lift, set, title = setNumber(set))
            .build(),
    )

    /**
     * From Android 16 on a promoted notification stands in the status bar and on the lock screen, but only
     * with a standard layout. Where that is not to be had, the countdown gets the blue card.
     */
    fun showRest(endsAt: Instant, next: SetCard) {
        val rest = builder(COUNTDOWN_CHANNEL, next)
            .setContentTitle(context.getString(R.string.rest_title))
            .setContentText(context.getString(R.string.rest_next, "${next.exercise}, ${describe(next)}"))
            .countDownTo(endsAt)
            .setSilent(true)
        if (post.canPromote()) {
            rest.setRequestPromotedOngoing(true)
                .setLargeIcon(ball(Look.Rest, next, R.dimen.notice_ball_large))
                .setStyle(setsOf(next))
        } else {
            rest.setCard(Look.Rest, next, title = context.getString(R.string.rest_title), endsAt = endsAt)
        }
        post.show(rest.build())
    }

    fun showOver(next: SetCard) = post.show(
        builder(OVER_CHANNEL, next)
            .setContentTitle(context.getString(R.string.rest_over_title))
            .setContentText("${next.exercise}, ${describe(next)}")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setCard(Look.Lift, next, title = context.getString(R.string.rest_over_title))
            .build(),
    )

    fun clear() = post.clear()

    private fun builder(channel: String, set: SetCard) = post.builder(channel)
        .setColor(color(BrandR.color.repforge_lift))

    /** One stretch of the bar per set. */
    private fun setsOf(set: SetCard): NotificationCompat.Style {
        val sets = maxOf(set.sets, set.setsDone, 1)
        val color = color(BrandR.color.repforge_lift)
        return NotificationCompat.ProgressStyle()
            .setProgressSegments(List(sets) { NotificationCompat.ProgressStyle.Segment(1).setColor(color) })
            .setProgress(set.setsDone)
    }

    private fun NotificationCompat.Builder.setCard(look: Look, set: SetCard, title: String, endsAt: Instant? = null) =
        setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(card(R.layout.notice_small, R.dimen.notice_ball_small, look, set, title, endsAt))
            .setCustomBigContentView(card(R.layout.notice_large, R.dimen.notice_ball_large, look, set, title, endsAt))

    private fun card(
        @LayoutRes layout: Int,
        @DimenRes ballSize: Int,
        look: Look,
        set: SetCard,
        title: String,
        endsAt: Instant?,
    ) = RemoteViews(context.packageName, layout).apply {
        val ink = color(look.ink)
        setInt(R.id.notice_card, "setBackgroundResource", look.background)
        setImageViewBitmap(R.id.notice_ball, ball(look, set, ballSize))
        setTextViewText(R.id.notice_title, title)
        setTextViewText(R.id.notice_exercise, set.exercise)
        setTextViewText(R.id.notice_weight, weight(set))
        for (text in listOf(R.id.notice_title, R.id.notice_exercise, R.id.notice_weight, R.id.notice_clock)) {
            setTextColor(text, ink)
        }
        setViewVisibility(R.id.notice_clock, if (endsAt == null) View.GONE else View.VISIBLE)
        if (endsAt != null) {
            val left = endsAt.toEpochMilli() - System.currentTimeMillis()
            setChronometer(R.id.notice_clock, SystemClock.elapsedRealtime() + left, null, true)
            setChronometerCountDown(R.id.notice_clock, true)
        }
    }

    private fun ball(look: Look, set: SetCard, @DimenRes size: Int) = repBallBitmap(
        context = context,
        reps = set.reps,
        sets = set.sets,
        setsDone = set.setsDone,
        sizePx = context.resources.getDimensionPixelSize(size),
        color = Color(color(look.ink)),
        contentColor = Color(color(look.paper)),
    )

    private fun setNumber(set: SetCard) = context.getString(R.string.rest_set_of, set.setsDone + 1, set.sets)

    private fun weight(set: SetCard): String {
        if (set.weight == Weight.Zero) return reps(set)
        val text = when (set.unit) {
            WeightUnit.Kilograms -> R.string.rest_kilograms
            WeightUnit.Pounds -> R.string.rest_pounds
        }
        return context.getString(text, set.weight.format(set.unit))
    }

    private fun describe(set: SetCard) = if (set.weight ==
        Weight.Zero
    ) {
        reps(set)
    } else {
        context.getString(R.string.rest_weight_by_reps, weight(set), set.reps)
    }

    private fun reps(set: SetCard) = context.resources.getQuantityString(R.plurals.rest_reps, set.reps, set.reps)

    private fun color(id: Int) = ContextCompat.getColor(context, id)

    private enum class Look(val background: Int, val paper: Int, val ink: Int) {
        Lift(R.drawable.notice_lift, BrandR.color.repforge_lift, BrandR.color.repforge_on_lift),
        Rest(R.drawable.notice_rest, BrandR.color.repforge_rest, BrandR.color.repforge_on_rest),
    }
}
