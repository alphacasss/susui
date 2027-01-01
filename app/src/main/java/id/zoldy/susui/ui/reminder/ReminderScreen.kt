package id.zoldy.susui.ui.reminder

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.zoldy.susui.SusuiViewModel
import id.zoldy.susui.data.Side
import id.zoldy.susui.data.SoundTone
import id.zoldy.susui.reminder.ReminderPolicy
import id.zoldy.susui.ui.PermissionActiveChip
import id.zoldy.susui.ui.PermissionWarningCard
import id.zoldy.susui.ui.components.AppIcons
import id.zoldy.susui.ui.components.GroupDivider
import id.zoldy.susui.ui.components.IconBadge
import id.zoldy.susui.ui.components.PillButton
import id.zoldy.susui.ui.components.ScreenTitle
import id.zoldy.susui.ui.components.Segmented
import id.zoldy.susui.ui.components.SettingGroup
import id.zoldy.susui.ui.components.SettingRow
import id.zoldy.susui.ui.components.SingleChoiceDialog
import id.zoldy.susui.ui.components.SusuiCard
import id.zoldy.susui.ui.components.SusuiSwitch
import id.zoldy.susui.ui.components.rememberNow
import id.zoldy.susui.ui.openExactAlarmSettings
import id.zoldy.susui.ui.rememberPermissionState
import id.zoldy.susui.ui.theme.colors

private val QUICK_INTERVALS = listOf(90, 120, 150, 180, 240)

