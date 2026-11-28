package io.github.jqssun.gpssetter.xposed

import de.robv.android.xposed.XSharedPreferences
import io.github.jqssun.gpssetter.BuildConfig

class Xshare {
    private val preferences = XSharedPreferences(
        BuildConfig.APPLICATION_ID,
        "${BuildConfig.APPLICATION_ID}_prefs",
    )

    private fun pref(): XSharedPreferences = preferences.apply { reload() }

    val isStarted: Boolean get() = pref().getBoolean("start", false)
    val getLat: Double get() = readDouble("latitude", 40.7128)
    val getLng: Double get() = readDouble("longitude", -74.0060)
    val isHookedSystem: Boolean get() = pref().getBoolean("system_hooked", false)
    val isRandomPosition: Boolean get() = pref().getBoolean("random_position", false)
    val accuracy: String get() = pref().getString("accuracy_level", "10") ?: "10"

    private fun readDouble(key: String, defaultValue: Double): Double {
        val stored = pref().all[key]
        val value = when (stored) {
            is Number -> stored.toDouble()
            is String -> stored.toDoubleOrNull()
            else -> null
        } ?: defaultValue
        return if (value.isFinite()) value else defaultValue
    }
}
