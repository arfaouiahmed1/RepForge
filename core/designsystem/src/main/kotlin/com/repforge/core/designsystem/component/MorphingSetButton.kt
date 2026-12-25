package com.repforge.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.R

/**
 * The set-complete control: an expressive toggle button that morphs its corners while pressed and
 * again once [isCompleted] is true.
 */
@Composable
fun MorphingSetButton(
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isCompleted: Boolean = false,
) {
    val haptics = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    val size = ToggleButtonSize.Large
    ToggleButton(
        checked = isCompleted,
        onCheckedChange = {
            if (!isCompleted) {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                onComplete()
            }
        },
        modifier = modifier.heightIn(min = size.height),
        buttonSize = size,
        enabled = enabled,
        shapes = ToggleButtonDefaults.shapesFor(size),
        colors = ToggleButtonDefaults.colors(
            containerColor = colors.primary,
            contentColor = colors.onPrimary,
            checkedContainerColor = colors.secondaryContainer,
            checkedContentColor = colors.onSecondaryContainer,
        ),
        contentPadding = ToggleButtonDefaults.contentPaddingFor(size, hasStartIcon = false),
    ) {
        Text(
            text = stringResource(if (isCompleted) R.string.set_completed else R.string.complete_set),
            style = MaterialTheme.typography.titleLargeEmphasized,
        )
    }
}

/** The large cookie-shaped start control. One per screen at most: it is that screen's focal point. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GiantStartShape(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.start),
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "giantScale",
    )
    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            onClick()
        },
        modifier = modifier
            .size(196.dp)
            .scale(scale)
            .semantics { role = Role.Button },
        shape = MaterialShapes.Cookie12Sided.toShape(),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        interactionSource = interactionSource,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = label, style = MaterialTheme.typography.headlineMediumEmphasized)
        }
    }
}
