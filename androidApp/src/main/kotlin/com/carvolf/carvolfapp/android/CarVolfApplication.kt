package com.carvolf.carvolfapp.android

import android.app.Application
import com.carvolf.carvolfapp.app.AppEnvironment
import com.carvolf.carvolfapp.app.appModule
import com.carvolf.carvolfapp.app.sampleDataModule
import org.koin.core.context.startKoin

class CarVolfApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Sample data signs in with any code, so it must never reach customers. Replace sampleDataModule with the
        // API's repositories before making a release.
        check(BuildConfig.DEBUG) { "There is no server yet: only debug builds can run." }
        startKoin {
            modules(appModule(AppEnvironment(sampleData = true, version = BuildConfig.VERSION_NAME)), sampleDataModule)
        }
    }
}
