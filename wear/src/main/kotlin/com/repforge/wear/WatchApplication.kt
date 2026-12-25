package com.repforge.wear

import android.app.Application
import com.repforge.core.sound.DeviceGymFeedback
import com.repforge.core.sound.DeviceRestAlert
import com.repforge.core.watchlink.DataLayerPhoneLink
import com.repforge.core.watchlink.WatchLogFile
import java.io.File
import java.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class WatchApplication : Application() {
    internal val clock: Clock = Clock.systemDefaultZone()
    internal lateinit var workouts: WatchWorkouts
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()
        workouts = WatchWorkouts(
            file = WatchLogFile(File(filesDir, "log.json")),
            phone = DataLayerPhoneLink(this),
            signal = DeviceRestSignal(this, DeviceRestAlert(this), DeviceGymFeedback(this)),
            clock = clock,
            io = Dispatchers.IO,
        )
        workouts.start(scope)
        scope.launch { keepSurfacesFresh(this@WatchApplication, workouts.log) }
    }
}
