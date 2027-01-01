package id.zoldy.susui.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.zoldy.susui.BuildConfig
import id.zoldy.susui.ui.components.AppIcons
import id.zoldy.susui.ui.components.GroupDivider
import id.zoldy.susui.ui.components.IconBadge
import id.zoldy.susui.ui.components.RoundIconButton
import id.zoldy.susui.ui.components.SectionLabel
import id.zoldy.susui.ui.components.SusuiCard
import id.zoldy.susui.ui.theme.colors

private data class Principle(val title: String, val body: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)
private data class SourceEntry(val label: String, val detail: String, val url: String)

private val PRINCIPLES = listOf(
    Principle("Data lokal", "Catatan menyusui dan pengaturan tersimpan di perangkat ini.", AppIcons.Shield),
    Principle("Tanpa akun", "Tidak perlu daftar, login, atau sinkronisasi cloud.", AppIcons.Lock),
    Principle("Tanpa iklan", "Tidak ada iklan, analitik, atau pelacakan.", AppIcons.Favorite),
    Principle("Tidak menghakimi", "Panduan berbasis bukti, bukan aturan kaku yang membuat Bunda merasa gagal.", AppIcons.Heart)
)

private val SOURCES = listOf(
    SourceEntry(
        "AAP 2022",
        "American Academy of Pediatrics. Breastfeeding and the Use of Human Milk; Safe Sleep guidance (2022).",
        "https://www.aap.org"
    ),
    SourceEntry(
        "WHO / UNICEF",
        "WHO & UNICEF. Breastfeeding recommendations dan Baby-friendly Hospital Initiative.",
        "https://www.who.int/health-topics/breastfeeding"
    ),
    SourceEntry(
        "Kemenkes RI",
        "Kementerian Kesehatan RI. Buku Kesehatan Ibu dan Anak (Buku KIA) dan pedoman terkait.",
        "https://kemkes.go.id"
    ),
    SourceEntry(
        "CDC",
        "Centers for Disease Control and Prevention. Human Milk Storage Guidelines.",
        "https://www.cdc.gov/breastfeeding/"
    ),
    SourceEntry(
        "ACOG",
        "American College of Obstetricians and Gynecologists. Clinical Practice Guideline No. 4 (2023).",
        "https://www.acog.org"
    ),
    SourceEntry(
        "Cochrane / ABM",
        "Cochrane reviews dan Academy of Breastfeeding Medicine protocols.",
        "https://www.bfmed.org"
    ),
    SourceEntry(
        "WHO IMCI",
        "World Health Organization. Integrated Management of Childhood Illness (IMCI).",
        "https://www.who.int/health-topics/child-health"
    )
)

@Composable
fun AboutScreen(modifier: Modifier = Modifier, onBack: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    val openUrl: (String) -> Unit = { url -> runCatching { uriHandler.openUri(url) } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 32.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundIconButton(icon = AppIcons.ArrowBack, contentDescription = "Kembali", onClick = onBack)
            Spacer(Modifier.width(12.dp))
            Text("Tentang", style = MaterialTheme.typography.headlineMedium, color = colors.ink)
        }

        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = AppIcons.Heart, tint = colors.onPrimaryContainer, background = colors.primaryContainer, size = 54.dp, iconSize = 26.dp)
            Spacer(Modifier.width(14.dp))
            Column {
                Text("Susui", style = MaterialTheme.typography.headlineMedium, color = colors.ink)
                Text(
                    "v${BuildConfig.VERSION_NAME} · Pendamping menyusui & newborn",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Susui membantu Bunda mengingat jadwal menyusui, mencatat sesi, dan membaca panduan berbasis bukti tentang menyusui serta perawatan bayi baru lahir — semuanya di perangkat sendiri.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.ink.copy(alpha = 0.85f)
        )

        Spacer(Modifier.height(22.dp))
        SectionLabel("Prinsip")
        Spacer(Modifier.height(8.dp))
        SusuiCard(contentPadding = PaddingValues(0.dp)) {
            PRINCIPLES.forEachIndexed { index, principle ->
                if (index > 0) GroupDivider()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    IconBadge(icon = principle.icon, tint = colors.primary, background = colors.primaryContainer, size = 36.dp, iconSize = 18.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(principle.title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                        Text(
                            principle.body,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionLabel("Sumber ensiklopedia")
        Spacer(Modifier.height(8.dp))
        SusuiCard(contentPadding = PaddingValues(0.dp)) {
            SOURCES.forEachIndexed { index, source ->
                if (index > 0) GroupDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { openUrl(source.url) }
                        .padding(horizontal = 14.dp, vertical = 11.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            source.label,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.ink,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "Buka tautan",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.primary
                        )
                        Icon(
                            imageVector = AppIcons.ChevronRight,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        source.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionLabel("Lisensi & kredit")
        Spacer(Modifier.height(8.dp))
        SusuiCard {
            CreditLine("Plus Jakarta Sans", "Huruf antarmuka. SIL Open Font License 1.1; berkas lisensi disertakan di dalam aplikasi.")
            Spacer(Modifier.height(10.dp))
            CreditLine("Ilustrasi 2D", "Dibuat khusus untuk Susui dengan gaya datar hangat.")
            Spacer(Modifier.height(10.dp))
            CreditLine("Teks ensiklopedia", "Ditulis ulang dalam bahasa sederhana dari pedoman publik; bukan salinan. Bukan pengganti nasihat tenaga kesehatan.")
        }

        Spacer(Modifier.height(22.dp))
        SectionLabel("Kebijakan privasi")
        Spacer(Modifier.height(8.dp))
        SusuiCard {
            Text(
                text = "Data catatan menyusui dan pengaturan disimpan di perangkat ini dan tidak diunggah ke server mana pun.\n\n" +
                    "Internet hanya dipakai untuk memeriksa dan mengunduh pembaruan konten serta pembaruan aplikasi yang bersifat opsional. Tidak ada akun, iklan, analitik, atau pelacakan.\n\n" +
                    "Cadangan hanya ditulis ke file yang kamu pilih sendiri. Izin yang diminta: notifikasi untuk pengingat, alarm tepat waktu, tampilan layar kunci (opsional), getaran dan wake lock singkat, pembaruan jadwal setelah perangkat menyala ulang, akses internet dan status jaringan, serta pemasangan APK pembaruan oleh pengguna.",
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = MaterialTheme.typography.bodyMedium.lineHeight),
                color = colors.ink.copy(alpha = 0.85f)
            )
        }

        Spacer(Modifier.height(22.dp))
        SectionLabel("Lisensi sumber terbuka")
        Spacer(Modifier.height(8.dp))
        SusuiCard {
            CreditLine("AndroidX", "Compose, Room, Lifecycle, Navigation, Activity, Core — Apache License 2.0.")
            Spacer(Modifier.height(10.dp))
            CreditLine("Kotlin & kotlinx.coroutines", "Apache License 2.0.")
            Spacer(Modifier.height(10.dp))
            CreditLine("Material Icons", "Apache License 2.0.")
        }

        Spacer(Modifier.height(22.dp))
        Text(
            text = "Susui v${BuildConfig.VERSION_NAME} · kode versi ${BuildConfig.VERSION_CODE}",
            style = MaterialTheme.typography.bodySmall,
            color = colors.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CreditLine(title: String, body: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.ink
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = colors.muted,
            modifier = Modifier.padding(top = 1.dp)
        )
    }
}
