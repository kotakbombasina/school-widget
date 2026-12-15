package ru.schoolvidget.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import ru.schoolvidget.R
import ru.schoolvidget.data.ScheduleStore
import ru.schoolvidget.data.SettingsStore
import ru.schoolvidget.logic.NowState
import ru.schoolvidget.logic.ScheduleEngine
import ru.schoolvidget.ui.MainActivity
import java.time.LocalDateTime
import java.time.ZoneId

object LessonNotifier {

    private const val CHANNEL = "lesson_status"
    private const val ID = 501

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL,
                context.getString(R.string.notify_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = context.getString(R.string.notify_channel_desc)
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
            }
            context.getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    fun update(context: Context, now: LocalDateTime = LocalDateTime.now()) {
        val settings = SettingsStore.load(context)
        val manager = NotificationManagerCompat.from(context)

        if (!settings.notifications) {
            manager.cancel(ID)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val week = ScheduleStore.load(context)
        val state = ScheduleEngine.resolve(week, now.toLocalDate(), now.toLocalTime())

        val title: String
        val text: String
        val target: LocalDateTime

        when (state) {
            is NowState.LessonNow -> {
                title = context.getString(state.lesson.subject.titleRes)
                text = context.getString(R.string.notify_until_end, state.lesson.end.toString())
                target = LocalDateTime.of(now.toLocalDate(), state.lesson.end)
            }
            is NowState.BreakNow -> {
                title = context.getString(R.string.main_break)
                text = context.getString(
                    R.string.notify_next_in,
                    context.getString(state.next.subject.titleRes),
                    state.next.start.toString(),
                )
                target = LocalDateTime.of(now.toLocalDate(), state.next.start)
            }
            is NowState.BeforeSchool -> {
                title = context.getString(R.string.notify_before_school)
                text = context.getString(
                    R.string.notify_next_in,
                    context.getString(state.next.subject.titleRes),
                    state.next.start.toString(),
                )
                target = LocalDateTime.of(now.toLocalDate(), state.next.start)
            }
            else -> {
                manager.cancel(ID)
                return
            }
        }

        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_school_schedule)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(contentIntent)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setWhen(target.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
            .build()

        try {
            context.getSystemService(NotificationManager::class.java).notify(ID, notification)
        } catch (_: SecurityException) {
        }
    }

    fun cancel(context: Context) {
        NotificationManagerCompat.from(context).cancel(ID)
    }
}
