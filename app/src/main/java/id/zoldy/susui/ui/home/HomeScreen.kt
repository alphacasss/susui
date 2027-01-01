package id.zoldy.susui.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.zoldy.susui.SusuiViewModel
import id.zoldy.susui.data.FeedingMath
import id.zoldy.susui.data.FeedingRecord
import id.zoldy.susui.data.SusuiFormat
import id.zoldy.susui.reminder.ReminderPolicy
import id.zoldy.susui.ui.PermissionWarningCard
import id.zoldy.susui.ui.components.AppIcons
import id.zoldy.susui.ui.components.GroupDivider
import id.zoldy.susui.ui.components.Illustration
import id.zoldy.susui.ui.components.Pill
import id.zoldy.susui.ui.components.PrimaryButton
import id.zoldy.susui.ui.components.RecordRow
import id.zoldy.susui.ui.components.ReminderCard
import id.zoldy.susui.ui.components.RoundIconButton
import id.zoldy.susui.ui.components.SectionLabel
import id.zoldy.susui.ui.components.SusuiCard
import id.zoldy.susui.ui.components.rememberNow
import id.zoldy.susui.ui.rememberPermissionState
import id.zoldy.susui.ui.theme.colors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun HomeScreen(
    vm: SusuiViewModel,
    modifier: Modifier = Modifier,
    onOpenRecord: () -> Unit,
    onEditRecord: (FeedingRecord) -> Unit,
    onOpenReminder: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenArticle: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val records by vm.records.collectAsStateWithLifecycle()
    val content by vm.content.collectAsStateWithLifecycle()
    val now = rememberNow(1000L)
    val permissionState = rememberPermissionState(onResume = { vm.onPermissionsChanged() })

    val zone = ZoneId.systemDefault()
    val hour = Instant.ofEpochMilli(now).atZone(zone).hour
    val todayRecords = FeedingMath.todayRecords(records, now, zone)
    val summary = FeedingMath.summarize(todayRecords)
    val latestStart = records.maxOfOrNull { it.startTime }
    val featured = SusuiFormat.featuredForDay(
        content.articles.filter { it.featured },
        SusuiFormat.epochDay(now, zone)
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 28.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "${SusuiFormat.greeting(hour)}, Bunda",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.ink
                )
                Text(
                    text = ReminderPolicy.formatFullDate(now, zone, LocalDate.now(zone)),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            RoundIconButton(
                icon = AppIcons.Settings,
                contentDescription = "Pengaturan",
                onClick = onOpenSettings
            )
        }

        Spacer(Modifier.height(16.dp))
        ReminderCard(
            settings = settings,
            latestStart = latestStart,
            now = now,
            onClick = onOpenReminder
        )

        if (!permissionState.status.allGranted && settings.reminderEnabled) {
            Spacer(Modifier.height(12.dp))
            PermissionWarningCard(
                state = permissionState,
                title = "Lengkapi izin agar alarm berjalan",
                description = "Tanpa izin ini pengingat bisa terlambat atau tidak muncul."
            )
        }

        Spacer(Modifier.height(16.dp))
        PrimaryButton(
            text = "Catat menyusui",
            onClick = onOpenRecord,
            modifier = Modifier.fillMaxWidth(),
            icon = AppIcons.Add
        )

        Spacer(Modifier.height(22.dp))
        SectionLabel("Ringkasan hari ini")
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(value = "${summary.count}x", label = "Hari ini", modifier = Modifier.weight(1f))
            StatCard(value = "${summary.totalMinutes} mnt", label = "Total durasi", modifier = Modifier.weight(1f))
            StatCard(
                value = summary.lastStart?.let { ReminderPolicy.formatClock(it, zone) } ?: "—",
                label = "Terakhir",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("Riwayat hari ini", modifier = Modifier.weight(1f))
            if (todayRecords.isNotEmpty()) {
                TextButton(onClick = onOpenHistory) {
                    Text("Semua", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (todayRecords.isEmpty()) {
            SusuiCard(contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = "Belum ada catatan hari ini. Mulai dari sesi pertama.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted
                )
            }
        } else {
            SusuiCard(contentPadding = PaddingValues(0.dp)) {
                todayRecords.take(3).forEachIndexed { index, record ->
                    if (index > 0) GroupDivider()
                    RecordRow(record = record, onClick = { onEditRecord(record) })
                }
            }
        }

        if (featured != null) {
            Spacer(Modifier.height(22.dp))
            SectionLabel("Tips hari ini")
            Spacer(Modifier.height(8.dp))
            SusuiCard(onClick = { onOpenArticle(featured.id) }, contentPadding = PaddingValues(14.dp)) {
                Illustration(
                    id = featured.illustration,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(124.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceVariant),
                    contentDescription = featured.title
                )
                Spacer(Modifier.height(10.dp))
                Pill("Dari Ensiklopedia", colors.primaryContainer, colors.onPrimaryContainer)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = featured.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.ink
                )
                Text(
                    text = featured.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Text("Baca panduan", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                    Icon(
                        imageVector = AppIcons.ChevronRight,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    SusuiCard(modifier = modifier, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 17.sp),
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}
