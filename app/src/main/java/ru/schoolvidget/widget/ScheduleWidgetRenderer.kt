package ru.schoolvidget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import ru.schoolvidget.R
import ru.schoolvidget.data.Lesson
import ru.schoolvidget.data.ScheduleStore
import ru.schoolvidget.data.SettingsStore
import ru.schoolvidget.data.WidgetTheme
import android.graphics.Color
import ru.schoolvidget.logic.NowState
import ru.schoolvidget.logic.ScheduleEngine
import ru.schoolvidget.ui.MainActivity
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

internal object ScheduleWidgetRenderer {

    private val RU = Locale("ru")
    private val DATE_TITLE = DateTimeFormatter.ofPattern("EE · d MMM", RU)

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
        return paletteFor(settings.theme, settings.accent)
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
    ): RemoteViews {
        val model = buildModel(context, now.toLocalDate(), now)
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
        manager.updateAppWidget(widgetId, buildViews(context, layout))
    }

    private data class RowModel(
        val time: String,
        val title: String,
        val icon: Int,
        val active: Boolean,
    )

    private data class Model(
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
        val upcoming: List<String>,
    )

    private fun buildModel(context: Context, date: LocalDate, now: LocalDateTime): Model {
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
                subject = lesson.subject.title
                icon = lesson.subject.icon
                label = "до конца"
                detail = "до ${lesson.end}"
                progress = (state.progress * 100).toInt()
            }
            is NowState.BreakNow -> {
                subject = state.next.subject.title
                icon = state.next.subject.icon
                label = "до урока"
                detail = "в ${state.next.start}"
            }
            is NowState.BeforeSchool -> {
                subject = state.next.subject.title
                icon = state.next.subject.icon
                label = "до звонка"
                detail = "в ${state.next.start}"
            }
            is NowState.AfterSchool -> {
                subject = "Уроки закончились"
                icon = state.last.subject.icon
                label = "до завтра"
                detail = "последний в ${state.last.end}"
                progress = 100
                hasCountdown = false
            }
            is NowState.DayOff -> {
                subject = "Выходной"
                icon = state.next?.subject?.icon ?: R.drawable.ic_school_schedule
                label = "свободный день"
                detail = state.nextDay.format(DateTimeFormatter.ofPattern("EEEE", RU))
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
                "перемена ${java.time.Duration.between(state.lesson.end, it.start).toMinutes()} мин"
            } ?: "конец занятий"
            is NowState.BreakNow -> "перемена ${state.breakMinutes} мин"
            is NowState.AfterSchool, is NowState.DayOff -> "хорошего дня"
            else -> ""
        }

        val rows = lessons.take(ROW_COUNT).mapIndexed { index, lesson ->
            RowModel(
                time = lesson.start.toString(),
                title = lesson.subject.title,
                icon = lesson.subject.icon,
                active = index == activeIndex,
            )
        }

        return Model(
            subject = subject,
            icon = icon,
            hasCountdown = hasCountdown,
            remainingMillis = ScheduleEngine.remainingMillis(state),
            label = label,
            detail = detail,
            progress = progress,
            dateTitle = date.format(DATE_TITLE).uppercase(RU),
            nextLine = nextLesson?.let { "Далее · ${it.subject.title} ${it.start}" }
                ?: "На сегодня всё",
            footNote = footNote,
            rows = rows,
            upcoming = lessons.drop(startIndex).take(7)
                .map { "${it.start}  ${it.subject.title}" },
        )
    }

    private fun remoteOneByTwo(context: Context, model: Model, palette: Palette): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_1x2)
        views.setInt(R.id.widget_root, "setBackgroundResource", palette.background)
        views.setImageViewResource(R.id.iv_icon, model.icon)
        views.setInt(R.id.iv_icon, "setColorFilter", palette.accent)
        views.setTextViewText(R.id.tv_subject, model.subject)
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
