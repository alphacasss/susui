package id.zoldy.susui.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

class AppUpdateCheckerTest {
    private class FakeConnection(
        url: String,
        private val code: Int,
        private val body: String = "",
        private val location: String? = null
    ) : HttpURLConnection(URL(url)) {
        override fun connect() {}
        override fun disconnect() {}
        override fun usingProxy(): Boolean = false
        override fun getResponseCode(): Int = code
        override fun getInputStream(): InputStream = ByteArrayInputStream(body.toByteArray())
        override fun getHeaderField(name: String?): String? =
            if (name.equals("Location", ignoreCase = true)) location else null
    }

    private val releaseJson = """
        {
          "tag_name": "v1.1.0",
          "html_url": "https://github.com/alphacasss/susui/releases/tag/v1.1.0",
          "body": "Catatan rilis.",
          "assets": [
            {"name": "Susui-v1.1.0.apk", "url": "https://api.github.com/repos/alphacasss/susui/releases/assets/9", "browser_download_url": "https://github.com/alphacasss/susui/releases/download/v1.1.0/Susui-v1.1.0.apk"}
          ]
        }
    """.trimIndent()

    private fun checker(
        apiCode: Int = 200,
        apiBody: String = releaseJson,
        webCode: Int = 302,
        location: String? = "https://github.com/alphacasss/susui/releases/tag/v1.2.3",
        requested: MutableList<String> = mutableListOf()
    ): AppUpdateChecker = AppUpdateChecker(
        repo = "alphacasss/susui",
        now = { 12345L },
        openConnection = { url ->
            requested.add(url)
            if (url.startsWith("https://api.github.com/")) {
                FakeConnection(url, apiCode, apiBody)
            } else {
                FakeConnection(url, webCode, "", location)
            }
        }
    )

    @Test fun apiSuccessDoesNotCallFallback() {
        val requested = mutableListOf<String>()
        val info = checker(requested = requested).checkLatest()!!
        assertEquals("v1.1.0", info.tagName)
        assertEquals(10100, info.versionCode)
        assertEquals("Catatan rilis.", info.notes)
        assertEquals("https://github.com/alphacasss/susui/releases/download/v1.1.0/Susui-v1.1.0.apk", info.apkUrl)
        assertEquals(listOf("https://api.github.com/repos/alphacasss/susui/releases/latest?_=12345"), requested)
    }

    @Test fun apiFailureFallsBackToLatestRedirect() {
        val requested = mutableListOf<String>()
        val info = checker(apiCode = 403, apiBody = "{\"message\":\"API rate limit exceeded\"}", requested = requested).checkLatest()!!
        assertEquals("v1.2.3", info.tagName)
        assertEquals(10203, info.versionCode)
        assertEquals("https://github.com/alphacasss/susui/releases/download/v1.2.3/Susui-v1.2.3.apk", info.apkUrl)
        assertEquals("https://github.com/alphacasss/susui/releases/tag/v1.2.3", info.releaseUrl)
        assertEquals("", info.notes)
        assertEquals(
            listOf(
                "https://api.github.com/repos/alphacasss/susui/releases/latest?_=12345",
                "https://github.com/alphacasss/susui/releases/latest?_=12345"
            ),
            requested
        )
    }

    @Test fun apiParseFailureAlsoFallsBack() {
        val info = checker(apiCode = 200, apiBody = "not json").checkLatest()!!
        assertEquals("v1.2.3", info.tagName)
    }

    @Test fun bothApiAndFallbackFailureReturnNull() {
        assertNull(checker(apiCode = 500, apiBody = "", webCode = 404, location = null).checkLatest())
    }

    @Test fun nonRedirectFallbackAnswerReturnsNull() {
        assertNull(checker(apiCode = 503, apiBody = "", webCode = 200, location = "https://github.com/alphacasss/susui/releases/tag/v1.2.3").checkLatest())
    }

    @Test fun everyCheckUsesAFreshCacheBuster() {
        val requested = mutableListOf<String>()
        var tick = 1000L
        val checker = AppUpdateChecker(
            repo = "alphacasss/susui",
            now = { tick },
            openConnection = { url ->
                requested.add(url)
                FakeConnection(url, if (url.startsWith("https://api.github.com/")) 200 else 302, releaseJson, "https://github.com/alphacasss/susui/releases/tag/v1.2.3")
            }
        )
        checker.checkLatest()
        tick = 2000L
        checker.checkLatest()
        assertEquals(2, requested.size)
        assertEquals("https://api.github.com/repos/alphacasss/susui/releases/latest?_=1000", requested[0])
        assertEquals("https://api.github.com/repos/alphacasss/susui/releases/latest?_=2000", requested[1])
    }

    @Test fun blankRepoNeverOpensConnection() {
        val requested = mutableListOf<String>()
        val blank = AppUpdateChecker(repo = " ", openConnection = { url -> requested.add(url); FakeConnection(url, 500) })
        assertNull(blank.checkLatest())
        assertTrue(requested.isEmpty())
    }
}
