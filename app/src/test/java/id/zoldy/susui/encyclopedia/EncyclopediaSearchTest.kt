package id.zoldy.susui.encyclopedia

import id.zoldy.susui.data.EncyclopediaDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EncyclopediaSearchTest {
    private fun article(
        id: String,
        title: String,
        category: String = "Umum",
        summary: String = "",
        terms: List<String> = emptyList(),
        sections: List<ArticleSection> = emptyList()
    ) = Article(
        id = id,
        domain = EncyclopediaDomain.BREASTFEEDING,
        category = category,
        title = title,
        summary = summary,
        readMinutes = 3,
        reviewed = "2027-01-01",
        featured = false,
        illustration = null,
        emergency = false,
        searchTerms = terms,
        sections = sections,
        sources = listOf(SourceRef("AAP 2022", "Pediatrics"))
    )

    private val latch = article(
        id = "cara-menyusui",
        title = "Cara menyusui yang benar",
        category = "Perlekatan",
        summary = "Posisi dan perlekatan yang nyaman.",
        terms = listOf("latch", "posisi"),
        sections = listOf(ArticleSection.Paragraph("Dagu bayi menempel pada payudara."))
    )

    private val sleep = article(
        id = "tidur-aman",
        title = "Tidur aman untuk si kecil",
        category = "Tidur aman",
        summary = "ABC: sendiri, telentang, kosong.",
        terms = listOf("SIDS", "box bayi"),
        sections = listOf(ArticleSection.Paragraph("Bayi tidur telentang di permukaan datar."))
    )

    private val soothe = article(
        id = "menenangkan",
        title = "Cara menenangkan bayi menangis",
        category = "Menenangkan",
        summary = "Teknik lembut untuk meredakan tangis.",
        terms = listOf("kolik", "purple"),
        sections = listOf(
            ArticleSection.Steps(listOf(Step("Gendong", "Bayi kurang tidur juga bisa rewel."))),
            ArticleSection.Reassure("Yang wajar", listOf("Menangis sore hari normal."))
        )
    )

    private val all = listOf(latch, sleep, soothe)

    @Test fun caseInsensitiveTitleAndCategoryMatch() {
        assertEquals(listOf("cara-menyusui"), EncyclopediaSearch.search(all, "PERLEKATAN").map { it.id })
        assertEquals(listOf("tidur-aman"), EncyclopediaSearch.search(all, "TiDuR AmAn").map { it.id })
    }

    @Test fun multiWordQueryRequiresEveryToken() {
        assertEquals(listOf("tidur-aman"), EncyclopediaSearch.search(all, "tidur aman").map { it.id })
        assertEquals(emptyList<String>(), EncyclopediaSearch.search(all, "tidur perlekatan").map { it.id })
    }

    @Test fun bodyOnlyKeywordMatchesAndRanksBelowTitle() {
        val result = EncyclopediaSearch.search(all, "tidur")
        assertEquals(listOf("tidur-aman", "menenangkan"), result.map { it.id })
        val body = EncyclopediaSearch.search(all, "rewel").map { it.id }
        assertEquals(listOf("menenangkan"), body)
    }

    @Test fun searchTermsAreSearchable() {
        assertEquals(listOf("cara-menyusui"), EncyclopediaSearch.search(all, "latch").map { it.id })
        assertEquals(listOf("tidur-aman"), EncyclopediaSearch.search(all, "sids").map { it.id })
    }

    @Test fun noResultAndBlankQueryReturnEmpty() {
        assertTrue(EncyclopediaSearch.search(all, "zzz").isEmpty())
        assertTrue(EncyclopediaSearch.search(all, "").isEmpty())
        assertTrue(EncyclopediaSearch.search(all, "   ").isEmpty())
        assertTrue(EncyclopediaSearch.search(emptyList(), "tidur").isEmpty())
    }
}
