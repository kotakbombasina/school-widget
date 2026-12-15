package ru.schoolvidget.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.annotation.StringRes
import ru.schoolvidget.R
import ru.schoolvidget.data.WidgetConfigStore
import ru.schoolvidget.data.WidgetMode

data class WidgetInstance(
    val id: Int,
    val layout: Int,
    @StringRes val sizeRes: Int,
    val mode: WidgetMode,
)

object WidgetInstances {

    private val providers: List<Triple<Class<*>, Int, Int>> = listOf(
        Triple(Widget1x2Provider::class.java, R.layout.widget_1x2, R.string.widget_size_1x2),
        Triple(Widget2x2Provider::class.java, R.layout.widget_2x2, R.string.widget_size_2x2),
        Triple(Widget2x3Provider::class.java, R.layout.widget_2x3, R.string.widget_size_2x3),
    )

    fun list(context: Context): List<WidgetInstance> {
        val manager = AppWidgetManager.getInstance(context)
        return providers.flatMap { (cls, layout, sizeRes) ->
            manager.getAppWidgetIds(ComponentName(context, cls)).map { id ->
                WidgetInstance(
                    id = id,
                    layout = layout,
                    sizeRes = sizeRes,
                    mode = WidgetConfigStore.mode(context, id),
                )
            }
        }
    }

    fun update(context: Context, instance: WidgetInstance) {
        ScheduleWidgetRenderer.update(
            context,
            AppWidgetManager.getInstance(context),
            instance.id,
            instance.layout,
        )
    }
}
