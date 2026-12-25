package com.repforge.core.designsystem.catalog

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.R
import com.repforge.core.designsystem.component.ConnectedNumberControl
import com.repforge.core.designsystem.component.ExpressiveSplitHero
import com.repforge.core.designsystem.component.GiantStartShape
import com.repforge.core.designsystem.component.HeroMetric
import com.repforge.core.designsystem.component.MetricPill
import com.repforge.core.designsystem.component.MorphingSetButton
import com.repforge.core.designsystem.component.ProgressHero
import com.repforge.core.designsystem.component.RepsControl
import com.repforge.core.designsystem.component.RestTimer
import com.repforge.core.designsystem.component.SetRow
import com.repforge.core.designsystem.component.WorkoutToolbar
import com.repforge.core.designsystem.icon.RepForgeNavIcon
import com.repforge.core.designsystem.icon.RepForgeNavIconView
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.designsystem.token.RepForgeShapes
import com.repforge.core.designsystem.token.RepForgeTypeRoles
import kotlinx.coroutines.delay

private const val COMPLETED_DEMO_MILLIS = 1500L

/**
 * Every design-system component on one scrolling page, with sample values, so the look can be
 * reviewed in light, dark and at large font sizes before features use it.
 */
@Composable
fun DesignSystemCatalog(modifier: Modifier = Modifier, contentPadding: PaddingValues = PaddingValues()) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Text("Design system", style = RepForgeTypeRoles.DisplayHero, color = colors.onBackground)
        Text(
            "Sample values. One expressive focal point per screen; everything else stays quiet.",
            style = RepForgeTypeRoles.BodySupport,
            color = colors.onSurfaceVariant,
        )

        Section("Type: Google Sans Flex") {
            Text("Push day", style = RepForgeTypeRoles.DisplayHero, color = colors.onBackground)
            Text("82.5 kg", style = RepForgeTypeRoles.MetricLarge, color = colors.onBackground)
            Text("Last session: 80 kg × 8", style = RepForgeTypeRoles.BodySupport, color = colors.onSurfaceVariant)
        }
        Section("Shapes: hero, circle, metric, media") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ShapeSwatch { Modifier.clip(RepForgeShapes.Hero).background(colors.primaryContainer) }
                ShapeSwatch { Modifier.clip(RepForgeShapes.PrimaryActionCircle).background(colors.primary) }
                ShapeSwatch { Modifier.clip(RepForgeShapes.Metric).background(colors.surfaceContainerHigh) }
                ShapeSwatch { Modifier.clip(RepForgeShapes.Media).background(colors.secondaryContainer) }
            }
        }
        Section("HeroMetric") {
            HeroMetric(label = "Estimated 1RM", value = "94.3", unit = "kg")
        }
        Section("MetricPill and ExpressiveSplitHero") {
            MetricPill(label = "Volume", value = "12.4 t")
            ExpressiveSplitHero(top = "Push", bottom = "Day")
        }
        Section("GiantStartShape") {
            var starts by remember { mutableIntStateOf(0) }
            GiantStartShape(
                onClick = { starts += 1 },
                label = if (starts == 0) stringResource(R.string.start) else starts.toString(),
            )
        }
        Section("ShortNavigationBar") {
            var selected by remember { mutableStateOf(RepForgeNavIcon.TODAY) }
            ShortNavigationBar {
                RepForgeNavIcon.entries.forEach { icon ->
                    ShortNavigationBarItem(
                        selected = icon == selected,
                        onClick = { selected = icon },
                        icon = {
                            RepForgeNavIconView(
                                icon = icon,
                                selected = icon == selected,
                                color = LocalContentColor.current,
                                modifier = Modifier.size(24.dp),
                            )
                        },
                        label = { Text(icon.name.lowercase().replaceFirstChar(Char::uppercase)) },
                    )
                }
            }
        }
        Section("ConnectedNumberControl and RepsControl") {
            var load by remember { mutableFloatStateOf(82.5f) }
            var reps by remember { mutableIntStateOf(8) }
            ConnectedNumberControl(
                value = load.toString(),
                unit = "kg",
                onDecrement = { load = (load - it).coerceAtLeast(0f) },
                onIncrement = { load += it },
            )
            RepsControl(reps = reps, onRepsChange = { reps = it })
        }
        Section("MorphingSetButton") {
            var done by remember { mutableStateOf(false) }
            LaunchedEffect(done) {
                if (done) {
                    delay(COMPLETED_DEMO_MILLIS)
                    done = false
                }
            }
            MorphingSetButton(onComplete = { done = true }, isCompleted = done)
        }
        Section("RestTimer") {
            var remaining by remember { mutableIntStateOf(90) }
            RestTimer(
                remainingSeconds = remaining,
                totalSeconds = 90,
                onAdjust = { remaining = (remaining + it).coerceAtLeast(0) },
                onSkip = { remaining = 0 },
                onTimeUp = {},
                nextExercise = "Bench press",
                nextLoad = "82.5 kg × 8",
            )
        }
        Section("ProgressHero") {
            ProgressHero(exercise = "Bench press", estimatedOneRepMax = "94.3 kg", delta = "+7.2% in 12 weeks")
        }
        Section("WorkoutToolbar and SetRow") {
            WorkoutToolbar(title = "Push day", current = 3, total = 7)
            SetRow(index = 1, load = "80", reps = "8", rir = "2", isCompleted = true)
            SetRow(index = 2, load = "82.5", reps = "8", rir = "1", isCompleted = false)
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = title.uppercase(),
            style = RepForgeTypeRoles.LabelExpressive,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
    }
}

@Composable
private fun ShapeSwatch(shape: @Composable () -> Modifier) {
    Box(Modifier.size(72.dp).then(shape()))
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Large font", showBackground = true, fontScale = 1.6f)
@Composable
private fun DesignSystemCatalogPreview() {
    RepForgeTheme {
        Box(Modifier.background(MaterialTheme.colorScheme.background)) { DesignSystemCatalog() }
    }
}
