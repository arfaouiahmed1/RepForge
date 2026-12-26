package com.repforge.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.R
import com.repforge.core.designsystem.icon.RepForgeIcons

/** Minus, the value, plus. */
@Composable
fun Stepper(
    value: String,
    lessLabel: String,
    moreLabel: String,
    onLess: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    canLess: Boolean = true,
    canMore: Boolean = true,
    valueWidth: Dp = 48.dp,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        RoundIconButton(
            icon = RepForgeIcons.Minus,
            contentDescription = lessLabel,
            onClick = onLess,
            enabled = canLess,
            repeats = true,
        )
        Text(
            text = value,
            modifier = Modifier.widthIn(min = valueWidth),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        RoundIconButton(
            icon = RepForgeIcons.Plus,
            contentDescription = moreLabel,
            onClick = onMore,
            enabled = canMore,
            repeats = true,
        )
    }
}

/** A [SegmentedRow] that is one large switch. */
@Composable
fun SwitchRow(
    index: Int,
    count: Int,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
) {
    SegmentedRow(
        index = index,
        count = count,
        title = title,
        modifier = modifier.semantics {
            role = Role.Switch
            toggleableState = ToggleableState(checked)
        },
        supporting = supporting,
        onClick = { onCheckedChange(!checked) },
        trailing = { Switch(checked = checked, onCheckedChange = null) },
    )
}

@Composable
fun SearchField(query: String, onQueryChange: (String) -> Unit, label: String, modifier: Modifier = Modifier) {
    val focus = LocalFocusManager.current
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(label) },
        leadingIcon = { Icon(RepForgeIcons.Search, contentDescription = null) },
        singleLine = true,
        shape = CircleShape,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        colors = flatFieldColors(),
    )
}

/** Words on a flat block. The keyboard's last key leaves the field, or adds a line where there are [minLines]. */
@Composable
fun ForgeTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    minLines: Int = 1,
    imeAction: ImeAction = ImeAction.Done,
) {
    val focus = LocalFocusManager.current
    val isSingle = minLines == 1
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = isSingle,
        minLines = minLines,
        shape = segmentShape(index = 0, count = 1),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = if (isSingle) imeAction else ImeAction.Default,
        ),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        colors = flatFieldColors(),
    )
}

@Composable
private fun flatFieldColors(): TextFieldColors {
    val container = MaterialTheme.colorScheme.surfaceBright
    return TextFieldDefaults.colors(
        focusedContainerColor = container,
        unfocusedContainerColor = container,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
    )
}

/**
 * A row with its name on the left and a large number to type on the right. Several of them form one block when
 * they stand in a [SegmentedColumn] with their [index] and [count]. A [problem] replaces the [supporting] text.
 */
