package com.maroroot.zsetter.utils

import android.content.Context
import android.content.SharedPreferences
import com.maroroot.zsetter.App
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class WorldReadableDeniedApp : App() {
    override fun getSharedPreferences(name: String, mode: Int): SharedPreferences {
        if (mode and Context.MODE_WORLD_READABLE != 0) throw SecurityException("World-readable mode denied")
        return super.getSharedPreferences(name, mode)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(application = WorldReadableDeniedApp::class, sdk = [27])
class PrefManagerTest {
    @Test
    fun refusesToReportOverrideSavedWhenPreferencesCannotBeShared() {
        assertFalse(PrefManager.isPreferenceSharingAvailable)
        assertFalse(PrefManager.update(true, 30.0, 31.0))
        assertFalse(PrefManager.isStarted)
    }
}
