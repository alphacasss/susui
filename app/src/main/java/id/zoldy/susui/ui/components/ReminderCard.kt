package id.zoldy.susui.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.zoldy.susui.data.AppSettings
import id.zoldy.susui.data.SusuiFormat
import id.zoldy.susui.reminder.ReminderPolicy
import id.zoldy.susui.ui.theme.colors

/**
 * Home's reminder summary: status, countdown ring, next clock time, progress through the current
 * interval, and the configured interval. Tapping it opens the Pengingat tab.
 */
@Composable
fun ReminderCard(
    settings: AppSettings,
    latestStart: Long?,
    now: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val enabled = settings.reminderEnabled
    val intervalMs = settings.intervalMinutes * ReminderPolicy.MINUTE_MS
    val mainNext = settings.nextReminderAt
    val effectiveNext = SusuiFormat.effectiveNextAt(mainNext, settings.snoozeAt, now)
    val countdown = effectiveNext?.let { ReminderPolicy.countdownText(it - now) }

    val progress = if (enabled && mainNext != null) {
        val anchor = mainNext - intervalMs
        ((now - anchor).toFloat() / intervalMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val sinceLabel = if (enabled && mainNext != null && latestStart != null && mainNext == latestStart + intervalMs) {
        "Sejak ${ReminderPolicy.formatClock(latestStart)}"
    } else {
        "Sejak pengingat aktif"
    }

    val primary = colors.primary
    val track = if (enabled) colors.surfaceVariant else colors.outline
    val ink = colors.ink
    val muted = colors.muted
    val sageContainer = colors.sageContainer
    val onSageContainer = colors.onSageContainer
    val surfaceVariant = colors.surfaceVariant
    val primaryContainer = colors.primaryContainer
    val onPrimaryContainer = colors.onPrimaryContainer

    SusuiCard(onClick = onClick, modifier = modifier) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Pengingat berikutnya",
                        style = MaterialTheme.typography.titleSmall,
                        color = muted,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(6.dp))
                    Pill(
                        text = if (enabled) "Aktif" else "Nonaktif",
                        container = if (enabled) sageContainer else surfaceVariant,
                        content = if (enabled) onSageContainer else muted
                    )
                }
                Spacer(Modifier.size(10.dp))
                if (enabled) {
                    Text(
                        text = effectiveNext?.let { "pukul ${ReminderPolicy.formatClock(it)}" } ?: "Menyiapkan jadwal…",
                        style = MaterialTheme.typography.titleLarge,
                        color = ink
                    )
                    Text(
                        text = "${ReminderPolicy.percent(progress)}% · $sinceLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = muted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                } else {
                    Text(
                        text = "Alarm nonaktif",
                        style = MaterialTheme.typography.titleLarge,
                        color = ink
                    )
                    Text(
                        text = "Aktifkan di Pengingat",
                        style = MaterialTheme.typography.bodySmall,
                        color = muted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Spacer(Modifier.size(10.dp))
                Pill(
                    text = "Interval ${ReminderPolicy.intervalLabel(settings.intervalMinutes)}",
                    container = primaryContainer,
                    content = onPrimaryContainer
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(modifier = Modifier.size(112.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 10.dp.toPx()
                    val inset = strokeWidth / 2f
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    val topLeft = Offset(inset, inset)
                    drawArc(
                        color = track,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth)
                    )
                    if (enabled && progress > 0f) {
                        drawArc(
                            color = primary,
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                }
                if (enabled) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = countdown ?: "—",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp
                            ),
                            color = ink,
                            maxLines = 1
                        )
                        Text(
                            text = "sisa",
                            style = MaterialTheme.typography.labelSmall,
                            color = muted
                        )
                    }
                } else {
                    Icon(
                        imageVector = AppIcons.Clock,
                        contentDescription = null,
                        tint = muted,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}
