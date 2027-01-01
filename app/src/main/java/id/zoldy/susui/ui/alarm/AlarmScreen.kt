package id.zoldy.susui.ui.alarm

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.zoldy.susui.SusuiViewModel
import id.zoldy.susui.reminder.ReminderPolicy
import id.zoldy.susui.ui.components.AppIcons
import id.zoldy.susui.ui.components.PrimaryButton
import id.zoldy.susui.ui.components.rememberNow
import id.zoldy.susui.ui.theme.PlusJakartaSans
import id.zoldy.susui.ui.theme.colors

/** Full-screen reminder opened from the notification, the full-screen intent, or the "Catat" action. */
@Composable
fun AlarmScreen(
    vm: SusuiViewModel,
    modifier: Modifier = Modifier,
    onRecord: () -> Unit,
    onSnooze: (Int) -> Unit,
    onClose: () -> Unit
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val records by vm.records.collectAsStateWithLifecycle()
    val now = rememberNow(1000L)
    val latest = records.maxByOrNull { it.startTime }
    val nextSide = ReminderPolicy.suggestNextSide(settings.autoSwitchSide, settings.manualNextSide, latest?.side)
    val bodyText = ReminderPolicy.notificationBody(latest?.startTime, now, nextSide)

    LaunchedEffect(Unit) { vm.onAlarmOpened() }
    BackHandler(onBack = onClose)

    val onGradient = Color(0xFFFFF7F1)
    Box(
        modifier = modifier.background(
            Brush.linearGradient(listOf(colors.gradientStart, colors.gradientEnd))
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(top = 18.dp, bottom = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = AppIcons.Drop,
                    contentDescription = null,
                    tint = onGradient,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    text = "Susui · Pengingat menyusui · sekarang",
                    style = MaterialTheme.typography.labelMedium,
                    color = onGradient.copy(alpha = 0.88f)
                )
            }

            Spacer(Modifier.weight(1f))

            Text(
                text = ReminderPolicy.formatClock(now),
                style = TextStyle(
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 68.sp,
                    lineHeight = 72.sp
                ),
                color = Color.White
            )
            Text(
                text = ReminderPolicy.formatFullDate(now),
                style = MaterialTheme.typography.titleMedium,
                color = onGradient.copy(alpha = 0.9f),
                modifier = Modifier.padding(top = 2.dp)
            )

            Spacer(Modifier.height(26.dp))
            Text(
                text = "Waktunya menyusui, Bunda",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = bodyText,
                style = MaterialTheme.typography.bodyLarge,
                color = onGradient.copy(alpha = 0.92f)
            )

            Spacer(Modifier.weight(1f))

            PrimaryButton(
                text = "Catat",
                onClick = onRecord,
                modifier = Modifier.fillMaxWidth(),
                icon = AppIcons.Add,
                container = Color.White,
                contentColor = Color(0xFFB54832)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Tunda pengingat",
                style = MaterialTheme.typography.labelMedium,
                color = onGradient.copy(alpha = 0.88f),
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReminderPolicy.SNOOZE_OPTIONS_MINUTES.forEach { minutes ->
                    OutlinedButton(
                        onClick = { onSnooze(minutes) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "$minutes mnt",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            TextButton(
                onClick = onClose,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Kembali ke Beranda",
                    style = MaterialTheme.typography.labelLarge,
                    color = onGradient.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
