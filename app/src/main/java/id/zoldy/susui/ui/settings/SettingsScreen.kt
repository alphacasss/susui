package id.zoldy.susui.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.zoldy.susui.BuildConfig
import id.zoldy.susui.SusuiViewModel
import id.zoldy.susui.data.BackupCodec
import id.zoldy.susui.data.FeedingCsv
import id.zoldy.susui.data.SusuiFormat
import id.zoldy.susui.data.TextScale
import id.zoldy.susui.data.ThemeMode
import id.zoldy.susui.reminder.NotificationHelper
import id.zoldy.susui.ui.PermissionWarningCard
import id.zoldy.susui.ui.components.AppIcons
import id.zoldy.susui.ui.components.GroupDivider
import id.zoldy.susui.ui.components.IconBadge
import id.zoldy.susui.ui.components.PillButton
import id.zoldy.susui.ui.components.PrimaryButton
import id.zoldy.susui.ui.components.RoundIconButton
import id.zoldy.susui.ui.components.SettingGroup
import id.zoldy.susui.ui.components.SettingRow
import id.zoldy.susui.ui.components.SingleChoiceDialog
import id.zoldy.susui.ui.components.SoftButton
import id.zoldy.susui.ui.components.SusuiCard
import id.zoldy.susui.ui.components.SusuiDialog
import id.zoldy.susui.ui.components.SusuiSwitch
import id.zoldy.susui.ui.isNotificationChannelBlocked
import id.zoldy.susui.ui.openBatterySettings
import id.zoldy.susui.ui.openExactAlarmSettings
import id.zoldy.susui.ui.openNotificationChannelSettings
import id.zoldy.susui.ui.openNotificationSettings
import id.zoldy.susui.ui.rememberPermissionState
import id.zoldy.susui.ui.theme.colors

