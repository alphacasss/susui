package id.zoldy.susui.encyclopedia

/** Simple, offline, case-insensitive search: every query word must match somewhere; title hits rank highest. */
object EncyclopediaSearch {
    fun search(articles: List<Article>, query: String): List<Article> {
        val tokens = query.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()
        return articles.mapNotNull { article ->
            val title = article.title.lowercase()
            val meta = buildString {
                append(article.summary).append(' ').append(article.category).append(' ')
                append(article.searchTerms.joinToString(" "))
            }.lowercase()
            val body = sectionText(article).lowercase()
            var score = 0
            var matchedAll = true
            for (token in tokens) {
                val inTitle = title.contains(token)
                val inMeta = meta.contains(token)
                val inBody = body.contains(token)
                if (!inTitle && !inMeta && !inBody) {
                    matchedAll = false
                    break
                }
                if (inTitle) score += 3
                if (inMeta) score += 2
                if (inBody) score += 1
            }
            if (matchedAll) article to score else null
        }.sortedWith(compareByDescending<Pair<Article, Int>> { it.second }.thenBy { it.first.title })
            .map { it.first }
    }

    private fun sectionText(article: Article): String = buildString {
        for (section in article.sections) {
            when (section) {
                is ArticleSection.Paragraph -> append(section.text).append(' ')
                is ArticleSection.Steps -> section.items.forEach { append(it.title).append(' ').append(it.text).append(' ') }
                is ArticleSection.Cards -> section.items.forEach { append(it.label).append(' ').append(it.title).append(' ').append(it.text).append(' ') }
                is ArticleSection.Dos -> section.items.forEach { append(it.label).append(' ').append(it.text).append(' ') }
                is ArticleSection.Reassure -> {
                    append(section.title).append(' ')
                    section.items.forEach { append(it).append(' ') }
                }
                is ArticleSection.Warning -> append(section.title).append(' ').append(section.text).append(' ')
                is ArticleSection.Checklist -> section.items.forEach { append(it).append(' ') }
            }
        }
    }
}
