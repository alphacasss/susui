package id.zoldy.susui.ui.settings

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.zoldy.susui.BuildConfig
import id.zoldy.susui.SusuiViewModel
import id.zoldy.susui.ui.components.AppIcons
import id.zoldy.susui.ui.components.IconBadge
import id.zoldy.susui.ui.components.Pill
import id.zoldy.susui.ui.components.PrimaryButton
import id.zoldy.susui.ui.components.RoundIconButton
import id.zoldy.susui.ui.components.SettingGroup
import id.zoldy.susui.ui.components.SettingRow
import id.zoldy.susui.ui.components.SoftButton
import id.zoldy.susui.ui.components.SusuiCard
import id.zoldy.susui.ui.components.SusuiSwitch
import id.zoldy.susui.ui.theme.colors
import id.zoldy.susui.update.ReleaseInfo
import id.zoldy.susui.update.UpdatePolicy
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun AppUpdateScreen(
    vm: SusuiViewModel,
    modifier: Modifier = Modifier,
    onBack: () -> Unit
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val update by vm.appUpdate.collectAsStateWithLifecycle()
    val release = update.available
    val busy = update.checking || update.downloading

    // Opening this screen checks by itself when the last result is stale (or from before a release).
    LaunchedEffect(Unit) { vm.refreshAppUpdate() }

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
                text = "Pembaruan aplikasi",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.ink
            )
        }

        Spacer(Modifier.height(16.dp))

        SusuiCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(icon = AppIcons.PhoneAndroid, tint = colors.primary, background = colors.primaryContainer, size = 44.dp, iconSize = 22.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Susui v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.ink
                    )
                    Text(
                        text = "Kode versi ${BuildConfig.VERSION_CODE}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    Text(
                        text = "Terakhir diperiksa: ${formatLastChecked(if (update.lastChecked > 0L) update.lastChecked else settings.appLastChecked)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Pill(text = "Terpasang", container = colors.sageContainer, content = colors.onSageContainer)
            }
        }

        Spacer(Modifier.height(16.dp))
        SettingGroup(title = "Pemeriksaan") {
            SettingRow(
                title = "Periksa otomatis",
                subtitle = "Otomatis saat aplikasi terbuka dan tiap kali dibuka lagi (maks. tiap 15 menit)",
                icon = AppIcons.Refresh,
                trailing = {
                    SusuiSwitch(
                        checked = settings.appAutoUpdate,
                        onCheckedChange = { vm.setAppAutoUpdate(it) }
                    )
                }
            )
        }

        Spacer(Modifier.height(16.dp))
        PrimaryButton(
            text = if (update.checking) "Memeriksa…" else "Periksa sekarang",
            onClick = { vm.checkAppUpdateNow() },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
            icon = if (update.checking) null else AppIcons.Refresh
        )

        Spacer(Modifier.height(16.dp))

        if (update.downloading) {
            SusuiCard {
                Text(
                    text = "Mengunduh pembaruan… ${update.progress}%",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.ink
                )
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { update.progress.coerceIn(0, 100) / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = colors.primary,
                    trackColor = colors.surfaceVariant
                )
                Text(
                    text = "Setelah selesai, dialog pemasangan dari sistem akan terbuka.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
        }

        if (update.checking) {
            SusuiCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp,
                        color = colors.primary
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Memeriksa pembaruan…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.ink
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        if (release != null && !update.checking) {
            AvailableCard(
                release = release,
                enabled = !busy,
                onDownload = { vm.downloadAppUpdate() },
                onBrowser = { vm.openReleasePage() }
            )
        }

        val message = update.message
        if (message != null) {
            Spacer(Modifier.height(12.dp))
            SusuiCard(
                color = colors.warningContainer,
                border = BorderStroke(1.dp, colors.warningBorder)
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = AppIcons.Warning,
                        contentDescription = null,
                        tint = colors.warning,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.warning,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (update.upToDate && release == null && !update.checking && !update.downloading) {
            SusuiCard(
                color = colors.sageContainer,
                border = BorderStroke(1.dp, colors.sageContainer)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AppIcons.CheckCircle,
                        contentDescription = null,
                        tint = colors.onSageContainer,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Kamu memakai versi terbaru",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSageContainer
                    )
                }
            }
        }

        if (!busy && release == null && message == null && !update.upToDate) {
            SusuiCard {
                Text(
                    text = if (BuildConfig.UPDATE_REPO.isBlank()) {
                        "Kanal pembaruan belum diatur."
                    } else {
                        "Tekan Periksa sekarang untuk melihat apakah ada versi baru di GitHub Releases."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = "Pembaruan diunduh dari GitHub Releases dan dipasang lewat dialog sistem. Susui tidak memasang pembaruan secara diam-diam.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.muted,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
private fun AvailableCard(
    release: ReleaseInfo,
    enabled: Boolean,
    onDownload: () -> Unit,
    onBrowser: () -> Unit
) {
    val tag = if (release.tagName.startsWith("v", ignoreCase = true)) release.tagName else "v${release.tagName}"
    SusuiCard {
        Pill(text = "VERSI BARU", container = colors.primaryContainer, content = colors.onPrimaryContainer)
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Versi baru tersedia: $tag",
            style = MaterialTheme.typography.titleLarge,
            color = colors.ink
        )
        if (release.notes.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = release.notes.trim(),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink.copy(alpha = 0.82f)
            )
        }
        Spacer(Modifier.height(14.dp))
        PrimaryButton(
            text = UpdatePolicy.DOWNLOAD,
            onClick = onDownload,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        SoftButton(
            text = UpdatePolicy.BROWSER,
            onClick = onBrowser,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun formatLastChecked(ms: Long): String {
    if (ms <= 0L) return "Belum pernah"
    return runCatching {
        DateTimeFormatter.ofPattern("d MMM yyyy, HH.mm", Locale.forLanguageTag("id-ID"))
            .format(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()))
    }.getOrDefault("Belum pernah")
}
