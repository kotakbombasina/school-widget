package ru.schoolvidget.ui

import android.app.TimePickerDialog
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.schoolvidget.R
import java.time.LocalTime

@Composable
fun OnboardingScreen(
    onDone: (LocalTime, Int, Int) -> Unit,
    onSkip: () -> Unit,
) {
    val context = LocalContext.current
    var start by remember { mutableStateOf(LocalTime.of(8, 30)) }
    var lessonMinutes by remember { mutableStateOf(45) }
    var breakMinutes by remember { mutableStateOf(10) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Surface1, Bg)))
            .padding(horizontal = 24.dp, vertical = 18.dp),
    ) {
        Spacer(Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.onboarding_title),
            color = Ink,
            fontSize = 30.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.5).sp,
        )
        Text(
            text = stringResource(R.string.onboarding_subtitle),
            color = Muted,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 6.dp),
        )

        Spacer(Modifier.height(22.dp))
        FeatureLine(stringResource(R.string.onboarding_feature1_title), stringResource(R.string.onboarding_feature1_text))
        FeatureLine(stringResource(R.string.onboarding_feature2_title), stringResource(R.string.onboarding_feature2_text))
        FeatureLine(stringResource(R.string.onboarding_feature3_title), stringResource(R.string.onboarding_feature3_text))

        Spacer(Modifier.height(26.dp))
        Text(
            text = stringResource(R.string.onboarding_bells_section),
            color = Dim,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.4.sp,
        )
        Text(
            text = stringResource(R.string.onboarding_bells_hint),
            color = Faint,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 2.dp, bottom = 10.dp),
        )

        SettingCard(
            title = stringResource(R.string.onboarding_first_lesson),
            value = start.toString(),
        ) {
            TimePickerDialog(
                context,
                { _, hour, minute -> start = LocalTime.of(hour, minute) },
                start.hour,
                start.minute,
                true,
            ).show()
        }

        Spacer(Modifier.height(8.dp))
        StepperCard(stringResource(R.string.onboarding_lesson_length), lessonMinutes, stringResource(R.string.onboarding_minutes, lessonMinutes)) { lessonMinutes = (lessonMinutes + it).coerceIn(30, 60) }
        Spacer(Modifier.height(8.dp))
        StepperCard(stringResource(R.string.onboarding_break), breakMinutes, stringResource(R.string.onboarding_minutes, breakMinutes)) { breakMinutes = (breakMinutes + it).coerceIn(0, 30) }

        Spacer(Modifier.weight(1f))

        Button(
            onClick = { onDone(start, lessonMinutes, breakMinutes) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.onboarding_start), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        TextButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.onboarding_skip), color = Dim, fontSize = 13.sp)
        }
    }
}

@Composable
private fun FeatureLine(title: String, subtitle: String) {
    Row(
        modifier = Modifier.padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(Accent),
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = Muted, fontSize = 11.5.sp)
        }
    }
}

@Composable
private fun SettingCard(title: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Surface1)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = InkSoft, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(value, color = Accent, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun StepperCard(title: String, value: Int, unit: String, onDelta: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Surface1)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = InkSoft, fontSize = 14.sp, modifier = Modifier.weight(1f))
        StepButton("−") { onDelta(-5) }
        Text(
            text = "$value",
            color = Ink,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp),
        )
        StepButton("+") { onDelta(5) }
    }
}

@Composable
private fun StepButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Surface2)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(text, color = Accent, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}
