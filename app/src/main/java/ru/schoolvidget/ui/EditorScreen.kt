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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.schoolvidget.R
import ru.schoolvidget.data.Lesson
import ru.schoolvidget.data.Subject
import ru.schoolvidget.data.WeekSchedule
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalTime

data class Draft(
    val index: Int,
    val subject: Subject,
    val start: LocalTime,
    val end: LocalTime,
    val room: String,
)

private data class OverlapSave(
    val draft: Draft,
    val lesson: Lesson,
    val conflict: Lesson,
)

private fun dayShortRes(day: DayOfWeek): Int = when (day) {
    DayOfWeek.MONDAY -> R.string.day_short_monday
    DayOfWeek.TUESDAY -> R.string.day_short_tuesday
    DayOfWeek.WEDNESDAY -> R.string.day_short_wednesday
    DayOfWeek.THURSDAY -> R.string.day_short_thursday
    DayOfWeek.FRIDAY -> R.string.day_short_friday
    DayOfWeek.SATURDAY -> R.string.day_short_saturday
    DayOfWeek.SUNDAY -> R.string.day_short_sunday
}

private fun dayFullRes(day: DayOfWeek): Int = when (day) {
    DayOfWeek.MONDAY -> R.string.day_monday
    DayOfWeek.TUESDAY -> R.string.day_tuesday
    DayOfWeek.WEDNESDAY -> R.string.day_wednesday
    DayOfWeek.THURSDAY -> R.string.day_thursday
    DayOfWeek.FRIDAY -> R.string.day_friday
    DayOfWeek.SATURDAY -> R.string.day_saturday
    DayOfWeek.SUNDAY -> R.string.day_sunday
}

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
    var applyTimeDialog by remember { mutableStateOf(false) }
    var overlapState by remember { mutableStateOf<OverlapSave?>(null) }
    val history = remember { mutableStateListOf<WeekSchedule>() }
    val lessons = week.lessons(day)

    fun pushChange(newWeek: WeekSchedule) {
        if (newWeek == week) return
        if (history.size >= 30) history.removeAt(0)
        history.add(week)
        onChange(newWeek)
    }

    fun saveLesson(lesson: Lesson, draftIndex: Int) {
        val list = lessons.toMutableList()
        if (draftIndex >= 0 && draftIndex < list.size) {
            list[draftIndex] = lesson
        } else {
            list.add(lesson)
        }
        pushChange(week.with(day, list))
    }

    val template = if (lessons.isNotEmpty()) {
        val first = lessons[0]
        val lessonMinutes = first.durationMinutes.toInt().coerceAtLeast(1)
        val breakMinutes = if (lessons.size >= 2) {
            Duration.between(first.end, lessons[1].start).toMinutes().toInt().coerceAtLeast(0)
        } else {
            10
        }
        Triple(first.start, lessonMinutes, breakMinutes)
    } else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .padding(horizontal = 18.dp, vertical = 10.dp),
    ) {
        Text(
            text = stringResource(R.string.editor_title),
            color = Ink,
            fontSize = 25.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = stringResource(R.string.editor_subtitle),
            color = Muted,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 2.dp),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = {
                    val prev = history.removeAt(history.lastIndex)
                    onChange(prev)
                },
                enabled = history.isNotEmpty(),
            ) {
                Text(
                    stringResource(R.string.editor_undo),
                    color = if (history.isNotEmpty()) Accent else Faint,
                    fontSize = 13.sp,
                )
            }
            TextButton(onClick = { copyDayDialog = true }) {
                Text(stringResource(R.string.editor_copy_day), color = Dim, fontSize = 13.sp)
            }
            TextButton(
                onClick = { applyTimeDialog = true },
                enabled = template != null,
            ) {
                Text(
                    stringResource(R.string.editor_apply_time),
                    color = if (template != null) Dim else Faint,
                    fontSize = 13.sp,
                )
            }
            TextButton(onClick = { confirmReset = true }) {
                Text(stringResource(R.string.editor_reset), color = Dim, fontSize = 13.sp)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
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
                        text = stringResource(dayShortRes(value)),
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
                    text = stringResource(R.string.editor_empty_day),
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
            Text(stringResource(R.string.editor_add_lesson), fontSize = 15.sp)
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
                    pushChange(week.with(day, list))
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
                pushChange(week.with(day, lessons + copy))
                draft = null
            },
            onMoveUp = if (currentDraft.index > 0) {
                {
                    val list = lessons.toMutableList()
                    val i = currentDraft.index
                    val neighbor = list[i - 1]
                    val current = list[i]
                    list[i - 1] = current.copy(start = neighbor.start, end = neighbor.end)
                    list[i] = neighbor.copy(start = current.start, end = current.end)
                    pushChange(week.with(day, list))
                    draft = null
                }
            } else null,
            onMoveDown = if (currentDraft.index in 0 until lessons.lastIndex) {
                {
                    val list = lessons.toMutableList()
                    val i = currentDraft.index
                    val neighbor = list[i + 1]
                    val current = list[i]
                    list[i + 1] = current.copy(start = neighbor.start, end = neighbor.end)
                    list[i] = neighbor.copy(start = current.start, end = current.end)
                    pushChange(week.with(day, list))
                    draft = null
                }
            } else null,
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
                val conflict = lessons.withIndex().firstOrNull { (index, existing) ->
                    (currentDraft.index < 0 || index != currentDraft.index) &&
                        lesson.start < existing.end && existing.start < lesson.end
                }?.value
                if (conflict != null) {
                    overlapState = OverlapSave(currentDraft, lesson, conflict)
                    draft = null
                } else {
                    saveLesson(lesson, currentDraft.index)
                    draft = null
                }
            },
            onDismiss = { draft = null },
        )
    }

    val pendingOverlap = overlapState
    if (pendingOverlap != null) {
        AlertDialog(
            onDismissRequest = {
                draft = pendingOverlap.draft
                overlapState = null
            },
            title = { Text(stringResource(R.string.editor_overlap_title), color = Ink, fontSize = 18.sp) },
            text = {
                Text(
                    stringResource(
                        R.string.editor_overlap_text,
                        pendingOverlap.conflict.subject.title,
                        pendingOverlap.conflict.start.toString(),
                        pendingOverlap.conflict.end.toString(),
                    ),
                    color = Muted,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    saveLesson(pendingOverlap.lesson, pendingOverlap.draft.index)
                    overlapState = null
                }) {
                    Text(
                        stringResource(R.string.editor_overlap_confirm),
                        color = Color(0xFFFF8A80),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    draft = pendingOverlap.draft
                    overlapState = null
                }) {
                    Text(stringResource(R.string.editor_overlap_edit), color = Dim)
                }
            },
            containerColor = Surface1,
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(stringResource(R.string.settings_reset_confirm_title), color = Ink, fontSize = 18.sp) },
            text = {
                Text(
                    stringResource(R.string.settings_reset_confirm_text),
                    color = Muted,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    pushChange(WeekSchedule.default())
                }) {
                    Text(
                        stringResource(R.string.common_reset),
                        color = Color(0xFFFF8A80),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text(stringResource(R.string.common_cancel), color = Dim)
                }
            },
            containerColor = Surface1,
        )
    }

    val currentTemplate = template
    if (applyTimeDialog && currentTemplate != null) {
        AlertDialog(
            onDismissRequest = { applyTimeDialog = false },
            title = { Text(stringResource(R.string.editor_apply_time_title), color = Ink, fontSize = 18.sp) },
            text = {
                Text(
                    stringResource(
                        R.string.editor_apply_time_text,
                        currentTemplate.first.toString(),
                        currentTemplate.second,
                        currentTemplate.third,
                    ),
                    color = Muted,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    applyTimeDialog = false
                    pushChange(
                        week.retime(
                            currentTemplate.first,
                            currentTemplate.second,
                            currentTemplate.third,
                        ),
                    )
                }) {
                    Text(
                        stringResource(R.string.editor_apply_time_confirm),
                        color = Accent,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { applyTimeDialog = false }) {
                    Text(stringResource(R.string.common_cancel), color = Dim)
                }
            },
            containerColor = Surface1,
        )
    }

    if (copyDayDialog) {
        AlertDialog(
            onDismissRequest = { copyDayDialog = false },
            title = { Text(stringResource(R.string.editor_copy_title), color = Ink, fontSize = 18.sp) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = if (lessons.isEmpty()) {
                            stringResource(R.string.editor_copy_empty, stringResource(dayFullRes(day)))
                        } else {
                            stringResource(R.string.editor_copy_hint, stringResource(dayFullRes(day)))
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
                                    pushChange(week.with(target, lessons))
                                    copyDayDialog = false
                                }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(dayFullRes(target)),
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
                TextButton(onClick = { copyDayDialog = false }) {
                    Text(stringResource(R.string.settings_dialog_close), color = Dim)
                }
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
                text = lesson.room ?: stringResource(R.string.editor_no_room),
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
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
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
                text = if (draft.index >= 0) {
                    stringResource(R.string.editor_lesson_number, draft.index + 1)
                } else {
                    stringResource(R.string.editor_new_lesson)
                },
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
                Text(stringResource(R.string.editor_start), color = Dim, fontSize = 11.sp)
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

                Text(stringResource(R.string.editor_end), color = Dim, fontSize = 11.sp)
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
                    label = { Text(stringResource(R.string.editor_room)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (draft.index >= 0) {
                    if (onMoveUp != null || onMoveDown != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (onMoveUp != null) {
                                TextButton(onClick = onMoveUp, modifier = Modifier.padding(top = 4.dp)) {
                                    Text(
                                        stringResource(R.string.editor_move_up),
                                        color = Accent,
                                        fontSize = 13.sp,
                                    )
                                }
                            }
                            if (onMoveDown != null) {
                                TextButton(onClick = onMoveDown, modifier = Modifier.padding(top = 4.dp)) {
                                    Text(
                                        stringResource(R.string.editor_move_down),
                                        color = Accent,
                                        fontSize = 13.sp,
                                    )
                                }
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onDuplicate, modifier = Modifier.padding(top = 4.dp)) {
                            Text(
                                stringResource(R.string.editor_duplicate),
                                color = Accent,
                                fontSize = 13.sp,
                            )
                        }
                        TextButton(onClick = onDelete, modifier = Modifier.padding(top = 4.dp)) {
                            Text(
                                stringResource(R.string.editor_delete),
                                color = Color(0xFFFF8A80),
                                fontSize = 13.sp,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSave) {
                Text(
                    stringResource(R.string.editor_save),
                    color = Accent,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel), color = Dim)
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
        title = { Text(stringResource(R.string.editor_subject), color = Ink, fontSize = 18.sp) },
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
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_dialog_close), color = Dim)
            }
        },
        containerColor = Surface1,
    )
}
