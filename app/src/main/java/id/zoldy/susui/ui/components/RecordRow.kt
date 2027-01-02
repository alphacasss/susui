package id.zoldy.susui.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.zoldy.susui.data.FeedingRecord
import id.zoldy.susui.data.Side
import id.zoldy.susui.data.SusuiFormat
import id.zoldy.susui.reminder.ReminderPolicy
import id.zoldy.susui.ui.theme.colors

/** One feeding record: side badge (K / R / K2), side + optional duration, start clock. */
@Composable
fun RecordRow(
    record: FeedingRecord,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    showChevron: Boolean = false
) {
    val badgeBackground: Color
    val badgeContent: Color
    when (record.side) {
        Side.LEFT -> {
            badgeBackground = colors.primaryContainer
            badgeContent = colors.onPrimaryContainer
        }
        Side.RIGHT -> {
            badgeBackground = colors.sageContainer
            badgeContent = colors.onSageContainer
        }
        Side.BOTH -> {
            badgeBackground = colors.roseContainer
            badgeContent = colors.rose
        }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(start = 14.dp, end = if (onDelete != null) 4.dp else 14.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(badgeBackground),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = record.side.badge,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = if (record.side == Side.BOTH) 12.sp else 14.sp),
                color = badgeContent,
                maxLines = 1
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = SusuiFormat.sideDurationText(record.side, record.durationMinutes),
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink
            )
            Text(
                text = ReminderPolicy.formatClock(record.startTime),
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                modifier = Modifier.padding(top = 1.dp)
            )
            val left = record.leftMinutes
            val right = record.rightMinutes
            if (left != null && right != null && (left > 0 || right > 0)) {
                Text(
                    text = "Kiri $left mnt · Kanan $right mnt",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
            record.note?.takeIf { it.isNotBlank() }?.let { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = AppIcons.Delete,
                    contentDescription = "Hapus catatan",
                    tint = colors.muted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (showChevron) {
            Icon(
                imageVector = AppIcons.ChevronRight,
                contentDescription = null,
                tint = colors.muted,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
    }
}
