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
        assertEquals("https://github.com/alphacasss/susui/releases/download/v1.1.0/Susui-v1.1.0.apk", info.apkUrl)
        assertEquals("https://github.com/alphacasss/susui/releases/tag/v1.1.0", info.releaseUrl)
        assertEquals("Perbaikan pengingat.", info.notes)
    }

    @Test fun fallsBackToApiAssetUrl() {
        val noBrowser = json.replace(
            "\"browser_download_url\": \"https://github.com/alphacasss/susui/releases/download/v1.1.0/Susui-v1.1.0.apk\"",
            "\"browser_download_url\": \"\""
        )
        val info = ReleaseParser.parse(noBrowser)!!
        assertEquals("https://api.github.com/repos/alphacasss/susui/releases/assets/1", info.apkUrl)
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

    @Test fun parsesLatestRedirectIntoDownloadUrl() {
        val info = ReleaseParser.parseLatestRedirect(
            "https://github.com/alphacasss/susui/releases/tag/v1.2.3",
            "alphacasss/susui"
        )!!
        assertEquals("v1.2.3", info.tagName)
        assertEquals(10203, info.versionCode)
        assertEquals("https://github.com/alphacasss/susui/releases/download/v1.2.3/Susui-v1.2.3.apk", info.apkUrl)
        assertEquals("https://github.com/alphacasss/susui/releases/tag/v1.2.3", info.releaseUrl)
        assertEquals("", info.notes)

        val relative = ReleaseParser.parseLatestRedirect("/alphacasss/susui/releases/tag/v1.2.3", "alphacasss/susui")!!
        assertEquals(info, relative)
    }

    @Test fun rejectsUnsafeOrNonReleaseRedirects() {
        assertNull(ReleaseParser.parseLatestRedirect(null, "alphacasss/susui"))
        assertNull(ReleaseParser.parseLatestRedirect("", "alphacasss/susui"))
        assertNull(ReleaseParser.parseLatestRedirect("https://evil.example/alphacasss/susui/releases/tag/v1.2.3", "alphacasss/susui"))
        assertNull(ReleaseParser.parseLatestRedirect("https://github.com/alphacasss/susui/releases/tag/nightly", "alphacasss/susui"))
        assertNull(ReleaseParser.parseLatestRedirect("https://github.com/alphacasss/susui/releases", "alphacasss/susui"))
        assertNull(ReleaseParser.parseLatestRedirect("https://github.com/alphacasss/susui/releases/tag/v1.2.3", "   "))
    }
}