@Composable
fun ReminderScreen(vm: SusuiViewModel, modifier: Modifier = Modifier) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val records by vm.records.collectAsStateWithLifecycle()
    val now = rememberNow(1000L)
    val context = LocalContext.current
    val permissionState = rememberPermissionState(onResume = { vm.onPermissionsChanged() })
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { vm.onPermissionsChanged() }

    var showQuickInterval by remember { mutableStateOf(false) }
    var showSideDialog by remember { mutableStateOf(false) }
    var showSnoozeDialog by remember { mutableStateOf(false) }
    var showQuietDialog by remember { mutableStateOf(false) }

    val latest = records.maxByOrNull { it.startTime }
    val nextSide = ReminderPolicy.suggestNextSide(settings.autoSwitchSide, settings.manualNextSide, latest?.side)
    val nextReminderAt = settings.nextReminderAt
    val snoozeAt = settings.snoozeAt
    val effectiveNext = id.zoldy.susui.data.SusuiFormat.effectiveNextAt(nextReminderAt, snoozeAt, now)
    val snoozeActive = snoozeAt != null && snoozeAt > now && (nextReminderAt == null || snoozeAt < nextReminderAt)
    val nextLabel = if (!settings.reminderEnabled) "—" else id.zoldy.susui.data.SusuiFormat.nextReminderLabel(effectiveNext, now, nextSide)
    val exactAlarmMissing = settings.reminderEnabled && !permissionState.status.exactAlarm

    val onToggleReminder: (Boolean) -> Unit = { checked ->
        if (checked) {
            val needsNotification = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            vm.setReminderEnabled(true)
            if (needsNotification) notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            vm.setReminderEnabled(false)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 28.dp)
    ) {
        ScreenTitle(title = "Pengingat", subtitle = "Alarm menyusui & jadwal")
        Spacer(Modifier.height(16.dp))

        // Main switch
        SusuiCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
            SettingRow(
                title = "Alarm pengingat",
                subtitle = if (settings.reminderEnabled) {
                    "Aktif · setiap ${ReminderPolicy.intervalLabel(settings.intervalMinutes)}"
                } else {
                    "Nonaktif"
                },
                icon = AppIcons.Notifications,
                trailing = { SusuiSwitch(checked = settings.reminderEnabled, onCheckedChange = onToggleReminder) }
            )
        }

        Spacer(Modifier.height(14.dp))

        // Next reminder / exact-alarm warning
        if (exactAlarmMissing) {
            SusuiCard(
                color = colors.warningContainer,
                border = BorderStroke(1.dp, colors.warningBorder)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = colors.warning,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Alarm tepat waktu belum diizinkan",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.warning
                    )
                }
                Text(
                    text = "Pengingat tetap berjalan, tetapi bisa bergeser beberapa menit. Berikutnya: $nextLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.warning.copy(alpha = 0.9f),
                    modifier = Modifier.padding(top = 6.dp)
                )
                Spacer(Modifier.height(10.dp))
                PillButton(
                    text = "Aktifkan alarm tepat waktu",
                    onClick = { openExactAlarmSettings(context) },
                    container = colors.surface,
                    contentColor = colors.warning
                )
            }
        } else {
            SusuiCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(
                        icon = AppIcons.Clock,
                        tint = colors.primary,
                        background = colors.primaryContainer
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "BERIKUTNYA",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                            color = colors.muted
                        )
                        Text(
                            text = nextLabel,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.ink,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        if (settings.reminderEnabled && effectiveNext == null) {
                            Text(
                                text = "Menyiapkan jadwal…",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted
                            )
                        }
                        if (snoozeActive) {
                            Text(
                                text = "Tunda sedang aktif",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.primary,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        SettingGroup(title = "Jadwal") {
            SettingRow(
                title = "Interval",
                subtitle = "Dihitung dari waktu mulai menyusui",
                icon = AppIcons.Clock,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StepperButton(
                            icon = AppIcons.Minus,
                            contentDescription = "Kurangi 15 menit",
                            enabled = settings.intervalMinutes > ReminderPolicy.MIN_INTERVAL_MINUTES
                        ) { vm.setInterval(settings.intervalMinutes - ReminderPolicy.INTERVAL_STEP_MINUTES) }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showQuickInterval = true }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ReminderPolicy.intervalLabel(settings.intervalMinutes),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                                color = colors.ink,
                                maxLines = 1
                            )
                        }
                        StepperButton(
                            icon = AppIcons.Add,
                            contentDescription = "Tambah 15 menit",
                            enabled = settings.intervalMinutes < ReminderPolicy.MAX_INTERVAL_MINUTES
                        ) { vm.setInterval(settings.intervalMinutes + ReminderPolicy.INTERVAL_STEP_MINUTES) }
                    }
                }
            )
            GroupDivider()
            SettingRow(
                title = "Putar sisi otomatis",
                subtitle = "Kiri → kanan setelah menyusui",
                icon = AppIcons.Refresh,
                trailing = { SusuiSwitch(checked = settings.autoSwitchSide, onCheckedChange = { vm.setAutoSwitchSide(it) }) }
            )
            GroupDivider()
            SettingRow(
                title = "Sisi berikutnya",
                subtitle = if (settings.autoSwitchSide) "Otomatis: ${nextSide.label}" else "Pilih sisi secara manual",
                icon = AppIcons.Favorite,
                onClick = if (settings.autoSwitchSide) null else ({ showSideDialog = true }),
                trailing = if (settings.autoSwitchSide) {
                    null
                } else {
                    {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = nextSide.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.primary
                            )
                            Icon(
                                imageVector = AppIcons.ChevronRight,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            )
            GroupDivider()
            SettingRow(
                title = "Lama tunda",
                subtitle = "Tombol Tunda di notifikasi & alarm",
                icon = AppIcons.Clock,
                onClick = { showSnoozeDialog = true },
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${settings.snoozeMinutes} menit",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.primary
                        )
                        Icon(
                            imageVector = AppIcons.ChevronRight,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            )
        }

        Spacer(Modifier.height(20.dp))
        SettingGroup(title = "Nada & jam tenang") {
            Column(Modifier.padding(14.dp)) {
                Text(
                    text = "Nada alarm",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.muted
                )
                Spacer(Modifier.height(8.dp))
                Segmented(
                    options = SoundTone.entries.map { it.label },
                    selectedIndex = settings.soundTone.ordinal,
                    onSelect = { vm.setSoundTone(SoundTone.entries[it]) }
                )
            }
            GroupDivider()
            SettingRow(
                title = "Getaran",
                subtitle = "Getar saat alarm berbunyi",
                icon = AppIcons.PhoneAndroid,
                trailing = { SusuiSwitch(checked = settings.vibrationEnabled, onCheckedChange = { vm.setVibration(it) }) }
            )
            GroupDivider()
            SettingRow(
                title = "Tes notifikasi alarm",
                subtitle = "Cek bunyi, getar & tampilannya di panel notifikasi",
                icon = AppIcons.Refresh,
                onClick = { vm.sendTestAlarmNotification() },
                trailing = {
                    PillButton(
                        text = "Kirim",
                        onClick = { vm.sendTestAlarmNotification() }
                    )
                }
            )
            GroupDivider()
            SettingRow(
                title = "Jam tenang",
                subtitle = "Bisukan alarm pukul ${ReminderPolicy.formatMinuteOfDay(settings.quietStartMinute)}–${ReminderPolicy.formatMinuteOfDay(settings.quietEndMinute)}",
                icon = AppIcons.Bed,
                trailing = { SusuiSwitch(checked = settings.quietHoursEnabled, onCheckedChange = { vm.setQuietHoursEnabled(it) }) }
            )
            if (settings.quietHoursEnabled) {
                GroupDivider()
                SettingRow(
                    title = "Atur jam tenang",
                    subtitle = "Mulai ${ReminderPolicy.formatMinuteOfDay(settings.quietStartMinute)} · Selesai ${ReminderPolicy.formatMinuteOfDay(settings.quietEndMinute)}",
                    icon = AppIcons.Clock,
                    onClick = { showQuietDialog = true },
                    trailing = {
                        Icon(
                            imageVector = AppIcons.ChevronRight,
                            contentDescription = null,
                            tint = colors.muted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        if (permissionState.status.allGranted) {
            SusuiCard(color = colors.sageContainer, border = BorderStroke(1.dp, colors.sageContainer)) {
                PermissionActiveChip(
                    title = "Izin notifikasi & alarm tepat waktu aktif",
                    subtitle = "Pengingat bisa berbunyi tepat waktu, termasuk saat layar terkunci."
                )
            }
        } else {
            PermissionWarningCard(
                state = permissionState,
                title = "Izin pengingat belum lengkap",
                description = "Lengkapi izin berikut agar alarm tidak terlambat atau terlewat. Tampilan layar kunci bersifat opsional."
            )
        }

        Spacer(Modifier.height(12.dp))
        Text(
            text = "Semua perubahan tersimpan otomatis dan langsung mengatur ulang jadwal alarm.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        )
    }

    if (showQuickInterval) {
        SingleChoiceDialog(
            title = "Pilih interval",
            options = QUICK_INTERVALS.map { ReminderPolicy.intervalLabel(it) to null },
            selectedIndex = QUICK_INTERVALS.indexOf(settings.intervalMinutes),
            onSelect = { vm.setInterval(QUICK_INTERVALS[it]) },
            onDismiss = { showQuickInterval = false }
        )
    }

    if (showSideDialog) {
        SingleChoiceDialog(
            title = "Sisi berikutnya",
            options = Side.entries.map { it.label to null },
            selectedIndex = settings.manualNextSide.ordinal,
            onSelect = { vm.setManualNextSide(Side.entries[it]) },
            onDismiss = { showSideDialog = false }
        )
    }

    if (showSnoozeDialog) {
        SingleChoiceDialog(
            title = "Lama tunda",
            options = ReminderPolicy.SNOOZE_OPTIONS_MINUTES.map { "$it menit" to null },
            selectedIndex = ReminderPolicy.SNOOZE_OPTIONS_MINUTES.indexOf(settings.snoozeMinutes),
            onSelect = { vm.setSnoozeMinutes(ReminderPolicy.SNOOZE_OPTIONS_MINUTES[it]) },
            onDismiss = { showSnoozeDialog = false }
        )
    }

    if (showQuietDialog) {
        QuietHoursDialog(
            startMinute = settings.quietStartMinute,
            endMinute = settings.quietEndMinute,
            onDismiss = { showQuietDialog = false },
            onConfirm = { start, end ->
                vm.setQuietHours(start, end)
                showQuietDialog = false
            }
        )
    }
}

@Composable
private fun StepperButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (enabled) colors.surfaceVariant else colors.surfaceVariant.copy(alpha = 0.45f))
            .clickable(enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.4f),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.ink,
            modifier = Modifier.size(18.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuietHoursDialog(
    startMinute: Int,
    endMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val startState = rememberTimePickerState(
        initialHour = startMinute / 60,
        initialMinute = startMinute % 60,
        is24Hour = true
    )
    val endState = rememberTimePickerState(
        initialHour = endMinute / 60,
        initialMinute = endMinute % 60,
        is24Hour = true
    )
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline),
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .widthIn(max = 400.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Text("Jam tenang", style = MaterialTheme.typography.headlineSmall, color = colors.ink)
                Text(
                    "Selama rentang ini alarm tidak berbunyi dan layar tidak dibangunkan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Spacer(Modifier.height(14.dp))
                Text("Mulai", style = MaterialTheme.typography.titleSmall, color = colors.muted)
                Spacer(Modifier.height(4.dp))
                TimeInput(state = startState)
                Spacer(Modifier.height(10.dp))
                Text("Selesai", style = MaterialTheme.typography.titleSmall, color = colors.muted)
                Spacer(Modifier.height(4.dp))
                TimeInput(state = endState)
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Batal", style = MaterialTheme.typography.labelLarge, color = colors.muted)
                    }
                    TextButton(
                        onClick = {
                            onConfirm(
                                startState.hour * 60 + startState.minute,
                                endState.hour * 60 + endState.minute
                            )
                        }
                    ) {
                        Text("Simpan", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                    }
                }
            }
        }
    }
}
