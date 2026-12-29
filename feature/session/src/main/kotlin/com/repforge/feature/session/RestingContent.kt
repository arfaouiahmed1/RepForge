package com.repforge.feature.session

import android.text.format.DateUtils
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.BigNumber
import com.repforge.core.designsystem.component.ChoiceRow
import com.repforge.core.designsystem.component.RoundIconButton
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.StretchyScreen
import com.repforge.core.designsystem.component.TextAction
import com.repforge.core.designsystem.icon.RepForgeIcons
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.equipment.RepsLeftOptions
import com.repforge.core.equipment.repsLeftText
import com.repforge.core.equipment.unitName
import com.repforge.core.model.format
import com.repforge.core.sound.DeviceRestAlert
import com.repforge.core.sound.REST_STEP_SECONDS
import java.time.Duration
import java.time.Instant
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay

private const val TICK_MILLIS = 200L
private const val WAVE_MILLIS = 4000

/** The blue drains down the screen as the rest runs out. */
@Composable
internal fun RestingContent(state: SessionUiState.Resting, actions: SessionActions) {
    var showsSets by rememberSaveable { mutableStateOf(false) }
    val colors = RepForgeTheme.colors
    val remaining = remainingMillis(state.endsAt, onOver = { actions.endRest(byClock = true) })
    val isReady = state.readyAt != null && remaining <= Duration.between(state.readyAt, state.endsAt).toMillis()
    val level by animateFloatAsState(
        targetValue = (remaining.toFloat() / state.total.toMillis().coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = tween(TICK_MILLIS.toInt(), easing = LinearEasing),
        label = "level",
    )
    val phase by rememberInfiniteTransition(label = "wave").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(WAVE_MILLIS, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )
    // Rounded up, so the clock shows 0:01 until the last second is really over.
    val seconds = (remaining + DateUtils.SECOND_IN_MILLIS - 1) / DateUtils.SECOND_IN_MILLIS
    val readyAnnouncement = stringResource(R.string.session_rest_ready)
    StretchyScreen(
        middleAtLeast = 140.dp,
        middle = {
            RestClock(
                time = DateUtils.formatElapsedTime(seconds).trimClock(),
                secondsLeft = seconds,
                progress = { 1f - level },
                ticks = state.vibrates,
                shapeColor = colors.restSurface,
                textColor = colors.onRest,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 8.dp),
            )
        },
        modifier = Modifier
            .fillMaxSize()
            .background(colors.rest)
            .drawBehind { drawWater(level, phase, colors.restFill) }
            .safeDrawingPadding()
            .padding(horizontal = ScreenPadding, vertical = 12.dp),
        top = {
            Header(
                start = stringResource(if (isReady) R.string.session_rest_ready else R.string.session_rest),
                end = stringResource(
                    R.string.session_rest_of,
                    DateUtils.formatElapsedTime(state.total.seconds).trimClock(),
                ),
                color = colors.onRest,
            )
            if (isReady) {
                Box(
                    Modifier.semantics {
                        liveRegion = LiveRegionMode.Polite
                        contentDescription = readyAnnouncement
                    },
                )
            }
            if (state.showsNotification) ExactAlarmHint()
        },
        bottom = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = nextText(state),
                    modifier = Modifier.weight(1f),
                    color = colors.onRest,
                    style = MaterialTheme.typography.headlineSmall,
                )
                if (state.doneLift != null) {
                    RoundIconButton(
                        icon = RepForgeIcons.Check,
                        contentDescription = stringResource(R.string.session_logged_sets),
                        onClick = { showsSets = true },
                        containerColor = colors.restControl,
                        contentColor = colors.onRest,
                    )
                }
            }
            state.dropTo?.let { weight ->
                TextAction(
                    text = stringResource(
                        R.string.session_drop_set,
                        weight.format(state.unit),
                        unitName(state.unit),
                    ),
                    onClick = actions::dropSet,
                    modifier = Modifier.offset(x = (-4).dp),
                    color = colors.onRest,
                )
            }
            RepsLeft(state.repsLeft, actions)
            RestControls(isReady, actions)
        },
    )
    if (showsSets && state.doneLift != null) {
        LoggedSetsSheet(state.doneLift, state.unit, actions, onDismiss = { showsSets = false })
    }
}

