package com.maroroot.zsetter

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import dagger.hilt.android.HiltAndroidApp
import com.maroroot.zsetter.utils.PrefManager
import timber.log.Timber

lateinit var gsApp: App
    private set

@HiltAndroidApp
open class App : Application() {
    override fun onCreate() {
        super.onCreate()
        gsApp = this
        if (BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())
        AppCompatDelegate.setDefaultNightMode(PrefManager.darkTheme)
        if (!PrefManager.isStarted && PrefManager.isJoystickEnabled) {
            PrefManager.isJoystickEnabled = false
        }
    }
}
