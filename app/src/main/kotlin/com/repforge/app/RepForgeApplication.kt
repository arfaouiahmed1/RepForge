package com.repforge.app

import android.app.Application
import com.repforge.core.data.Repositories
import com.repforge.core.data.createRepositories
import com.repforge.core.sound.DeviceGymFeedback
import com.repforge.core.sound.GymFeedback

/** Holds what lives as long as the process: the repositories and the loaded sounds. */
class RepForgeApplication : Application() {
    lateinit var repositories: Repositories
        private set
    lateinit var feedback: GymFeedback
        private set

    override fun onCreate() {
        super.onCreate()
        repositories = createRepositories(this)
        feedback = DeviceGymFeedback(this)
    }
}
