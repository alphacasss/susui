package id.zoldy.susui.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.zoldy.susui.SusuiViewModel
import id.zoldy.susui.data.FeedingMath
import id.zoldy.susui.data.FeedingRecord
import id.zoldy.susui.data.SusuiFormat
import id.zoldy.susui.data.WeekRecap
import id.zoldy.susui.ui.components.AppIcons
import id.zoldy.susui.ui.components.EmptyState
import id.zoldy.susui.ui.components.GroupDivider
import id.zoldy.susui.ui.components.Pill
import id.zoldy.susui.ui.components.RecordRow
import id.zoldy.susui.ui.components.ScreenTitle
import id.zoldy.susui.ui.components.SectionLabel
import id.zoldy.susui.ui.components.Segmented
import id.zoldy.susui.ui.components.SusuiCard
import id.zoldy.susui.ui.components.rememberNow
import id.zoldy.susui.ui.theme.colors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun HistoryScreen(
    vm: SusuiViewModel,
    modifier: Modifier = Modifier,
    onOpenRecord: () -> Unit,
    onEditRecord: (FeedingRecord) -> Unit
) {
    val records by vm.records.collectAsStateWithLifecycle()
    val now = rememberNow(30_000L)
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val ranges = listOf("Semua", "7 hari", "30 hari")
    var rangeIndex by rememberSaveable { mutableIntStateOf(0) }
    val filtered = when (rangeIndex) {
        1 -> FeedingMath.recordsInLastDays(records, now, zone, 7)
        2 -> FeedingMath.recordsInLastDays(records, now, zone, 30)
        else -> records
    }
    val groups = FeedingMath.groupByDay(filtered, today, zone)
    val recap = FeedingMath.weekRecap(records, now, zone)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 28.dp)
    ) {
        ScreenTitle(title = "Riwayat", subtitle = "Semua catatan menyusui")
        Spacer(Modifier.height(16.dp))

        Segmented(
            options = ranges,
            selectedIndex = rangeIndex,
            onSelect = { rangeIndex = it }
        )
        Spacer(Modifier.height(16.dp))

        if (recap.totalCount > 0) {
            SectionLabel("Rekap 7 hari terakhir", modifier = Modifier.padding(start = 4.dp))
            Spacer(Modifier.height(8.dp))
            WeekRecapCard(recap = recap, today = today)
            Spacer(Modifier.height(20.dp))
        }

        if (groups.isEmpty()) {
            SusuiCard(contentPadding = PaddingValues(0.dp)) {
                EmptyState(
                    icon = AppIcons.Clock,
                    title = if (records.isEmpty()) "Belum ada catatan" else "Tidak ada catatan di rentang ini",
                    body = if (records.isEmpty()) {
                        "Catatan menyusui pertamamu akan muncul di sini."
                    } else {
                        "Coba pilih rentang lain atau catat sesi baru."
                    },
                    actionLabel = "Catat menyusui",
                    onAction = onOpenRecord
                )
            }
        } else {
            groups.forEachIndexed { index, group ->
                if (index > 0) Spacer(Modifier.height(18.dp))
                SectionLabel(
                    text = SusuiFormat.historyHeader(group.label, group.summary),
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )
                SusuiCard(contentPadding = PaddingValues(0.dp)) {
                    group.records.forEachIndexed { rowIndex, record ->
                        if (rowIndex > 0) GroupDivider()
                        RecordRow(
                            record = record,
                            onClick = { onEditRecord(record) },
                            onDelete = { vm.deleteRecord(record) }
                        )
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Ketuk catatan untuk mengubah, atau ikon tempat sampah untuk menghapus.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun WeekRecapCard(recap: WeekRecap, today: LocalDate) {
    val description = buildString {
        append("Rekap 7 hari: ${recap.totalCount} sesi, ${recap.totalMinutes} menit, ")
        append("rata-rata ${recap.averageMinutesPerDay} menit per hari, ${recap.activeDays} hari aktif. ")
        if (recap.leftMinutes + recap.rightMinutes > 0) {
            append("Kiri ${recap.leftMinutes} menit, kanan ${recap.rightMinutes} menit. ")
        }
        append(recap.days.joinToString(", ") { "${it.label} ${it.totalMinutes} menit" })
    }
    SusuiCard(contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "${recap.totalCount}x menyusui",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = colors.ink
                )
                Text(
                    text = "${recap.totalMinutes} menit · rata-rata ${recap.averageMinutesPerDay} mnt/hari",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                    modifier = Modifier.padding(top = 2.dp)
                )
                if (recap.leftMinutes + recap.rightMinutes > 0) {
                    Text(
                        text = "Kiri ${recap.leftMinutes} mnt · Kanan ${recap.rightMinutes} mnt",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                        modifier = Modifier.padding(top = 1.dp)
                    )
                }
            }
            Pill(
                text = "${recap.activeDays}/7 hari",
                container = colors.sageContainer,
                content = colors.onSageContainer
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clearAndSetSemantics { contentDescription = description },
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            recap.days.forEach { day ->
                val fraction = if (recap.maxMinutes > 0) day.totalMinutes.toFloat() / recap.maxMinutes else 0f
                val isToday = day.day == today
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = if (day.totalMinutes > 0) day.totalMinutes.toString() else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.muted,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((6 + 46 * fraction).dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (day.count == 0) colors.surfaceVariant
                                else if (isToday) colors.primary
                                else colors.primary.copy(alpha = 0.45f)
                            )
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = day.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isToday) colors.ink else colors.muted,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
