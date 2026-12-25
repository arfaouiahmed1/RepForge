package com.repforge.app

import android.app.Application
import com.repforge.core.data.Repositories
import com.repforge.core.data.createRepositories
import com.repforge.core.food.FoodServices
import com.repforge.core.food.createFoodServices
import com.repforge.core.sound.DeviceGymFeedback
import com.repforge.core.sound.GymFeedback

/** Holds what lives as long as the process: the repositories, food data and the loaded sounds. */
class RepForgeApplication : Application() {
    lateinit var repositories: Repositories
        private set
    lateinit var food: FoodServices
        private set
    lateinit var feedback: GymFeedback
        private set
    lateinit var version: String
        private set

    override fun onCreate() {
        super.onCreate()
        version = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        repositories = createRepositories(this)
        food = createFoodServices(this, version)
        feedback = DeviceGymFeedback(this)
    }
}
