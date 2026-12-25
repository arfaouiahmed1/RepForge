package com.repforge.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.repforge.core.data.Repositories
import com.repforge.core.sound.GymFeedback
import com.repforge.feature.session.SessionScreen
import com.repforge.feature.session.SessionViewModel
import com.repforge.feature.setup.GymScreen
import com.repforge.feature.setup.GymViewModel
import com.repforge.feature.setup.WelcomeScreen
import com.repforge.feature.today.TodayScreen
import com.repforge.feature.today.TodayViewModel
import kotlinx.serialization.Serializable

@Serializable
private data object Welcome : NavKey

@Serializable
private data object Today : NavKey

@Serializable
private data object Session : NavKey

@Serializable
private data object YourGym : NavKey

/** [isOnboarded] only picks the first screen; later changes to it do not move anyone. */
@Composable
internal fun RepForgeNavigation(repositories: Repositories, feedback: GymFeedback, isOnboarded: Boolean) {
    val backStack = rememberNavBackStack(if (isOnboarded) Today else Welcome)
    NavDisplay(
        backStack = backStack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<Welcome> { WelcomeScreen(onContinue = { backStack.add(YourGym) }) }
            entry<YourGym> {
                val viewModel = viewModel<GymViewModel>(factory = GymViewModel.factory(repositories))
                val state by viewModel.state.collectAsStateWithLifecycle()
                GymScreen(
                    state = state,
                    viewModel = viewModel,
                    onBack = { backStack.pop() },
                    onSaved = { if (Today in backStack) backStack.pop() else backStack.replaceWith(Today) },
                )
            }
            entry<Today> {
                val viewModel = viewModel<TodayViewModel>(factory = TodayViewModel.factory(repositories))
                val state by viewModel.state.collectAsStateWithLifecycle()
                TodayScreen(
                    state = state,
                    onStart = { viewModel.start { if (Session !in backStack) backStack.add(Session) } },
                    onOpenGym = { backStack.add(YourGym) },
                )
            }
            entry<Session> {
                val viewModel = viewModel<SessionViewModel>(factory = SessionViewModel.factory(repositories, feedback))
                val state by viewModel.state.collectAsStateWithLifecycle()
                SessionScreen(state = state, actions = viewModel, onLeave = { backStack.pop() })
            }
        },
    )
}

/** Never removes the last screen: a double tap on back must not leave an empty stack. */
private fun NavBackStack<NavKey>.pop() {
    if (size > 1) removeAt(lastIndex)
}

private fun NavBackStack<NavKey>.replaceWith(key: NavKey) {
    add(key)
    while (size > 1) removeAt(0)
}
