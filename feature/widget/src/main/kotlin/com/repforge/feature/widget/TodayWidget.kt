package com.repforge.feature.widget

import android.content.Context
import android.content.Intent
import androidx.annotation.ColorRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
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
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.repforge.core.brand.R as BrandR
import com.repforge.core.data.Repositories
import com.repforge.core.training.daysAway
import com.repforge.core.training.daysDoneOn
import com.repforge.core.training.nextDay
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle as DayStyle
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

/** Implemented by the Application, so that the widget can read the plan. */
interface WidgetHost {
    val repositories: Repositories
}

private data class NextWorkout(val name: String, val day: String, val lifts: Int, val isInProgress: Boolean)

/** What you train next, and a button that opens the app and starts it. */
class TodayWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val workouts = nextWorkout(context, (context.applicationContext as WidgetHost).repositories)
        val first = workouts.first()
        provideContent {
            val next by workouts.collectAsState(first)
            Content(next)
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
) { days, active, history ->
    if (active != null) {
        val label = context.getString(R.string.widget_in_progress)
        return@combine NextWorkout(active.name, label, active.lifts.size, isInProgress = true)
    }
    val today = LocalDate.now()
    val done = history.daysDoneOn(today, ZoneId.systemDefault())
    val day = nextDay(days, today, done) ?: return@combine null
    val label = when (day.daysAway(today, done)) {
        null -> context.getString(R.string.widget_next_up)
        0 -> context.getString(R.string.widget_today)
        else -> day.weekday?.getDisplayName(DayStyle.FULL, Locale.getDefault()).orEmpty()
    }
    NextWorkout(day.name, label, day.exercises.size, isInProgress = false)
}

@Composable
private fun Content(next: NextWorkout?) {
    val context = LocalContext.current
    val size = LocalSize.current
    val open = checkNotNull(context.packageManager.getLaunchIntentForPackage(context.packageName))
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_background))
            .clickable(actionStartActivity(open))
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (next == null) {
            Label(context.getString(R.string.widget_no_plan))
            return@Row
        }
        Column(modifier = GlanceModifier.defaultWeight()) {
            Label(next.day)
            Text(
                text = next.name,
                style = TextStyle(
                    color = brandColor(BrandR.color.repforge_lime),
                    fontSize = if (size.width < WideEnough || next.name.length > LONG_NAME) 26.sp else 42.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
            Label(context.resources.getQuantityString(R.plurals.widget_lifts, next.lifts, next.lifts))
        }
        Box(
            modifier = GlanceModifier
                .size(84.dp)
                .background(ImageProvider(R.drawable.widget_start))
                .clickable(actionStartActivity(Intent(open).setAction(TodayWidget.ACTION_START_WORKOUT))),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = context.getString(if (next.isInProgress) R.string.widget_resume else R.string.widget_start),
                style = TextStyle(
                    color = brandColor(BrandR.color.repforge_night),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }
    }
}

private val WideEnough = 240.dp
private const val LONG_NAME = 7

@Composable
private fun brandColor(@ColorRes id: Int) = ColorProvider(Color(LocalContext.current.getColor(id)))

@Composable
private fun Label(text: String) {
    Text(
        text = text,
        style = TextStyle(
            color = brandColor(BrandR.color.repforge_mint),
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
        ),
        maxLines = 1,
    )
}
