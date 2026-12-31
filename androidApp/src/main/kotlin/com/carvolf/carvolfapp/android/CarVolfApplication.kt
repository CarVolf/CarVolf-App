package com.carvolf.carvolfapp.android

import android.app.Application
import com.carvolf.carvolfapp.app.AppEnvironment
import com.carvolf.carvolfapp.app.Phone
import com.carvolf.carvolfapp.app.apiDataModule
import com.carvolf.carvolfapp.app.appModule
import com.carvolf.carvolfapp.app.sampleDataModule
import org.koin.core.context.startKoin

class CarVolfApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val api = BuildConfig.CUSTOMER_API_BASE_URL
        // Sample data signs in with any code, so it must never reach customers. The build refuses this too.
        check(BuildConfig.DEBUG || api.startsWith("https://")) { "A release needs the live address of the customer API." }
        val version = BuildConfig.VERSION_NAME
        val activities = ActivityTracker().also(::registerActivityLifecycleCallbacks)
        val phone = Phone(KeystoreFingerprintKey(this, activities), CredentialPasswordSaver(activities))
        startKoin {
            modules(
                appModule(AppEnvironment(sampleData = api.isEmpty(), version = version), phone),
                if (api.isEmpty()) sampleDataModule else apiDataModule(api, "CarVolfApp/$version (Android)") { KeystoreTokenStore(this@CarVolfApplication) },
            )
        }
    }
}
