package com.repforge.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.repforge.core.data.Repositories
import com.repforge.core.designsystem.motion.LocalSharedScope
import com.repforge.core.model.Meal
import com.repforge.feature.food.AddFoodScreen
import com.repforge.feature.food.AddFoodViewModel
import com.repforge.feature.food.FoodScreen
import com.repforge.feature.food.FoodViewModel
import com.repforge.feature.food.ScanScreen
import com.repforge.feature.food.ScanViewModel
import com.repforge.feature.library.ExerciseScreen
import com.repforge.feature.library.ExerciseViewModel
import com.repforge.feature.library.LibraryScreen
import com.repforge.feature.library.LibraryViewModel
import com.repforge.feature.session.SessionScreen
import com.repforge.feature.session.SessionViewModel
import com.repforge.feature.settings.LookScreen
import com.repforge.feature.settings.LookViewModel
import com.repforge.feature.settings.SettingsScreen
import com.repforge.feature.settings.SettingsViewModel
import com.repforge.feature.setup.GymScreen
import com.repforge.feature.setup.GymViewModel
import com.repforge.feature.setup.WelcomeScreen
import com.repforge.feature.setup.WelcomeViewModel
import com.repforge.feature.stats.HistoryScreen
import com.repforge.feature.stats.HistoryViewModel
import com.repforge.feature.stats.StatsScreen
import com.repforge.feature.stats.StatsViewModel
import com.repforge.feature.today.TodayScreen
import com.repforge.feature.today.TodayViewModel
import com.repforge.feature.today.startNextWorkout
import com.repforge.feature.train.TrainScreen
import com.repforge.feature.train.TrainViewModel
import com.repforge.feature.you.YouScreen
import com.repforge.feature.you.YouViewModel
import java.time.LocalDate
import kotlinx.serialization.Serializable

@Serializable
internal data object Welcome : NavKey

@Serializable
internal data object Today : NavKey

@Serializable
internal data object Train : NavKey

@Serializable
internal data object FoodDiary : NavKey

/** [date] is an ISO date, because a key has to be serializable. */
@Serializable
internal data class AddFood(val date: String, val meal: Meal) : NavKey

@Serializable
internal data class ScanFood(val date: String, val meal: Meal) : NavKey

@Serializable
internal data object Stats : NavKey

@Serializable
internal data object You : NavKey

@Serializable
internal data object Session : NavKey

@Serializable
internal data object YourGym : NavKey

/** With a [dayId] a tap adds the exercise to that day; without one it opens the exercise. */
@Serializable
internal data class Library(val dayId: String?) : NavKey

@Serializable
internal data class ExerciseDetails(val id: String) : NavKey

@Serializable
internal data object History : NavKey

@Serializable
internal data object AppSettings : NavKey

@Serializable
internal data object AppLook : NavKey

/** [isOnboarded] only picks the first screen; later changes to it do not move anyone. */
@Composable
internal fun RepForgeNavigation(
    app: RepForgeApplication,
    isOnboarded: Boolean,
    startsWorkout: Boolean,
    onWorkoutStarted: () -> Unit,
) {
    val backStack = rememberNavBackStack(if (isOnboarded) Today else Welcome)
    val currentOnWorkoutStarted by rememberUpdatedState(onWorkoutStarted)
    LaunchedEffect(startsWorkout) {
        if (!startsWorkout) return@LaunchedEffect
        if (startNextWorkout(app.repositories.plan, app.repositories.workouts) && Session !in backStack) {
            backStack.openTab(Today)
            backStack.open(Session)
        }
        currentOnWorkoutStarted()
    }
    val tab = Tab.entries.find { it.key == backStack.last() }
    val motion = rememberPageMotion()
    val pageScope = rememberPageScopeDecorator()
    SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedScope provides this) {
            WithTabs(selected = tab, onSelect = { backStack.openTab(it.key) }) { modifier ->
                NavDisplay(
                    backStack = backStack,
                    modifier = modifier,
                    entryDecorators = listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberViewModelStoreNavEntryDecorator(),
                        pageScope,
                    ),
                    transitionSpec = motion.forward,
                    popTransitionSpec = motion.back,
                    predictivePopTransitionSpec = motion.predictiveBack,
                    entryProvider = entryProvider {
                        setupEntries(app, backStack)
                        trainingEntries(app.repositories, backStack, motion)
                        foodEntries(app, backStack, motion)
                        recordEntries(app.repositories, backStack, motion)
                        entry<Session>(metadata = motion.workout) {
                            val viewModel = viewModel<SessionViewModel>(
                                factory = SessionViewModel.factory(app.repositories, app.sessionControl, app.feedback),
                            )
                            val state by viewModel.state.collectAsStateWithLifecycle()
                            SessionScreen(state = state, actions = viewModel, onLeave = { backStack.pop() })
                        }
                    },
                )
            }
        }
    }
}

