package com.repforge.feature.session

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.repforge.core.designsystem.component.SystemBarIcons
import com.repforge.core.equipment.UndoSetChange
import java.time.Instant

/** The whole workout: load, lift, rest, repeat, then the summary. */
@Composable
fun SessionScreen(state: SessionUiState, actions: SessionActions, onLeave: () -> Unit, modifier: Modifier = Modifier) {
    val currentOnLeave by rememberUpdatedState(onLeave)
    LaunchedEffect(state) { if (state is SessionUiState.Closed) currentOnLeave() }
    BackHandler(enabled = state is SessionUiState.Lifting) { actions.changeWeight() }
    BackHandler(enabled = state is SessionUiState.Summary && state.canContinue) { actions.continueWorkout() }

    if (state is SessionUiState.Resting && state.showsNotification) AskForNotifications()

    // These screens are bright in both themes; the summary only at the top.
    val isBright = when (state) {
        is SessionUiState.Lifting,
        is SessionUiState.Resting,
        is SessionUiState.LastSet,
        is SessionUiState.NewBest,
        -> true

        else -> false
    }
    SystemBarIcons(
        darkStatus = if (isBright || state is SessionUiState.Summary) true else null,
        darkNavigation = if (isBright) true else null,
    )

    val fade = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    Box(modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = state,
            modifier = Modifier
                .fillMaxSize()
                .then(if (state.keepsScreenOn()) Modifier.keepScreenOn() else Modifier),
            transitionSpec = { fadeIn(fade) togetherWith fadeOut(fade) },
            contentKey = { it::class },
            label = "session",
        ) { shown ->
            when (shown) {
                SessionUiState.Loading -> Loading()
                is SessionUiState.Empty -> EmptyContent(shown, actions, onLeave)
                is SessionUiState.Load -> LoadContent(shown, actions, onLeave)
                is SessionUiState.Lifting -> LiftingContent(shown, actions)
                is SessionUiState.Resting -> RestingContent(shown, actions)
                is SessionUiState.LastSet -> LastSetContent(shown, actions)
                is SessionUiState.NewBest -> NewBestContent(shown, actions)
                is SessionUiState.Summary -> SummaryContent(shown, actions)
                SessionUiState.Closed -> Unit
            }
        }
        Moments(state)
        // At the top, because the button for the next step is at the bottom.
        UndoSetChange(
            change = state.undo,
            onUndo = actions::undoSetChange,
            onForget = actions::forgetSetChange,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding(),
        )
        SaveErrorBar(
            isVisible = state.saveError,
            onDismiss = actions::dismissSaveError,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding(),
        )
    }
}

@Composable
private fun SaveErrorBar(isVisible: Boolean, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val snackbar = remember { SnackbarHostState() }
    val message = stringResource(R.string.session_save_failed)
    val actionLabel = stringResource(R.string.session_dismiss)
    LaunchedEffect(isVisible) {
        if (!isVisible) return@LaunchedEffect
        snackbar.showSnackbar(message, actionLabel = actionLabel, duration = SnackbarDuration.Long)
        onDismiss()
    }
    SnackbarHost(hostState = snackbar, modifier = modifier)
}

/** Watches for the changes worth a moment, and plays it over the screen. */
@Composable
private fun Moments(state: SessionUiState) {
    var previous by remember { mutableStateOf<SessionUiState?>(null) }
    var moment by remember { mutableStateOf<Moment?>(null) }
    var spoken by remember { mutableStateOf<Moment?>(null) }
    LaunchedEffect(state) {
        previous?.let { old ->
            momentBetween(old, state, Instant.now())?.let {
                moment = it
                spoken = it
            }
        }
        previous = state
    }
    Announcement(
        when (val announced = spoken) {
            null -> ""
            is Moment.SetDone -> stringResource(R.string.session_set_logged, announced.done, announced.sets)
            Moment.RestOver -> stringResource(R.string.session_rest_over_spoken)
        },
    )
    moment?.let { shown ->
        key(shown) { MomentOverlay(shown, onOver = { moment = null }) }
    }
}

/**
 * Has TalkBack read [text] out when it changes. It stays on screen with a size of its own, because Android
 * leaves out empty nodes and does not read a node that has only just appeared.
 */
@Composable
internal fun Announcement(text: String) {
    Box(
        Modifier
            .size(1.dp)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = text
            },
    )
}

/** Asks at the first rest, when it is clear what for. After two refusals Android no longer shows it. */
@Composable
private fun AskForNotifications() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    var hasAsked by rememberSaveable { mutableStateOf(false) }
    val ask = rememberLauncherForActivityResult(RequestPermission()) {}
    LaunchedEffect(Unit) {
        val permission = Manifest.permission.POST_NOTIFICATIONS
        val isGranted = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        if (!isGranted && !hasAsked) {
            hasAsked = true
            ask.launch(permission)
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
