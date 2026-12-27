package io.github.brainage04.maidex.data

import android.content.Context

class AppSettingsStore(context: Context) {
    private val preferences = context.getSharedPreferences("app-settings", Context.MODE_PRIVATE)

    fun themeMode(): ThemeMode = ThemeMode.fromStored(preferences.getString(KEY_THEME_MODE, null))

    fun setThemeMode(mode: ThemeMode) {
        preferences.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    private companion object {
        const val KEY_THEME_MODE = "theme_mode"
    }
}
