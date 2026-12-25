package com.repforge.wear

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.repforge.core.watchlink.WatchLogFile
import com.repforge.wear.screen.WatchApp
import com.repforge.wear.screen.WatchTheme
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Walks a whole workout on a small round watch and keeps a picture of each screen in build/screenshots. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, qualifiers = "w192dp-h192dp-small-notlong-round-watch-xhdpi")
class WatchAppTest {
    @get:Rule
    val compose = createComposeRule()

    @get:Rule
    val folder = TemporaryFolder()

    private val phone = FakePhone()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    @After
    fun stop() = scope.cancel()

    @Test
    fun theWeightCanBeChanged() {
        val clock = FakeClock()
        val file = WatchLogFile(File(folder.root, "log.json"))
        val workouts = WatchWorkouts(file, phone, FakeSignal(), clock, Dispatchers.Main)
        workouts.start(scope)
        val viewModel = WatchViewModel(workouts, clock)
        compose.setContent { WatchTheme { WatchApp(viewModel, onWorkoutStarted = {}) } }

        picture("1-days")
        tap("Push")
        picture("2-set")
        compose.onNodeWithText("82.5").performClick()
        picture("3-weight")
        compose.onNodeWithContentDescription("Heavier").performClick()
        compose.onNodeWithText("85").assertExists()
    }

    @Test
    fun restAndEnd() {
        val clock = FakeClock()
        val file = WatchLogFile(File(folder.root, "log.json"))
        val workouts = WatchWorkouts(file, phone, FakeSignal(), clock, Dispatchers.Main)
        workouts.start(scope)
        val viewModel = WatchViewModel(workouts, clock)
        compose.setContent { WatchTheme { WatchApp(viewModel, onWorkoutStarted = {}) } }

        tap("Push")
        tap("Done")
        compose.onNodeWithText("2:00").assertExists()
        picture("5-rest")
        tap("Skip")
        tap("Done")
        tap("Skip")
        picture("6-pull-up")
        tap("Done")
        picture("7-all-done")
        tap("Finish")
        picture("8-summary")

        assertEquals(3, phone.received.single().lifts.sumOf { it.sets.size })
    }

    private fun tap(text: String) = compose.onNode(hasText(text) and hasClickAction()).performClick()

    private fun picture(name: String) {
        compose.waitForIdle()
        val file = File("build/screenshots/$name.png").apply { parentFile?.mkdirs() }
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
