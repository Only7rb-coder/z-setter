package com.maroroot.zsetter.utils

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate
import com.maroroot.zsetter.BuildConfig
import com.maroroot.zsetter.gsApp

@SuppressLint("WorldReadableFiles")
object PrefManager {
    private const val START = "start"
    private const val LATITUDE = "latitude"
    private const val LONGITUDE = "longitude"
    private const val HOOKED_SYSTEM = "system_hooked"
    private const val RANDOM_POSITION = "random_position"
    private const val ACCURACY_SETTING = "accuracy_level"
    private const val MAP_TYPE = "map_type"
    private const val DARK_THEME = "dark_theme"
    private const val DISABLE_UPDATE = "update_disabled"
    private const val ENABLE_UPDATE = "update_enabled"
    private const val ENABLE_JOYSTICK = "joystick_enabled"

    private var preferenceSharingAvailable = true

    val isPreferenceSharingAvailable: Boolean
        get() {
            pref
            return preferenceSharingAvailable
        }

    private val pref: SharedPreferences by lazy {
        val prefsFile = "${BuildConfig.APPLICATION_ID}_prefs"
        try {
            @Suppress("DEPRECATION")
            gsApp.getSharedPreferences(prefsFile, Context.MODE_WORLD_READABLE)
        } catch (_: SecurityException) {
            preferenceSharingAvailable = false
            gsApp.getSharedPreferences(prefsFile, Context.MODE_PRIVATE)
        }
    }

    val isStarted: Boolean
        get() = pref.getBoolean(START, false)

    val getLat: Double
        get() = readDouble(LATITUDE, 40.7128)

    val getLng: Double
        get() = readDouble(LONGITUDE, -74.0060)

    var isSystemHooked: Boolean
        get() = pref.getBoolean(HOOKED_SYSTEM, false)
        set(value) = pref.edit().putBoolean(HOOKED_SYSTEM, value).apply()

    var isRandomPosition: Boolean
        get() = pref.getBoolean(RANDOM_POSITION, false)
        set(value) = pref.edit().putBoolean(RANDOM_POSITION, value).apply()

    var accuracy: String
        get() = pref.getString(ACCURACY_SETTING, "10") ?: "10"
        set(value) = pref.edit().putString(ACCURACY_SETTING, value).apply()

    var mapType: Int
        get() = pref.getInt(MAP_TYPE, 1)
        set(value) = pref.edit().putInt(MAP_TYPE, value).apply()

    var darkTheme: Int
        get() = pref.getInt(DARK_THEME, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        set(value) = pref.edit().putInt(DARK_THEME, value).apply()

    var isUpdateEnabled: Boolean
        get() = if (pref.contains(ENABLE_UPDATE)) {
            pref.getBoolean(ENABLE_UPDATE, true)
        } else {
            !pref.getBoolean(DISABLE_UPDATE, false)
        }
        set(value) = pref.edit().putBoolean(ENABLE_UPDATE, value).apply()

    var isJoystickEnabled: Boolean
        get() = pref.getBoolean(ENABLE_JOYSTICK, false)
        set(value) = pref.edit().putBoolean(ENABLE_JOYSTICK, value).apply()

    fun update(start: Boolean, latitude: Double, longitude: Double): Boolean {
        if (!LocationCoordinates.isValid(latitude, longitude) || !isPreferenceSharingAvailable) return false
        return pref.edit()
            .putString(LATITUDE, latitude.toString())
            .putString(LONGITUDE, longitude.toString())
            .putBoolean(START, start)
            .commit()
    }

    private fun readDouble(key: String, defaultValue: Double): Double {
        val stored = pref.all[key]
        val value = when (stored) {
            is Number -> stored.toDouble()
            is String -> stored.toDoubleOrNull()
            else -> null
        } ?: defaultValue
        return if (value.isFinite()) value else defaultValue
    }
}
