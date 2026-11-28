package io.github.jqssun.gpssetter.ui

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.MenuItem
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.preference.DropDownPreference
import androidx.preference.EditTextPreference
import androidx.preference.PreferenceDataStore
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SwitchPreferenceCompat
import io.github.jqssun.gpssetter.databinding.ActivitySettingsBinding
import io.github.jqssun.gpssetter.utils.JoystickService
import io.github.jqssun.gpssetter.utils.PrefManager
import io.github.jqssun.gpssetter.utils.ext.showToast

class ActivitySettings : AppCompatActivity() {
    private val binding by lazy { ActivitySettingsBinding.inflate(layoutInflater) }

    class SettingPreferenceDataStore : PreferenceDataStore() {
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = when (key) {
            "system_hooked" -> PrefManager.isSystemHooked
            "random_position" -> PrefManager.isRandomPosition
            "update_enabled" -> PrefManager.isUpdateEnabled
            "joystick_enabled" -> PrefManager.isJoystickEnabled
            else -> defValue
        }

        override fun putBoolean(key: String?, value: Boolean) {
            when (key) {
                "system_hooked" -> PrefManager.isSystemHooked = value
                "random_position" -> PrefManager.isRandomPosition = value
                "update_enabled" -> PrefManager.isUpdateEnabled = value
                "joystick_enabled" -> PrefManager.isJoystickEnabled = value
            }
        }

        override fun getString(key: String?, defValue: String?): String? = when (key) {
            "accuracy_level" -> PrefManager.accuracy
            "map_type" -> PrefManager.mapType.toString()
            "dark_theme" -> PrefManager.darkTheme.toString()
            else -> defValue
        }

        override fun putString(key: String?, value: String?) {
            when (key) {
                "accuracy_level" -> PrefManager.accuracy = value ?: "10"
                "map_type" -> PrefManager.mapType = value?.toIntOrNull() ?: 1
                "dark_theme" -> PrefManager.darkTheme = value?.toIntOrNull()
                    ?: AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(io.github.jqssun.gpssetter.R.id.settings_container, SettingsPreferenceFragment())
                .commit()
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    class SettingsPreferenceFragment : PreferenceFragmentCompat() {
        override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
            preferenceManager.preferenceDataStore = SettingPreferenceDataStore()
            setPreferencesFromResource(io.github.jqssun.gpssetter.R.xml.preferences, rootKey)

            findPreference<EditTextPreference>("accuracy_level")?.apply {
                summary = "${PrefManager.accuracy} m"
                setOnBindEditTextListener { editText ->
                    editText.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                }
                setOnPreferenceChangeListener { preference, newValue ->
                    val value = newValue.toString().replace(',', '.').toFloatOrNull()
                    if (value == null || !value.isFinite() || value !in 0.1f..10_000f) {
                        requireContext().showToast(getString(io.github.jqssun.gpssetter.R.string.enter_valid_input))
                        false
                    } else {
                        preference.summary = "$value m"
                        true
                    }
                }
            }

            findPreference<DropDownPreference>("dark_theme")?.setOnPreferenceChangeListener { _, newValue ->
                val mode = newValue.toString().toIntOrNull() ?: return@setOnPreferenceChangeListener false
                if (PrefManager.darkTheme != mode) AppCompatDelegate.setDefaultNightMode(mode)
                true
            }

            findPreference<SwitchPreferenceCompat>("joystick_enabled")?.setOnPreferenceChangeListener { _, newValue ->
                val enabled = newValue as Boolean
                if (!enabled) {
                    requireContext().stopService(Intent(requireContext(), JoystickService::class.java))
                    return@setOnPreferenceChangeListener true
                }
                if (!PrefManager.isStarted) {
                    requireContext().showToast(getString(io.github.jqssun.gpssetter.R.string.joystick_requires_location))
                    return@setOnPreferenceChangeListener false
                }
                if (!Settings.canDrawOverlays(requireContext())) {
                    requireContext().showToast(getString(io.github.jqssun.gpssetter.R.string.overlay_permission_required))
                    runCatching {
                        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                            data = Uri.parse("package:${requireContext().packageName}")
                        })
                    }
                    return@setOnPreferenceChangeListener false
                }
                requireContext().startService(Intent(requireContext(), JoystickService::class.java))
                true
            }
        }

        override fun onResume() {
            super.onResume()
            findPreference<SwitchPreferenceCompat>("joystick_enabled")?.apply {
                isChecked = PrefManager.isJoystickEnabled && JoystickService.isRunning
                summary = getString(
                    if (isChecked) io.github.jqssun.gpssetter.R.string.joystick_enabled
                    else io.github.jqssun.gpssetter.R.string.enable_joystick_summary,
                )
            }
        }
    }
}
