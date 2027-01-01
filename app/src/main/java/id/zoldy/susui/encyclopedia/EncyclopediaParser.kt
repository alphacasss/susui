package id.zoldy.susui.encyclopedia

import id.zoldy.susui.data.EncyclopediaDomain
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Parses and validates encyclopedia JSON. Unknown section types are skipped; anything else invalid is rejected. */
object EncyclopediaParser {
    const val SUPPORTED_SCHEMA = 1
    private val ID_PATTERN = Regex("^[a-z0-9-]+$")

    fun parse(json: String): EncyclopediaContent {
        try {
            val root = JSONObject(json)
            if (root.optInt("schema", -1) != SUPPORTED_SCHEMA) {
                throw ContentValidationException("Skema konten tidak didukung.")
            }
            val version = root.optInt("version", 0)
            if (version < 1) throw ContentValidationException("Versi konten harus ≥ 1.")
            val updated = root.optString("updated", "").trim()
            if (updated.isEmpty()) throw ContentValidationException("Tanggal pembaruan konten kosong.")
            val array = root.optJSONArray("articles") ?: throw ContentValidationException("Daftar artikel tidak ada.")
            if (array.length() < 1) throw ContentValidationException("Konten tidak punya artikel.")
            val seen = HashSet<String>()
            val articles = ArrayList<Article>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: throw ContentValidationException("Artikel ke-${i + 1} tidak valid.")
                val article = parseArticle(obj, i)
                if (!seen.add(article.id)) throw ContentValidationException("Id artikel ganda: ${article.id}.")
                articles.add(article)
            }
            return EncyclopediaContent(SUPPORTED_SCHEMA, version, updated, articles)
        } catch (e: ContentValidationException) {
            throw e
        } catch (e: JSONException) {
            throw ContentValidationException("Konten bukan JSON yang valid.")
        }
    }

    private fun parseArticle(obj: JSONObject, index: Int): Article {
        val where = "Artikel ke-${index + 1}"
        val id = obj.optString("id", "").trim()
        if (!ID_PATTERN.matches(id)) throw ContentValidationException("$where: id artikel tidak valid.")
        val domainKey = obj.optString("domain", "")
        val domain = EncyclopediaDomain.entries.firstOrNull { it.key == domainKey }
            ?: throw ContentValidationException("$where: domain tidak dikenal.")
        val category = required(obj, "category", where)
        val title = required(obj, "title", where)
        val summary = required(obj, "summary", where)
        val readMinutes = obj.optInt("readMinutes", 0)
        if (readMinutes < 1) throw ContentValidationException("$where: readMinutes harus ≥ 1.")
        val reviewed = required(obj, "reviewed", where)
        val featured = obj.optBoolean("featured", false)
        val illustration = obj.optString("illustration", "").trim().ifEmpty { null }
        val emergency = obj.optBoolean("emergency", false)
        val searchTerms = obj.optJSONArray("searchTerms")?.let { array ->
            (0 until array.length()).mapNotNull { array.optString(it, "").trim().ifEmpty { null } }
        } ?: emptyList()

        val sectionsArray = obj.optJSONArray("sections") ?: throw ContentValidationException("$where: sections tidak ada.")
        val sections = ArrayList<ArticleSection>()
        for (i in 0 until sectionsArray.length()) {
            val sectionObj = sectionsArray.optJSONObject(i) ?: continue
            val section = parseSection(sectionObj, where) ?: continue
            sections.add(section)
        }
        if (sections.isEmpty()) throw ContentValidationException("$where: tidak ada bagian yang dikenali.")

        val sourcesArray = obj.optJSONArray("sources") ?: throw ContentValidationException("$where: sumber tidak ada.")
        if (sourcesArray.length() < 1) throw ContentValidationException("$where: minimal satu sumber.")
        val sources = (0 until sourcesArray.length()).map { i ->
            val src = sourcesArray.optJSONObject(i) ?: throw ContentValidationException("$where: sumber ke-${i + 1} tidak valid.")
            val label = required(src, "label", "$where sumber ke-${i + 1}")
            val detail = required(src, "detail", "$where sumber ke-${i + 1}")
            val url = src.optString("url", "").trim().ifEmpty { null }
            SourceRef(label, detail, url)
        }

        return Article(
            id = id,
            domain = domain,
            category = category,
            title = title,
            summary = summary,
            readMinutes = readMinutes,
            reviewed = reviewed,
            featured = featured,
            illustration = illustration,
            emergency = emergency,
            searchTerms = searchTerms,
            sections = sections,
            sources = sources
        )
    }

    /** Returns null for unknown section types so newer packs stay readable on older apps. */
    private fun parseSection(obj: JSONObject, where: String): ArticleSection? {
        val type = obj.optString("type", "")
        return when (type) {
            "paragraph" -> ArticleSection.Paragraph(required(obj, "text", where))
            "steps" -> {
                val items = obj.optJSONArray("items")?.let { parseSteps(it, where) } ?: emptyList()
                if (items.isEmpty()) throw ContentValidationException("$where: langkah kosong.")
                ArticleSection.Steps(items)
            }
            "cards" -> {
                val arr = obj.optJSONArray("items")
                val items = ArrayList<CardItem>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val c = arr.optJSONObject(i) ?: throw ContentValidationException("$where: kartu tidak valid.")
                        items.add(CardItem(required(c, "label", where), required(c, "title", where), required(c, "text", where)))
                    }
                }
                if (items.isEmpty()) throw ContentValidationException("$where: kartu kosong.")
                ArticleSection.Cards(obj.optBoolean("letters", true), items)
            }
            "dos" -> {
                val arr = obj.optJSONArray("items")
                val items = ArrayList<DosItem>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val d = arr.optJSONObject(i) ?: throw ContentValidationException("$where: butir tidak valid.")
                        val kind = when (d.optString("kind", "").lowercase()) {
                            "do" -> DosKind.DO
                            "avoid" -> DosKind.AVOID
                            else -> throw ContentValidationException("$where: jenis butir tidak dikenal.")
                        }
                        val label = d.optString("label", "").trim().ifEmpty { if (kind == DosKind.DO) "LAKUKAN" else "HINDARI" }
                        items.add(DosItem(kind, label, required(d, "text", where)))
                    }
                }
                if (items.isEmpty()) throw ContentValidationException("$where: daftar kosong.")
                ArticleSection.Dos(items)
            }
            "reassure" -> {
                val items = stringItems(obj.optJSONArray("items"), where, "kotak yang wajar")
                val title = obj.optString("title", "").trim().ifEmpty { "Yang wajar" }
                ArticleSection.Reassure(title, items)
            }
            "warning" -> {
                val text = required(obj, "text", where)
                val title = obj.optString("title", "").trim().ifEmpty { "Segera cari bantuan" }
                ArticleSection.Warning(title, text)
            }
            "checklist" -> ArticleSection.Checklist(stringItems(obj.optJSONArray("items"), where, "daftar centang"))
            else -> null
        }
    }

    private fun parseSteps(array: JSONArray, where: String): List<Step> {
        val items = ArrayList<Step>()
        for (i in 0 until array.length()) {
            val s = array.optJSONObject(i) ?: throw ContentValidationException("$where: langkah tidak valid.")
            val visual = s.optString("visual", "").trim().ifEmpty { null }
            items.add(Step(required(s, "title", where), required(s, "text", where), visual))
        }
        return items
    }

    private fun stringItems(array: JSONArray?, where: String, what: String): List<String> {
        if (array == null) throw ContentValidationException("$where: $what kosong.")
        val items = (0 until array.length()).mapNotNull { array.optString(it, "").trim().ifEmpty { null } }
        if (items.isEmpty()) throw ContentValidationException("$where: $what kosong.")
        return items
    }

    private fun required(obj: JSONObject, key: String, where: String): String {
        val value = obj.optString(key, "").trim()
        if (value.isEmpty()) throw ContentValidationException("$where: '$key' wajib diisi.")
        return value
    }
}
