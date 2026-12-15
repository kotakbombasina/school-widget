package ru.schoolvidget.ui

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.schoolvidget.data.Lesson
import ru.schoolvidget.data.Subject
import ru.schoolvidget.data.WeekSchedule
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalTime
import java.util.Locale

data class Draft(
    val index: Int,
    val subject: Subject,
    val start: LocalTime,
    val end: LocalTime,
    val room: String,
)

private val RU = Locale("ru")

private val DAY_SHORT = mapOf(
    DayOfWeek.MONDAY to "Пн",
    DayOfWeek.TUESDAY to "Вт",
    DayOfWeek.WEDNESDAY to "Ср",
    DayOfWeek.THURSDAY to "Чт",
    DayOfWeek.FRIDAY to "Пт",
    DayOfWeek.SATURDAY to "Сб",
    DayOfWeek.SUNDAY to "Вс",
)

private val DAY_FULL = mapOf(
    DayOfWeek.MONDAY to "Понедельник",
    DayOfWeek.TUESDAY to "Вторник",
    DayOfWeek.WEDNESDAY to "Среда",
    DayOfWeek.THURSDAY to "Четверг",
    DayOfWeek.FRIDAY to "Пятница",
    DayOfWeek.SATURDAY to "Суббота",
    DayOfWeek.SUNDAY to "Воскресенье",
)

@Composable
fun EditorScreen(
    week: WeekSchedule,
    onChange: (WeekSchedule) -> Unit,
) {
    var day by remember { mutableStateOf(DayOfWeek.MONDAY) }
    var draft by remember { mutableStateOf<Draft?>(null) }
    var subjectPicker by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    var copyDayDialog by remember { mutableStateOf(false) }
    val lessons = week.lessons(day)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .padding(horizontal = 18.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { copyDayDialog = true }) {
                Text("Копировать день", color = Dim, fontSize = 13.sp)
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { confirmReset = true }) {
                Text("Сбросить", color = Dim, fontSize = 13.sp)
            }
        }

        Text(
            text = "Расписание",
            color = Ink,
            fontSize = 25.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "Изменения сохраняются сразу",
            color = Muted,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 2.dp),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DayOfWeek.entries.forEach { value ->
                val selected = value == day
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) Accent else Surface2)
                        .clickable { day = value }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = DAY_SHORT.getValue(value),
                        color = if (selected) Color(0xFF0B1020) else InkSoft,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 12.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            if (lessons.isEmpty()) {
                Text(
                    text = "В этот день уроков нет. Добавьте первый.",
                    color = Muted,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }
            lessons.forEachIndexed { index, lesson ->
                LessonEditRow(lesson = lesson) {
                    draft = Draft(
                        index = index,
                        subject = lesson.subject,
                        start = lesson.start,
                        end = lesson.end,
                        room = lesson.room.orEmpty(),
                    )
                }
            }
        }

        Button(
            onClick = {
                val lastEnd = lessons.lastOrNull()?.end ?: LocalTime.of(8, 30)
                draft = Draft(
                    index = -1,
                    subject = Subject.ALGEBRA,
                    start = lastEnd.plusMinutes(10),
                    end = lastEnd.plusMinutes(55),
                    room = "",
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
        ) {
            Text("Добавить урок", fontSize = 15.sp)
        }
    }

    val currentDraft = draft
    if (currentDraft != null && subjectPicker) {
        SubjectPickerDialog(
            selected = currentDraft.subject,
            onPick = { subject ->
                draft = currentDraft.copy(subject = subject)
                subjectPicker = false
            },
            onDismiss = { subjectPicker = false },
        )
    }

    if (currentDraft != null && !subjectPicker) {
        LessonDialog(
            draft = currentDraft,
            onPickSubject = { subjectPicker = true },
            onDraftChange = { draft = it },
            onDelete = {
                if (currentDraft.index >= 0) {
                    val list = lessons.toMutableList()
                    list.removeAt(currentDraft.index)
                    onChange(week.with(day, list))
                }
                draft = null
            },
            onDuplicate = {
                val minutes = Duration.between(currentDraft.start, currentDraft.end)
                    .toMinutes()
                    .takeIf { it > 0 } ?: 45
                val start = currentDraft.end.plusMinutes(10)
                val copy = Lesson(
                    subject = currentDraft.subject,
                    start = start,
                    end = start.plusMinutes(minutes),
                    room = currentDraft.room.trim().ifBlank { null },
                )
                onChange(week.with(day, lessons + copy))
                draft = null
            },
            onSave = {
                val safeEnd = if (currentDraft.end <= currentDraft.start) {
                    currentDraft.start.plusMinutes(45)
                } else {
                    currentDraft.end
                }
                val lesson = Lesson(
                    subject = currentDraft.subject,
                    start = currentDraft.start,
                    end = safeEnd,
                    room = currentDraft.room.trim().ifBlank { null },
                )
                val list = lessons.toMutableList()
                if (currentDraft.index >= 0 && currentDraft.index < list.size) {
                    list[currentDraft.index] = lesson
                } else {
                    list.add(lesson)
                }
                onChange(week.with(day, list))
                draft = null
            },
            onDismiss = { draft = null },
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Сбросить расписание?", color = Ink, fontSize = 18.sp) },
            text = {
                Text(
                    "Все уроки и время заменятся примером. Отменить это нельзя.",
                    color = Muted,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    onChange(WeekSchedule.default())
                }) {
                    Text("Сбросить", color = Color(0xFFFF8A80), fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Отмена", color = Dim) }
            },
            containerColor = Surface1,
        )
    }

    if (copyDayDialog) {
        AlertDialog(
            onDismissRequest = { copyDayDialog = false },
            title = { Text("Копировать день", color = Ink, fontSize = 18.sp) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = if (lessons.isEmpty()) {
                            "В «${DAY_FULL.getValue(day)}» нет уроков — копировать нечего."
                        } else {
                            "Уроки из «${DAY_FULL.getValue(day)}» заменят расписание выбранного дня."
                        },
                        color = Muted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    DayOfWeek.entries.filter { it != day }.forEach { target ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = lessons.isNotEmpty()) {
                                    onChange(week.with(target, lessons))
                                    copyDayDialog = false
                                }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = DAY_FULL.getValue(target),
                                color = InkSoft,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f),
                            )
                            if (lessons.isNotEmpty()) {
                                Text("›", color = Dim, fontSize = 18.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { copyDayDialog = false }) { Text("Закрыть", color = Dim) }
            },
            containerColor = Surface1,
        )
    }
}

