package id.zoldy.susui.update

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Reads the latest GitHub release. Works without a token on public repos; optional token for private repos. */
class AppUpdateChecker(
    private val repo: String,
    private val token: String = "",
    private val apiBase: String = "https://api.github.com",
    private val webBase: String = "https://github.com",
    private val now: () -> Long = { System.currentTimeMillis() },
    private val openConnection: (String) -> HttpURLConnection = { URL(it).openConnection() as HttpURLConnection }
) {
    /** Tries the API (for release notes), then falls back to the github.com redirect (no API quota). */
    fun checkLatest(): ReleaseInfo? = checkApi() ?: checkLatestRedirect()

    /**
     * GitHub answers `releases/latest` with public cache headers and carrier/ISP proxies may keep a
     * stale copy, which made the app report "up to date" right after a release. A unique query
     * parameter plus no-cache headers force a fresh answer on every check.
     */
    private fun fresh(url: String): String = "$url?_=${now()}"

    private fun checkApi(): ReleaseInfo? {
        val slug = repo.trim().trim('/')
        if (slug.isEmpty()) return null
        val url = fresh("${apiBase.trimEnd('/')}/repos/$slug/releases/latest")
        var connection: HttpURLConnection? = null
        return try {
            connection = openConnection(url).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 15_000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", "Susui")
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("Pragma", "no-cache")
                if (token.isNotBlank()) setRequestProperty("Authorization", "Bearer $token")
            }
            if (connection.responseCode != 200) return null
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            ReleaseParser.parse(body)
        } catch (e: IOException) {
            null
        } catch (e: RuntimeException) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Fallback for API failures (rate limit, 5xx, blocked API): github.com/<repo>/releases/latest
     * redirects to the newest published tag, which works without a token or API quota.
     */
    private fun checkLatestRedirect(): ReleaseInfo? {
        val slug = repo.trim().trim('/')
        if (slug.isEmpty()) return null
        val url = fresh("${webBase.trimEnd('/')}/$slug/releases/latest")
        var connection: HttpURLConnection? = null
        return try {
            connection = openConnection(url).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 15_000
                instanceFollowRedirects = false
                setRequestProperty("Accept", "text/html")
                setRequestProperty("User-Agent", "Susui")
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("Pragma", "no-cache")
            }
            val code = connection.responseCode
            if (code !in 300..399) return null
            ReleaseParser.parseLatestRedirect(connection.getHeaderField("Location"), slug)
        } catch (e: IOException) {
            null
        } catch (e: RuntimeException) {
            null
        } finally {
            connection?.disconnect()
        }
    }
}
