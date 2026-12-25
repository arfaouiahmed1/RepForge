package com.repforge.wear.screen

import android.text.format.DateFormat
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TextButton
import androidx.wear.compose.material3.TextButtonDefaults
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.model.WeightUnit
import com.repforge.wear.NextSet
import com.repforge.wear.R
import com.repforge.wear.Rest
import java.time.Duration
import java.time.Instant
import java.util.Date
import kotlinx.coroutines.delay

private const val LESS_SECONDS = 15
private const val MORE_SECONDS = 30
private const val TICK_MILLIS = 1_000

/** The blue drains as the rest runs out. A dimmed watch updates once a minute, so there it names the end. */
@Composable
internal fun RestScreen(
    rest: Rest,
    next: NextSet,
    isSameLift: Boolean,
    unit: WeightUnit,
    now: () -> Instant,
    onMove: (seconds: Int) -> Unit,
    onSkip: () -> Unit,
) {
    val colors = RepForgeTheme.colors
    val isDimmed = isAmbient
    val left = millisLeft(rest.endsAt, now, isTicking = !isDimmed)
    val total = Duration.between(rest.startedAt, rest.endsAt).toMillis().coerceAtLeast(1)
    val level by animateFloatAsState(
        targetValue = (left.toFloat() / total).coerceIn(0f, 1f),
        animationSpec = tween(TICK_MILLIS, easing = LinearEasing),
        label = "rest",
    )
    BlockScreen(
        ground = colors.rest,
        ink = colors.onRest,
        action = stringResource(R.string.skip),
        onAction = onSkip,
        fill = colors.restFill,
        fillLevel = { level },
    ) {
        BlockLine(stringResource(if (isDimmed) R.string.rest_until else R.string.rest))
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(WIDE),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isDimmed) {
                val time = DateFormat.getTimeFormat(LocalContext.current).format(Date.from(rest.endsAt))
                FittedNumber(time, modifier = Modifier.weight(1f))
            } else {
                MoveButton(
                    text = stringResource(R.string.less_rest, LESS_SECONDS),
                    label = pluralStringResource(R.plurals.less_rest_label, LESS_SECONDS, LESS_SECONDS),
                    onClick = { onMove(-LESS_SECONDS) },
                )
                FittedNumber(clockText(left), modifier = Modifier.weight(1f))
                MoveButton(
                    text = stringResource(R.string.more_rest, MORE_SECONDS),
                    label = pluralStringResource(R.plurals.more_rest_label, MORE_SECONDS, MORE_SECONDS),
                    onClick = { onMove(MORE_SECONDS) },
                )
            }
        }
        // The lift's name matters only when it changes; the load is what has to be put on the bar.
        val load = setText(next.weight, next.reps, next.lift.exercise.kind, unit)
        BlockLine(stringResource(R.string.next_set, if (isSameLift) load else next.lift.exercise.name))
    }
}

private const val WIDE = 0.96f

@Composable
private fun MoveButton(text: String, label: String, onClick: () -> Unit) {
    val colors = RepForgeTheme.colors
    TextButton(
        onClick = onClick,
        modifier = Modifier
            .size(44.dp)
            .semantics { contentDescription = label },
        colors = TextButtonDefaults.filledTonalTextButtonColors(
            containerColor = colors.restControl,
            contentColor = colors.onRest,
        ),
    ) {
        Text(text, style = TextButtonDefaults.smallButtonTextStyle)
    }
}

@Composable
private fun millisLeft(endsAt: Instant, now: () -> Instant, isTicking: Boolean): Long {
    var left by remember(endsAt) { mutableLongStateOf(Duration.between(now(), endsAt).toMillis()) }
    LaunchedEffect(endsAt, isTicking) {
        while (isTicking) {
            left = Duration.between(now(), endsAt).toMillis()
            if (left <= 0) break
            // To the next full second, so the clock never skips one.
            delay((left - 1) % TICK_MILLIS + 1)
        }
    }
    return left.coerceAtLeast(0)
}

/** "2:05". A started second still counts, so the clock shows 0:00 only at the end. */
internal fun clockText(millis: Long): String {
    val seconds = (millis + TICK_MILLIS - 1) / TICK_MILLIS
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
