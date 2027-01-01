package id.zoldy.susui.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReleaseParserTest {
    private val json = """
        {
          "tag_name": "v1.1.0",
          "html_url": "https://github.com/alphacasss/susui/releases/tag/v1.1.0",
          "body": "Perbaikan pengingat.",
          "assets": [
            {"name": "notes.txt", "browser_download_url": "https://example.test/notes.txt"},
            {"name": "Susui-v1.1.0.apk", "url": "https://api.github.com/repos/alphacasss/susui/releases/assets/1", "browser_download_url": "https://github.com/alphacasss/susui/releases/download/v1.1.0/Susui-v1.1.0.apk"}
          ]
        }
    """.trimIndent()

    @Test fun parsesLatestReleaseWithMatchingAsset() {
        val info = ReleaseParser.parse(json)!!
        assertEquals("v1.1.0", info.tagName)
        assertEquals(10100, info.versionCode)
        assertEquals("https://api.github.com/repos/alphacasss/susui/releases/assets/1", info.apkUrl)
        assertEquals("https://github.com/alphacasss/susui/releases/tag/v1.1.0", info.releaseUrl)
        assertEquals("Perbaikan pengingat.", info.notes)
    }

    @Test fun fallsBackToBrowserDownloadUrl() {
        val noApi = json.replace("\"url\": \"https://api.github.com/repos/alphacasss/susui/releases/assets/1\", ", "")
        val info = ReleaseParser.parse(noApi)!!
        assertEquals("https://github.com/alphacasss/susui/releases/download/v1.1.0/Susui-v1.1.0.apk", info.apkUrl)
    }

    @Test fun ignoresOtherAppsAssets() {
        val other = json.replace("Susui-v1.1.0.apk", "Keuangan-Kantor-v1.1.0.apk")
        assertNull(ReleaseParser.parse(other))
    }

    @Test fun rejectsBadTagOrMalformedJson() {
        assertNull(ReleaseParser.parse(json.replace("v1.1.0", "nightly")))
        assertNull(ReleaseParser.parse(json.replace("v1.1.0", "v1.1.0-beta")))
        assertNull(ReleaseParser.parse("{oops"))
        assertNull(ReleaseParser.parse("""{"tag_name":"v1.1.0"}"""))
    }
}
