package com.example.proyectofinal.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppSettings(
    val darkMode: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val autoSync: Boolean = true
)

interface AppSettingsRepository {
    val settings: StateFlow<AppSettings>
    fun updateSettings(newSettings: AppSettings)
}

class SharedPrefsAppSettingsRepository(
    context: Context
) : AppSettingsRepository {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadFromPrefs())
    override val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    override fun updateSettings(newSettings: AppSettings) {
        prefs.edit()
            .putBoolean(KEY_DARK_MODE, newSettings.darkMode)
            .putBoolean(KEY_NOTIFICATIONS, newSettings.notificationsEnabled)
            .putBoolean(KEY_AUTO_SYNC, newSettings.autoSync)
            .apply()
        _settings.value = newSettings
    }

    private fun loadFromPrefs(): AppSettings {
        return AppSettings(
            darkMode = prefs.getBoolean(KEY_DARK_MODE, false),
            notificationsEnabled = prefs.getBoolean(KEY_NOTIFICATIONS, true),
            autoSync = prefs.getBoolean(KEY_AUTO_SYNC, true)
        )
    }

    companion object {
        private const val PREFS_NAME = "app_settings_prefs"
        private const val KEY_DARK_MODE = "dark_mode"
        private const val KEY_NOTIFICATIONS = "notifications_enabled"
        private const val KEY_AUTO_SYNC = "auto_sync"
    }
}

class InMemoryAppSettingsRepository(
    initialSettings: AppSettings = AppSettings()
) : AppSettingsRepository {
    private val _settings = MutableStateFlow(initialSettings)
    override val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    override fun updateSettings(newSettings: AppSettings) {
        _settings.value = newSettings
    }
}
