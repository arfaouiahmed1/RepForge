package com.repforge.feature.session

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import com.repforge.core.designsystem.component.SystemBarIcons

/** The whole workout: load, lift, rest, repeat, then the summary. */
@Composable
fun SessionScreen(state: SessionUiState, actions: SessionActions, onLeave: () -> Unit, modifier: Modifier = Modifier) {
    val currentOnLeave by rememberUpdatedState(onLeave)
    LaunchedEffect(state) { if (state is SessionUiState.Closed) currentOnLeave() }
    BackHandler(enabled = state is SessionUiState.Lifting) { actions.changeWeight() }
    BackHandler(enabled = state is SessionUiState.Summary && state.canContinue) { actions.continueWorkout() }

    // These screens are bright in both themes; the summary only at the top.
    val isBright = state is SessionUiState.Lifting || state is SessionUiState.Resting || state is SessionUiState.NewBest
    SystemBarIcons(
        darkStatus = if (isBright || state is SessionUiState.Summary) true else null,
        darkNavigation = if (isBright) true else null,
    )

    val fade = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    AnimatedContent(
        targetState = state,
        modifier = modifier
            .fillMaxSize()
            .then(if (state.keepsScreenOn()) Modifier.keepScreenOn() else Modifier),
        transitionSpec = { fadeIn(fade) togetherWith fadeOut(fade) },
        contentKey = { it::class },
        label = "session",
    ) { shown ->
        when (shown) {
            SessionUiState.Loading -> Loading()
            is SessionUiState.Load -> LoadContent(shown, actions, onLeave)
            is SessionUiState.Lifting -> LiftingContent(shown, actions)
            is SessionUiState.Resting -> RestingContent(shown, actions)
            is SessionUiState.NewBest -> NewBestContent(shown, actions)
            is SessionUiState.Summary -> SummaryContent(shown, actions)
            SessionUiState.Closed -> Unit
        }
    }
}

private fun SessionUiState.keepsScreenOn(): Boolean = when (this) {
    is SessionUiState.Load -> keepScreenOn
    is SessionUiState.Lifting -> keepScreenOn
    is SessionUiState.Resting -> keepScreenOn
    else -> false
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Loading() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
}