@Composable
private fun LessonEditRow(lesson: Lesson, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Surface1)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${lesson.start}–${lesson.end}",
            color = Dim,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(94.dp),
        )
        Icon(
            painter = painterResource(lesson.subject.icon),
            contentDescription = null,
            tint = Accent,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = lesson.subject.title,
                color = Ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = lesson.room ?: "без кабинета",
                color = Muted,
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
private fun LessonDialog(
    draft: Draft,
    onPickSubject: () -> Unit,
    onDraftChange: (Draft) -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current

    fun pickTime(initial: LocalTime, apply: (LocalTime) -> Unit) {
        TimePickerDialog(
            context,
            { _, hour, minute -> apply(LocalTime.of(hour, minute)) },
            initial.hour,
            initial.minute,
            true,
        ).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (draft.index >= 0) "Урок №${draft.index + 1}" else "Новый урок",
                color = Ink,
                fontSize = 18.sp,
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Surface2)
                        .clickable(onClick = onPickSubject)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(draft.subject.icon),
                        contentDescription = null,
                        tint = Accent,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(draft.subject.title, color = Ink, fontSize = 14.sp)
                }

                Spacer(Modifier.height(12.dp))
                Text("Начало", color = Dim, fontSize = 11.sp)
                Text(
                    text = draft.start.toString(),
                    color = Ink,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            pickTime(draft.start) { onDraftChange(draft.copy(start = it)) }
                        }
                        .padding(vertical = 6.dp),
                )

                Text("Конец", color = Dim, fontSize = 11.sp)
                Text(
                    text = draft.end.toString(),
                    color = Ink,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            pickTime(draft.end) { onDraftChange(draft.copy(end = it)) }
                        }
                        .padding(vertical = 6.dp),
                )

                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = draft.room,
                    onValueChange = { onDraftChange(draft.copy(room = it)) },
                    label = { Text("Кабинет") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (draft.index >= 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onDuplicate, modifier = Modifier.padding(top = 4.dp)) {
                            Text("Дублировать", color = Accent, fontSize = 13.sp)
                        }
                        TextButton(onClick = onDelete, modifier = Modifier.padding(top = 4.dp)) {
                            Text("Удалить урок", color = Color(0xFFFF8A80), fontSize = 13.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSave) {
                Text("Сохранить", color = Accent, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена", color = Dim)
            }
        },
        containerColor = Surface1,
    )
}

@Composable
private fun SubjectPickerDialog(
    selected: Subject,
    onPick: (Subject) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Предмет", color = Ink, fontSize = 18.sp) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Subject.entries.forEach { subject ->
                    val active = subject == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) Accent.copy(alpha = 0.15f) else Color.Transparent)
                            .clickable { onPick(subject) }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(subject.icon),
                            contentDescription = null,
                            tint = if (active) Accent else Muted,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = subject.title,
                            color = if (active) Ink else InkSoft,
                            fontSize = 14.sp,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть", color = Dim) }
        },
        containerColor = Surface1,
    )
}
