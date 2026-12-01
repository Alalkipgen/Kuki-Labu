package com.kukilabu

import android.app.Application
import com.kukilabu.di.AppContainer

class KukiLabuApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
