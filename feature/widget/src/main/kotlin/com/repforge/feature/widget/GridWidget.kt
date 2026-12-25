package com.repforge.feature.widget

import android.content.Context
import android.util.TypedValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import com.repforge.core.designsystem.theme.RepForgeColors
import com.repforge.core.equipment.trainingGridBitmap
import com.repforge.core.equipment.weeksThatFit
import com.repforge.core.model.Workout
import com.repforge.core.training.trainingGrid
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

/** What the padding and the line of text take from the grid. */
private val AroundWidth = 36.dp
private val AroundHeight = 66.dp

/** The training days of the last weeks, as many as the widget is wide. */
class GridWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repositories = (context.applicationContext as WidgetHost).repositories
        val states = combine(repositories.workouts.history, repositories.settings.settings, ::Pair)
        val first = states.first()
        provideContent {
            val (history, settings) = states.collectAsState(first).value
            Content(history, widgetColors(settings, context))
        }
    }
}

@Composable
private fun Content(history: List<Workout>, colors: RepForgeColors) {
    val context = LocalContext.current
    val size = LocalSize.current
    val width = context.pixels(size.width - AroundWidth)
    val height = context.pixels(size.height - AroundHeight)
    val weeks = weeksThatFit(width, height)
    val zone = ZoneId.systemDefault()
    val days = trainingGrid(history, zone, LocalDate.now(), weeks)
    val start = days.first().date.atStartOfDay(zone).toInstant()
    val workouts = history.count { it.startedAt >= start }
    val title = context.resources.getQuantityString(R.plurals.widget_workouts, workouts, workouts, weeks)
    val grid = remember(days, colors, height) { trainingGridBitmap(days, height, colors) }
    val open = checkNotNull(context.packageManager.getLaunchIntentForPackage(context.packageName))
    Column(modifier = GlanceModifier.widgetBlock(colors).clickable(actionStartActivity(open))) {
        WidgetText(title, colors.onHero)
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(top = 10.dp),
            contentAlignment = Alignment.BottomStart,
        ) {
            // The line above says in words what the squares show.
            Image(provider = ImageProvider(grid), contentDescription = null)
        }
    }
}

private fun Context.pixels(length: Dp): Int = TypedValue
    .applyDimension(TypedValue.COMPLEX_UNIT_DIP, length.value, resources.displayMetrics)
    .toInt()
    .coerceAtLeast(1)
