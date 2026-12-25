package com.repforge.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue

private const val PRESSED = 0.92f

/** The scale of something that gives way under a finger and springs back. */
@Composable
fun pressScale(isPressed: Boolean): Float {
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val scale by animateFloatAsState(if (isPressed) PRESSED else 1f, spec, label = "press")
    return scale
}
