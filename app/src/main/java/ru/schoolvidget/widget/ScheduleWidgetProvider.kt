package ru.schoolvidget.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import ru.schoolvidget.R
import ru.schoolvidget.data.WidgetConfigStore

abstract class BaseScheduleWidgetProvider : AppWidgetProvider() {

    protected abstract val layoutId: Int

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        appWidgetIds.forEach { id ->
            ScheduleWidgetRenderer.update(context, appWidgetManager, id, layoutId)
        }
        WidgetRefresh.scheduleBoundary(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        ScheduleWidgetRenderer.update(context, appWidgetManager, appWidgetId, layoutId)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { WidgetConfigStore.remove(context, it) }
    }

    override fun onEnabled(context: Context) {
        WidgetRefresh.refreshAndSchedule(context)
    }

    override fun onDisabled(context: Context) {
        WidgetRefresh.cancel(context)
    }
}

class Widget1x2Provider : BaseScheduleWidgetProvider() {
    override val layoutId: Int = R.layout.widget_1x2
}

class Widget2x2Provider : BaseScheduleWidgetProvider() {
    override val layoutId: Int = R.layout.widget_2x2
}

class Widget2x3Provider : BaseScheduleWidgetProvider() {
    override val layoutId: Int = R.layout.widget_2x3
}
