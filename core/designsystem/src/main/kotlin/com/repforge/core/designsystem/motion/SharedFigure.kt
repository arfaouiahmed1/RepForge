package com.repforge.core.designsystem.motion

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect

/** Set around the navigation, so that something can travel from one page to the next. */
val LocalSharedScope = compositionLocalOf<SharedTransitionScope?> { null }

/** Set around each page: whether it is coming or going. */
val LocalPageScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** Lets whatever carries the same [key] on the next page grow out of this. Does nothing outside the navigation. */
@Composable
fun Modifier.carriedOver(key: String): Modifier {
    val shared = LocalSharedScope.current ?: return this
    val page = LocalPageScope.current ?: return this
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Rect>()
    return with(shared) {
        this@carriedOver.sharedElement(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = page,
            boundsTransform = BoundsTransform { _, _ -> spec },
        )
    }
}
