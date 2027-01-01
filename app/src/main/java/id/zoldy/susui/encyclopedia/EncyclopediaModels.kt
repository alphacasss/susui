package id.zoldy.susui.encyclopedia

import id.zoldy.susui.data.EncyclopediaDomain

class ContentValidationException(message: String) : Exception(message)

data class SourceRef(val label: String, val detail: String, val url: String? = null)

enum class DosKind { DO, AVOID }

data class Step(val title: String, val text: String, val visual: String? = null)

data class CardItem(val label: String, val title: String, val text: String)

data class DosItem(val kind: DosKind, val label: String, val text: String)

sealed interface ArticleSection {
    data class Paragraph(val text: String) : ArticleSection
    data class Steps(val items: List<Step>) : ArticleSection
    data class Cards(val letters: Boolean, val items: List<CardItem>) : ArticleSection
    data class Dos(val items: List<DosItem>) : ArticleSection
    data class Reassure(val title: String, val items: List<String>) : ArticleSection
    data class Warning(val title: String, val text: String) : ArticleSection
    data class Checklist(val items: List<String>) : ArticleSection
}

data class Article(
    val id: String,
    val domain: EncyclopediaDomain,
    val category: String,
    val title: String,
    val summary: String,
    val readMinutes: Int,
    val reviewed: String,
    val featured: Boolean,
    val illustration: String?,
    val emergency: Boolean,
    val searchTerms: List<String>,
    val sections: List<ArticleSection>,
    val sources: List<SourceRef>
)

data class EncyclopediaContent(
    val schema: Int,
    val version: Int,
    val updated: String,
    val articles: List<Article>
) {
    fun articlesIn(domain: EncyclopediaDomain): List<Article> = articles.filter { it.domain == domain }

    fun featuredFor(domain: EncyclopediaDomain): Article? =
        articles.firstOrNull { it.domain == domain && it.featured } ?: articles.firstOrNull { it.domain == domain }

    fun byId(id: String): Article? = articles.firstOrNull { it.id == id }

    fun categoriesFor(domain: EncyclopediaDomain): List<String> =
        articlesIn(domain).map { it.category }.distinct()

    fun countIn(domain: EncyclopediaDomain, category: String): Int =
        articles.count { it.domain == domain && it.category == category }

    fun searchableText(article: Article): String = buildString {
        append(article.title).append(' ')
        append(article.summary).append(' ')
        append(article.category).append(' ')
        append(article.searchTerms.joinToString(" "))
    }
}