private fun EntryProviderScope<NavKey>.setupEntries(app: RepForgeApplication, backStack: NavBackStack<NavKey>) {
    entry<Welcome> {
        val viewModel = viewModel<WelcomeViewModel>(factory = WelcomeViewModel.factory(app.repositories))
        WelcomeScreen(
            onContinue = { backStack.open(YourGym) },
            onRestoreOrImport = { backStack.open(AppSettings) },
            onQuickStart = { viewModel.quickStart { backStack.replaceWith(Today) } },
        )
    }
    entry<YourGym> {
        val viewModel = viewModel<GymViewModel>(factory = GymViewModel.factory(app.repositories))
        val state by viewModel.state.collectAsStateWithLifecycle()
        GymScreen(
            state = state,
            viewModel = viewModel,
            onBack = { backStack.pop() },
            onSaved = { if (Today in backStack) backStack.pop() else backStack.replaceWith(Today) },
            onCustomizePlan = {
                backStack.replaceWith(Today)
                backStack.openTab(Train)
            },
        )
    }
    entry<AppSettings> {
        val viewModel = viewModel<SettingsViewModel>(
            factory = SettingsViewModel.factory(app.repositories, app.food.products, app.feedback, app.health),
        )
        val state by viewModel.state.collectAsStateWithLifecycle()
        val hasData = state?.settings?.onboarded == true || (state?.finishedWorkouts ?: 0) > 0
        // Opened from the welcome screen; after a restore or an import there is nothing left to set up there.
        val skipsWelcome = Today !in backStack && hasData
        val openToday = {
            viewModel.update { it.copy(onboarded = true) }
            backStack.replaceWith(Today)
        }
        BackHandler(enabled = skipsWelcome, onBack = openToday)
        SettingsScreen(
            state = state,
            viewModel = viewModel,
            appVersion = app.version,
            onBack = { if (skipsWelcome) openToday() else backStack.pop() },
            onOpenGym = { backStack.open(YourGym) },
            onOpenLook = { backStack.open(AppLook) },
            onDeleted = { backStack.replaceWith(Welcome) },
        )
    }
    entry<AppLook> {
        val viewModel = viewModel<LookViewModel>(factory = LookViewModel.factory(app.repositories.settings))
        val settings by viewModel.settings.collectAsStateWithLifecycle()
        LookScreen(settings = settings, viewModel = viewModel, onBack = { backStack.pop() })
    }
}

private fun EntryProviderScope<NavKey>.trainingEntries(
    repositories: Repositories,
    backStack: NavBackStack<NavKey>,
    motion: PageMotion,
) {
    entry<Today>(metadata = motion.tab) {
        val viewModel = viewModel<TodayViewModel>(factory = TodayViewModel.factory(repositories))
        val state by viewModel.state.collectAsStateWithLifecycle()
        TodayScreen(
            state = state,
            onStart = { viewModel.start { backStack.open(Session) } },
            onStartUnplanned = { name -> viewModel.startUnplanned(name) { backStack.open(Session) } },
            onOpenFood = { backStack.openTab(FoodDiary) },
            onOpenExercise = { backStack.open(ExerciseDetails(it)) },
            onEditPlan = { backStack.openTab(Train) },
        )
    }
    entry<Train>(metadata = motion.tab) {
        val viewModel = viewModel<TrainViewModel>(factory = TrainViewModel.factory(repositories))
        val state by viewModel.state.collectAsStateWithLifecycle()
        TrainScreen(
            state = state,
            viewModel = viewModel,
            onStarted = { backStack.open(Session) },
            onAddLift = { backStack.open(Library(it)) },
            onOpenLibrary = { backStack.open(Library(dayId = null)) },
            onOpenHistory = { backStack.open(History) },
            onOpenExercise = { backStack.open(ExerciseDetails(it)) },
        )
    }
    entry<Library> { key ->
        val viewModel = viewModel<LibraryViewModel>(factory = LibraryViewModel.factory(repositories, key.dayId))
        val state by viewModel.state.collectAsStateWithLifecycle()
        LibraryScreen(
            state = state,
            viewModel = viewModel,
            onBack = { backStack.pop() },
            onOpenExercise = { backStack.open(ExerciseDetails(it)) },
        )
    }
    entry<ExerciseDetails> { key ->
        val viewModel = viewModel<ExerciseViewModel>(factory = ExerciseViewModel.factory(repositories, key.id))
        val state by viewModel.state.collectAsStateWithLifecycle()
        ExerciseScreen(state = state, viewModel = viewModel, onBack = { backStack.pop() })
    }
}

