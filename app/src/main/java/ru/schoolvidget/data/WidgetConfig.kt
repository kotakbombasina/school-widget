package ru.schoolvidget.data

import android.content.Context

enum class WidgetMode { NOW, NEXT, TOMORROW }

object WidgetConfigStore {

    private const val PREFS = "widget_config"
    private const val KEY_MODE = "mode_"

    fun mode(context: Context, widgetId: Int): WidgetMode {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_MODE + widgetId, null) ?: return WidgetMode.NOW
        return runCatching { WidgetMode.valueOf(raw) }.getOrDefault(WidgetMode.NOW)
    }

    fun saveMode(context: Context, widgetId: Int, mode: WidgetMode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MODE + widgetId, mode.name)
            .apply()
    }

    fun remove(context: Context, widgetId: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_MODE + widgetId)
            .apply()
    }
}