/** Android refuses exact alarms to new apps, and then the end of a rest can come minutes late with the screen off. */
@Composable
private fun ExactAlarmHint() {
    val colors = RepForgeTheme.colors
    val context = LocalContext.current
    // Changes in the system settings, so it is read again on the way back.
    var isExact by remember { mutableStateOf(true) }
    LifecycleResumeEffect(Unit) {
        isExact = DeviceRestAlert.canBeExact(context)
        onPauseOrDispose {}
    }
    if (isExact) return
    Surface(
        onClick = { DeviceRestAlert.askForExact(context) },
        modifier = Modifier.padding(top = 8.dp),
        shape = MaterialTheme.shapes.large,
        color = colors.restControl,
        contentColor = colors.onRest,
    ) {
        Text(
            text = stringResource(R.string.session_exact),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .wrapContentHeight()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** On the blue of a rest, also after the last set, which no rest follows. */
@Composable
private fun RepsLeft(repsLeft: Int?, actions: SessionActions) {
    val colors = RepForgeTheme.colors
    Text(
        text = stringResource(R.string.session_reps_you_had_left),
        modifier = Modifier.padding(top = 14.dp, bottom = 8.dp),
        color = colors.onRest,
        style = MaterialTheme.typography.titleSmall,
    )
    ChoiceRow(
        options = RepsLeftOptions,
        selected = repsLeft,
        onSelect = actions::setRepsLeft,
        label = { repsLeftText(it) },
        containerColor = colors.restControl,
        contentColor = colors.onRest,
        selectedContainerColor = colors.onRest,
        selectedContentColor = colors.restSurface,
    )
}

@Composable
internal fun LastSetContent(state: SessionUiState.LastSet, actions: SessionActions) {
    val colors = RepForgeTheme.colors
    StretchyScreen(
        middleAtLeast = 140.dp,
        middle = {
            Box(contentAlignment = Alignment.Center) {
                BigNumber(
                    text = state.set.text(state.unit),
                    maxSize = 96.sp,
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.onRest,
                    textAlign = TextAlign.Center,
                )
            }
        },
        modifier = Modifier
            .fillMaxSize()
            .background(colors.rest)
            .safeDrawingPadding()
            .padding(horizontal = ScreenPadding, vertical = 12.dp),
        top = {
            Header(
                start = stringResource(R.string.session_last_set_done),
                end = state.exerciseName,
                color = colors.onRest,
            )
        },
        bottom = {
            RepsLeft(state.repsLeft, actions)
            ActionButton(
                text = stringResource(R.string.session_see_summary),
                onClick = actions::reviewWorkout,
                modifier = Modifier.padding(top = 18.dp),
                containerColor = colors.restSurface,
                contentColor = colors.onRest,
            )
        },
    )
}

@Composable
private fun RestControls(isReady: Boolean, actions: SessionActions) {
    val colors = RepForgeTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ActionButton(
            text = stringResource(R.string.session_rest_less, REST_STEP_SECONDS),
            onClick = { actions.adjustRest(-REST_STEP_SECONDS) },
            modifier = Modifier.weight(1f),
            containerColor = colors.onRest,
            contentColor = colors.rest,
        )
        ActionButton(
            text = stringResource(if (isReady) R.string.session_start_now else R.string.session_skip_rest),
            onClick = { actions.endRest(byClock = false) },
            modifier = Modifier.weight(1.4f),
            containerColor = colors.restSurface,
            contentColor = colors.onRest,
        )
        ActionButton(
            text = stringResource(R.string.session_rest_more, REST_STEP_SECONDS),
            onClick = { actions.adjustRest(REST_STEP_SECONDS) },
            modifier = Modifier.weight(1f),
            containerColor = colors.onRest,
            contentColor = colors.rest,
        )
    }
}

@Composable
private fun remainingMillis(endsAt: Instant, onOver: () -> Unit): Long {
    val currentOnOver by rememberUpdatedState(onOver)
    var remaining by remember(endsAt) { mutableLongStateOf(millisUntil(endsAt)) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(endsAt, owner) {
        // Off screen the notification counts, and tells when it is over.
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            remaining = millisUntil(endsAt)
            while (remaining > 0) {
                delay(TICK_MILLIS)
                remaining = millisUntil(endsAt)
            }
            currentOnOver()
        }
    }
    return remaining
}

private fun millisUntil(end: Instant): Long = Duration.between(Instant.now(), end).toMillis().coerceAtLeast(0)

/** formatElapsedTime pads minutes, "01:48"; the big clock reads better as "1:48". */
private fun String.trimClock(): String = if (length == 5 && first() == '0') drop(1) else this

private fun DrawScope.drawWater(level: Float, phase: Float, color: Color) {
    if (level <= 0f) return
    val crest = 9.dp.toPx()
    val length = 120.dp.toPx()
    val top = size.height * (1 - level)
    val step = 6.dp.toPx()
    val water = Path().apply {
        moveTo(0f, size.height)
        var x = 0f
        while (x <= size.width + step) {
            lineTo(x, top + crest * sin((x / length + phase) * 2 * PI).toFloat())
            x += step
        }
        lineTo(size.width, size.height)
        close()
    }
    drawPath(water, color)
}

@Composable
private fun nextText(state: SessionUiState.Resting): String {
    val next = state.next
    val reps = pluralStringResource(R.plurals.session_reps, next.reps, next.reps)
    val load = stringResource(
        R.string.session_load_for_reps,
        next.weight.format(state.unit),
        unitName(state.unit),
        reps,
    )
    return if (next.exerciseName == null) {
        stringResource(R.string.session_next_set, load)
    } else {
        stringResource(R.string.session_next_lift, next.exerciseName, load)
    }
}