private fun EntryProviderScope<NavKey>.foodEntries(
    app: RepForgeApplication,
    backStack: NavBackStack<NavKey>,
    motion: PageMotion,
) {
    entry<FoodDiary>(metadata = motion.tab) {
        val viewModel = viewModel<FoodViewModel>(factory = FoodViewModel.factory(app.repositories))
        val state by viewModel.state.collectAsStateWithLifecycle()
        FoodScreen(
            state = state,
            viewModel = viewModel,
            onAdd = { date, meal -> backStack.open(AddFood(date.toString(), meal)) },
            onScan = { date, meal -> backStack.open(ScanFood(date.toString(), meal)) },
        )
    }
    entry<AddFood> { key ->
        val viewModel = viewModel<AddFoodViewModel>(
            factory = AddFoodViewModel.factory(
                app.repositories,
                app.food.catalog,
                LocalDate.parse(key.date),
                key.meal,
            ),
        )
        AddFoodScreen(
            viewModel = viewModel,
            onBack = { backStack.pop() },
            onScan = { meal -> backStack.open(ScanFood(key.date, meal)) },
            onLogged = { backStack.popTo(FoodDiary) },
        )
    }
    entry<ScanFood> { key ->
        val viewModel = viewModel<ScanViewModel>(
            factory = ScanViewModel.factory(
                app.repositories,
                app.food.products,
                LocalDate.parse(key.date),
                key.meal,
            ),
        )
        val state by viewModel.state.collectAsStateWithLifecycle()
        ScanScreen(
            state = state,
            viewModel = viewModel,
            onBack = { backStack.pop() },
            onLogged = { backStack.popTo(FoodDiary) },
        )
    }
}

private fun EntryProviderScope<NavKey>.recordEntries(
    repositories: Repositories,
    backStack: NavBackStack<NavKey>,
    motion: PageMotion,
) {
    entry<Stats>(metadata = motion.tab) {
        val viewModel = viewModel<StatsViewModel>(factory = StatsViewModel.factory(repositories))
        val state by viewModel.state.collectAsStateWithLifecycle()
        StatsScreen(state = state, viewModel = viewModel, onOpenHistory = { backStack.open(History) })
    }
    entry<You>(metadata = motion.tab) {
        val viewModel = viewModel<YouViewModel>(factory = YouViewModel.factory(repositories))
        val state by viewModel.state.collectAsStateWithLifecycle()
        YouScreen(
            state = state,
            viewModel = viewModel,
            onOpenSettings = { backStack.open(AppSettings) },
            onOpenHistory = { backStack.open(History) },
            onOpenExercise = { backStack.open(ExerciseDetails(it)) },
        )
    }
    entry<History> {
        val viewModel = viewModel<HistoryViewModel>(factory = HistoryViewModel.factory(repositories))
        val state by viewModel.state.collectAsStateWithLifecycle()
        HistoryScreen(
            state = state,
            viewModel = viewModel,
            onBack = { backStack.pop() },
            onOpenExercise = { backStack.open(ExerciseDetails(it)) },
        )
    }
}

/** A double tap must not open the same screen twice. */
private fun NavBackStack<NavKey>.open(key: NavKey) {
    if (last() != key) add(key)
}

/** Today stays underneath, so back from another tab leads there and then out of the app. */
private fun NavBackStack<NavKey>.openTab(key: NavKey) {
    if (last() == key) return
    while (size > 1) removeAt(lastIndex)
    if (key != Today) add(key)
}

/** Never removes the last screen: a double tap on back must not leave an empty stack. */
private fun NavBackStack<NavKey>.pop() {
    if (size > 1) removeAt(lastIndex)
}

private fun NavBackStack<NavKey>.popTo(key: NavKey) {
    while (size > 1 && last() != key) removeAt(lastIndex)
}

private fun NavBackStack<NavKey>.replaceWith(key: NavKey) {
    add(key)
    while (size > 1) removeAt(0)
}
