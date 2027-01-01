package id.zoldy.susui.update

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Reads the latest GitHub release. Works without a token on public repos; optional token for private repos. */
class AppUpdateChecker(
    private val repo: String,
    private val token: String = "",
    private val apiBase: String = "https://api.github.com",
    private val openConnection: (String) -> HttpURLConnection = { URL(it).openConnection() as HttpURLConnection }
) {
    fun checkLatest(): ReleaseInfo? {
        val slug = repo.trim().trim('/')
        if (slug.isEmpty()) return null
        val url = "${apiBase.trimEnd('/')}/repos/$slug/releases/latest"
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
}
