package id.zoldy.susui.encyclopedia

import id.zoldy.susui.data.EncyclopediaDomain
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class BundledContentTest {
    private fun readAsset(): String = File("src/main/assets/content/encyclopedia_v1.json").readText(Charsets.UTF_8)

    private val allowedIllustrations = setOf(
        "ill_menyusui", "ill_posisi", "ill_hunger", "ill_pump",
        "ill_sleep", "ill_soothe", "ill_cord", "ill_tummy"
    )

    @Test fun bundledPackParsesWithExpectedShape() {
        val content = EncyclopediaParser.parse(readAsset())
        assertEquals(1, content.schema)
        assertEquals(2, content.version)
        assertEquals("2027-01-02", content.updated)
        assertEquals(17, content.articles.size)

        val bf = content.articlesIn(EncyclopediaDomain.BREASTFEEDING)
        val nb = content.articlesIn(EncyclopediaDomain.NEWBORN)
        assertEquals(9, bf.size)
        assertEquals(8, nb.size)

        assertEquals(2, content.countIn(EncyclopediaDomain.BREASTFEEDING, "Perlekatan"))
        assertEquals(2, content.countIn(EncyclopediaDomain.BREASTFEEDING, "Tanda lapar"))
        assertEquals(3, content.countIn(EncyclopediaDomain.BREASTFEEDING, "Suplai ASI"))
        assertEquals(1, content.countIn(EncyclopediaDomain.BREASTFEEDING, "Tanda bahaya"))
        assertEquals(1, content.countIn(EncyclopediaDomain.BREASTFEEDING, "Nutrisi Bunda"))
        assertEquals(1, content.countIn(EncyclopediaDomain.NEWBORN, "Tidur aman"))
        assertEquals(1, content.countIn(EncyclopediaDomain.NEWBORN, "Menenangkan"))
        assertEquals(4, content.countIn(EncyclopediaDomain.NEWBORN, "Perawatan"))
        assertEquals(2, content.countIn(EncyclopediaDomain.NEWBORN, "Tanda bahaya"))

        for (domain in EncyclopediaDomain.entries) {
            val categories = content.categoriesFor(domain)
            assertTrue("domain $domain harus punya kategori", categories.isNotEmpty())
            for (category in categories) {
                assertTrue("kategori $category kosong", content.countIn(domain, category) >= 1)
            }
        }
    }

    @Test fun everyArticleMeetsMinimumQuality() {
        val content = EncyclopediaParser.parse(readAsset())
        for (article in content.articles) {
            val where = article.id
            assertTrue("$where: minimal 3 bagian", article.sections.size >= 3)
            val hasWarning = article.sections.any { it is ArticleSection.Warning }
            assertTrue("$where: wajib punya warning atau emergency", hasWarning || article.emergency)
            assertTrue("$where: minimal 2 sumber", article.sources.size >= 2)
            for (source in article.sources) {
                assertTrue("$where: label sumber kosong", source.label.isNotBlank())
                assertTrue("$where: detail sumber kosong", source.detail.isNotBlank())
            }
            assertTrue("$where: readMinutes harus ≥ 1", article.readMinutes >= 1)
            assertTrue("$where: ringkasan kosong", article.summary.isNotBlank())
            if (article.illustration != null) {
                assertTrue("$where: ilustrasi tak dikenal ${article.illustration}", article.illustration in allowedIllustrations)
            }
            assertFalse("$where: id ganda", article.id.isBlank())
        }
    }

    @Test fun featuredArticlesHaveExpectedContent() {
        val content = EncyclopediaParser.parse(readAsset())

        val menyusui = content.byId("cara-menyusui-yang-benar")!!
        assertTrue(menyusui.featured)
        assertEquals(EncyclopediaDomain.BREASTFEEDING, menyusui.domain)
        assertEquals("ill_menyusui", menyusui.illustration)
        val steps = menyusui.sections.filterIsInstance<ArticleSection.Steps>().flatMap { it.items }
        assertTrue("langkah latch_compare harus ada", steps.any { it.visual == "latch_compare" })

        val sleep = content.byId("tidur-aman-abc")!!
        assertTrue(sleep.featured)
        assertEquals(EncyclopediaDomain.NEWBORN, sleep.domain)
        val cards = sleep.sections.filterIsInstance<ArticleSection.Cards>()
        assertTrue("kartu ABC harus ada", cards.isNotEmpty())
        assertTrue(cards.first().letters)
        assertEquals(3, cards.first().items.size)

        val danger = content.byId("tanda-bahaya-newborn")!!
        assertTrue(danger.emergency)
        val dangerText = buildString {
            append(danger.summary).append(' ')
            for (section in danger.sections) {
                when (section) {
                    is ArticleSection.Paragraph -> append(section.text).append(' ')
                    is ArticleSection.Warning -> append(section.title).append(' ').append(section.text).append(' ')
                    is ArticleSection.Cards -> section.items.forEach { append(it.title).append(' ').append(it.text).append(' ') }
                    is ArticleSection.Checklist -> append(section.items.joinToString(" ")).append(' ')
                    is ArticleSection.Dos -> section.items.forEach { append(it.text).append(' ') }
                    is ArticleSection.Reassure -> append(section.items.joinToString(" ")).append(' ')
                    is ArticleSection.Steps -> section.items.forEach { append(it.text).append(' ') }
                }
            }
        }
        assertTrue("tanda bahaya harus menyebut 119", dangerText.contains("119"))

        assertEquals("cara-menyusui-yang-benar", content.featuredFor(EncyclopediaDomain.BREASTFEEDING)?.id)
        assertEquals("tidur-aman-abc", content.featuredFor(EncyclopediaDomain.NEWBORN)?.id)
    }

    @Test fun contentPackMatchesManifestAndBundledAsset() {
        val asset = EncyclopediaParser.parse(readAsset())
        val packFile = File("../content-pack/encyclopedia.json")
        assertTrue("content-pack/encyclopedia.json harus ada", packFile.isFile)
        assertTrue(
            "aset bawaan harus identik dengan content-pack untuk rilis ini",
            File("src/main/assets/content/encyclopedia_v1.json").readBytes().contentEquals(packFile.readBytes())
        )

        val manifestFile = File("../content-pack/manifest.json")
        assertTrue("content-pack/manifest.json harus ada", manifestFile.isFile)
        val manifest = ContentManifestParser.parse(manifestFile.readText(Charsets.UTF_8))
        assertNotNull(manifest)
        manifest!!
        assertEquals(2, manifest.version)
        assertEquals("2027-01-02", manifest.updated)
        assertEquals("encyclopedia.json", manifest.file)
        val digest = MessageDigest.getInstance("SHA-256").digest(packFile.readBytes())
            .joinToString("") { "%02x".format(it) }
        assertEquals(digest, manifest.sha256)
        val pack = EncyclopediaParser.parse(packFile.readText(Charsets.UTF_8))
        assertEquals(manifest.version, pack.version)
        assertEquals(manifest.updated, pack.updated)
        assertEquals(asset.version, pack.version)
        assertEquals(17, pack.articles.size)

        val baru = pack.byId("makanan-dan-minuman-bunda-menyusui")
        assertNotNull("artikel baru v2 harus ada", baru)
        baru!!
        assertEquals(EncyclopediaDomain.BREASTFEEDING, baru.domain)
        assertTrue("artikel baru minimal 3 bagian", baru.sections.size >= 3)
        assertTrue("artikel baru wajib punya warning", baru.sections.any { it is ArticleSection.Warning })
        assertTrue("artikel baru minimal 2 sumber", baru.sources.size >= 2)
        assertTrue("ilustrasi artikel baru dikenal", baru.illustration in allowedIllustrations)
    }

    @Test fun noUnreviewedClaimsOrPlaceholderText() {
        val content = EncyclopediaParser.parse(readAsset())
        for (article in content.articles) {
            val text = buildString {
                append(article.title).append(' ').append(article.summary).append(' ')
                for (section in article.sections) {
                    when (section) {
                        is ArticleSection.Paragraph -> append(section.text).append(' ')
                        is ArticleSection.Steps -> section.items.forEach { append(it.title).append(' ').append(it.text).append(' ') }
                        is ArticleSection.Cards -> section.items.forEach { append(it.label).append(' ').append(it.title).append(' ').append(it.text).append(' ') }
                        is ArticleSection.Dos -> section.items.forEach { append(it.text).append(' ') }
                        is ArticleSection.Reassure -> append(section.title).append(' ').append(section.items.joinToString(" ")).append(' ')
                        is ArticleSection.Warning -> append(section.title).append(' ').append(section.text).append(' ')
                        is ArticleSection.Checklist -> append(section.items.joinToString(" ")).append(' ')
                    }
                }
            }
            assertFalse("${article.id}: jangan klaim ditinjau dokter", text.contains("ditinjau dokter", ignoreCase = true))
            assertFalse("${article.id}: hindari placeholder", text.contains("TODO") || text.contains("lorem"))
            assertFalse("${article.id}: judul kosong", article.title.isBlank())
            assertTrue("${article.id}: minimal 200 karakter", text.length >= 200)
        }
    }

    @Test fun sectionsUseOnlyKnownTypesInRawJson() {
        val root = JSONObject(readAsset())
        val articles = root.getJSONArray("articles")
        val known = setOf("paragraph", "steps", "cards", "dos", "reassure", "warning", "checklist")
        for (i in 0 until articles.length()) {
            val article = articles.getJSONObject(i)
            val sections = article.getJSONArray("sections")
            for (j in 0 until sections.length()) {
                val type = sections.getJSONObject(j).getString("type")
                assertTrue("tipe bagian tak dikenal: $type", type in known)
            }
        }
    }
}
