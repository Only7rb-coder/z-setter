package com.maroroot.zsetter.xposed

import de.robv.android.xposed.XSharedPreferences
import com.maroroot.zsetter.BuildConfig

class Xshare {
    private val preferences = XSharedPreferences(
        BuildConfig.APPLICATION_ID,
        "${BuildConfig.APPLICATION_ID}_prefs",
    )

    data class Snapshot(
        val isStarted: Boolean,
        val latitude: Double,
        val longitude: Double,
        val isHookedSystem: Boolean,
        val isRandomPosition: Boolean,
        val accuracy: String,
    )

    fun isPreferenceFileReadable(): Boolean = runCatching { preferences.file.canRead() }.getOrDefault(false)

    /** Reload once so every value in a location update comes from the same generation. */
    fun snapshot(): Snapshot {
        preferences.reload()
        return Snapshot(
            isStarted = preferences.getBoolean("start", false),
            latitude = preferences.readDouble("latitude", 40.7128),
            longitude = preferences.readDouble("longitude", -74.0060),
            isHookedSystem = preferences.getBoolean("system_hooked", false),
            isRandomPosition = preferences.getBoolean("random_position", false),
            accuracy = preferences.getString("accuracy_level", "10") ?: "10",
        )
    }

    private fun XSharedPreferences.readDouble(key: String, defaultValue: Double): Double {
        val value = when (val stored = all[key]) {
            is Number -> stored.toDouble()
            is String -> stored.toDoubleOrNull()
            else -> null
        } ?: defaultValue
        return if (value.isFinite()) value else defaultValue
    }
}
