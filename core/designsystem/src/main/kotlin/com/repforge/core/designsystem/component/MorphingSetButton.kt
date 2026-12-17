package com.repforge.core.designsystem.component

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.R
import com.repforge.core.designsystem.token.RepForgeMotion
import com.repforge.core.designsystem.token.RepForgeShapes
import com.repforge.core.designsystem.token.RepForgeTypeRoles

/**
 * The set-complete control. It compresses while pressed ([RepForgeMotion.MorphSpring]) and resizes
 * into its completed state once [isCompleted] becomes true.
 */
@Composable
fun MorphingSetButton(
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isCompleted: Boolean = false,
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = RepForgeMotion.MorphSpring,
        label = "morphScale",
    )
    val colors = MaterialTheme.colorScheme
    val containerColor = if (isCompleted) colors.secondaryContainer else colors.primary
    val contentColor = if (isCompleted) colors.onSecondaryContainer else colors.onPrimary

    Box(
        modifier = modifier
            .scale(scale)
            .clip(RepForgeShapes.PrimaryActionSquircle)
            .background(containerColor)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                enabled = enabled && !isCompleted,
                role = Role.Button,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                onComplete()
            }
            .animateContentSize(animationSpec = RepForgeMotion.standard())
            .padding(horizontal = 36.dp, vertical = 22.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(if (isCompleted) R.string.set_completed else R.string.complete_set),
            style = RepForgeTypeRoles.LabelExpressive.copy(
                fontWeight = if (isCompleted) FontWeight.W700 else FontWeight.W800,
            ),
            color = contentColor,
        )
    }
}

/** The large circular start control. One per screen at most: it is that screen's focal point. */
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
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = RepForgeMotion.BouncySpring,
        label = "giantScale",
    )
    Box(
        modifier = modifier
            .size(196.dp)
            .scale(scale)
            .clip(RepForgeShapes.PrimaryActionCircle)
            .background(MaterialTheme.colorScheme.primary)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.Button,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = RepForgeTypeRoles.LabelExpressive.copy(fontWeight = FontWeight.W900, letterSpacing = 0.8.sp),
            color = MaterialTheme.colorScheme.onPrimary,
        )
    }
}
