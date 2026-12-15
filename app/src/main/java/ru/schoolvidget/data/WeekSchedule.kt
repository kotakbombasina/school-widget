package ru.schoolvidget.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

data class WeekSchedule(val days: Map<DayOfWeek, List<Lesson>>) {

    fun forDate(date: LocalDate): List<Lesson> = days[date.dayOfWeek].orEmpty()

    fun lessons(day: DayOfWeek): List<Lesson> = days[day].orEmpty()

    fun with(day: DayOfWeek, lessons: List<Lesson>): WeekSchedule {
        val sorted = lessons.sortedWith(compareBy({ it.start }, { it.end }))
        return copy(days = days + (day to sorted))
    }

    fun asText(): String {
        val names = mapOf(
            DayOfWeek.MONDAY to "Понедельник",
            DayOfWeek.TUESDAY to "Вторник",
            DayOfWeek.WEDNESDAY to "Среда",
            DayOfWeek.THURSDAY to "Четверг",
            DayOfWeek.FRIDAY to "Пятница",
            DayOfWeek.SATURDAY to "Суббота",
            DayOfWeek.SUNDAY to "Воскресенье",
        )
        return buildString {
            appendLine("Расписание уроков")
            DayOfWeek.entries.forEach { day ->
                val list = lessons(day)
                if (list.isEmpty()) return@forEach
                appendLine()
                appendLine(names.getValue(day))
                list.forEachIndexed { index, lesson ->
                    append("${index + 1}. ${lesson.start}–${lesson.end} ${lesson.subject.title}")
                    lesson.room?.let { append(" · $it") }
                    appendLine()
                }
            }
        }.trim()
    }

    fun retime(firstStart: LocalTime, lessonMinutes: Int, breakMinutes: Int): WeekSchedule {
        val newDays = days.mapValues { (_, lessons) ->
            var cursor = firstStart
            lessons.map { lesson ->
                val start = cursor
                val end = start.plusMinutes(lessonMinutes.toLong())
                cursor = end.plusMinutes(breakMinutes.toLong())
                lesson.copy(start = start, end = end)
            }
        }
        return WeekSchedule(newDays)
    }

    // Пасхалка 1 из 3. Удачи в поисках!
    fun nextSchoolDay(from: LocalDate): LocalDate {
        var date = from.plusDays(1)
        repeat(7) {
            if (days[date.dayOfWeek].orEmpty().isNotEmpty()) return date
            date = date.plusDays(1)
        }
        return date
    }

    fun toJson(): String {
        val root = JSONObject()
        days.forEach { (day, lessons) ->
            val array = JSONArray()
            lessons.forEach { lesson ->
                array.put(
                    JSONObject()
                        .put("s", lesson.subject.name)
                        .put("a", lesson.start.toString())
                        .put("b", lesson.end.toString())
                        .put("r", lesson.room ?: "")
                )
            }
            root.put(day.name, array)
        }
        return root.toString()
    }

