package id.zoldy.susui.ui.encyclopedia

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.zoldy.susui.SusuiViewModel
import id.zoldy.susui.data.SusuiFormat
import id.zoldy.susui.encyclopedia.Article
import id.zoldy.susui.encyclopedia.ArticleSection
import id.zoldy.susui.encyclopedia.SourceRef
import id.zoldy.susui.ui.components.AppIcons
import id.zoldy.susui.ui.components.EmptyState
import id.zoldy.susui.ui.components.IconBadge
import id.zoldy.susui.ui.components.Illustration
import id.zoldy.susui.ui.components.RoundIconButton
import id.zoldy.susui.ui.theme.colors
import java.util.Locale

@Composable
fun ArticleScreen(
    vm: SusuiViewModel,
    articleId: String,
    modifier: Modifier = Modifier,
    onBack: () -> Unit
) {
    val content by vm.content.collectAsStateWithLifecycle()
    val article = content.byId(articleId)
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var sourcesExpanded by remember(articleId) { mutableStateOf(false) }

    val share: (() -> Unit)? = article?.let { a ->
        {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, "${a.title}\n\n${a.summary}\n\nDari aplikasi Susui")
            }
            runCatching { context.startActivity(Intent.createChooser(send, "Bagikan panduan")) }
        }
    }
    val call119: () -> Unit = {
        runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:119"))) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 32.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundIconButton(
                icon = AppIcons.ArrowBack,
                contentDescription = "Kembali",
                onClick = onBack
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = article?.domain?.label.orEmpty(),
                style = MaterialTheme.typography.titleSmall,
                color = colors.muted,
                modifier = Modifier.weight(1f)
            )
            if (share != null) {
                RoundIconButton(
                    icon = AppIcons.Share,
                    contentDescription = "Bagikan panduan",
                    onClick = share
                )
            }
        }

        if (article == null) {
            Spacer(Modifier.height(24.dp))
            EmptyState(
                icon = AppIcons.Search,
                title = "Panduan tidak ditemukan",
                body = "Panduan yang kamu cari tidak tersedia di versi konten ini.",
                actionLabel = "Kembali",
                onAction = onBack
            )
        } else {
            ArticleBody(
                article = article,
                sourcesExpanded = sourcesExpanded,
                onToggleSources = { sourcesExpanded = !sourcesExpanded },
                onCall = call119,
                onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } }
            )
        }
    }
}

@Composable
private fun ArticleBody(
    article: Article,
    sourcesExpanded: Boolean,
    onToggleSources: () -> Unit,
    onCall: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    Spacer(Modifier.height(10.dp))
    Text(
        text = article.category.uppercase(Locale.forLanguageTag("id-ID")),
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
        color = colors.primary
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = article.title,
        style = MaterialTheme.typography.headlineMedium,
        color = colors.ink
    )
    Text(
        text = "Ditinjau ${SusuiFormat.formatDate(article.reviewed)} · ${article.readMinutes} mnt baca",
        style = MaterialTheme.typography.bodySmall,
        color = colors.muted,
        modifier = Modifier.padding(top = 6.dp)
    )

    val illustration = article.illustration
    if (illustration != null) {
        Spacer(Modifier.height(14.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(214.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(colors.surfaceVariant)
                .border(1.dp, colors.outline, RoundedCornerShape(24.dp))
                .padding(6.dp)
        ) {
            Illustration(
                id = illustration,
                modifier = Modifier.fillMaxSize(),
                contentDescription = article.title
            )
        }
    }

    Spacer(Modifier.height(16.dp))
    Text(
        text = article.summary,
        style = MaterialTheme.typography.bodyLarge,
        color = colors.ink
    )
    Spacer(Modifier.height(18.dp))

    // Emergency guides put the red call card and "Telepon 119" right under the summary so nobody has
    // to scroll past the list before finding how to get help.
    val emergencyWarning = if (article.emergency) {
        article.sections.filterIsInstance<ArticleSection.Warning>().firstOrNull()
    } else {
        null
    }
    if (emergencyWarning != null) {
        EmergencyHero(title = emergencyWarning.title, text = emergencyWarning.text, onCall = onCall)
    }
    article.sections.forEach { section ->
        if (section != emergencyWarning) {
            ArticleSectionView(section = section, emergency = article.emergency)
        }
    }

    SourcesBlock(
        sources = article.sources,
        expanded = sourcesExpanded,
        onToggle = onToggleSources,
        onOpenUrl = onOpenUrl
    )

    Spacer(Modifier.height(12.dp))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.tipBackground)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            IconBadge(
                icon = AppIcons.Info,
                tint = colors.muted,
                background = colors.surface,
                size = 28.dp,
                iconSize = 16.dp
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Halaman ini untuk pengetahuan, bukan pengganti nasihat tenaga kesehatan.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                modifier = Modifier.weight(1f).padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun SourcesBlock(
    sources: List<SourceRef>,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    if (sources.isEmpty()) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .border(1.dp, colors.outline, RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Sumber: ${sources.joinToString(" · ") { it.label }}",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = colors.ink
        )
        TextButton(
            onClick = onToggle,
            modifier = Modifier.padding(top = 2.dp)
        ) {
            Text(
                text = if (expanded) "Sembunyikan rujukan" else "Lihat rujukan",
                style = MaterialTheme.typography.labelLarge,
                color = colors.primary
            )
        }
        if (expanded) {
            sources.forEachIndexed { index, source ->
                if (index > 0) {
                    Spacer(Modifier.height(10.dp))
                }
                Column(Modifier.fillMaxWidth()) {
                    Text(
                        text = source.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.ink
                    )
                    Text(
                        text = source.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    val url = source.url
                    if (!url.isNullOrBlank()) {
                        Text(
                            text = url,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.primary,
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onOpenUrl(url) }
                                .padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
