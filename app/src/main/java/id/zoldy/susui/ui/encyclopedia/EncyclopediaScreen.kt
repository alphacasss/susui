package id.zoldy.susui.ui.encyclopedia

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.zoldy.susui.SusuiViewModel
import id.zoldy.susui.data.EncyclopediaDomain
import id.zoldy.susui.data.SusuiFormat
import id.zoldy.susui.encyclopedia.Article
import id.zoldy.susui.encyclopedia.ArticleSection
import id.zoldy.susui.encyclopedia.EncyclopediaSearch
import id.zoldy.susui.ui.components.AppIcons
import id.zoldy.susui.ui.components.GroupDivider
import id.zoldy.susui.ui.components.IconBadge
import id.zoldy.susui.ui.components.Illustration
import id.zoldy.susui.ui.components.Pill
import id.zoldy.susui.ui.components.RoundIconButton
import id.zoldy.susui.ui.components.ScreenTitle
import id.zoldy.susui.ui.components.SearchField
import id.zoldy.susui.ui.components.SectionLabel
import id.zoldy.susui.ui.components.Segmented
import id.zoldy.susui.ui.components.SusuiCard
import id.zoldy.susui.ui.theme.colors

private val BREASTFEEDING_CATEGORIES = listOf("Perlekatan", "Tanda lapar", "Suplai ASI", "Tanda bahaya")
private val NEWBORN_CATEGORIES = listOf("Tidur aman", "Menenangkan", "Perawatan", "Tanda bahaya")

private data class CategoryStyle(val icon: ImageVector, val tint: Color, val background: Color)

@Composable
private fun categoryStyle(category: String): CategoryStyle = when (category) {
    "Perlekatan", "Tidur aman" -> CategoryStyle(AppIcons.Favorite, colors.primary, colors.primaryContainer)
    "Tanda lapar", "Menenangkan" -> CategoryStyle(AppIcons.Heart, colors.onSageContainer, colors.sageContainer)
    "Suplai ASI", "Perawatan" -> CategoryStyle(AppIcons.Drop, colors.warning, colors.warningContainer)
    "Tanda bahaya" -> CategoryStyle(AppIcons.Warning, colors.danger, colors.dangerContainer)
    else -> CategoryStyle(AppIcons.Book, colors.primary, colors.primaryContainer)
}

