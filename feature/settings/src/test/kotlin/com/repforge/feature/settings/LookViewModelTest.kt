package com.repforge.feature.settings

import com.repforge.core.model.AppIcon
import com.repforge.core.model.BackgroundChoice
import com.repforge.core.model.ColorChoice
import com.repforge.core.model.Look
import com.repforge.core.model.Settings
import com.repforge.core.model.ThemeChoice
import com.repforge.core.model.TypeWidth
import com.repforge.core.model.WeightUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LookViewModelTest {
    private val initial = Settings(
        unit = WeightUnit.Pounds,
        theme = ThemeChoice.Light,
        look = Look(
            colors = ColorChoice.Ember,
            background = BackgroundChoice.Lines,
            typeWidth = TypeWidth.Narrow,
            icon = AppIcon.Lime,
        ),
        metalSounds = false,
    )
    private val settings = FakeSettings(initial)

    @Before
    fun setMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun resetMainDispatcher() = Dispatchers.resetMain()

    private fun TestScope.viewModel(): LookViewModel = LookViewModel(settings).also { model ->
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.settings.collect() }
    }

    @Test
    fun `settings stay null until collected and then show stored choices`() = runTest {
        val model = LookViewModel(settings)
        assertNull(model.settings.value)

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.settings.collect() }

        assertEquals(initial, model.settings.value)
    }

    @Test
    fun `changing theme keeps look and other settings intact`() = runTest {
        val model = viewModel()

        model.setTheme(ThemeChoice.Dark)

        assertEquals(initial.copy(theme = ThemeChoice.Dark), model.settings.value)
    }

    @Test
    fun `changing colors leaves background, type width, icon and theme untouched`() = runTest {
        val model = viewModel()

        model.change { it.copy(colors = ColorChoice.Cobalt) }

        assertEquals(initial.copy(look = initial.look.copy(colors = ColorChoice.Cobalt)), model.settings.value)
    }

    @Test
    fun `changing background leaves colors, type width, icon and theme untouched`() = runTest {
        val model = viewModel()

        model.change { it.copy(background = BackgroundChoice.Plates) }

        assertEquals(
            initial.copy(look = initial.look.copy(background = BackgroundChoice.Plates)),
            model.settings.value,
        )
    }

    @Test
    fun `changing type width leaves colors, background, icon and theme untouched`() = runTest {
        val model = viewModel()

        model.change { it.copy(typeWidth = TypeWidth.Wide) }

        assertEquals(initial.copy(look = initial.look.copy(typeWidth = TypeWidth.Wide)), model.settings.value)
    }

    @Test
    fun `changing icon leaves colors, background, type width and theme untouched`() = runTest {
        val model = viewModel()

        model.change { it.copy(icon = AppIcon.Black) }

        assertEquals(initial.copy(look = initial.look.copy(icon = AppIcon.Black)), model.settings.value)
    }
}
