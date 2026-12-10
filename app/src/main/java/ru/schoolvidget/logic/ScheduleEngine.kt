package ru.schoolvidget.logic

import ru.schoolvidget.data.Lesson
import ru.schoolvidget.data.WeekSchedule
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime

sealed interface NowState {
    val remaining: Duration

    data class LessonNow(
        val lesson: Lesson,
        val index: Int,
        val total: Int,
        override val remaining: Duration,
    ) : NowState {
        val progress: Float
            get() {
                val done = lesson.durationMinutes - remaining.toMinutes()
                return (done.toFloat() / lesson.durationMinutes.toFloat()).coerceIn(0f, 1f)
            }
    }

    data class BreakNow(
        val next: Lesson,
        val nextIndex: Int,
        val total: Int,
        override val remaining: Duration,
        val breakMinutes: Long,
    ) : NowState

    data class BeforeSchool(
        val next: Lesson,
        val index: Int,
        val total: Int,
        override val remaining: Duration,
    ) : NowState

    data class AfterSchool(
        val last: Lesson,
        val total: Int,
    ) : NowState {
        override val remaining: Duration = Duration.ZERO
    }

    data class DayOff(
        val nextDay: LocalDate,
        val next: Lesson?,
    ) : NowState {
        override val remaining: Duration = Duration.ZERO
    }
}

object ScheduleEngine {

    fun resolve(week: WeekSchedule, date: LocalDate, now: LocalTime): NowState {
        val lessons = week.forDate(date)
        if (lessons.isEmpty()) {
            val nextDay = week.nextSchoolDay(date)
            return NowState.DayOff(nextDay, week.forDate(nextDay).firstOrNull())
        }

        lessons.forEachIndexed { i, lesson ->
            if (!now.isBefore(lesson.start) && now.isBefore(lesson.end)) {
                return NowState.LessonNow(
                    lesson = lesson,
                    index = i + 1,
                    total = lessons.size,
                    remaining = Duration.between(now, lesson.end),
                )
            }
        }

        val nextIndex = lessons.indexOfFirst { now.isBefore(it.start) }
        if (nextIndex >= 0) {
            val next = lessons[nextIndex]
            val previous = lessons.getOrNull(nextIndex - 1)
            val remaining = Duration.between(now, next.start)
            return if (previous == null) {
                NowState.BeforeSchool(next, nextIndex + 1, lessons.size, remaining)
            } else {
                NowState.BreakNow(
                    next = next,
                    nextIndex = nextIndex + 1,
                    total = lessons.size,
                    remaining = remaining,
                    breakMinutes = java.time.Duration.between(previous.end, next.start).toMinutes(),
                )
            }
        }

        return NowState.AfterSchool(lessons.last(), lessons.size)
    }

    fun remainingMillis(state: NowState): Long = state.remaining.toMillis().coerceAtLeast(0L)

    fun nextLesson(state: NowState, week: WeekSchedule, date: LocalDate): Lesson? {
        val lessons = week.forDate(date)
        return when (state) {
            is NowState.LessonNow -> lessons.getOrNull(state.index)
            is NowState.BreakNow -> lessons.getOrNull(state.nextIndex)
            is NowState.BeforeSchool -> state.next
            else -> null
        }
    }
}
