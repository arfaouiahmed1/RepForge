package com.repforge.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.R
import com.repforge.core.designsystem.token.RepForgeShapes
import java.util.Locale

private const val REST_ADJUST_SECONDS = 15

/**
 * The rest countdown inside a wavy ring that empties as [remainingSeconds] approaches zero. At zero
 * it gives a haptic and calls [onTimeUp].
 */
@Composable
fun RestTimer(
    remainingSeconds: Int,
    totalSeconds: Int,
    onAdjust: (seconds: Int) -> Unit,
    onSkip: () -> Unit,
    onTimeUp: () -> Unit,
    modifier: Modifier = Modifier,
    nextExercise: String? = null,
    nextLoad: String? = null,
) {
    val haptics = LocalHapticFeedback.current
    val currentOnTimeUp by rememberUpdatedState(onTimeUp)
    LaunchedEffect(remainingSeconds) {
        if (remainingSeconds <= 0) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            currentOnTimeUp()
        }
    }

    val clamped = remainingSeconds.coerceAtLeast(0)
    val fraction by animateFloatAsState(
        targetValue = if (totalSeconds > 0) (clamped.toFloat() / totalSeconds).coerceAtMost(1f) else 0f,
        animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
        label = "restFraction",
    )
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
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = colors.onSurfaceVariant,
        )
        Box(contentAlignment = Alignment.Center) {
            // The default flattens the wave near full and empty; a rest starts full.
            CircularWavyProgressIndicator(
                progress = { fraction },
                modifier = Modifier.size(240.dp),
                amplitude = { 1f },
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = String.format(Locale.ROOT, "%02d:%02d", clamped / 60, clamped % 60),
                    style = MaterialTheme.typography.displaySmallEmphasized,
                    color = colors.onSurface,
                )
                Text(
                    text = stringResource(R.string.rest_remaining),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledTonalButton(onClick = { onAdjust(-REST_ADJUST_SECONDS) }, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.rest_adjust_seconds, -REST_ADJUST_SECONDS))
            }
            Button(onClick = onSkip, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.rest_skip))
            }
            FilledTonalButton(onClick = { onAdjust(REST_ADJUST_SECONDS) }, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.rest_adjust_seconds, REST_ADJUST_SECONDS))
            }
        }

        if (nextExercise != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.next),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurfaceVariant,
            )
            Text(text = nextExercise, style = MaterialTheme.typography.headlineLarge, color = colors.onSurface)
            if (nextLoad != null) {
                Text(text = nextLoad, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
        }
    }
}