@Composable
fun ForgeNumberField(
    text: String,
    onTextChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    index: Int = 0,
    count: Int = 1,
    supporting: String? = null,
    problem: String? = null,
    hasDecimals: Boolean = true,
    imeAction: ImeAction = ImeAction.Done,
    onSearch: () -> Unit = {},
) {
    val focus = remember { FocusRequester() }
    val scheme = MaterialTheme.colorScheme
    Surface(
        // The whole row leads to the number.
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(focus) { detectTapGestures { focus.requestFocus() } },
        shape = segmentShape(index, count),
        color = scheme.surfaceBright,
        contentColor = scheme.onSurface,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 64.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, style = MaterialTheme.typography.titleMedium)
                (problem ?: supporting)?.let {
                    Text(
                        text = it,
                        color = if (problem == null) Color.Unspecified else scheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            NumberInput(
                text = text,
                onTextChange = onTextChange,
                label = label,
                style = MaterialTheme.typography.headlineMedium.copy(textAlign = TextAlign.End),
                modifier = Modifier
                    .focusRequester(focus)
                    .weight(1f),
                longest = if (hasDecimals) LONGEST_DECIMAL else LONGEST_CODE,
                hasDecimals = hasDecimals,
                imeAction = imeAction,
                onSearch = onSearch,
            )
            if (unit != null) Text(text = unit, style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** Minus, a whole number that can also be typed, plus. While [text] is empty, plus goes to [startAt]. */
@Composable
fun NumberStepper(
    text: String,
    onTextChange: (String) -> Unit,
    label: String,
    lessLabel: String,
    moreLabel: String,
    step: Int,
    range: IntRange,
    modifier: Modifier = Modifier,
    unit: String? = null,
    style: TextStyle = MaterialTheme.typography.titleLarge,
    startAt: Int = range.first,
) {
    val value = text.toIntOrNull()
    val digits = range.last.toString().length
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        RoundIconButton(
            icon = RepForgeIcons.Minus,
            contentDescription = lessLabel,
            onClick = { onTextChange(stepped(value ?: startAt, -step, range).toString()) },
            enabled = value != null && value > range.first,
            repeats = true,
        )
        NumberInput(
            text = text,
            onTextChange = onTextChange,
            label = label,
            style = style.copy(textAlign = TextAlign.Center),
            modifier = Modifier
                // Wide enough for every digit at every text size.
                .width(with(LocalDensity.current) { style.fontSize.toDp() } * (digits * DIGIT_WIDTH) + 12.dp)
                .background(LocalContentColor.current.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                .heightIn(min = 48.dp)
                .wrapContentHeight(),
            longest = digits,
            hasDecimals = false,
            imeAction = ImeAction.Done,
        )
        if (unit != null) Text(text = unit, style = MaterialTheme.typography.titleMedium)
        RoundIconButton(
            icon = RepForgeIcons.Plus,
            contentDescription = moreLabel,
            onClick = { onTextChange((if (value == null) startAt else stepped(value, step, range)).toString()) },
            enabled = value == null || value < range.last,
            repeats = true,
        )
    }
}

/** Two numbers that belong together, such as 4 to 6 reps. Moving one end past the other takes it along. */
@Composable
fun RangeStepper(
    value: IntRange,
    onChange: (IntRange) -> Unit,
    bounds: IntRange,
    lowLabel: String,
    highLabel: String,
    modifier: Modifier = Modifier,
    step: Int = 1,
    text: (Int) -> String = Int::toString,
) {
    // With large text the second number goes under the first.
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Stepper(
            value = text(value.first),
            lessLabel = stringResource(R.string.range_less, lowLabel),
            moreLabel = stringResource(R.string.range_more, lowLabel),
            onLess = { onChange(value.withStartMoved(-step, bounds)) },
            onMore = { onChange(value.withStartMoved(step, bounds)) },
            canLess = value.first > bounds.first,
            canMore = value.first < bounds.last,
            valueWidth = 34.dp,
        )
        Text(text = stringResource(R.string.range_to), style = MaterialTheme.typography.titleLarge)
        Stepper(
            value = text(value.last),
            lessLabel = stringResource(R.string.range_less, highLabel),
            moreLabel = stringResource(R.string.range_more, highLabel),
            onLess = { onChange(value.withEndMoved(-step, bounds)) },
            onMore = { onChange(value.withEndMoved(step, bounds)) },
            canLess = value.last > bounds.first,
            canMore = value.last < bounds.last,
            valueWidth = 34.dp,
        )
    }
}

/** Typing starts by replacing the number that is there. */
@Composable
private fun NumberInput(
    text: String,
    onTextChange: (String) -> Unit,
    label: String,
    style: TextStyle,
    modifier: Modifier,
    longest: Int,
    hasDecimals: Boolean,
    imeAction: ImeAction,
    onSearch: () -> Unit = {},
) {
    val focus = LocalFocusManager.current
    val ink = LocalContentColor.current
    val source = remember { MutableInteractionSource() }
    val isFocused by source.collectIsFocusedAsState()
    var field by remember { mutableStateOf(TextFieldValue(text)) }
    // Buttons beside the field change its text as well.
    val shown = if (field.text == text) field else TextFieldValue(text, TextRange(text.length))
    LaunchedEffect(isFocused) { if (isFocused) field = TextFieldValue(text, TextRange(0, text.length)) }
    BasicTextField(
        value = shown,
        onValueChange = { typed ->
            val kept = numberTyped(typed.text, hasDecimals, longest)
            field = if (kept == typed.text) typed else TextFieldValue(kept, TextRange(kept.length))
            if (kept != text) onTextChange(kept)
        },
        modifier = modifier.semantics { contentDescription = label },
        textStyle = style.copy(color = ink),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (hasDecimals) KeyboardType.Decimal else KeyboardType.Number,
            imeAction = imeAction,
        ),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }, onSearch = { onSearch() }),
        singleLine = true,
        interactionSource = source,
        cursorBrush = SolidColor(ink),
    )
}

private const val LONGEST_DECIMAL = 7

/** The longest product barcode. */
private const val LONGEST_CODE = 14

/** The width of a digit as a share of the text size, with some air. */
private const val DIGIT_WIDTH = 0.78f

private const val MAX_AMOUNT = 100_000.0

/** What was typed, with a comma or a point, or null when it is no usable amount. */
fun parseAmount(text: String): Double? =
    text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 && it < MAX_AMOUNT }

/** The digits of [typed] and its first separator, at most [longest] of them. */
internal fun numberTyped(typed: String, hasDecimals: Boolean, longest: Int): String {
    val kept = StringBuilder()
    for (char in typed) {
        val isFirstSeparator = hasDecimals && char in ".," && kept.none { it in ".," }
        if (char in '0'..'9' || isFirstSeparator) kept.append(char)
    }
    return kept.take(longest).toString()
}

internal fun stepped(value: Int, by: Int, range: IntRange): Int = (value + by).coerceIn(range)

internal fun IntRange.withStartMoved(by: Int, bounds: IntRange): IntRange {
    val start = stepped(first, by, bounds)
    return start..maxOf(start, last)
}

internal fun IntRange.withEndMoved(by: Int, bounds: IntRange): IntRange {
    val end = stepped(last, by, bounds)
    return minOf(first, end)..end
}
