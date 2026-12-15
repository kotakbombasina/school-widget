package ru.schoolvidget.data

import android.content.Context

enum class WidgetTheme { DARK, LIGHT }

data class AppSettings(
    val accentIndex: Int = 0,
    val theme: WidgetTheme = WidgetTheme.DARK,
    val notifications: Boolean = true,
    val onboarded: Boolean = false,
) {
    val accent: Int
        get() = ACCENTS[accentIndex.coerceIn(0, ACCENTS.lastIndex)]

    companion object {
        val ACCENTS = listOf(
            0xFF9DB4FF.toInt(),
            0xFF4C8DFF.toInt(),
            0xFF34C759.toInt(),
            0xFFFF9F0A.toInt(),
            0xFFFF6B8A.toInt(),
            0xFFA78BFA.toInt(),
            0xFF8B96AB.toInt(),
            0xFFFFFFFF.toInt(),
        )
        val ACCENT_NAMES = listOf(
            "Лаванда", "Синий", "Зелёный", "Оранжевый", "Розовый", "Фиолетовый",
            "Серый", "Белый",
        )
    }
}

object SettingsStore {

    private const val PREFS = "app_settings"
    private const val KEY_ACCENT = "accent"
    private const val KEY_THEME = "theme"
    private const val KEY_NOTIFY = "notify"
    private const val KEY_ONBOARDED = "onboarded"

    fun load(context: Context): AppSettings {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return AppSettings(
            accentIndex = prefs.getInt(KEY_ACCENT, 0),
            theme = runCatching {
                WidgetTheme.valueOf(prefs.getString(KEY_THEME, WidgetTheme.DARK.name)!!)
            }.getOrDefault(WidgetTheme.DARK),
            notifications = prefs.getBoolean(KEY_NOTIFY, true),
            onboarded = prefs.getBoolean(KEY_ONBOARDED, false),
        )
    }

    fun save(context: Context, settings: AppSettings) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_ACCENT, settings.accentIndex)
            .putString(KEY_THEME, settings.theme.name)
            .putBoolean(KEY_NOTIFY, settings.notifications)
            .putBoolean(KEY_ONBOARDED, settings.onboarded)
            .apply()
    }
}
