package ru.schoolvidget.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import android.app.Activity
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import ru.schoolvidget.data.AppSettings
import ru.schoolvidget.data.SettingsStore
import ru.schoolvidget.data.WidgetTheme
import ru.schoolvidget.notify.LessonNotifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import ru.schoolvidget.R
import ru.schoolvidget.data.Lesson
import ru.schoolvidget.data.ScheduleStore
import ru.schoolvidget.data.WeekSchedule
import ru.schoolvidget.widget.WidgetRefresh
import ru.schoolvidget.logic.NowState
import ru.schoolvidget.logic.ScheduleEngine
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val RU = Locale("ru")
private val CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss")
private val DAY_NAME = DateTimeFormatter.ofPattern("EEEE", RU)
private val DATE_SHORT = DateTimeFormatter.ofPattern("d MMMM", RU)

private enum class Screen { SCHEDULE, EDITOR, SETTINGS, ONBOARDING }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        LessonNotifier.ensureChannel(this)
        val forceOnboarding = intent?.getBooleanExtra("force_onboarding", false) == true
        setContent {
            val context = LocalContext.current
            var week by remember { mutableStateOf(ScheduleStore.load(context)) }
            var settings by remember { mutableStateOf(SettingsStore.load(context)) }

            val light = settings.theme == WidgetTheme.LIGHT
            val view = LocalView.current
            LaunchedEffect(light) {
                val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = light
                controller.isAppearanceLightNavigationBars = light
            }

            SchoolVidgetTheme(
                accent = settings.accent,
                light = light,
            ) {
                var screen by remember {
                    mutableStateOf(
                        if (!forceOnboarding && (settings.onboarded || ScheduleStore.hasSaved(context))) {
                            Screen.SCHEDULE
                        } else {
                            Screen.ONBOARDING
                        },
                    )
                }

                val permissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission(),
                ) { }

                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        settings.notifications &&
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    LessonNotifier.update(context)
                }

                LaunchedEffect(screen) {
                    if (screen == Screen.SCHEDULE) {
                        WidgetRefresh.refreshAndSchedule(context)
                        LessonNotifier.update(context)
                    }
                }

                val applySettings: (AppSettings) -> Unit = { updated ->
                    settings = updated
                    SettingsStore.save(context, updated)
                    WidgetRefresh.refreshAndSchedule(context)
                    LessonNotifier.update(context)
                }

                Box(modifier = Modifier.fillMaxSize().background(Bg)) {
                Scaffold(
                    containerColor = Color.Transparent,
                    bottomBar = {
                        if (screen != Screen.ONBOARDING) {
                            BottomBar(
                                current = screen,
                                accent = settings.accent,
                                onSelect = { screen = it },
                            )
                        }
                    },
                ) { innerPadding ->
                    Column(modifier = Modifier.padding(innerPadding)) {
                        when (screen) {
                            Screen.ONBOARDING -> OnboardingScreen(
                                onDone = { start, lessonMinutes, breakMinutes ->
                                    val fresh = WeekSchedule.default()
                                        .retime(start, lessonMinutes, breakMinutes)
                                    week = fresh
                                    ScheduleStore.save(context, fresh)
                                    applySettings(settings.copy(onboarded = true))
                                    screen = Screen.SCHEDULE
                                },
                                onSkip = {
                                    applySettings(settings.copy(onboarded = true))
                                    screen = Screen.SCHEDULE
                                },
                            )

                            Screen.EDITOR -> EditorScreen(
                                week = week,
                                onChange = {
                                    week = it
                                    ScheduleStore.save(context, it)
                                    WidgetRefresh.refreshAndSchedule(context)
                                    LessonNotifier.update(context)
                                },
                            )

                            Screen.SETTINGS -> SettingsScreen(
                                settings = settings,
                                week = week,
                                onChange = { applySettings(it) },
                                onImport = { imported ->
                                    week = imported
                                    ScheduleStore.save(context, imported)
                                    WidgetRefresh.refreshAndSchedule(context)
                                    LessonNotifier.update(context)
                                },
                                onOpenEditor = { screen = Screen.EDITOR },
                                onResetSchedule = {
                                    ScheduleStore.reset(context)
                                    week = ScheduleStore.load(context)
                                    WidgetRefresh.refreshAndSchedule(context)
                                    LessonNotifier.update(context)
                                },
                            )

                            Screen.SCHEDULE -> ScheduleScreen(week = week)
                        }
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun ScheduleScreen(week: WeekSchedule) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(1000)
        }
    }

    var weekMode by remember { mutableStateOf(false) }

    val date = now.toLocalDate()
    val lessons = remember(week, date) { week.forDate(date) }
    val state = ScheduleEngine.resolve(week, date, now.toLocalTime())
    val next = ScheduleEngine.nextLesson(state, week, date)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Surface1, Bg)),
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Header(now = now, date = date)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ViewTab("Сегодня", !weekMode) { weekMode = false }
            ViewTab("Неделя", weekMode) { weekMode = true }
        }

        if (weekMode) {
            WeekScreen(week = week, today = date)
            return@Column
        }

        val nextIndex = if (next != null) lessons.indexOf(next) else -1
        val breakBefore = if (nextIndex > 0) {
            java.time.Duration.between(lessons[nextIndex - 1].end, next!!.start).toMinutes()
        } else null
        HeroCard(state = state, next = next, breakBefore = breakBefore)

        if (lessons.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Расписание",
                    color = Dim,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.6.sp,
                    modifier = Modifier.weight(1f),
                )

            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                lessons.forEachIndexed { index, lesson ->
                    if (index > 0) {
                        BreakRow(
                            minutes = java.time.Duration.between(lessons[index - 1].end, lesson.start).toMinutes(),
                        )
                    }
                    LessonRow(
                        lesson = lesson,
                        number = index + 1,
                        isNow = state is NowState.LessonNow && state.lesson === lesson,
                        isPast = state.let {
                            it is NowState.LessonNow && index + 1 < it.index ||
                                it is NowState.BreakNow && index + 1 < it.nextIndex ||
                                it is NowState.BeforeSchool
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun Header(now: LocalDateTime, date: LocalDate) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Сегодня",
                color = Dim,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.6.sp,
            )
            Text(
                text = "${date.format(DAY_NAME)}, ${date.format(DATE_SHORT)}",
                color = Ink,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Text(
            text = now.format(CLOCK),
            color = Accent,
            fontSize = 26.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun HeroCard(state: NowState, next: Lesson?, breakBefore: Long?) {
    val title: String
    val subtitle: String
    val icon: Int
    val countdown: String
    val label: String
    val progress: Float?

    when (state) {
        is NowState.LessonNow -> {
            title = state.lesson.subject.title
            subtitle = buildString {
                append(state.lesson.timeRange())
                state.lesson.room?.let { append(" · ").append(it) }
            }
            icon = state.lesson.subject.icon
            countdown = formatRemaining(state.remaining.toSeconds())
            label = "мин до конца"
            progress = state.progress
        }
        is NowState.BreakNow -> {
            title = "Перемена"
            subtitle = "Следующий — ${state.next.subject.title} в ${state.next.start}"
            icon = state.next.subject.icon
            countdown = formatRemaining(state.remaining.toSeconds())
            label = "мин до урока"
            progress = null
        }
        is NowState.BeforeSchool -> {
            title = "Скоро начало"
            subtitle = "Первый урок — ${state.next.subject.title}"
            icon = state.next.subject.icon
            countdown = formatRemaining(state.remaining.toSeconds())
            label = "мин до звонка"
            progress = null
        }
        is NowState.AfterSchool -> {
            title = "Уроки закончились"
            subtitle = "Последний — ${state.last.subject.title}"
            icon = state.last.subject.icon
            countdown = "—"
            label = "до завтра"
            progress = null
        }
        is NowState.DayOff -> {
            title = "Сегодня выходной"
            subtitle = state.next?.let { "Ближайший урок — ${it.subject.title}" } ?: "Отдыхаем"
            icon = state.next?.subject?.icon ?: 0
            countdown = "—"
            label = "свободный день"
            progress = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Surface1)
            .border(1.dp, Surface2, RoundedCornerShape(26.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Accent.copy(alpha = 0.28f), Accent.copy(alpha = 0.10f)),
                        ),
                    )
                    .border(1.dp, Accent.copy(alpha = 0.24f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (icon != 0) {
                    Icon(
                        painter = painterResource(icon),
                        contentDescription = null,
                        tint = Accent,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = Muted, fontSize = 12.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = countdown,
                    color = Accent,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(label, color = Dim, fontSize = 11.sp)
            }
        }

        val barProgress = progress
        if (barProgress != null) {
            LinearProgressIndicator(
                progress = { barProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp)),
                color = Accent,
                trackColor = Surface2,
            )
        }

        if (next != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Далее · ", color = Dim, fontSize = 12.sp)
                Text(
                    next.subject.title,
                    color = InkSoft,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.width(6.dp))
                Text(next.start.toString(), color = Dim, fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                if (breakBefore != null) {
                    Text("перемена $breakBefore мин", color = Faint, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun LessonRow(lesson: Lesson, number: Int, isNow: Boolean, isPast: Boolean) {
    val alpha = if (isPast) 0.45f else 1f
    val background = if (isNow) Accent.copy(alpha = 0.15f) else Color.Transparent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .then(
                if (isNow) {
                    Modifier.border(1.dp, Accent.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = lesson.start.toString(),
            color = if (isNow) Accent else Dim,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(46.dp),
        )
        Icon(
            painter = painterResource(lesson.subject.icon),
            contentDescription = null,
            tint = if (isNow) Accent else Muted,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = lesson.subject.title,
                color = if (isNow) Ink else InkSoft.copy(alpha = alpha),
                fontSize = 14.5.sp,
                fontWeight = if (isNow) FontWeight.SemiBold else FontWeight.Normal,
            )
            Text(
                text = buildString {
                    append("${number}-й · ${lesson.timeRange()}")
                    lesson.room?.let { append(" · ").append(it) }
                },
                color = Muted.copy(alpha = alpha),
                fontSize = 10.5.sp,
            )
        }
        if (isNow) {
            Text("сейчас", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun BreakRow(minutes: Long) {
    Row(
        modifier = Modifier.padding(start = 58.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("перемена $minutes мин", color = Faint, fontSize = 10.sp, letterSpacing = 0.4.sp)
    }
}

private fun formatRemaining(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val minutes = safe / 60
    val seconds = safe % 60
    return "%02d:%02d".format(minutes, seconds)
}

@Composable
private fun BottomBar(current: Screen, accent: Int, onSelect: (Screen) -> Unit) {
    NavigationBar(
        containerColor = Surface1,
        tonalElevation = 0.dp,
    ) {
        TabItem(Screen.SCHEDULE, "Главная", R.drawable.ic_tab_home, current, accent, onSelect)
        TabItem(Screen.EDITOR, "Редактор", R.drawable.ic_tab_editor, current, accent, onSelect)
        TabItem(Screen.SETTINGS, "Настройки", R.drawable.ic_tab_settings, current, accent, onSelect)
    }
}

@Composable
private fun RowScope.TabItem(
    screen: Screen,
    title: String,
    icon: Int,
    current: Screen,
    accent: Int,
    onSelect: (Screen) -> Unit,
) {
    NavigationBarItem(
        selected = current == screen,
        onClick = { onSelect(screen) },
        icon = {
            Icon(
                painter = painterResource(icon),
                contentDescription = title,
                modifier = Modifier.size(23.dp),
            )
        },
        label = { Text(title, fontSize = 11.sp, fontWeight = FontWeight.Medium) },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = Color(accent),
            selectedTextColor = Color(accent),
            indicatorColor = Color(accent).copy(alpha = 0.18f),
            unselectedIconColor = Muted,
            unselectedTextColor = Muted,
        ),
    )
}

@Composable
private fun ViewTab(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Accent else Surface2)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 7.dp),
    ) {
        Text(
            text = text,
            color = if (selected) Color(0xFF0B1020) else Muted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun WeekScreen(week: WeekSchedule, today: LocalDate) {
    val days = listOf(
        DayOfWeek.MONDAY to "Понедельник",
        DayOfWeek.TUESDAY to "Вторник",
        DayOfWeek.WEDNESDAY to "Среда",
        DayOfWeek.THURSDAY to "Четверг",
        DayOfWeek.FRIDAY to "Пятница",
        DayOfWeek.SATURDAY to "Суббота",
        DayOfWeek.SUNDAY to "Воскресенье",
    )

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        days.forEach { (day, title) ->
            val lessons = week.lessons(day)
            val isToday = day == today.dayOfWeek
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    color = if (isToday) Accent else Dim,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.4.sp,
                )
                if (lessons.isEmpty()) {
                    Text("нет уроков", color = Faint, fontSize = 12.sp)
                } else {
                    lessons.forEach { lesson ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isToday) Accent.copy(alpha = 0.10f) else Color.Transparent)
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${lesson.start}",
                                color = Dim,
                                fontSize = 12.sp,
                                modifier = Modifier.width(42.dp),
                            )
                            Text(
                                text = lesson.subject.title,
                                color = if (isToday) Ink else InkSoft,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f),
                            )
                            if (lesson.room != null) {
                                Text(lesson.room!!, color = Faint, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
