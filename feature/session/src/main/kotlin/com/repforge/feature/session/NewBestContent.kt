package com.repforge.feature.session

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.BigNumber
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.equipment.unitName
import com.repforge.core.model.format

private const val BEST_TURN_MILLIS = 40_000
private const val FULL_TURN = 360f

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun NewBestContent(state: SessionUiState.NewBest, actions: SessionActions) {
    val colors = RepForgeTheme.colors
    val unit = unitName(state.unit)
    val burst = remember { Animatable(0.4f) }
    val spec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    LaunchedEffect(Unit) { burst.animateTo(1f, spec) }
    val turn by rememberInfiniteTransition(label = "best").animateFloat(
        initialValue = 0f,
        targetValue = FULL_TURN,
        animationSpec = infiniteRepeatable(tween(BEST_TURN_MILLIS, easing = LinearEasing), RepeatMode.Restart),
        label = "turn",
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.accent)
            .safeDrawingPadding()
            .padding(horizontal = ScreenPadding, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .requiredSize(480.dp)
                    .graphicsLayer {
                        scaleX = burst.value
                        scaleY = burst.value
                        rotationZ = turn
                    }
                    .background(colors.second, MaterialShapes.Cookie9Sided.toShape()),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(state.exerciseName, color = colors.onBlock, style = MaterialTheme.typography.headlineSmall)
                BigNumber(
                    text = state.estimatedMax.format(state.unit),
                    maxSize = 200.sp,
                    color = colors.onBlock,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.session_new_best, unit),
                    color = colors.onBlock,
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Text(
            text = stringResource(
                R.string.session_new_best_from,
                PastSet(state.weight, state.reps).text(state.unit),
                state.previousMax.format(state.unit),
                unit,
            ),
            modifier = Modifier.padding(bottom = 14.dp),
            color = colors.onBlock,
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
        )
        ActionButton(
            text = stringResource(R.string.session_keep_going),
            onClick = actions::dismissNewBest,
            containerColor = colors.onBlock,
            contentColor = colors.accent,
        )
    }
}
