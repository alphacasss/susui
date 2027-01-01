package id.zoldy.susui.encyclopedia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class EncyclopediaParserTest {
    private fun doc(article: String, version: Int = 1, schema: Int = 1) =
        """{"schema":$schema,"version":$version,"updated":"2027-01-01","articles":[$article]}"""

    private fun article(
        id: String = "cara-menyusui",
        domain: String = "breastfeeding",
        title: String = "Cara menyusui",
        sections: String = """[{"type":"paragraph","text":"Isi paragraf."}]""",
        sources: String = """[{"label":"AAP 2022","detail":"Pediatrics. 2022.","url":"https://example.org"}]""",
        extra: String = ""
    ) = """{"id":"$id","domain":"$domain","category":"Perlekatan","title":"$title","summary":"Ringkasan singkat.","readMinutes":4,"reviewed":"2027-01-01","featured":true,"illustration":"ill_menyusui","searchTerms":["latch"],"sections":$sections,"sources":$sources$extra}"""

    @Test fun validMinimalDocumentParses() {
        val content = EncyclopediaParser.parse(doc(article()))
        assertEquals(1, content.version)
        assertEquals("2027-01-01", content.updated)
        val a = content.articles.single()
        assertEquals("cara-menyusui", a.id)
        assertEquals("breastfeeding", a.domain.key)
        assertTrue(a.featured)
        assertEquals("ill_menyusui", a.illustration)
        assertEquals(1, a.sources.size)
        assertEquals(ArticleSection.Paragraph("Isi paragraf."), a.sections.single())
    }

    @Test fun allSectionTypesParse() {
        val sections = """[
          {"type":"paragraph","text":"Paragraf."},
          {"type":"steps","items":[{"title":"Langkah","text":"Teks","visual":"latch_compare"}]},
          {"type":"cards","letters":false,"items":[{"label":"1","title":"Judul","text":"Isi"}]},
          {"type":"dos","items":[{"kind":"do","text":"Lakukan ini"},{"kind":"avoid","label":"HINDARI","text":"Jangan itu"}]},
          {"type":"reassure","items":["Wajar saja"]},
          {"type":"warning","title":"Segera","text":"Ke dokter."},
          {"type":"checklist","items":["Cek satu"]}
        ]"""
        val parsed = EncyclopediaParser.parse(doc(article(sections = sections))).articles.single()
        assertEquals(7, parsed.sections.size)
        val steps = parsed.sections[1] as ArticleSection.Steps
        assertEquals("latch_compare", steps.items.single().visual)
        val cards = parsed.sections[2] as ArticleSection.Cards
        assertEquals(false, cards.letters)
        val dos = parsed.sections[3] as ArticleSection.Dos
        assertEquals(DosKind.DO, dos.items[0].kind)
        assertEquals("LAKUKAN", dos.items[0].label)
        assertEquals(DosKind.AVOID, dos.items[1].kind)
        assertEquals("HINDARI", dos.items[1].label)
        assertEquals("Segera", (parsed.sections[5] as ArticleSection.Warning).title)
        assertEquals(listOf("Cek satu"), (parsed.sections[6] as ArticleSection.Checklist).items)
        assertEquals("Yang wajar", (parsed.sections[4] as ArticleSection.Reassure).title)
    }

    @Test fun unknownSectionTypeIsSkippedButKeepsValidOnes() {
        val sections = """[{"type":"futureWidget","data":1},{"type":"paragraph","text":"Tetap ada."}]"""
        val parsed = EncyclopediaParser.parse(doc(article(sections = sections))).articles.single()
        assertEquals(listOf<ArticleSection>(ArticleSection.Paragraph("Tetap ada.")), parsed.sections)
    }

    @Test fun unknownSectionOnlyIsRejected() {
        val sections = """[{"type":"futureWidget"}]"""
        assertThrows(ContentValidationException::class.java) {
            EncyclopediaParser.parse(doc(article(sections = sections)))
        }
    }

    @Test fun invalidFieldsAreRejected() {
        assertThrows(ContentValidationException::class.java) {
            EncyclopediaParser.parse(doc(article(title = "")))
        }
        assertThrows(ContentValidationException::class.java) {
            EncyclopediaParser.parse(doc(article(domain = "toddler")))
        }
        assertThrows(ContentValidationException::class.java) {
            EncyclopediaParser.parse(doc(article(sources = "[]")))
        }
        assertThrows(ContentValidationException::class.java) {
            EncyclopediaParser.parse(doc(article(id = "Bad ID")))
        }
        assertThrows(ContentValidationException::class.java) {
            EncyclopediaParser.parse(doc(article(), version = 0))
        }
        assertThrows(ContentValidationException::class.java) {
            EncyclopediaParser.parse(doc(article(), schema = 2))
        }
        assertThrows(ContentValidationException::class.java) {
            EncyclopediaParser.parse(doc(article(sections = """[{"type":"dos","items":[{"kind":"maybe","text":"x"}]}]""")))
        }
        assertThrows(ContentValidationException::class.java) {
            EncyclopediaParser.parse(doc(article(sources = """[{"label":"AAP","detail":""}]""")))
        }
    }

    @Test fun duplicateIdsAreRejected() {
        val json = doc(article(id = "sama") + "," + article(id = "sama"))
        assertThrows(ContentValidationException::class.java) { EncyclopediaParser.parse(json) }
    }

    @Test fun malformedJsonBecomesValidationException() {
        assertThrows(ContentValidationException::class.java) { EncyclopediaParser.parse("{not json") }
        assertThrows(ContentValidationException::class.java) { EncyclopediaParser.parse("""{"schema":1,"version":1,"updated":"x","articles":"nope"}""") }
        assertThrows(ContentValidationException::class.java) { EncyclopediaParser.parse("""{"schema":1,"version":1,"updated":"x","articles":[]}""") }
    }

    @Test fun helpers_findFeaturedAndByDomainAndId() {
        val a = article(id = "a")
        val b = article(id = "b", domain = "newborn", title = "Newborn")
        val content = EncyclopediaParser.parse(doc("$a,$b"))
        assertEquals("a", content.featuredFor(id.zoldy.susui.data.EncyclopediaDomain.BREASTFEEDING)?.id)
        assertEquals("b", content.featuredFor(id.zoldy.susui.data.EncyclopediaDomain.NEWBORN)?.id)
        assertEquals("b", content.byId("b")?.id)
        assertEquals(null, content.byId("missing"))
        assertEquals(1, content.articlesIn(id.zoldy.susui.data.EncyclopediaDomain.NEWBORN).size)
        assertEquals(2, content.categoriesFor(id.zoldy.susui.data.EncyclopediaDomain.BREASTFEEDING).size + content.categoriesFor(id.zoldy.susui.data.EncyclopediaDomain.NEWBORN).size)
    }
}