    companion object {

        fun fromJson(text: String): WeekSchedule? = runCatching {
            val root = JSONObject(text)
            val days = DayOfWeek.entries.associateWith { day ->
                val array = root.optJSONArray(day.name) ?: JSONArray()
                (0 until array.length()).mapNotNull { index ->
                    val item = array.optJSONObject(index) ?: return@mapNotNull null
                    val subject = Subject.entries.firstOrNull { it.name == item.optString("s") }
                        ?: return@mapNotNull null
                    val start = runCatching { LocalTime.parse(item.optString("a")) }.getOrNull()
                        ?: return@mapNotNull null
                    val end = runCatching { LocalTime.parse(item.optString("b")) }.getOrNull()
                        ?: return@mapNotNull null
                    val room = item.optString("r").takeIf { it.isNotBlank() }
                    Lesson(subject, start, end, room)
                }
            }
            WeekSchedule(days)
        }.getOrNull()

        fun default(): WeekSchedule = WeekSchedule(
            mapOf(
                DayOfWeek.MONDAY to listOf(
                    Lesson(Subject.IMPORTANT_TALK, LocalTime.of(8, 30), LocalTime.of(9, 15), "каб. 3"),
                    Lesson(Subject.RUSSIAN, LocalTime.of(9, 25), LocalTime.of(10, 10), "каб. 12"),
                    Lesson(Subject.ALGEBRA, LocalTime.of(10, 25), LocalTime.of(11, 10), "каб. 8"),
                    Lesson(Subject.ENGLISH, LocalTime.of(11, 20), LocalTime.of(12, 5), "каб. 21"),
                    Lesson(Subject.HISTORY, LocalTime.of(12, 15), LocalTime.of(13, 0), "каб. 5"),
                    Lesson(Subject.PE, LocalTime.of(13, 10), LocalTime.of(13, 55), "зал"),
                ),
                DayOfWeek.TUESDAY to listOf(
                    Lesson(Subject.GEOMETRY, LocalTime.of(8, 30), LocalTime.of(9, 15), "каб. 8"),
                    Lesson(Subject.PHYSICS, LocalTime.of(9, 25), LocalTime.of(10, 10), "каб. 14"),
                    Lesson(Subject.RUSSIAN, LocalTime.of(10, 25), LocalTime.of(11, 10), "каб. 12"),
                    Lesson(Subject.BIOLOGY, LocalTime.of(11, 20), LocalTime.of(12, 5), "каб. 7"),
                    Lesson(Subject.LITERATURE, LocalTime.of(12, 15), LocalTime.of(13, 0), "каб. 12"),
                    Lesson(Subject.CHEMISTRY, LocalTime.of(13, 10), LocalTime.of(13, 55), "каб. 16"),
                    Lesson(Subject.CLASS_HOUR, LocalTime.of(14, 5), LocalTime.of(14, 50), "каб. 3"),
                ),
                DayOfWeek.WEDNESDAY to listOf(
                    Lesson(Subject.ALGEBRA, LocalTime.of(8, 30), LocalTime.of(9, 15), "каб. 8"),
                    Lesson(Subject.INFORMATICS, LocalTime.of(9, 25), LocalTime.of(10, 10), "каб. 24"),
                    Lesson(Subject.GEOGRAPHY, LocalTime.of(10, 25), LocalTime.of(11, 10), "каб. 9"),
                    Lesson(Subject.RUSSIAN, LocalTime.of(11, 20), LocalTime.of(12, 5), "каб. 12"),
                    Lesson(Subject.MUSIC, LocalTime.of(12, 15), LocalTime.of(13, 0), "каб. 18"),
                    Lesson(Subject.PE, LocalTime.of(13, 10), LocalTime.of(13, 55), "зал"),
                    Lesson(Subject.RUSSIA_HORIZONS, LocalTime.of(14, 5), LocalTime.of(14, 50), "каб. 3"),
                ),
                DayOfWeek.THURSDAY to listOf(
                    Lesson(Subject.LITERATURE, LocalTime.of(8, 30), LocalTime.of(9, 15), "каб. 12"),
                    Lesson(Subject.GEOMETRY, LocalTime.of(9, 25), LocalTime.of(10, 10), "каб. 8"),
                    Lesson(Subject.ENGLISH, LocalTime.of(10, 25), LocalTime.of(11, 10), "каб. 21"),
                    Lesson(Subject.PROBABILITY, LocalTime.of(11, 20), LocalTime.of(12, 5), "каб. 8"),
                    Lesson(Subject.OBZR, LocalTime.of(12, 15), LocalTime.of(13, 0), "каб. 4"),
                    Lesson(Subject.LABOR, LocalTime.of(13, 10), LocalTime.of(13, 55), "мастерская"),
                ),
                DayOfWeek.FRIDAY to listOf(
                    Lesson(Subject.RUSSIAN, LocalTime.of(8, 30), LocalTime.of(9, 15), "каб. 12"),
                    Lesson(Subject.HISTORY, LocalTime.of(9, 25), LocalTime.of(10, 10), "каб. 5"),
                    Lesson(Subject.ALGEBRA, LocalTime.of(10, 25), LocalTime.of(11, 10), "каб. 8"),
                    Lesson(Subject.PHYSICS, LocalTime.of(11, 20), LocalTime.of(12, 5), "каб. 14"),
                    Lesson(Subject.BIOLOGY, LocalTime.of(12, 15), LocalTime.of(13, 0), "каб. 7"),
                    Lesson(Subject.PE, LocalTime.of(13, 10), LocalTime.of(13, 55), "зал"),
                ),
                DayOfWeek.SATURDAY to listOf(
                    Lesson(Subject.GEOMETRY, LocalTime.of(8, 30), LocalTime.of(9, 15), "каб. 8"),
                    Lesson(Subject.CHEMISTRY, LocalTime.of(9, 25), LocalTime.of(10, 10), "каб. 16"),
                    Lesson(Subject.INFORMATICS, LocalTime.of(10, 25), LocalTime.of(11, 10), "каб. 24"),
                    Lesson(Subject.LITERATURE, LocalTime.of(11, 20), LocalTime.of(12, 5), "каб. 12"),
                ),
                DayOfWeek.SUNDAY to emptyList(),
            )
        )
    }
}
