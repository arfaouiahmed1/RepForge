package com.repforge.core.designsystem.component

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.R
import com.repforge.core.designsystem.token.RepForgeMotion
import com.repforge.core.designsystem.token.RepForgeShapes
import com.repforge.core.designsystem.token.RepForgeTypeRoles
import java.util.Locale

private const val REST_ADJUST_SECONDS = 15

/**
 * The rest countdown. The time display pulses gently while it runs; when [remainingSeconds]
 * reaches zero it gives a haptic and calls [onTimeUp].
 */
@Composable
fun RestTimer(
    remainingSeconds: Int,
    onAdjust: (seconds: Int) -> Unit,
    onSkip: () -> Unit,
    onTimeUp: () -> Unit,
    modifier: Modifier = Modifier,
    nextExercise: String? = null,
    nextLoad: String? = null,
) {
    val haptics = LocalHapticFeedback.current
    val pulse by rememberInfiniteTransition(label = "restPulse").animateFloat(
        initialValue = 1f,
        targetValue = 1.03f,
        // Repeating ambient motion needs a duration-based spec; springs cannot reverse-repeat.
        animationSpec = infiniteRepeatable(
            tween(900, easing = RepForgeMotion.ExpressiveEasing),
            RepeatMode.Reverse,
        ),
        label = "pulse",
    )

    val currentOnTimeUp by rememberUpdatedState(onTimeUp)
    LaunchedEffect(remainingSeconds) {
        if (remainingSeconds <= 0) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            currentOnTimeUp()
        }
    }

    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RepForgeShapes.Timer)
            .background(colors.surfaceContainerHigh)
            .padding(horizontal = 22.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Text(
            text = stringResource(R.string.rest),
            style = RepForgeTypeRoles.LabelExpressive,
            color = colors.onSurfaceVariant,
        )
        Box(
            modifier = Modifier
                .graphicsLayer {
                    // The pulse only runs while time is left; a finished timer holds still.
                    val scale = if (remainingSeconds > 0) pulse else 1f
                    scaleX = scale
                    scaleY = scale
                }
                .clip(RepForgeShapes.TimerPulse)
                .background(colors.primaryContainer)
                .padding(horizontal = 36.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center,
        ) {
            val clamped = remainingSeconds.coerceAtLeast(0)
            Text(
                text = String.format(Locale.ROOT, "%02d:%02d", clamped / 60, clamped % 60),
                style = RepForgeTypeRoles.MetricLarge,
                color = colors.onPrimaryContainer,
            )
        }
        Text(
            text = stringResource(R.string.rest_remaining),
            style = RepForgeTypeRoles.LabelSmall,
            color = colors.onSurfaceVariant,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RestChip(
                label = stringResource(R.string.rest_adjust_seconds, -REST_ADJUST_SECONDS),
                onClick = { onAdjust(-REST_ADJUST_SECONDS) },
            )
            RestChip(label = stringResource(R.string.rest_skip), onClick = onSkip, emphasized = true)
            RestChip(
                label = stringResource(R.string.rest_adjust_seconds, REST_ADJUST_SECONDS),
                onClick = { onAdjust(REST_ADJUST_SECONDS) },
            )
        }

        if (nextExercise != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.next),
                style = RepForgeTypeRoles.LabelExpressive,
                color = colors.onSurfaceVariant,
            )
            Text(text = nextExercise, style = RepForgeTypeRoles.HeadlineLoud, color = colors.onSurface)
            if (nextLoad != null) {
                Text(text = nextLoad, style = RepForgeTypeRoles.BodySupport, color = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun RestChip(label: String, onClick: () -> Unit, emphasized: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RepForgeShapes.Pill)
            .background(if (emphasized) colors.primary else colors.surface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = RepForgeTypeRoles.LabelExpressive,
            color = if (emphasized) colors.onPrimary else colors.onSurface,
        )
    }
}
