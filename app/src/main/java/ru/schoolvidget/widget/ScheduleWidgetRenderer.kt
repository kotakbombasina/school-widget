package ru.schoolvidget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.StringRes
import ru.schoolvidget.R
import ru.schoolvidget.data.Lesson
import ru.schoolvidget.data.ScheduleStore
import ru.schoolvidget.data.SettingsStore
import ru.schoolvidget.data.WidgetConfigStore
import ru.schoolvidget.data.WidgetMode
import ru.schoolvidget.data.WidgetTheme
import ru.schoolvidget.logic.NowState
import ru.schoolvidget.logic.ScheduleEngine
import ru.schoolvidget.ui.MainActivity
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

internal object ScheduleWidgetRenderer {

    private val locale: Locale
        get() = Locale.getDefault()

    private const val ROW_COUNT = 7

    private val rowIds = intArrayOf(
        R.id.row1, R.id.row2, R.id.row3, R.id.row4,
        R.id.row5, R.id.row6, R.id.row7,
    )
    private val timeIds = intArrayOf(
        R.id.tv_t1, R.id.tv_t2, R.id.tv_t3, R.id.tv_t4,
        R.id.tv_t5, R.id.tv_t6, R.id.tv_t7,
    )
    private val nameIds = intArrayOf(
        R.id.tv_n1, R.id.tv_n2, R.id.tv_n3, R.id.tv_n4,
        R.id.tv_n5, R.id.tv_n6, R.id.tv_n7,
    )
    private val iconIds = intArrayOf(
        R.id.iv_i1, R.id.iv_i2, R.id.iv_i3, R.id.iv_i4,
        R.id.iv_i5, R.id.iv_i6, R.id.iv_i7,
    )

    private val bindings: List<Pair<Class<*>, Int>> = listOf(
        Widget1x2Provider::class.java to R.layout.widget_1x2,
        Widget2x2Provider::class.java to R.layout.widget_2x2,
        Widget2x3Provider::class.java to R.layout.widget_2x3,
    )

    fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        bindings.forEach { (cls, layout) ->
            val component = ComponentName(context, cls)
            manager.getAppWidgetIds(component).forEach { id ->
                update(context, manager, id, layout)
            }
        }
    }

    private data class Palette(
        val background: Int,
        val text: Int,
        val soft: Int,
        val muted: Int,
        val faint: Int,
        val accent: Int,
        val rowAlpha: Int,
    )

    private fun palette(context: Context): Palette {
        val settings = SettingsStore.load(context)
        val light = when (settings.theme) {
            WidgetTheme.LIGHT -> true
            WidgetTheme.DARK -> false
            WidgetTheme.SYSTEM ->
                (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                    Configuration.UI_MODE_NIGHT_YES
        }
        return paletteFor(if (light) WidgetTheme.LIGHT else WidgetTheme.DARK, settings.accent)
    }

    private fun paletteFor(theme: WidgetTheme, accent: Int): Palette {
        return if (theme == WidgetTheme.LIGHT) {
            Palette(
                background = R.drawable.widget_bg_light,
                text = 0xFF16202E.toInt(),
                soft = 0xFF33445C.toInt(),
                muted = 0xFF66748A.toInt(),
                faint = 0xFF8A97AA.toInt(),
                accent = darken(accent, 0.62f),
                rowAlpha = 52,
            )
        } else {
            Palette(
                background = R.drawable.widget_bg_dark,
                text = 0xFFEEF2FA.toInt(),
                soft = 0xFFC9D1E0.toInt(),
                muted = 0xFF8B96AB.toInt(),
                faint = 0xFF5F6C82.toInt(),
                accent = accent,
                rowAlpha = 44,
            )
        }
    }

    private fun darken(color: Int, factor: Float): Int {
        val r = (Color.red(color) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }

    private fun activeRowColor(palette: Palette): Int {
        val r = Color.red(palette.accent)
        val g = Color.green(palette.accent)
        val b = Color.blue(palette.accent)
        return Color.argb(palette.rowAlpha, r, g, b)
    }

    fun buildViews(
        context: Context,
        layout: Int,
        now: LocalDateTime = LocalDateTime.now(),
        mode: WidgetMode = WidgetMode.NOW,
    ): RemoteViews {
        val model = buildModel(context, now.toLocalDate(), now, mode)
        val palette = palette(context)
        val views = when (layout) {
            R.layout.widget_1x2 -> remoteOneByTwo(context, model, palette)
            R.layout.widget_2x2 -> remoteTwoByTwo(context, model, palette)
            else -> remoteTwoByThree(context, model, palette)
        }
        views.setOnClickPendingIntent(R.id.widget_root, openApp(context))
        return views
    }

    private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun update(context: Context, manager: AppWidgetManager, widgetId: Int, layout: Int) {
        val mode = WidgetConfigStore.mode(context, widgetId)
        manager.updateAppWidget(widgetId, buildViews(context, layout, mode = mode))
    }

    private data class RowModel(
        val time: String,
        val title: String,
        val icon: Int,
        val active: Boolean,
    )

    private data class Model(
        val mode: WidgetMode,
        val subject: String,
        val icon: Int,
        val hasCountdown: Boolean,
        val remainingMillis: Long,
        val label: String,
        val detail: String,
        val progress: Int?,
        val dateTitle: String,
        val nextLine: String,
        val footNote: String,
        val rows: List<RowModel>,
    )

    private fun subjectTitle(context: Context, subject: ru.schoolvidget.data.Subject): String =
        context.getString(subject.titleRes)

    private fun dayShortRes(day: DayOfWeek): Int = when (day) {
        DayOfWeek.MONDAY -> R.string.day_short_monday
        DayOfWeek.TUESDAY -> R.string.day_short_tuesday
        DayOfWeek.WEDNESDAY -> R.string.day_short_wednesday
        DayOfWeek.THURSDAY -> R.string.day_short_thursday
        DayOfWeek.FRIDAY -> R.string.day_short_friday
        DayOfWeek.SATURDAY -> R.string.day_short_saturday
        DayOfWeek.SUNDAY -> R.string.day_short_sunday
    }

    private fun dateTitle(date: LocalDate): String =
        date.format(DateTimeFormatter.ofPattern("EE · d MMM", locale)).uppercase(locale)

    private fun buildModel(
        context: Context,
        date: LocalDate,
        now: LocalDateTime,
        mode: WidgetMode,
    ): Model = when (mode) {
        WidgetMode.NOW -> buildNowModel(context, date, now)
        WidgetMode.NEXT -> buildNextModel(context, date, now)
        WidgetMode.TOMORROW -> buildTomorrowModel(context, date)
    }

    private fun buildNowModel(context: Context, date: LocalDate, now: LocalDateTime): Model {
        val week = ScheduleStore.load(context)
        val lessons = week.forDate(date)
        val state = ScheduleEngine.resolve(week, date, now.toLocalTime())

        val subject: String
        val icon: Int
        val label: String
        val detail: String
        var progress: Int? = null
        var hasCountdown = true

        when (state) {
            is NowState.LessonNow -> {
                val lesson = state.lesson
                subject = subjectTitle(context, lesson.subject)
                icon = lesson.subject.icon
                label = context.getString(R.string.widget_until_end)
                detail = context.getString(R.string.widget_in_at, lesson.end)
                progress = (state.progress * 100).toInt()
            }
            is NowState.BreakNow -> {
                subject = subjectTitle(context, state.next.subject)
                icon = state.next.subject.icon
                label = context.getString(R.string.widget_until_lesson)
                detail = context.getString(R.string.widget_in_at, state.next.start)
            }
            is NowState.BeforeSchool -> {
                subject = subjectTitle(context, state.next.subject)
                icon = state.next.subject.icon
                label = context.getString(R.string.widget_until_bell)
                detail = context.getString(R.string.widget_in_at, state.next.start)
            }
            is NowState.AfterSchool -> {
                subject = context.getString(R.string.widget_lessons_over)
                icon = state.last.subject.icon
                label = context.getString(R.string.widget_until_tomorrow)
                detail = context.getString(R.string.widget_last_at, state.last.end)
                progress = 100
                hasCountdown = false
            }
            is NowState.DayOff -> {
                subject = context.getString(R.string.widget_day_off)
                icon = state.next?.subject?.icon ?: R.drawable.ic_school_schedule
                label = context.getString(R.string.widget_free_day)
                detail = state.nextDay.format(DateTimeFormatter.ofPattern("EEEE", locale))
                hasCountdown = false
            }
        }

        val activeIndex = when (state) {
            is NowState.LessonNow -> state.index - 1
            is NowState.BreakNow -> state.nextIndex - 1
            is NowState.BeforeSchool -> state.index - 1
            else -> -1
        }

        val startIndex = when (state) {
            is NowState.LessonNow -> state.index
            is NowState.BreakNow -> state.nextIndex - 1
            is NowState.BeforeSchool -> state.index - 1
            else -> lessons.size
        }
        val nextLesson: Lesson? = lessons.getOrNull(startIndex)

        val footNote = when (state) {
            is NowState.LessonNow -> nextLesson?.let {
                context.getString(
                    R.string.widget_break_minutes,
                    Duration.between(state.lesson.end, it.start).toMinutes().toInt(),
                )
            } ?: context.getString(R.string.widget_end_classes)
            is NowState.BreakNow -> context.getString(
                R.string.widget_break_minutes,
                state.breakMinutes.toInt(),
            )
            is NowState.AfterSchool, is NowState.DayOff -> context.getString(R.string.widget_good_day)
            else -> ""
        }

        val rows = lessons.take(ROW_COUNT).mapIndexed { index, lesson ->
            RowModel(
                time = lesson.start.toString(),
                title = subjectTitle(context, lesson.subject),
                icon = lesson.subject.icon,
                active = index == activeIndex,
            )
        }

        return Model(
            mode = WidgetMode.NOW,
            subject = subject,
            icon = icon,
            hasCountdown = hasCountdown,
            remainingMillis = ScheduleEngine.remainingMillis(state),
            label = label,
            detail = detail,
            progress = progress,
            dateTitle = dateTitle(date),
            nextLine = nextLesson?.let {
                context.getString(
                    R.string.widget_next_line,
                    subjectTitle(context, it.subject),
                    it.start.toString(),
                )
            } ?: context.getString(R.string.widget_all_done),
            footNote = footNote,
            rows = rows,
        )
    }

    private fun buildNextModel(context: Context, date: LocalDate, now: LocalDateTime): Model {
        val week = ScheduleStore.load(context)
        val todayLessons = week.forDate(date)
        val state = ScheduleEngine.resolve(week, date, now.toLocalTime())

        var nextLesson: Lesson? = null
        var nextDate = date
        var nextIndexInDay = 0
        var upcoming: List<Lesson> = emptyList()

        when (state) {
            is NowState.LessonNow -> {
                val idx = state.index
                if (idx < todayLessons.size) {
                    nextLesson = todayLessons[idx]
                    nextIndexInDay = idx
                    upcoming = todayLessons.drop(idx)
                } else {
                    nextDate = week.nextSchoolDay(date)
                    val list = week.forDate(nextDate)
                    nextLesson = list.firstOrNull()
                    upcoming = list
                }
            }
            is NowState.BreakNow -> {
                nextLesson = state.next
                nextIndexInDay = state.nextIndex - 1
                upcoming = todayLessons.drop(nextIndexInDay)
            }
            is NowState.BeforeSchool -> {
                nextLesson = state.next
                nextIndexInDay = state.index - 1
                upcoming = todayLessons.drop(nextIndexInDay)
            }
            is NowState.AfterSchool, is NowState.DayOff -> {
                nextDate = when (state) {
                    is NowState.DayOff -> state.nextDay
                    else -> week.nextSchoolDay(date)
                }
                val list = week.forDate(nextDate)
                nextLesson = list.firstOrNull()
                upcoming = list
            }
        }

        val hasNext = nextLesson != null
        val sameDay = nextDate == date
        val remaining = if (sameDay && nextLesson != null) {
            Duration.between(now.toLocalTime(), nextLesson.start).toMillis().coerceAtLeast(0L)
        } else 0L
        val hasCountdown = sameDay && hasNext && remaining > 0

        val subject = if (nextLesson != null) {
            subjectTitle(context, nextLesson.subject)
        } else {
            context.getString(R.string.widget_no_lessons)
        }
        val icon = nextLesson?.subject?.icon ?: R.drawable.ic_school_schedule
        val label = if (hasNext) {
            context.getString(R.string.widget_until_lesson)
        } else {
            context.getString(R.string.widget_free_day)
        }
        val detail = if (nextLesson == null) {
            ""
        } else if (sameDay) {
            context.getString(R.string.widget_in_at, nextLesson.start)
        } else {
            context.getString(R.string.widget_in_at, nextLesson.start) + " · " +
                context.getString(dayShortRes(nextDate.dayOfWeek))
        }

        val rows = upcoming.take(ROW_COUNT).mapIndexed { index, lesson ->
            RowModel(
                time = lesson.start.toString(),
                title = subjectTitle(context, lesson.subject),
                icon = lesson.subject.icon,
                active = index == 0,
            )
        }

        val nextLine = when {
            nextLesson == null -> context.getString(R.string.widget_all_done)
            sameDay -> context.getString(R.string.widget_today_at, nextLesson.start)
            else -> context.getString(
                R.string.widget_next_day_at,
                nextDate.format(DateTimeFormatter.ofPattern("EEEE", locale)),
                nextLesson.start.toString(),
            )
        }

        val dayName = nextDate.format(DateTimeFormatter.ofPattern("EEEE", locale))

        return Model(
            mode = WidgetMode.NEXT,
            subject = subject,
            icon = icon,
            hasCountdown = hasCountdown,
            remainingMillis = remaining,
            label = label,
            detail = detail,
            progress = null,
            dateTitle = dateTitle(nextDate),
            nextLine = nextLine,
            footNote = if (hasNext && !sameDay) dayName else "",
            rows = rows,
        )
    }

    private fun buildTomorrowModel(context: Context, date: LocalDate): Model {
        val week = ScheduleStore.load(context)
        val tomorrow = date.plusDays(1)
        val lessons = week.forDate(tomorrow)
        val first = lessons.firstOrNull()
        val hasLessons = lessons.isNotEmpty()

        val subject = if (first != null) {
            subjectTitle(context, first.subject)
        } else {
            context.getString(R.string.widget_tomorrow_no_lessons)
        }
        val icon = first?.subject?.icon ?: R.drawable.ic_school_schedule
        val detail = if (first != null) {
            context.getString(R.string.widget_first_at, first.start)
        } else {
            ""
        }
        val rows = lessons.take(ROW_COUNT).map { lesson ->
            RowModel(
                time = lesson.start.toString(),
                title = subjectTitle(context, lesson.subject),
                icon = lesson.subject.icon,
                active = false,
            )
        }
        val nextLine = if (hasLessons) {
            context.getString(R.string.widget_tomorrow_lessons_count, lessons.size)
        } else {
            context.getString(R.string.widget_tomorrow_no_lessons)
        }

        return Model(
            mode = WidgetMode.TOMORROW,
            subject = subject,
            icon = icon,
            hasCountdown = false,
            remainingMillis = 0L,
            label = context.getString(R.string.widget_tomorrow_label),
            detail = detail,
            progress = null,
            dateTitle = dateTitle(tomorrow),
            nextLine = nextLine,
            footNote = tomorrow.format(DateTimeFormatter.ofPattern("EEEE", locale)),
            rows = rows,
        )
    }

    private fun remoteOneByTwo(context: Context, model: Model, palette: Palette): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_1x2)
        views.setInt(R.id.widget_root, "setBackgroundResource", palette.background)
        views.setImageViewResource(R.id.iv_icon, model.icon)
        views.setInt(R.id.iv_icon, "setColorFilter", palette.accent)
        val subjectText = if (model.mode != WidgetMode.NOW && !model.hasCountdown && model.detail.isNotEmpty()) {
            "${model.subject} · ${model.detail}"
        } else {
            model.subject
        }
        views.setTextViewText(R.id.tv_subject, subjectText)
        views.setTextColor(R.id.tv_subject, palette.text)
        setCountdown(views, R.id.chrono, model, palette)
        return views
    }

    private fun remoteTwoByTwo(context: Context, model: Model, palette: Palette): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_2x2)
        views.setInt(R.id.widget_root, "setBackgroundResource", palette.background)
        views.setImageViewResource(R.id.iv_icon, model.icon)
        views.setInt(R.id.iv_icon, "setColorFilter", palette.accent)
        views.setTextViewText(R.id.tv_subject, model.subject)
        views.setTextColor(R.id.tv_subject, palette.text)
        views.setTextViewText(R.id.tv_label, model.label)
        views.setTextColor(R.id.tv_label, palette.muted)
        views.setTextViewText(R.id.tv_next, model.nextLine)
        views.setTextColor(R.id.tv_next, palette.faint)
        setCountdown(views, R.id.chrono, model, palette)
        model.progress?.let { views.setProgressBar(R.id.pb, 100, it, false) }
        views.setViewVisibility(R.id.pb, if (model.progress != null) View.VISIBLE else View.INVISIBLE)
        return views
    }

    private fun remoteTwoByThree(context: Context, model: Model, palette: Palette): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_2x3)
        views.setInt(R.id.widget_root, "setBackgroundResource", palette.background)
        views.setTextViewText(R.id.tv_date, model.dateTitle)
        views.setTextColor(R.id.tv_date, palette.muted)
        views.setTextViewText(R.id.tv_subject, model.subject)
        views.setTextColor(R.id.tv_subject, palette.text)
        views.setTextViewText(R.id.tv_label, "${model.label} · ${model.detail}")
        views.setTextColor(R.id.tv_label, palette.muted)
        views.setTextViewText(R.id.tv_next, model.footNote)
        views.setTextColor(R.id.tv_next, palette.faint)
        setCountdown(views, R.id.chrono, model, palette)
        model.progress?.let { views.setProgressBar(R.id.pb, 100, it, false) }
        views.setViewVisibility(R.id.pb, if (model.progress != null) View.VISIBLE else View.INVISIBLE)

        for (index in 0 until ROW_COUNT) {
            val row = model.rows.getOrNull(index)
            if (row == null) {
                views.setViewVisibility(rowIds[index], View.GONE)
                continue
            }
            views.setViewVisibility(rowIds[index], View.VISIBLE)
            views.setTextViewText(timeIds[index], row.time)
            views.setTextViewText(nameIds[index], row.title)
            views.setImageViewResource(iconIds[index], row.icon)
            views.setTextColor(timeIds[index], if (row.active) palette.accent else palette.muted)
            views.setTextColor(nameIds[index], if (row.active) palette.accent else palette.text)
            views.setInt(
                iconIds[index],
                "setColorFilter",
                if (row.active) palette.accent else palette.muted,
            )
            views.setInt(
                rowIds[index],
                "setBackgroundColor",
                if (row.active) activeRowColor(palette) else Color.TRANSPARENT,
            )
        }
        return views
    }

    // Пасхалка 2 из 3. Удачи в поисках!
    private fun setCountdown(views: RemoteViews, id: Int, model: Model, palette: Palette) {
        views.setTextColor(id, palette.accent)
        if (model.hasCountdown && model.remainingMillis > 0) {
            views.setChronometerCountDown(id, true)
            views.setChronometer(
                id,
                SystemClock.elapsedRealtime() + model.remainingMillis,
                null,
                true,
            )
            views.setViewVisibility(id, View.VISIBLE)
        } else {
            views.setViewVisibility(id, View.GONE)
        }
    }
}
