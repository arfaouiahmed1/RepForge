package com.repforge.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.icon.RepForgeIcons
import com.repforge.core.designsystem.theme.RepForgeTheme

enum class SetState { Done, Current, Ahead }

/** One set of a lift: a ticked cookie when done, a larger one while it is next, a dot before that. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SetBadge(number: Int, state: SetState, contentDescription: String, modifier: Modifier = Modifier) {
    val colors = RepForgeTheme.colors
    val shape = when (state) {
        SetState.Done -> MaterialShapes.Cookie9Sided.toShape()
        SetState.Current -> MaterialShapes.Cookie12Sided.toShape()
        SetState.Ahead -> CircleShape
    }
    val color = when (state) {
        SetState.Done -> colors.coral
        SetState.Current -> colors.sky
        SetState.Ahead -> MaterialTheme.colorScheme.secondaryContainer
    }
    val ink = if (state == SetState.Current) colors.onBlock else MaterialTheme.colorScheme.onSecondaryContainer
    Box(
        modifier = modifier
            .size(if (state == SetState.Current) 42.dp else 34.dp)
            .background(color, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (state == SetState.Done) {
            Icon(
                imageVector = RepForgeIcons.Check,
                contentDescription = contentDescription,
                modifier = Modifier.size(20.dp),
                tint = colors.onBlock,
            )
        } else {
            Text(
                text = number.toString(),
                modifier = Modifier.describedAs(contentDescription),
                color = ink,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}
