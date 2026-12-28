package com.repforge.feature.session

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.component.RepBall
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.training.setsDone
import java.time.Instant
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val FILL_AFTER_MILLIS = 140L
private const val HOLD_MILLIS = 420L
private const val SQUASH = 0.4f
private const val SLAM_BURST = 2.8f
private const val GO_BURST = 5f
private const val GO_START_SCALE = 0.6f
private const val SMALL = 0.2f

/** Something that just happened, shown for a moment over the screen that follows it. */
internal sealed interface Moment {
    /** A set was logged: [done] of [sets] are behind the lifter now. */
    data class SetDone(val reps: Int, val sets: Int, val done: Int) : Moment

    /** A rest ran out, or was run down to nothing. */
    data object RestOver : Moment
}

/** The moment that lies between two states of the session, or null when there is none. */
internal fun momentBetween(old: SessionUiState, new: SessionUiState, now: Instant): Moment? = when {
    old is SessionUiState.Lifting && new is SessionUiState.Resting -> new.doneLift?.let { lift ->
        lift.sets.lastOrNull()?.let { set ->
            Moment.SetDone(set.reps, maxOf(lift.plannedSets, lift.setsDone), lift.setsDone)
        }
    }

    old is SessionUiState.Lifting && new is SessionUiState.LastSet -> {
        val sets = maxOf(old.setsPlanned, old.setNumber)
        Moment.SetDone(new.set.reps, sets, sets)
    }

    old is SessionUiState.Resting && new is SessionUiState.Load && !now.isBefore(old.endsAt) -> Moment.RestOver

    else -> null
}

/** Plays [moment] once and then calls [onOver]. A tap ends it early, and never reaches what is under it. */
@Composable
internal fun MomentOverlay(moment: Moment, onOver: () -> Unit, modifier: Modifier = Modifier) {
    val currentOnOver by rememberUpdatedState(onOver)
    val dismissable = modifier
        .fillMaxSize()
        .pointerInput(Unit) { detectTapGestures { currentOnOver() } }
        .clearAndSetSemantics {}
    when (moment) {
        is Moment.SetDone -> SetSlam(moment, currentOnOver, dismissable)
        Moment.RestOver -> RestPop(currentOnOver, dismissable)
    }
}

/** The set's ball lands flat, springs back and throws off a burst, and its arc of the ring fills. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SetSlam(moment: Moment.SetDone, onOver: () -> Unit, modifier: Modifier) {
    val colors = RepForgeTheme.colors
    val bounce = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val spread = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val squash = remember { Animatable(1f) }
    val burst = remember { Animatable(0f) }
    val alpha = remember { Animatable(1f) }
    var isFilled by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        // With animations turned off there is nothing to show but the screen underneath.
        if (coroutineContext[MotionDurationScale]?.scaleFactor != 0f) {
            coroutineScope {
                launch { squash.animateTo(0f, bounce) }
                launch { burst.animateTo(1f, spread) }
                delay(FILL_AFTER_MILLIS)
                isFilled = true
            }
            delay(HOLD_MILLIS)
            alpha.animateTo(0f, fade)
        }
        onOver()
    }
    Box(
        modifier = modifier
            .graphicsLayer { this.alpha = alpha.value }
            .background(colors.rest),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(200.dp)
                .graphicsLayer {
                    val scale = SMALL + burst.value * SLAM_BURST
                    scaleX = scale
                    scaleY = scale
                    this.alpha = (1f - burst.value).coerceIn(0f, 1f)
                }
                .background(colors.restFill, MaterialShapes.SoftBurst.toShape()),
        )
        RepBall(
            reps = moment.reps,
            sets = moment.sets,
            setsDone = if (isFilled) moment.done else moment.done - 1,
            description = "",
            numberSize = 96.sp,
            modifier = Modifier
                .size(240.dp)
                .graphicsLayer {
                    scaleX = 1f + SQUASH * squash.value
                    scaleY = 1f - SQUASH * squash.value
                },
            color = colors.onLift,
            contentColor = colors.liftAccent,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RestPop(onOver: () -> Unit, modifier: Modifier) {
    val colors = RepForgeTheme.colors
    val spread = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val pop = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val fade = MaterialTheme.motionScheme.slowEffectsSpec<Float>()
    val burst = remember { Animatable(0f) }
    val goScale = remember { Animatable(1f) }
    val alpha = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        if (coroutineContext[MotionDurationScale]?.scaleFactor != 0f) {
            goScale.snapTo(GO_START_SCALE)
            coroutineScope {
                launch { burst.animateTo(1f, spread) }
                launch { goScale.animateTo(1f, pop) }
            }
            delay(HOLD_MILLIS)
            alpha.animateTo(0f, fade)
        }
        onOver()
    }
    Box(
        modifier = modifier.graphicsLayer { this.alpha = alpha.value },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(200.dp)
                .graphicsLayer {
                    val scale = SMALL + burst.value * GO_BURST
                    scaleX = scale
                    scaleY = scale
                }
                .background(colors.rest, MaterialShapes.SoftBurst.toShape()),
        )
        Text(
            text = stringResource(R.string.session_go),
            modifier = Modifier.graphicsLayer {
                scaleX = goScale.value
                scaleY = goScale.value
            },
            color = colors.onRest,
            style = MaterialTheme.typography.displayLarge,
        )
    }
}
