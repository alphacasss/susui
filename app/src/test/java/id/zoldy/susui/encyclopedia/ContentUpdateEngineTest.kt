package id.zoldy.susui.encyclopedia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentUpdateEngineTest {
    private val base = "https://example.test/pack"
    private val article = """{"id":"a","domain":"breastfeeding","category":"Kategori","title":"Judul","summary":"Ringkasan","readMinutes":2,"reviewed":"2027-01-01","sections":[{"type":"paragraph","text":"Isi"}],"sources":[{"label":"AAP","detail":"Detail"}]}"""
    private val packV2 = """{"schema":1,"version":2,"updated":"2027-02-01","articles":[$article]}"""
    private val packV3 = """{"schema":1,"version":3,"updated":"2027-03-01","articles":[$article]}"""
    private val goodPack = packV2.toByteArray()

    private fun manifest(version: Int = 2, file: String = "encyclopedia.json", hash: String = sha256Hex(goodPack)) =
        """{"schema":1,"version":$version,"updated":"2027-02-01","file":"$file","sha256":"$hash"}""".toByteArray()

    private class Harness(
        val files: MutableMap<String, ByteArray>,
        var now: Long = 10_000_000_000L,
        var installed: Int = 1,
        var last: Long = 0L,
        var metered: Boolean = false,
        var baseUrl: String = "https://example.test/pack"
    ) {
        var installCount = 0
        val checkedAt = ArrayList<Long>()
        lateinit var engine: ContentUpdateEngine

        fun build(): ContentUpdateEngine {
            engine = ContentUpdateEngine(
                baseUrl = baseUrl,
                fetch = { files[it] },
                isMetered = { metered },
                clock = { now },
                installedVersion = { installed },
                lastChecked = { last },
                onChecked = { last = it; checkedAt.add(it) },
                installPack = { _, manifest -> installCount++; installed = manifest.version }
            )
            return engine
        }
    }

    private fun harness(files: MutableMap<String, ByteArray>.() -> Unit = {}): Harness {
        val map = mutableMapOf(
            "$base/manifest.json" to manifest(),
            "$base/encyclopedia.json" to goodPack
        )
        map.files()
        return Harness(map)
    }

    @Test fun validNewerPackWithMatchingChecksumInstalls() {
        val h = harness()
        val result = h.build().check(force = false)
        assertEquals(ContentUpdateResult.Updated(2, "2027-02-01"), result)
        assertEquals(1, h.installCount)
        assertEquals(2, h.installed)
        assertEquals(10_000_000_000L, h.last)
        assertEquals(listOf(10_000_000_000L), h.checkedAt)
    }

    @Test fun sameOrLowerVersionIsUpToDate() {
        val h = harness()
        h.installed = 2
        assertEquals(ContentUpdateResult.UpToDate, h.build().check(force = true))
        assertEquals(0, h.installCount)
        assertEquals(10_000_000_000L, h.last)

        val h2 = harness()
        h2.installed = 5
        assertEquals(ContentUpdateResult.UpToDate, h2.build().check(force = true))
        assertEquals(0, h2.installCount)
    }

    @Test fun wrongChecksumFailsAndKeepsOldContent() {
        val h = harness {
            put("$base/manifest.json", manifest(hash = "0".repeat(64)))
        }
        assertEquals(ContentUpdateResult.Failed("checksum"), h.build().check(force = false))
        assertEquals(0, h.installCount)
        assertEquals(1, h.installed)
        assertEquals(10_000_000_000L, h.last)
    }

    @Test fun invalidPackJsonFailsAndKeepsOldContent() {
        val bad = "{not json".toByteArray()
        val h = harness {
            put("$base/encyclopedia.json", bad)
            put("$base/manifest.json", manifest(hash = sha256Hex(bad)))
        }
        assertEquals(ContentUpdateResult.Failed("content"), h.build().check(force = false))
        assertEquals(0, h.installCount)
        assertEquals(1, h.installed)
    }

    @Test fun packVersionMustMatchManifestVersion() {
        val mismatched = packV3.toByteArray()
        val h = harness {
            put("$base/encyclopedia.json", mismatched)
            put("$base/manifest.json", manifest(version = 2, hash = sha256Hex(mismatched)))
        }
        assertEquals(ContentUpdateResult.Failed("content"), h.build().check(force = false))
        assertEquals(0, h.installCount)
    }

    @Test fun missingPackFails() {
        val h = harness { remove("$base/encyclopedia.json") }
        assertEquals(ContentUpdateResult.Failed("pack"), h.build().check(force = false))
        assertEquals(0, h.installCount)
        assertEquals(10_000_000_000L, h.last)
    }

    @Test fun missingManifestFailsAndRecordsCheck() {
        val h = harness { remove("$base/manifest.json") }
        assertEquals(ContentUpdateResult.Failed("manifest"), h.build().check(force = false))
        assertEquals(0, h.installCount)
        assertEquals(listOf(10_000_000_000L), h.checkedAt)
    }

    @Test fun cadenceSkipsWithin24HoursButForceBypasses() {
        val h = harness()
        h.last = h.now - 60_000L
        assertEquals(ContentUpdateResult.Skipped, h.build().check(force = false))
        assertEquals(0, h.installCount)
        assertEquals(h.now - 60_000L, h.last)

        assertEquals(ContentUpdateResult.Updated(2, "2027-02-01"), h.engine.check(force = true))
        assertEquals(1, h.installCount)
    }

    @Test fun cadenceAllowsAfter24Hours() {
        val h = harness()
        h.last = h.now - ContentUpdateEngine.AUTO_CHECK_INTERVAL_MS
        assertEquals(ContentUpdateResult.Updated(2, "2027-02-01"), h.build().check(force = false))
    }

    @Test fun meteredNetworkSkipsAutoButAllowsForced() {
        val h = harness()
        h.metered = true
        assertEquals(ContentUpdateResult.Skipped, h.build().check(force = false))
        assertEquals(0, h.installCount)
        assertEquals(ContentUpdateResult.Updated(2, "2027-02-01"), h.engine.check(force = true))
        assertEquals(1, h.installCount)
    }

    @Test fun blankBaseUrlIsNotConfigured() {
        val h = harness()
        h.baseUrl = "   "
        assertEquals(ContentUpdateResult.NotConfigured, h.build().check(force = true))
        assertEquals(0, h.installCount)
    }

    @Test fun sha256KnownVector() {
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            sha256Hex("abc".toByteArray())
        )
    }

    @Test fun parsedPackIsValidatedContent() {
        val h = harness()
        val bytes = h.files.getValue("$base/encyclopedia.json")
        val content = EncyclopediaParser.parse(bytes.toString(Charsets.UTF_8))
        assertEquals(2, content.version)
        assertTrue(content.articles.isNotEmpty())
    }
}
