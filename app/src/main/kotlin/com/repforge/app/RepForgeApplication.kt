package com.repforge.app

import android.app.Application
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.repforge.core.data.Repositories
import com.repforge.core.data.createRepositories
import com.repforge.core.food.FoodServices
import com.repforge.core.food.createFoodServices
import com.repforge.core.health.ConnectHealthLink
import com.repforge.core.health.HealthLink
import com.repforge.core.model.Workout
import com.repforge.core.sound.AppVisibility
import com.repforge.core.sound.DeviceGymFeedback
import com.repforge.core.sound.DeviceSetNotice
import com.repforge.core.sound.GymFeedback
import com.repforge.core.sound.NoticeAction
import com.repforge.core.sound.WorkoutHost
import com.repforge.core.watchlink.DataLayerWatchPublisher
import com.repforge.core.watchlink.WatchInbox
import com.repforge.feature.session.RestBell
import com.repforge.feature.session.SessionControl
import com.repforge.feature.widget.TodayWidget
import com.repforge.feature.widget.WidgetHost
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Holds what lives as long as the process, such as the repositories and the loaded sounds. */
class RepForgeApplication :
    Application(),
    WidgetHost,
    WatchInbox,
    WorkoutHost {
    override lateinit var repositories: Repositories
        private set
    lateinit var food: FoodServices
        private set
    lateinit var feedback: GymFeedback
        private set
    lateinit var sessionControl: SessionControl
        private set
    lateinit var health: HealthLink
        private set
    lateinit var version: String
        private set

    private lateinit var restBell: RestBell
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        version = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        repositories = createRepositories(this)
        food = createFoodServices(this, version)
        feedback = DeviceGymFeedback(this)
        val setNotice = DeviceSetNotice(this, openAction = TodayWidget.ACTION_START_WORKOUT)
        sessionControl = SessionControl(repositories, setNotice, scope)
        health = ConnectHealthLink(this)
        OutsideSync(this, repositories, DataLayerWatchPublisher(this), health).start(scope)
        restBell = RestBell(
            liveSession = repositories.liveSession,
            workouts = repositories.workouts,
            gym = repositories.gym,
            settings = repositories.settings,
            feedback = feedback,
            setNotice = setNotice,
            isOnScreen = { AppVisibility.isOnScreen },
        )
        scope.launch { restBell.run() }
        scope.launch { addStartShortcut() }
    }

    override fun onRestAlarm(done: () -> Unit) = launchUntil(done) { restBell.onAlarm() }

    override fun onNoticeAction(action: NoticeAction, done: () -> Unit) =
        launchUntil(done) { sessionControl.onNoticeAction(action) }

    private fun launchUntil(done: () -> Unit, block: suspend () -> Unit) {
        scope.launch {
            try {
                block()
            } finally {
                done()
            }
        }
    }

    override suspend fun save(workout: Workout) = repositories.workouts.import(workout)

    /** The chosen icon shows once the app has left the screen. */
    fun applyIcon() {
        scope.launch {
            val icon = repositories.settings.settings.first().look.icon
            // Shortcuts belong to a launcher entry and go with it.
            if (switchAppIcon(this@RepForgeApplication, icon)) addStartShortcut()
        }
    }

    private fun addStartShortcut() {
        val shortcut = ShortcutInfoCompat.Builder(this, "start")
            .setShortLabel(getString(R.string.shortcut_start))
            .setIcon(IconCompat.createWithResource(this, R.mipmap.ic_launcher))
            .setIntent(Intent(this, MainActivity::class.java).setAction(TodayWidget.ACTION_START_WORKOUT))
            .build()
        ShortcutManagerCompat.setDynamicShortcuts(this, listOf(shortcut))
    }
}
