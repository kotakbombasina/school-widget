package ru.schoolvidget.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import ru.schoolvidget.data.ScheduleStore
import ru.schoolvidget.logic.NowState
import ru.schoolvidget.logic.ScheduleEngine
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

object WidgetRefresh {

    private const val REQUEST_CODE = 4211

    fun refreshAndSchedule(context: Context) {
        ScheduleWidgetRenderer.updateAll(context)
        scheduleBoundary(context)
    }

    // Будим виджет только на границах: конец урока, звонок, начало следующего дня.
    // Частые апдейты Android придушит, а точность внутри урока даёт Chronometer.
    fun scheduleBoundary(context: Context) {
        val now = LocalDateTime.now()
        val date = now.toLocalDate()
        val week = ScheduleStore.load(context)
        val lessons = week.forDate(date)
        val state = ScheduleEngine.resolve(week, date, now.toLocalTime())

        val target: LocalDateTime = when (state) {
            is NowState.LessonNow -> LocalDateTime.of(date, state.lesson.end)
            is NowState.BreakNow -> LocalDateTime.of(date, state.next.start)
            is NowState.BeforeSchool -> LocalDateTime.of(date, state.next.start)
            else -> {
                val nextDay: LocalDate = if (lessons.isEmpty()) {
                    week.nextSchoolDay(date)
                } else {
                    date.plusDays(1)
                }
                LocalDateTime.of(nextDay, LocalTime.of(7, 30))
            }
        }

        val triggerAt = target.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()

        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, WidgetRefreshReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            alarmManager.canScheduleExactAlarms()

        if (exactAllowed) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, WidgetRefreshReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.cancel(pendingIntent)
    }
}

class WidgetRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        WidgetRefresh.refreshAndSchedule(context)
    }
}
