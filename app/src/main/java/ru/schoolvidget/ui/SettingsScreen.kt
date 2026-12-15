package ru.schoolvidget.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Image
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.layout.size
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.schoolvidget.R
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import ru.schoolvidget.data.AppSettings
import ru.schoolvidget.data.ScheduleCodec
import ru.schoolvidget.data.WeekSchedule
import ru.schoolvidget.data.WidgetTheme

@Composable
fun SettingsScreen(
    settings: AppSettings,
    week: WeekSchedule,
    onChange: (AppSettings) -> Unit,
    onImport: (WeekSchedule) -> Unit,
    onOpenEditor: () -> Unit,
    onResetSchedule: () -> Unit,
) {
    val context = LocalContext.current
    val eggs = remember {
        listOf(R.drawable.egg_1, R.drawable.egg_2, R.drawable.egg_3, R.drawable.egg_4, R.drawable.egg_5)
    }
    var versionTaps by remember { mutableStateOf(0) }
    var egg by remember { mutableStateOf<Int?>(null) }
    var accentDialog by remember { mutableStateOf(false) }
    var shareDialog by remember { mutableStateOf(false) }
    var importFailed by remember { mutableStateOf(false) }

    val scanner = rememberLauncherForActivityResult(ScanContract()) { result ->
        val parsed = result.contents?.let { ScheduleCodec.decode(it) }
        if (parsed != null) onImport(parsed) else importFailed = true
    }
    var confirmReset by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = "Настройки",
                color = Ink,
                fontSize = 28.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 14.dp),
            )

            SettingRow(
                title = "Тема",
                value = if (settings.theme == WidgetTheme.DARK) "Тёмная" else "Светлая",
                divider = true,
                onClick = {
                    onChange(
                        settings.copy(
                            theme = if (settings.theme == WidgetTheme.DARK) {
                                WidgetTheme.LIGHT
                            } else {
                                WidgetTheme.DARK
                            },
                        ),
                    )
                },
            )

            SettingRow(
                title = "Акцентный цвет",
                value = AppSettings.ACCENT_NAMES[settings.accentIndex.coerceIn(0, AppSettings.ACCENT_NAMES.lastIndex)],
                dot = settings.accent,
                divider = true,
                onClick = { accentDialog = true },
            )

            SettingRow(
                title = "Уведомление об уроке",
                value = if (settings.notifications) "Включено" else "Выключено",
                divider = true,
                onClick = { onChange(settings.copy(notifications = !settings.notifications)) },
            )

            SettingRow(
                title = "Редактор расписания",
                value = "",
                divider = true,
                onClick = onOpenEditor,
            )

            SettingRow(
                title = "Поделиться расписанием",
                value = "QR",
                divider = true,
                onClick = { shareDialog = true },
            )

            SettingRow(
                title = "Поделиться текстом",
                value = "",
                divider = true,
                onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Расписание уроков")
                        putExtra(Intent.EXTRA_TEXT, week.asText())
                    }
                    context.startActivity(
                        Intent.createChooser(send, "Отправить расписание"),
                    )
                },
            )

            SettingRow(
                title = "Загрузить по QR",
                value = "",
                divider = true,
                onClick = {
                    scanner.launch(
                        ScanOptions()
                            .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                            .setPrompt("Наведите на QR с расписанием")
                            .setBeepEnabled(false),
                    )
                },
            )

            SettingRow(
                title = "GitHub",
                value = "kotakbombasina/school-widget",
                divider = true,
                onClick = {
                    context.startActivity(
                        Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://github.com/kotakbombasina/school-widget"),
                        ),
                    )
                },
            )

            SettingRow(
                title = "Сбросить расписание",
                value = "",
                divider = false,
                danger = true,
                onClick = { confirmReset = true },
            )

            Text(
                text = "Версия 1.5",
                color = Muted,
                fontSize = 12.sp,
                modifier = Modifier
                    .padding(start = 20.dp, top = 28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable {
                        versionTaps++
                        if (versionTaps >= 5) {
                            versionTaps = 0
                            egg = eggs.random()
                        }
                    }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            )
            Text(
                text = "Школьный виджет by Kotobomba | tt: kotakbombasina",
                color = Faint,
                fontSize = 11.sp,
                modifier = Modifier.padding(start = 20.dp, top = 4.dp, bottom = 20.dp),
            )
        }
    }

    LaunchedEffect(egg) {
        if (egg != null) {
            delay(5000)
            egg = null
        }
    }

    val currentEgg = egg
    if (currentEgg != null) {
        Dialog(onDismissRequest = { egg = null }) {
            Image(
                painter = painterResource(currentEgg),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp)),
            )
        }
    }

    if (shareDialog) {
        val qr = remember(week) { Qr.bitmap(ScheduleCodec.encode(week)) }
        AlertDialog(
            onDismissRequest = { shareDialog = false },
            title = { Text("Расписание в QR", color = Ink, fontSize = 17.sp) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        bitmap = qr.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.size(260.dp),
                    )
                    Text(
                        "Сканируется в этом же приложении: Настройки → «Загрузить по QR»",
                        color = Muted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { shareDialog = false }) { Text("Закрыть", color = Dim) }
            },
            containerColor = Surface1,
        )
    }

    if (importFailed) {
        AlertDialog(
            onDismissRequest = { importFailed = false },
            title = { Text("Не получилось", color = Ink, fontSize = 17.sp) },
            text = {
                Text(
                    "Это не QR с расписанием Школьного виджета.",
                    color = Muted,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = { importFailed = false }) { Text("Понятно", color = Accent) }
            },
            containerColor = Surface1,
        )
    }

    if (accentDialog) {
        AlertDialog(
            onDismissRequest = { accentDialog = false },
            title = { Text("Акцентный цвет", color = Ink, fontSize = 17.sp) },
            text = {
                Column {
                    AppSettings.ACCENTS.forEachIndexed { index, color ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape.copy())
                                .background(Color.Transparent)
                                .clickable {
                                    onChange(settings.copy(accentIndex = index))
                                    accentDialog = false
                                }
                                .padding(vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(color)),
                            )
                            Spacer(Modifier.width(14.dp))
                            Text(
                                text = AppSettings.ACCENT_NAMES[index],
                                color = if (index == settings.accentIndex) Ink else InkSoft,
                                fontSize = 15.sp,
                                modifier = Modifier.weight(1f),
                            )
                            if (index == settings.accentIndex) {
                                Text("✓", color = Accent, fontSize = 16.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { accentDialog = false }) { Text("Закрыть", color = Dim) }
            },
            containerColor = Surface1,
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Сбросить расписание?", color = Ink, fontSize = 17.sp) },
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
                    onResetSchedule()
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
}

@Composable
    // Пасхалка 3 из 3. Удачи в поисках!
private fun SettingRow(
    title: String,
    value: String,
    divider: Boolean,
    onClick: () -> Unit,
    danger: Boolean = false,
    dot: Int? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                color = if (danger) Color(0xFFFF8A80) else Ink,
                fontSize = 15.sp,
                modifier = Modifier.weight(1f),
            )
            if (dot != null) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color(dot)),
                )
                Spacer(Modifier.width(8.dp))
            }
            if (value.isNotEmpty()) {
                Text(value, color = Muted, fontSize = 14.sp)
                Spacer(Modifier.width(6.dp))
            }
            if (!danger) {
                Text("›", color = Dim, fontSize = 18.sp)
            }
        }
        if (divider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Surface2),
            )
        }
    }
}
