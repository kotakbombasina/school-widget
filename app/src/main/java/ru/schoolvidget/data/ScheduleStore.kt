package ru.schoolvidget.data

import android.content.Context

object ScheduleStore {

    private const val PREFS = "school_schedule"
    private const val KEY_WEEK = "week_json"

    fun load(context: Context): WeekSchedule {
        val text = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_WEEK, null)
        return text?.let { WeekSchedule.fromJson(it) } ?: WeekSchedule.default()
    }

    fun hasSaved(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).contains(KEY_WEEK)

    fun save(context: Context, week: WeekSchedule) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_WEEK, week.toJson())
            .apply()
    }

    fun reset(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_WEEK)
            .apply()
    }
}