@Composable
fun EncyclopediaScreen(
    vm: SusuiViewModel,
    modifier: Modifier = Modifier,
    onOpenArticle: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val content by vm.content.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf<String?>(null) }

    val trimmed = query.trim()
    val searching = trimmed.length >= 2
    val results = remember(content, trimmed) {
        if (searching) EncyclopediaSearch.search(content.articles, trimmed) else emptyList()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 28.dp)
    ) {
        ScreenTitle(
            title = "Ensiklopedia",
            subtitle = "Panduan untuk Bunda & si kecil",
            trailing = {
                RoundIconButton(
                    icon = AppIcons.Settings,
                    contentDescription = "Pengaturan",
                    onClick = onOpenSettings
                )
            }
        )
        Spacer(Modifier.height(16.dp))
        SearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = if (settings.encyclopediaDomain == EncyclopediaDomain.NEWBORN) {
                "Cari topik, mis. tidur aman"
            } else {
                "Cari topik, mis. perlekatan"
            }
        )

        if (searching) {
            Spacer(Modifier.height(18.dp))
            if (results.isEmpty()) {
                SearchEmpty()
            } else {
                Text(
                    text = "${results.size} panduan ditemukan",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                    modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
                )
                EncyclopediaDomain.entries.forEach { domain ->
                    val list = results.filter { it.domain == domain }
                    if (list.isNotEmpty()) {
                        SectionLabel(domain.label, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                        SusuiCard(contentPadding = PaddingValues(0.dp)) {
                            list.forEachIndexed { index, article ->
                                if (index > 0) GroupDivider()
                                ArticleRow(
                                    article = article,
                                    meta = "${article.category} · ${SusuiFormat.articleMeta(article)}",
                                    onClick = { onOpenArticle(article.id) }
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        } else {
            Spacer(Modifier.height(14.dp))
            Segmented(
                options = EncyclopediaDomain.entries.map { it.label },
                selectedIndex = settings.encyclopediaDomain.ordinal,
                onSelect = { index ->
                    selectedCategory = null
                    vm.setDomain(EncyclopediaDomain.entries[index])
                }
            )
            Spacer(Modifier.height(18.dp))
            when (settings.encyclopediaDomain) {
                EncyclopediaDomain.BREASTFEEDING -> BreastfeedingHome(
                    articles = content.articlesIn(EncyclopediaDomain.BREASTFEEDING),
                    counts = { content.countIn(EncyclopediaDomain.BREASTFEEDING, it) },
                    selectedCategory = selectedCategory,
                    onToggleCategory = { category ->
                        selectedCategory = if (selectedCategory == category) null else category
                    },
                    onClearCategory = { selectedCategory = null },
                    onOpenArticle = onOpenArticle
                )
                EncyclopediaDomain.NEWBORN -> NewbornHome(
                    articles = content.articlesIn(EncyclopediaDomain.NEWBORN),
                    counts = { content.countIn(EncyclopediaDomain.NEWBORN, it) },
                    selectedCategory = selectedCategory,
                    onToggleCategory = { category ->
                        selectedCategory = if (selectedCategory == category) null else category
                    },
                    onClearCategory = { selectedCategory = null },
                    onOpenArticle = onOpenArticle
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Konten v${content.version} · diperbarui ${SusuiFormat.formatDate(content.updated)}. Untuk pengetahuan, bukan pengganti nasihat tenaga kesehatan.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun SearchEmpty() {
    SusuiCard(contentPadding = PaddingValues(20.dp)) {
        IconBadge(icon = AppIcons.Search, tint = colors.primary, background = colors.primaryContainer, size = 46.dp, iconSize = 22.dp)
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Belum ada panduan dengan kata itu.",
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink
        )
        Text(
            text = "Coba: perlekatan, tidur aman, pompa",
            style = MaterialTheme.typography.bodySmall,
            color = colors.muted,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun BreastfeedingHome(
    articles: List<Article>,
    counts: (String) -> Int,
    selectedCategory: String?,
    onToggleCategory: (String) -> Unit,
    onClearCategory: () -> Unit,
    onOpenArticle: (String) -> Unit
) {
    val featured = articles.firstOrNull { it.featured } ?: articles.firstOrNull()
    if (featured != null) {
        FeaturedCard(article = featured, onClick = { onOpenArticle(featured.id) })
        Spacer(Modifier.height(22.dp))
    }
    SectionLabel("Kategori menyusui")
    Spacer(Modifier.height(8.dp))
    CategoryGrid(
        categories = BREASTFEEDING_CATEGORIES,
        counts = counts,
        selectedCategory = selectedCategory,
        onToggleCategory = onToggleCategory
    )
    Spacer(Modifier.height(22.dp))
    ArticleListSection(
        title = selectedCategory ?: "Mulai dari sini",
        articles = articles.filter { selectedCategory == null || it.category == selectedCategory },
        showClear = selectedCategory != null,
        onClear = onClearCategory,
        onOpenArticle = onOpenArticle
    )
}

@Composable
private fun NewbornHome(
    articles: List<Article>,
    counts: (String) -> Int,
    selectedCategory: String?,
    onToggleCategory: (String) -> Unit,
    onClearCategory: () -> Unit,
    onOpenArticle: (String) -> Unit
) {
    SectionLabel("Topik newborn")
    Spacer(Modifier.height(8.dp))
    CategoryGrid(
        categories = NEWBORN_CATEGORIES,
        counts = counts,
        selectedCategory = selectedCategory,
        onToggleCategory = onToggleCategory
    )
    Spacer(Modifier.height(22.dp))
    ArticleListSection(
        title = selectedCategory ?: "Panduan newborn",
        articles = articles.filter { selectedCategory == null || it.category == selectedCategory },
        showClear = selectedCategory != null,
        onClear = onClearCategory,
        onOpenArticle = onOpenArticle
    )
    Spacer(Modifier.height(16.dp))
    SusuiCard(
        onClick = { onOpenArticle("tanda-bahaya-newborn") },
        color = colors.dangerContainer,
        border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.25f)),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = AppIcons.Warning, tint = colors.danger, background = colors.surface)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Tanda bahaya newborn",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onDangerContainer
                )
                Text(
                    text = "Kenali yang tidak boleh ditunggu",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onDangerContainer.copy(alpha = 0.85f),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Icon(
                imageVector = AppIcons.ChevronRight,
                contentDescription = null,
                tint = colors.onDangerContainer,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun FeaturedCard(article: Article, onClick: () -> Unit) {
    SusuiCard(onClick = onClick, contentPadding = PaddingValues(14.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(colors.surfaceVariant)
        ) {
            Illustration(
                id = article.illustration,
                modifier = Modifier.fillMaxSize(),
                contentDescription = article.title
            )
        }
        Spacer(Modifier.height(12.dp))
        Pill(text = "PANDUAN PILIHAN", container = colors.primaryContainer, content = colors.onPrimaryContainer)
        Spacer(Modifier.height(8.dp))
        Text(
            text = article.title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.ink
        )
        Text(
            text = article.summary,
            style = MaterialTheme.typography.bodySmall,
            color = colors.muted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp)
        )
        Text(
            text = featuredMeta(article),
            style = MaterialTheme.typography.labelMedium,
            color = colors.muted,
            modifier = Modifier.padding(top = 8.dp)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 8.dp)
        ) {
            Text(
                text = "Baca panduan",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.primary
            )
            Icon(
                imageVector = AppIcons.ChevronRight,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun featuredMeta(article: Article): String {
    val steps = article.sections.filterIsInstance<ArticleSection.Steps>().firstOrNull()?.items?.size
    return if (steps != null && steps > 0) {
        "$steps langkah bergambar · ${article.readMinutes} mnt baca"
    } else {
        "Fakta jurnal · ${article.readMinutes} mnt baca"
    }
}

@Composable
private fun CategoryGrid(
    categories: List<String>,
    counts: (String) -> Int,
    selectedCategory: String?,
    onToggleCategory: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        categories.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { category ->
                    CategoryTile(
                        category = category,
                        count = counts(category),
                        selected = selectedCategory == category,
                        onClick = { onToggleCategory(category) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CategoryTile(
    category: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = categoryStyle(category)
    SusuiCard(
        modifier = modifier.heightIn(min = 96.dp),
        onClick = onClick,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) colors.primary else colors.outline),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = style.icon, tint = style.tint, background = style.background, size = 36.dp, iconSize = 18.dp)
            Spacer(Modifier.weight(1f))
            Text(
                text = "$count panduan",
                style = MaterialTheme.typography.labelSmall,
                color = colors.muted,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = category,
            style = MaterialTheme.typography.titleSmall,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ArticleListSection(
    title: String,
    articles: List<Article>,
    showClear: Boolean,
    onClear: () -> Unit,
    onOpenArticle: (String) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SectionLabel(title, modifier = Modifier.weight(1f))
        if (showClear) {
            TextButton(onClick = onClear) {
                Text("Semua", style = MaterialTheme.typography.labelLarge, color = colors.primary)
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    if (articles.isEmpty()) {
        SusuiCard(contentPadding = PaddingValues(16.dp)) {
            Text(
                text = "Belum ada panduan di kategori ini.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.muted
            )
        }
    } else {
        SusuiCard(contentPadding = PaddingValues(0.dp)) {
            articles.forEachIndexed { index, article ->
                if (index > 0) GroupDivider()
                ArticleRow(
                    article = article,
                    meta = SusuiFormat.articleMeta(article),
                    onClick = { onOpenArticle(article.id) }
                )
            }
        }
    }
}

@Composable
private fun ArticleRow(
    article: Article,
    meta: String,
    onClick: () -> Unit
) {
    val style = categoryStyle(article.category)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon = style.icon, tint = style.tint, background = style.background, size = 40.dp, iconSize = 19.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = article.title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                color = colors.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        Spacer(Modifier.width(6.dp))
        Icon(
            imageVector = AppIcons.ChevronRight,
            contentDescription = null,
            tint = colors.muted,
            modifier = Modifier.size(20.dp)
        )
    }
}
