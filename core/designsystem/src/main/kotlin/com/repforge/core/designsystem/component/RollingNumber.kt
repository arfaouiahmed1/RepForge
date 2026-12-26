package com.repforge.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit

/** How far of its own height a number travels on the way in or out. */
private const val TRAVEL = 3

/** A [BigNumber] that rolls like a counter: upwards when [value] grows, downwards when it shrinks. */
@Composable
fun RollingNumber(
    text: String,
    value: Long,
    maxSize: TextUnit,
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
) {
    val motion = MaterialTheme.motionScheme
    val move = motion.fastSpatialSpec<IntOffset>()
    val fade = motion.fastEffectsSpec<Float>()
    AnimatedContent(
        targetState = value to text,
        modifier = modifier,
        transitionSpec = {
            val direction = if (targetState.first >= initialState.first) 1 else -1
            val enter = slideInVertically(move) { direction * it / TRAVEL } + fadeIn(fade)
            val exit = slideOutVertically(move) { -direction * it / TRAVEL } + fadeOut(fade)
            (enter togetherWith exit).using(SizeTransform(clip = false))
        },
        contentKey = { it.second },
        label = "number",
    ) { (_, shown) ->
        BigNumber(text = shown, maxSize = maxSize, color = color)
    }
}
