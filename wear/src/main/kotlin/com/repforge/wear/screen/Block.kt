package com.repforge.wear.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.AmbientMode
import androidx.wear.compose.foundation.CurvedTextStyle
import androidx.wear.compose.foundation.LocalAmbientModeManager
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.LocalContentColor
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TimeText
import androidx.wear.compose.material3.timeTextCurvedText
import com.repforge.core.designsystem.theme.numberStyle

internal val isAmbient: Boolean
    @Composable
    @ReadOnlyComposable
    get() = LocalAmbientModeManager.current?.currentAmbientMode is AmbientMode.Ambient

/**
 * A screen in one colour with one thing to press. While the watch is dimmed the colour moves into the text,
 * the ground turns black and the button goes, so that few pixels stay lit.
 */
@Composable
internal fun BlockScreen(
    ground: Color,
    ink: Color,
    action: String,
    onAction: () -> Unit,
    fill: Color = ground,
    fillLevel: () -> Float = { 0f },
    content: @Composable ColumnScope.() -> Unit,
) {
    val isDimmed = isAmbient
    val shownInk = if (isDimmed) ground else ink
    ScreenScaffold(
        timeText = {
            TimeText(backgroundColor = Color.Transparent) { time ->
                timeTextCurvedText(time, CurvedTextStyle(color = shownInk))
            }
        },
    ) {
        CompositionLocalProvider(LocalContentColor provides shownInk) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (isDimmed) Color.Black else ground)
                    .drawBehind {
                        if (!isDimmed) drawRect(fill, topLeft = Offset(0f, size.height * (1 - fillLevel())))
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(top = BelowTheTime),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    content = content,
                )
                if (!isDimmed) {
                    EdgeButton(
                        onClick = onAction,
                        buttonSize = EdgeButtonSize.Small,
                        colors = ButtonDefaults.buttonColors(containerColor = ink, contentColor = ground),
                    ) {
                        Text(action, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

private val BelowTheTime = 26.dp

/** One centred line, kept short enough for the narrow top and bottom of a round screen. */
@Composable
internal fun BlockLine(text: String, modifier: Modifier = Modifier, maxLines: Int = 1) {
    Text(
        text = text,
        modifier = modifier.fillMaxWidth(NARROW),
        style = MaterialTheme.typography.labelMedium,
        textAlign = TextAlign.Center,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

private const val NARROW = 0.68f

/** Heavy numerals that shrink to the space there is, whatever the font size setting. */
@Composable
internal fun FittedNumber(text: String, modifier: Modifier = Modifier) {
    val color = LocalContentColor.current
    BasicText(
        text = text,
        modifier = modifier,
        style = numberStyle(LargestNumber).copy(textAlign = TextAlign.Center),
        color = { color },
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = LargestNumber),
    )
}

private val LargestNumber = 84.sp
