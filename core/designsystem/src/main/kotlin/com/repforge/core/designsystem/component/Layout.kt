package com.repforge.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.icon.RepForgeIcons
import com.repforge.core.designsystem.theme.RepForgeTheme

/** Space between a screen's edge and its content. */
val ScreenPadding = 16.dp

/** Rows stacked into one block: large outer corners, small inner ones, a hairline gap. */
@Composable
fun SegmentedColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    // The page colour behind the gaps, so a patterned backdrop does not show through them as a dashed line.
    val gaps = modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, segmentShape(0, 1))
    Column(modifier = gaps, verticalArrangement = Arrangement.spacedBy(3.dp), content = content)
}

/** The corners of row [index] out of [count]: large where the block ends. */
internal fun segmentShape(index: Int, count: Int): Shape {
    val top = if (index == 0) 26.dp else 6.dp
    val bottom = if (index == count - 1) 26.dp else 6.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
}

/**
 * One row of a [SegmentedColumn]; [index] and [count] decide which corners are large. [below] is for controls
 * that need the full width.
 */
@Composable
fun SegmentedRow(
    index: Int,
    count: Int,
    title: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    onClick: (() -> Unit)? = null,
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
    below: @Composable (() -> Unit)? = null,
) {
    val shape = segmentShape(index, count)
    val row: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                leading?.invoke()
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, style = MaterialTheme.typography.titleMedium)
                    if (supporting != null) Text(text = supporting, style = MaterialTheme.typography.bodySmall)
                }
                trailing?.invoke()
            }
            below?.invoke()
        }
    }
    val color = MaterialTheme.colorScheme.surfaceBright
    val content = MaterialTheme.colorScheme.onSurface
    if (onClick == null) {
        Surface(modifier = modifier.fillMaxWidth(), shape = shape, color = color, contentColor = content, content = row)
    } else {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = color,
            contentColor = content,
            content = row,
        )
    }
}

/** A flat block of one colour. */
@Composable
fun Tile(
    color: Color,
    modifier: Modifier = Modifier,
    contentColor: Color = RepForgeTheme.colors.onBlock,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(modifier = modifier, shape = MaterialTheme.shapes.large, color = color, contentColor = contentColor) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

/** A [Tile] in the colour of the page's cards. */
@Composable
fun CardTile(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Tile(
        color = MaterialTheme.colorScheme.surfaceBright,
        modifier = modifier.fillMaxWidth(),
        contentColor = MaterialTheme.colorScheme.onSurface,
        content = content,
    )
}

/** [help] hides behind a question mark. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, help: String? = null) {
    Row(modifier = modifier.padding(start = 4.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text,
            modifier = Modifier
                .padding(vertical = 12.dp)
                .semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
        if (help != null) HelpButton(topic = text, text = help)
    }
}

/** How much of a tab's bottom the floating bar takes. Zero beside a side rail. */
val LocalTabSpace = staticCompositionLocalOf { 0.dp }

/** Keeps the end of a tab's content clear of the bar that floats over it. */
@Composable
fun Modifier.clearOfTabs(): Modifier = navigationBarsPadding().padding(bottom = LocalTabSpace.current)

/** The name of a tab, as large as the width allows, with its actions beside it. */
@Composable
fun TabTitle(text: String, modifier: Modifier = Modifier, actions: @Composable () -> Unit = {}) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        BigNumber(
            text = text,
            maxSize = 68.sp,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp)
                .semantics { heading() },
            color = MaterialTheme.colorScheme.onSurface,
        )
        actions()
    }
}

/** Back button, title and optional actions at the top of a screen that is not a tab. */
@Composable
fun ScreenHeader(
    title: String,
    backLabel: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    actions: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        RoundIconButton(icon = RepForgeIcons.Back, contentDescription = backLabel, onClick = onBack)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineSmall,
            )
            if (supporting != null) Text(text = supporting, style = MaterialTheme.typography.bodySmall)
        }
        actions()
    }
}
