package com.andyyang.newyingshi

import android.app.Application
import com.andyyang.newyingshi.data.ConfigStore
import com.andyyang.newyingshi.data.Repository

class App : Application() {
    lateinit var configStore: ConfigStore
        private set
    lateinit var repository: Repository
        private set

    override fun onCreate() {
        super.onCreate()
        configStore = ConfigStore(this)
        repository = Repository(configStore)
    }

    companion object {
        fun from(context: android.content.Context): App =
            context.applicationContext as App
    }
}
