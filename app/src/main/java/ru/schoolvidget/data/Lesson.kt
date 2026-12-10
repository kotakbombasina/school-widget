package ru.schoolvidget.data

import java.time.Duration
import java.time.LocalTime

data class Lesson(
    val subject: Subject,
    val start: LocalTime,
    val end: LocalTime,
    val room: String? = null,
) {
    val durationMinutes: Long = Duration.between(start, end).toMinutes()

    fun timeRange(): String = "%s – %s".format(start.toString(), end.toString())
}
