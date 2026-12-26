package com.repforge.core.designsystem.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.theme.ActionStyle
import kotlinx.coroutines.delay

/** The one large button a screen is about. Its corners tighten under the finger. */
@Composable
fun ActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 88.dp,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        shapes = ButtonShapes(shape = RoundedCornerShape(height / 2), pressedShape = RoundedCornerShape(26.dp)),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = height),
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(containerColor = containerColor, contentColor = contentColor),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(
            text = text,
            autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = ActionStyle.fontSize, stepSize = 1.sp),
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
            style = ActionStyle,
        )
    }
}

private const val HOLD_MILLIS = 400L
private const val REPEAT_MILLIS = 90L

/** A round 48 dp button holding one icon. With [repeats] it goes on for as long as it is held. */
@Composable
fun RoundIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    repeats: Boolean = false,
) {
    val source = remember { MutableInteractionSource() }
    val isHeld by source.collectIsPressedAsState()
    val currentOnClick by rememberUpdatedState(onClick)
    var hasRepeated by remember { mutableStateOf(false) }
    LaunchedEffect(isHeld, repeats) {
        hasRepeated = false
        if (!isHeld || !repeats) return@LaunchedEffect
        delay(HOLD_MILLIS)
        hasRepeated = true
        while (true) {
            currentOnClick()
            delay(REPEAT_MILLIS)
        }
    }
    FilledTonalIconButton(
        // Letting go after holding is not one more tap.
        onClick = { if (!hasRepeated) onClick() },
        shapes = IconButtonDefaults.shapes(),
        modifier = modifier.size(48.dp),
        enabled = enabled,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
        interactionSource = source,
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription)
    }
}

private val ChoicePadding = 6.dp

/** Joined buttons where one is selected. They go on as many rows as their names need. */
@Composable
fun <T> ChoiceRow(
    options: List<T>,
    selected: T?,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    selectedContainerColor: Color = MaterialTheme.colorScheme.primary,
    selectedContentColor: Color = MaterialTheme.colorScheme.onPrimary,
) {
    val names = options.map { label(it) }
    val style = MaterialTheme.typography.labelMedium
    val measurer = rememberTextMeasurer()
    val colors = ToggleButtonDefaults.colors(
        containerColor = containerColor,
        contentColor = contentColor,
        checkedContainerColor = selectedContainerColor,
        checkedContentColor = selectedContentColor,
    )
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val widest = names.maxOf { measurer.measure(it, style, maxLines = 1).size.width }
        val slot = with(LocalDensity.current) { widest.toDp() } + ChoicePadding * 2
        val gap = ButtonGroupDefaults.ConnectedSpaceBetween
        val perRow = ((maxWidth + gap) / (slot + gap)).toInt().coerceIn(1, options.size)
        val rows = (options.size + perRow - 1) / perRow
        Column(modifier = Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(gap)) {
            options.indices.chunked((options.size + rows - 1) / rows).forEach { row ->
                ConnectedRow {
                    row.forEach { index ->
                        ToggleButton(
                            checked = options[index] == selected,
                            onCheckedChange = { onSelect(options[index]) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .semantics { role = Role.RadioButton },
                            shapes = when (index) {
                                row.first() -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                row.last() -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            },
                            colors = colors,
                            contentPadding = PaddingValues(horizontal = 2.dp),
                        ) {
                            Text(text = names[index], style = style, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** A quiet action whose text lines up with the text above it. */
@Composable
fun TextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    TextButton(onClick = onClick, modifier = modifier, contentPadding = PaddingValues(horizontal = 4.dp)) {
        Text(text = text, color = color)
    }
}

data class StepAction(val label: String, val onClick: () -> Unit, val enabled: Boolean = true)

/** Joined buttons that each do something, such as −5, −2.5, +2.5 and +5. */
@Composable
fun ActionRow(
    actions: List<StepAction>,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    ConnectedRow(modifier) {
        actions.forEachIndexed { index, action ->
            Button(
                onClick = action.onClick,
                shapes = ButtonShapes(
                    shape = connectedShape(index, actions.lastIndex, height / 2),
                    pressedShape = RoundedCornerShape(height / 2),
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = height),
                enabled = action.enabled,
                colors = ButtonDefaults.buttonColors(containerColor = containerColor, contentColor = contentColor),
                contentPadding = PaddingValues(horizontal = 6.dp),
            ) {
                Text(text = action.label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ConnectedRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        content = content,
    )
}

private fun connectedShape(index: Int, last: Int, outer: Dp): Shape {
    val start = if (index == 0) outer else InnerCorner
    val end = if (index == last) outer else InnerCorner
    return RoundedCornerShape(topStart = start, topEnd = end, bottomEnd = end, bottomStart = start)
}

private val InnerCorner = 8.dp
