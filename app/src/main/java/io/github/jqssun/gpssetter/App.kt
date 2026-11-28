package io.github.jqssun.gpssetter

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import dagger.hilt.android.HiltAndroidApp
import io.github.jqssun.gpssetter.utils.PrefManager
import timber.log.Timber

lateinit var gsApp: App
    private set

@HiltAndroidApp
class App : Application() {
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
