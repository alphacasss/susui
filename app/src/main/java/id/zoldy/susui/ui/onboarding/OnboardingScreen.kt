package id.zoldy.susui.ui.onboarding

import androidx.compose.foundation.background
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.zoldy.susui.SusuiViewModel
import id.zoldy.susui.ui.PermissionState
import id.zoldy.susui.ui.components.AppIcons
import id.zoldy.susui.ui.components.IconBadge
import id.zoldy.susui.ui.components.Illustration
import id.zoldy.susui.ui.components.PillButton
import id.zoldy.susui.ui.components.PrimaryButton
import id.zoldy.susui.ui.components.SusuiCard
import id.zoldy.susui.ui.openBatterySettings
import id.zoldy.susui.ui.openExactAlarmSettings
import id.zoldy.susui.ui.openFullScreenSettings
import id.zoldy.susui.ui.rememberPermissionState
import id.zoldy.susui.ui.theme.colors
import kotlinx.coroutines.launch

/** Three-page first-run introduction with a permission checklist for reliable reminders. */
@Composable
fun OnboardingScreen(
    vm: SusuiViewModel,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val permissionState = rememberPermissionState()
    val page = pagerState.currentPage

    fun finish() {
        vm.completeOnboarding()
        onDone()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Susui",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = colors.primary,
                modifier = Modifier.weight(1f)
            )
            if (page < 2) {
                TextButton(onClick = { finish() }) {
                    Text("Lewati", style = MaterialTheme.typography.labelLarge, color = colors.muted)
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { index ->
            when (index) {
                0 -> WelcomePage()
                1 -> PermissionPage(permissionState)
                else -> PrivacyPage()
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(3) { index ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (index == page) 10.dp else 8.dp)
                        .clip(CircleShape)
                        .background(if (index == page) colors.primary else colors.outline)
                )
            }
        }

        PrimaryButton(
            text = if (page == 2) "Mulai pakai Susui" else "Lanjut",
            onClick = {
                if (page < 2) {
                    scope.launch { pagerState.animateScrollToPage(page + 1) }
                } else {
                    finish()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        )
    }
}

@Composable
private fun PageContainer(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 6.dp, bottom = 12.dp)
    ) {
        content()
    }
}

@Composable
private fun PageHeading(title: String, body: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.headlineMedium,
        color = colors.ink,
        modifier = Modifier.padding(top = 18.dp)
    )
    Text(
        text = body,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.muted,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun FeatureRow(icon: ImageVector, title: String, body: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp),
        verticalAlignment = Alignment.Top
    ) {
        IconBadge(icon = icon, tint = colors.onPrimaryContainer, background = colors.primaryContainer)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun WelcomePage() {
    PageContainer {
        Illustration(
            id = "ill_menyusui",
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(28.dp)),
            contentDescription = "Ilustrasi Bunda menyusui bayi"
        )
        PageHeading(
            title = "Selamat datang, Bunda",
            body = "Susui menemani hari-hari awal menyusui dengan tenang. Semua catatan tersimpan di HP ini saja."
        )
        FeatureRow(
            icon = AppIcons.Clock,
            title = "Timer menyusui",
            body = "Catat sisi kiri atau kanan, ganti sisi sekali ketuk, dan lihat timer berjalan di panel notifikasi."
        )
        FeatureRow(
            icon = AppIcons.Notifications,
            title = "Pengingat sesuai ritme",
            body = "Atur interval dan jam tenang. Alarm tetap berbunyi walau layar terkunci."
        )
        FeatureRow(
            icon = AppIcons.Book,
            title = "Ensiklopedia & tips",
            body = "Panduan menyusui dan newborn yang bisa dibaca offline, kapan pun dibutuhkan."
        )
    }
}

@Composable
private fun PermissionPage(state: PermissionState) {
    val context = LocalContext.current
    PageContainer {
        Illustration(
            id = "ill_sleep",
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(RoundedCornerShape(28.dp)),
            contentDescription = "Ilustrasi bayi tertidur nyaman"
        )
        PageHeading(
            title = "Biar pengingat tidak terlewat",
            body = "Izinkan beberapa hal berikut agar alarm berbunyi tepat waktu. Semua bisa diubah nanti di Pengaturan."
        )
        Spacer(Modifier.height(14.dp))
        SusuiCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
            PermissionCheckRow(
                title = "Notifikasi",
                description = "Agar pengingat dan timer muncul di layar.",
                granted = state.status.notifications,
                actionLabel = "Aktifkan",
                onAction = state.requestNotifications
            )
            PermissionCheckRow(
                title = "Alarm tepat waktu",
                description = "Agar alarm berbunyi sesuai jadwal, bukan ditunda sistem.",
                granted = state.status.exactAlarm,
                actionLabel = "Aktifkan",
                onAction = { openExactAlarmSettings(context) }
            )
            PermissionCheckRow(
                title = "Tampilan layar kunci",
                description = "Opsional — alarm tetap berbunyi tanpa ini.",
                granted = state.status.fullScreen,
                actionLabel = "Aktifkan",
                onAction = { openFullScreenSettings(context) }
            )
            PermissionCheckRow(
                title = "Baterai",
                description = "Opsional — izinkan Susui berjalan di latar belakang bila alarm sering terlambat.",
                granted = null,
                actionLabel = "Atur",
                onAction = { openBatterySettings(context) }
            )
        }
    }
}

@Composable
private fun PermissionCheckRow(
    title: String,
    description: String,
    granted: Boolean?,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = when (granted) {
                true -> Icons.Rounded.CheckCircle
                false -> Icons.Rounded.Warning
                null -> Icons.Rounded.Info
            },
            contentDescription = when (granted) {
                true -> "Aktif"
                false -> "Belum aktif"
                null -> "Opsional"
            },
            tint = when (granted) {
                true -> colors.sage
                false -> colors.warning
                null -> colors.muted
            },
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.ink)
            Text(description, style = MaterialTheme.typography.bodySmall, color = colors.muted, modifier = Modifier.padding(top = 1.dp))
        }
        if (granted != true) {
            Spacer(Modifier.width(8.dp))
            PillButton(text = actionLabel, onClick = onAction)
        }
    }
}

@Composable
private fun PrivacyPage() {
    PageContainer {
        Illustration(
            id = "ill_tummy",
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(28.dp)),
            contentDescription = "Ilustrasi waktu tengkurap bersama Bunda"
        )
        PageHeading(
            title = "Panduan & catatan milik Bunda",
            body = "Susui dibuat sederhana: tanpa akun, tanpa iklan, tanpa pelacakan."
        )
        Spacer(Modifier.height(6.dp))
        FeatureRow(
            icon = AppIcons.Shield,
            title = "Data di HP ini saja",
            body = "Catatan menyusui, pengaturan, dan cadangan tersimpan lokal. Kamu bisa mengekspor CSV untuk bidan atau dokter."
        )
        FeatureRow(
            icon = AppIcons.Favorite,
            title = "Konten yang bisa diperbarui",
            body = "Panduan ensiklopedia dapat diperbarui lewat internet, dan tetap bisa dibaca offline."
        )
        FeatureRow(
            icon = AppIcons.Battery,
            title = "Siap dipakai kapan saja",
            body = "Tambahkan widget Susui di layar utama untuk mulai atau menghentikan timer tanpa membuka aplikasi."
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Konten medis bersifat informasi umum dan bukan pengganti konsultasi tenaga kesehatan.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.muted,
            textAlign = TextAlign.Start
        )
    }
}
