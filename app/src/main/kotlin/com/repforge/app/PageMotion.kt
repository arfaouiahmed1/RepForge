package com.repforge.app

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.IntOffset
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.metadata
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEvent
import com.repforge.core.designsystem.motion.LocalPageScope

/** A page slides over this part of the window, not all of it, so the eye has less to follow. */
private const val SLIDE_PART = 4

/** How small a page is while it waits behind the one being swiped away. */
private const val BEHIND = 0.92f

/** How small a page gets while the back gesture holds it. */
private const val HELD = 0.88f

/** Where a tab starts from when it fades in. */
private const val TAB_START = 0.97f

private typealias Pages = AnimatedContentTransitionScope<Scene<NavKey>>

/** Every way one page hands over to another, timed by the theme's motion scheme. */
internal class PageMotion(
    private val move: FiniteAnimationSpec<IntOffset>,
    private val grow: FiniteAnimationSpec<Float>,
    private val fade: FiniteAnimationSpec<Float>,
    private val quickFade: FiniteAnimationSpec<Float>,
) {
    val forward: Pages.() -> ContentTransform = {
        slideInHorizontally(move) { it / SLIDE_PART } + fadeIn(fade) togetherWith
            slideOutHorizontally(move) { -it / SLIDE_PART } + fadeOut(quickFade)
    }

    val back: Pages.() -> ContentTransform = {
        slideInHorizontally(move) { -it / SLIDE_PART } + fadeIn(fade) togetherWith
            slideOutHorizontally(move) { it / SLIDE_PART } + fadeOut(quickFade)
    }

    /** The page follows the finger off the edge it was pulled from, and shows what it goes back to. */
    val predictiveBack: Pages.(Int) -> ContentTransform = { edge ->
        val away = if (edge == NavigationEvent.EDGE_RIGHT) -1 else 1
        fadeIn(fade) + scaleIn(grow, BEHIND) togetherWith
            scaleOut(grow, HELD) + slideOutHorizontally(move) { away * it / SLIDE_PART } + fadeOut(fade)
    }

    /** Tabs are side by side rather than on top of each other, so they fade through. */
    val tab: Map<String, Any> = metadata {
        put(NavDisplay.TransitionKey) { fadeThrough() }
        put(NavDisplay.PopTransitionKey) { fadeThrough() }
        put(NavDisplay.PredictivePopTransitionKey) { fadeThrough() }
    }

    /** A workout comes up from the bottom, like something picked up, and is put down again. */
    val workout: Map<String, Any> = metadata {
        put(NavDisplay.TransitionKey) {
            slideInVertically(move) { it / SLIDE_PART } + fadeIn(fade) togetherWith fadeOut(quickFade)
        }
        put(NavDisplay.PopTransitionKey) { putDown() }
        put(NavDisplay.PredictivePopTransitionKey) { putDown() }
    }

    private fun fadeThrough() = fadeIn(fade) + scaleIn(grow, TAB_START) togetherWith fadeOut(quickFade)

    private fun putDown() = fadeIn(fade) + scaleIn(grow, BEHIND) togetherWith
        slideOutVertically(move) { it / SLIDE_PART } + fadeOut(fade)
}

@Composable
internal fun rememberPageMotion(): PageMotion {
    val scheme = MaterialTheme.motionScheme
    return remember(scheme) {
        PageMotion(
            move = scheme.defaultSpatialSpec(),
            grow = scheme.defaultSpatialSpec(),
            fade = scheme.defaultEffectsSpec(),
            quickFade = scheme.fastEffectsSpec(),
        )
    }
}

/** Tells each page's contents whether it is coming or going, for what travels between pages. */
@Composable
internal fun rememberPageScopeDecorator(): NavEntryDecorator<NavKey> = remember {
    NavEntryDecorator { entry ->
        CompositionLocalProvider(LocalPageScope provides LocalNavAnimatedContentScope.current) { entry.Content() }
    }
}
