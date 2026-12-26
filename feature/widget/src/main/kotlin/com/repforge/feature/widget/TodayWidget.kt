package com.repforge.feature.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import com.repforge.core.data.Repositories
import com.repforge.core.designsystem.theme.RepForgeColors
import com.repforge.core.model.LiveSession
import com.repforge.core.model.Workout
import com.repforge.core.training.currentLift
import com.repforge.core.training.daysAway
import com.repforge.core.training.daysDoneOn
import com.repforge.core.training.nextDay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle as DayStyle
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

/** Implemented by the Application, so that the widget can read the plan. */
interface WidgetHost {
    val repositories: Repositories
}

/** [detail] is the number of lifts, or the lift that is up while the workout runs. */
private data class NextWorkout(val name: String, val day: String, val detail: String, val isInProgress: Boolean)

/** What you train next, and a button that opens the app and starts it. */
class TodayWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repositories = (context.applicationContext as WidgetHost).repositories
        repositories.liveSession.load()
        val states = combine(nextWorkout(context, repositories), repositories.settings.settings, ::Pair)
        val first = states.first()
        provideContent {
            val (next, settings) = states.collectAsState(first).value
            Content(next, widgetColors(settings, context))
        }
    }

    companion object {
        /** Tells the app to start the next workout, or to go back to the one in progress. */
        const val ACTION_START_WORKOUT = "com.repforge.action.START_WORKOUT"
    }
}

private fun nextWorkout(context: Context, repositories: Repositories): Flow<NextWorkout?> = combine(
    repositories.plan.days,
    repositories.workouts.active,
    repositories.workouts.history,
    repositories.liveSession.session,
) { days, active, history, session ->
    if (active != null) return@combine inProgress(context, active, session?.takeIf { it.workoutId == active.id })
    val today = LocalDate.now()
    val done = history.daysDoneOn(today, ZoneId.systemDefault())
    val day = nextDay(days, today, done) ?: return@combine null
    val label = when (day.daysAway(today, done)) {
        null -> context.getString(R.string.widget_next_up)
        0 -> context.getString(R.string.widget_today)
        else -> day.weekday?.getDisplayName(DayStyle.FULL, Locale.getDefault()).orEmpty()
    }
    NextWorkout(day.name, label, liftCount(context, day.exercises.size), isInProgress = false)
}

/** A widget cannot count down, so a rest shows the time it ends. */
private fun inProgress(context: Context, workout: Workout, session: LiveSession?): NextWorkout {
    val restEnd = session?.rest?.endsAt?.takeIf { it > Instant.now() }
    val label = if (restEnd == null) {
        context.getString(R.string.widget_in_progress)
    } else {
        val time = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).format(restEnd.atZone(ZoneId.systemDefault()))
        context.getString(R.string.widget_rest_until, time)
    }
    val lift = workout.currentLift(session?.liftId)
    return NextWorkout(
        name = workout.name,
        day = label,
        detail = lift?.exercise?.name ?: liftCount(context, workout.lifts.size),
        isInProgress = true,
    )
}

private fun liftCount(context: Context, lifts: Int): String =
    context.resources.getQuantityString(R.plurals.widget_lifts, lifts, lifts)

@Composable
private fun Content(next: NextWorkout?, colors: RepForgeColors) {
    val context = LocalContext.current
    val size = LocalSize.current
    val open = checkNotNull(context.packageManager.getLaunchIntentForPackage(context.packageName))
    Row(
        modifier = GlanceModifier
            .widgetBlock(colors)
            .clickable(actionStartActivity(open)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (next == null) {
            WidgetText(context.getString(R.string.widget_no_plan), colors.onHero)
            return@Row
        }
        Column(modifier = GlanceModifier.defaultWeight()) {
            WidgetText(next.day, colors.onHero)
            WidgetText(
                text = next.name,
                color = colors.accent,
                size = if (size.width < WideEnough || next.name.length > LONG_NAME) 26.sp else 42.sp,
                weight = FontWeight.Bold,
            )
            WidgetText(next.detail, colors.onHero)
        }
        Box(
            modifier = GlanceModifier
                .size(84.dp)
                .background(ImageProvider(R.drawable.widget_start), colorFilter = tint(colors.second))
                .clickable(actionStartActivity(Intent(open).setAction(TodayWidget.ACTION_START_WORKOUT))),
            contentAlignment = Alignment.Center,
        ) {
            WidgetText(
                text = context.getString(if (next.isInProgress) R.string.widget_resume else R.string.widget_start),
                color = colors.onBlock,
                weight = FontWeight.Bold,
            )
        }
    }
}

private val WideEnough = 240.dp
private const val LONG_NAME = 7