@Composable
fun SettingsScreen(
    vm: SusuiViewModel,
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
    onOpenAppUpdate: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val records by vm.records.collectAsStateWithLifecycle()
    val content by vm.content.collectAsStateWithLifecycle()
    val contentChecking by vm.contentChecking.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permissionState = rememberPermissionState(onResume = { vm.onPermissionsChanged() })

    var showThemeDialog by remember { mutableStateOf(false) }
    var showTextDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var showDeleteAll by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) vm.exportBackup(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingImportUri = uri
    }
    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) vm.exportCsv(uri)
    }

    val activeVersion = maxOf(settings.contentVersion, content.version)
    val statusDate = settings.contentUpdated ?: content.updated
    val contentOrigin = if (settings.contentVersion > 0) "diperbarui" else "bawaan"
    val contentStatus = "Konten v$activeVersion · ${SusuiFormat.formatDate(statusDate)} · $contentOrigin"
    val permissionSubtitle = if (permissionState.status.notifications && permissionState.status.exactAlarm) {
        "Aktif · alarm tepat waktu"
    } else {
        "Izin belum lengkap"
    }
    val alarmChannelId = NotificationHelper.channelId(settings.soundTone, settings.vibrationEnabled)
    var statusTick by remember { mutableStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { statusTick++ }
    val alarmChannelBlocked = remember(alarmChannelId, statusTick) {
        context.isNotificationChannelBlocked(alarmChannelId)
    }
    val alarmChannelSubtitle = when {
        !permissionState.status.notifications -> "Izin notifikasi belum aktif"
        alarmChannelBlocked -> "Dimatikan di pengaturan sistem"
        else -> buildString {
            append("Aktif · nada ").append(settings.soundTone.label)
            if (settings.vibrationEnabled) append(" · getar")
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 32.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundIconButton(
                icon = AppIcons.ArrowBack,
                contentDescription = "Kembali",
                onClick = onBack
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = "Pengaturan",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.ink
            )
        }

        Spacer(Modifier.height(16.dp))

        SusuiCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(icon = AppIcons.Shield, tint = colors.onSageContainer, background = colors.sageContainer)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Data di perangkat ini",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink
                    )
                    Text(
                        text = "Tanpa akun · tersimpan lokal",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Icon(
                    imageVector = AppIcons.CheckCircle,
                    contentDescription = null,
                    tint = colors.sage,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        SettingGroup(title = "Pembaruan") {
            SettingRow(
                title = "Pembaruan konten otomatis",
                subtitle = "Ensiklopedia & sumber · saat online",
                icon = AppIcons.Refresh,
                trailing = {
                    SusuiSwitch(
                        checked = settings.contentAutoUpdate,
                        onCheckedChange = { vm.setContentAutoUpdate(it) }
                    )
                }
            )
            GroupDivider()
            SettingRow(
                title = "Hanya lewat Wi-Fi",
                subtitle = if (settings.contentAutoUpdate) {
                    "Hemat data saat memakai jaringan seluler"
                } else {
                    "Nonaktif karena pembaruan otomatis mati"
                },
                icon = AppIcons.Wifi,
                enabled = settings.contentAutoUpdate,
                trailing = {
                    SusuiSwitch(
                        checked = settings.contentWifiOnly,
                        onCheckedChange = { vm.setContentWifiOnly(it) },
                        enabled = settings.contentAutoUpdate
                    )
                }
            )
            GroupDivider()
            SettingRow(
                title = "Perbarui konten sekarang",
                subtitle = contentStatus,
                icon = AppIcons.Storage,
                onClick = if (contentChecking) null else ({ vm.refreshContentNow() }),
                trailing = {
                    PillButton(
                        text = if (contentChecking) "Memeriksa…" else "Perbarui",
                        onClick = { vm.refreshContentNow() },
                        enabled = !contentChecking
                    )
                }
            )
            GroupDivider()
            SettingRow(
                title = "Pembaruan aplikasi",
                subtitle = "Versi ${BuildConfig.VERSION_NAME} · GitHub Releases",
                icon = AppIcons.PhoneAndroid,
                onClick = onOpenAppUpdate,
                trailing = { TrailingChevron() }
            )
        }

        Spacer(Modifier.height(20.dp))
        SettingGroup(title = "Tampilan") {
            SettingRow(
                title = "Tema",
                subtitle = settings.themeMode.label,
                icon = AppIcons.Palette,
                onClick = { showThemeDialog = true },
                trailing = { TrailingChevron() }
            )
            GroupDivider()
            SettingRow(
                title = "Ukuran teks",
                subtitle = "${settings.textScale.label} · ${settings.textScale.description}",
                icon = AppIcons.TextFields,
                onClick = { showTextDialog = true },
                trailing = { TrailingChevron() }
            )
        }

        Spacer(Modifier.height(20.dp))
        SettingGroup(title = "Notifikasi & alarm") {
            SettingRow(
                title = "Izin notifikasi & alarm",
                subtitle = permissionSubtitle,
                icon = AppIcons.Notifications,
                onClick = {
                    when {
                        !permissionState.status.notifications -> permissionState.requestNotifications()
                        !permissionState.status.exactAlarm -> openExactAlarmSettings(context)
                        else -> openNotificationSettings(context)
                    }
                },
                trailing = { TrailingChevron() }
            )
            GroupDivider()
            SettingRow(
                title = "Notifikasi alarm",
                subtitle = alarmChannelSubtitle,
                icon = AppIcons.Clock,
                onClick = {
                    if (!permissionState.status.notifications) {
                        permissionState.requestNotifications()
                    } else {
                        openNotificationChannelSettings(context, alarmChannelId)
                    }
                },
                trailing = { TrailingChevron() }
            )
            GroupDivider()
            SettingRow(
                title = "Tes notifikasi alarm",
                subtitle = "Kirim contoh bunyi & getar sesuai pengaturan",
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
                title = "Baterai & alarm latar belakang",
                subtitle = "Atur optimasi baterai agar pengingat tidak terhenti",
                icon = AppIcons.Battery,
                onClick = { openBatterySettings(context) },
                trailing = { TrailingChevron() }
            )
        }
        if (!permissionState.status.allGranted) {
            Spacer(Modifier.height(10.dp))
            PermissionWarningCard(
                state = permissionState,
                title = "Izin pengingat belum lengkap",
                description = "Lengkapi izin berikut agar alarm tidak terlambat atau terlewat. Tampilan layar kunci bersifat opsional."
            )
        }

        Spacer(Modifier.height(20.dp))
        SettingGroup(title = "Data") {
            SettingRow(
                title = "Cadangkan & pulihkan",
                subtitle = "File di HP ini, tanpa cloud",
                icon = AppIcons.Backup,
                onClick = { showBackupDialog = true },
                trailing = { TrailingChevron() }
            )
            GroupDivider()
            SettingRow(
                title = "Ekspor CSV",
                subtitle = if (records.isEmpty()) "Belum ada catatan" else "Untuk bidan/dokter · ${records.size} catatan",
                icon = AppIcons.Storage,
                enabled = records.isNotEmpty(),
                onClick = {
                    runCatching { csvLauncher.launch(FeedingCsv.suggestedFileName(System.currentTimeMillis())) }
                },
                trailing = { TrailingChevron() }
            )
            GroupDivider()
            SettingRow(
                title = "Bagikan CSV",
                subtitle = if (records.isEmpty()) "Belum ada catatan" else "Kirim lewat WhatsApp/email · ${records.size} catatan",
                icon = AppIcons.Share,
                enabled = records.isNotEmpty(),
                onClick = { vm.shareCsv() },
                trailing = { TrailingChevron() }
            )
            GroupDivider()
            SettingRow(
                title = "Hapus semua catatan",
                subtitle = if (records.isEmpty()) "Belum ada catatan" else "${records.size} catatan tersimpan",
                icon = AppIcons.Delete,
                iconTint = colors.danger,
                iconBackground = colors.dangerContainer,
                titleColor = colors.danger,
                enabled = records.isNotEmpty(),
                onClick = { showDeleteAll = true }
            )
        }

        Spacer(Modifier.height(20.dp))
        SettingGroup(title = "Tentang") {
            SettingRow(
                title = "Tentang, sumber & lisensi",
                subtitle = "Susui v${BuildConfig.VERSION_NAME}",
                icon = AppIcons.Info,
                onClick = onOpenAbout,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.muted
                        )
                        TrailingChevron()
                    }
                }
            )
        }

        Spacer(Modifier.height(18.dp))
        Text(
            text = "Internet hanya dipakai untuk mengambil pembaruan konten dan aplikasi. Tanpa akun, iklan, atau pelacakan.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        )
    }

    if (showThemeDialog) {
        SingleChoiceDialog(
            title = "Tema",
            options = ThemeMode.entries.map { it.label to null },
            selectedIndex = settings.themeMode.ordinal,
            onSelect = { vm.setTheme(ThemeMode.entries[it]) },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showTextDialog) {
        SingleChoiceDialog(
            title = "Ukuran teks",
            options = TextScale.entries.map { it.label to it.description },
            selectedIndex = settings.textScale.ordinal,
            onSelect = { vm.setTextScale(TextScale.entries[it]) },
            onDismiss = { showTextDialog = false }
        )
    }

    if (showBackupDialog) {
        SusuiDialog(
            title = "Cadangkan & pulihkan",
            onDismissRequest = { showBackupDialog = false },
            content = {
                Text(
                    text = "File di HP ini, tanpa cloud. Cadangan berisi semua catatan menyusui.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted
                )
            },
            actions = {
                PrimaryButton(
                    text = "Cadangkan ke file",
                    onClick = {
                        showBackupDialog = false
                        runCatching { exportLauncher.launch(BackupCodec.suggestedFileName(System.currentTimeMillis())) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    icon = AppIcons.Backup
                )
                SoftButton(
                    text = "Pulihkan dari file",
                    onClick = {
                        showBackupDialog = false
                        runCatching {
                            importLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/plain", "*/*"))
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    icon = AppIcons.Restore
                )
            }
        )
    }

    val importUri = pendingImportUri
    if (importUri != null) {
        SusuiDialog(
            title = "Ganti semua catatan dengan isi file cadangan?",
            onDismissRequest = { pendingImportUri = null },
            content = {
                Text(
                    text = "Catatan yang ada di perangkat ini akan diganti. Tindakan ini tidak bisa diurungkan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted
                )
            },
            actions = {
                PrimaryButton(
                    text = "Pulihkan",
                    onClick = {
                        pendingImportUri = null
                        vm.importBackup(importUri)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(
                    onClick = { pendingImportUri = null },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Batal", style = MaterialTheme.typography.labelLarge, color = colors.muted)
                }
            }
        )
    }

    if (showDeleteAll) {
        SusuiDialog(
            title = "Hapus semua catatan menyusui?",
            onDismissRequest = { showDeleteAll = false },
            content = {
                Text(
                    text = "Tindakan ini tidak bisa diurungkan. Cadangkan dulu bila kamu masih membutuhkannya.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted
                )
            },
            actions = {
                PrimaryButton(
                    text = "Hapus",
                    onClick = {
                        showDeleteAll = false
                        vm.deleteAllRecords()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    container = colors.danger,
                    contentColor = colors.onDanger
                )
                TextButton(
                    onClick = { showDeleteAll = false },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Batal", style = MaterialTheme.typography.labelLarge, color = colors.muted)
                }
            }
        )
    }
}

@Composable
private fun TrailingChevron() {
    Icon(
        imageVector = AppIcons.ChevronRight,
        contentDescription = null,
        tint = colors.muted,
        modifier = Modifier.size(20.dp)
    )
}
