package com.kukilabu

import android.app.Application
import com.kukilabu.data.sync.DriveSync
import com.kukilabu.data.sync.DriveSyncHost
import com.kukilabu.di.AppContainer

class KukiLabuApp : Application(), DriveSyncHost {
    lateinit var container: AppContainer
        private set

    override val driveSync: DriveSync get() = container.driveSync

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
