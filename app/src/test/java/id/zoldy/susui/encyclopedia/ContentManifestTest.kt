package id.zoldy.susui.encyclopedia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ContentManifestTest {
    private val goodHash = "a".repeat(64)
    private val valid = """{"schema":1,"version":2,"updated":"2027-02-01","file":"encyclopedia.json","sha256":"$goodHash"}"""

    @Test fun validManifestParses() {
        val manifest = ContentManifestParser.parse(valid)
        assertEquals(ContentManifest(2, "2027-02-01", "encyclopedia.json", goodHash), manifest)
    }

    @Test fun invalidFieldsRejected() {
        assertNull(ContentManifestParser.parse("nope"))
        assertNull(ContentManifestParser.parse(valid.replace("\"version\":2", "\"version\":0")))
        assertNull(ContentManifestParser.parse(valid.replace("\"updated\":\"2027-02-01\"", "\"updated\":\"\"")))
        assertNull(ContentManifestParser.parse(valid.replace(goodHash, "abc")))
        assertNull(ContentManifestParser.parse(valid.replace(goodHash, "A".repeat(64))))
        assertNull(ContentManifestParser.parse(valid.replace("\"schema\":1", "\"schema\":2")))
    }

    @Test fun pathTraversalAndFoldersRejected() {
        assertNull(ContentManifestParser.parse(valid.replace("encyclopedia.json", "../secret.json")))
        assertNull(ContentManifestParser.parse(valid.replace("encyclopedia.json", "sub/encyclopedia.json")))
        assertNull(ContentManifestParser.parse(valid.replace("encyclopedia.json", "sub\\encyclopedia.json")))
        assertNull(ContentManifestParser.parse(valid.replace("encyclopedia.json", "")))
    }
}
