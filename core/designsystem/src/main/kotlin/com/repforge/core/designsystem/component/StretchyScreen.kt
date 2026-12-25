package com.repforge.core.designsystem.component

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp

/**
 * Three parts under each other, where [middle] takes all the height the others leave. With large text or on a
 * small screen that can be too little; then it stays [middleAtLeast] high and the whole screen scrolls.
 */
@Composable
fun StretchyScreen(
    middleAtLeast: Dp,
    middle: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    top: @Composable ColumnScope.() -> Unit,
    bottom: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier) {
        val viewport = constraints.maxHeight
        Layout(
            contents = listOf({ Column(content = top) }, middle, { Column(content = bottom) }),
            modifier = Modifier.verticalScroll(rememberScrollState()),
        ) { (tops, middles, bottoms), incoming ->
            val free = incoming.copy(minHeight = 0, maxHeight = Constraints.Infinity)
            val above = tops.map { it.measure(free) }
            val below = bottoms.map { it.measure(free) }
            val taken = above.sumOf { it.height } + below.sumOf { it.height }
            val height = (viewport - taken).coerceAtLeast(middleAtLeast.roundToPx())
            val between = middles.map { it.measure(incoming.copy(minHeight = height, maxHeight = height)) }
            layout(incoming.maxWidth, taken + height) {
                var y = 0
                above.forEach {
                    it.place(0, y)
                    y += it.height
                }
                between.forEach { it.place(0, y) }
                y += height
                below.forEach {
                    it.place(0, y)
                    y += it.height
                }
            }
        }
    }
}
