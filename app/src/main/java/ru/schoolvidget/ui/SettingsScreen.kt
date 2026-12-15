package ru.schoolvidget.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import kotlinx.coroutines.delay
import ru.schoolvidget.R
import ru.schoolvidget.data.AppSettings
import ru.schoolvidget.data.ScheduleCodec
import ru.schoolvidget.data.WeekSchedule
import ru.schoolvidget.data.WidgetConfigStore
import ru.schoolvidget.data.WidgetMode
import ru.schoolvidget.data.WidgetTheme
import ru.schoolvidget.widget.WidgetInstance
import ru.schoolvidget.widget.WidgetInstances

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
    var widgets by remember { mutableStateOf(WidgetInstances.list(context)) }
    var widgetDialog by remember { mutableStateOf<WidgetInstance?>(null) }
    val accentNames = context.resources.getStringArray(R.array.accent_names)

    val scanner = rememberLauncherForActivityResult(ScanContract()) { result ->
        val parsed = result.contents?.let { ScheduleCodec.decode(it) }
        if (parsed != null) onImport(parsed) else importFailed = true
    }
    var confirmReset by remember { mutableStateOf(false) }

    val themeLabel = when (settings.theme) {
        WidgetTheme.DARK -> stringResource(R.string.theme_dark)
        WidgetTheme.LIGHT -> stringResource(R.string.theme_light)
        WidgetTheme.SYSTEM -> stringResource(R.string.theme_system)
    }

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
                text = stringResource(R.string.settings_title),
                color = Ink,
                fontSize = 28.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 14.dp),
            )

            SettingRow(
                title = stringResource(R.string.theme_title),
                value = themeLabel,
                divider = true,
                onClick = {
                    val next = when (settings.theme) {
                        WidgetTheme.DARK -> WidgetTheme.LIGHT
                        WidgetTheme.LIGHT -> WidgetTheme.SYSTEM
                        WidgetTheme.SYSTEM -> WidgetTheme.DARK
                    }
                    onChange(settings.copy(theme = next))
                },
            )

            SettingRow(
                title = stringResource(R.string.settings_accent_title),
                value = accentNames[settings.accentIndex.coerceIn(0, accentNames.lastIndex)],
                dot = settings.accent,
                divider = true,
                onClick = { accentDialog = true },
            )

            SettingRow(
                title = stringResource(R.string.settings_notifications),
                value = if (settings.notifications) {
                    stringResource(R.string.settings_on)
                } else {
                    stringResource(R.string.settings_off)
                },
                divider = true,
                onClick = { onChange(settings.copy(notifications = !settings.notifications)) },
            )

            Text(
                text = stringResource(R.string.settings_widgets_section),
                color = Dim,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.6.sp,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 6.dp),
            )
            if (widgets.isEmpty()) {
                Text(
                    text = stringResource(R.string.settings_widgets_empty),
                    color = Muted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
                )
            } else {
                widgets.forEachIndexed { index, instance ->
                    SettingRow(
                        title = stringResource(
                            R.string.settings_widget_item,
                            index + 1,
                            context.getString(instance.sizeRes),
                        ),
                        value = modeLabel(instance.mode),
                        divider = index != widgets.lastIndex,
                        onClick = { widgetDialog = instance },
                    )
                }
            }

            SettingRow(
                title = stringResource(R.string.settings_editor_title),
                value = "",
                divider = true,
                onClick = onOpenEditor,
            )

            SettingRow(
                title = stringResource(R.string.settings_share_qr_title),
                value = stringResource(R.string.settings_share_qr_value),
                divider = true,
                onClick = { shareDialog = true },
            )

            SettingRow(
                title = stringResource(R.string.settings_copy_link),
                value = "",
                divider = true,
                onClick = {
                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                    clipboard.setPrimaryClip(
                        ClipData.newPlainText(
                            context.getString(R.string.main_schedule),
                            ScheduleCodec.link(week),
                        ),
                    )
                    Toast.makeText(
                        context,
                        context.getString(R.string.settings_link_copied),
                        Toast.LENGTH_SHORT,
                    ).show()
                },
            )

            SettingRow(
                title = stringResource(R.string.settings_import_qr),
                value = "",
                divider = true,
                onClick = {
                    scanner.launch(
                        ScanOptions()
                            .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                            .setPrompt(context.getString(R.string.settings_scan_prompt))
                            .setBeepEnabled(false),
                    )
                },
            )

            SettingRow(
                title = stringResource(R.string.settings_github),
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
                title = stringResource(R.string.settings_reset_title),
                value = "",
                divider = false,
                danger = true,
                onClick = { confirmReset = true },
            )

            Text(
                text = stringResource(R.string.settings_version, "1.5"),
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
                text = stringResource(R.string.settings_author),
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
            title = {
                Text(
                    stringResource(R.string.settings_qr_title),
                    color = Ink,
                    fontSize = 17.sp,
                )
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        bitmap = qr.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.size(260.dp),
                    )
                    Text(
                        stringResource(R.string.settings_qr_hint),
                        color = Muted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { shareDialog = false }) {
                    Text(stringResource(R.string.settings_dialog_close), color = Dim)
                }
            },
            containerColor = Surface1,
        )
    }

    if (importFailed) {
        AlertDialog(
            onDismissRequest = { importFailed = false },
            title = { Text(stringResource(R.string.error_title), color = Ink, fontSize = 17.sp) },
            text = {
                Text(
                    stringResource(R.string.settings_import_failed),
                    color = Muted,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = { importFailed = false }) {
                    Text(stringResource(R.string.common_ok), color = Accent)
                }
            },
            containerColor = Surface1,
        )
    }

    if (accentDialog) {
        AlertDialog(
            onDismissRequest = { accentDialog = false },
            title = {
                Text(
                    stringResource(R.string.settings_accent_title),
                    color = Ink,
                    fontSize = 17.sp,
                )
            },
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
                                text = accentNames.getOrNull(index).orEmpty(),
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
                TextButton(onClick = { accentDialog = false }) {
                    Text(stringResource(R.string.settings_dialog_close), color = Dim)
                }
            },
            containerColor = Surface1,
        )
    }

    val targetWidget = widgetDialog
    if (targetWidget != null) {
        AlertDialog(
            onDismissRequest = { widgetDialog = null },
            title = {
                Text(
                    stringResource(R.string.widget_mode_title),
                    color = Ink,
                    fontSize = 17.sp,
                )
            },
            text = {
                Column {
                    WidgetMode.entries.forEach { mode ->
                        val active = mode == targetWidget.mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    WidgetConfigStore.saveMode(context, targetWidget.id, mode)
                                    WidgetInstances.update(context, targetWidget.copy(mode = mode))
                                    widgets = WidgetInstances.list(context)
                                    widgetDialog = null
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = modeLabel(mode),
                                color = if (active) Ink else InkSoft,
                                fontSize = 15.sp,
                                modifier = Modifier.weight(1f),
                            )
                            if (active) {
                                Text("✓", color = Accent, fontSize = 16.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { widgetDialog = null }) {
                    Text(stringResource(R.string.settings_dialog_close), color = Dim)
                }
            },
            containerColor = Surface1,
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = {
                Text(
                    stringResource(R.string.settings_reset_confirm_title),
                    color = Ink,
                    fontSize = 17.sp,
                )
            },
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
                    onResetSchedule()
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
}

@Composable
private fun modeLabel(mode: WidgetMode): String = when (mode) {
    WidgetMode.NOW -> stringResource(R.string.widget_mode_now)
    WidgetMode.NEXT -> stringResource(R.string.widget_mode_next)
    WidgetMode.TOMORROW -> stringResource(R.string.widget_mode_tomorrow)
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
