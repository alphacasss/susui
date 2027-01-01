package id.zoldy.susui.update

import org.json.JSONException
import org.json.JSONObject
import java.net.URI

/** Parses the GitHub "latest release" payload and the releases/latest redirect. Only assets named Susui-v*.apk are eligible. */
object ReleaseParser {
    val DEFAULT_ASSET = Regex("^Susui-v.*\\.apk$")
    private val TAG_PATH = Regex("^/[^/]+/[^/]+/releases/tag/([^/]+)/?$")

    fun parse(json: String, assetRegex: Regex = DEFAULT_ASSET): ReleaseInfo? {
        val root = try {
            JSONObject(json)
        } catch (e: JSONException) {
            return null
        }
        val tag = root.optString("tag_name", "").trim()
        val versionCode = Version.parseVersionCode(tag)
        if (versionCode <= 0) return null
        val assets = root.optJSONArray("assets") ?: return null
        var apkUrl: String? = null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "")
            if (!assetRegex.matches(name)) continue
            // Prefer the direct download URL on github.com: it does not use the API rate limit
            // and never needs a token. Fall back to the API asset URL.
            val browser = asset.optString("browser_download_url", "").trim()
            val api = asset.optString("url", "").trim()
            val url = browser.ifEmpty { api }
            if (url.isNotEmpty()) {
                apkUrl = url
                break
            }
        }
        if (apkUrl == null) return null
        return ReleaseInfo(
            tagName = tag,
            versionCode = versionCode,
            apkUrl = apkUrl,
            releaseUrl = root.optString("html_url", "").trim(),
            notes = root.optString("body", "").trim()
        )
    }

    /**
     * Fallback when the GitHub API is unavailable or rate limited: follow
     * https://github.com/<repo>/releases/latest with redirects disabled; it answers 302 to
     * https://github.com/<repo>/releases/tag/<tag>. The APK URL is derived from the tag name
     * using the required asset naming scheme. Notes are empty because no API call is made.
     */
    fun parseLatestRedirect(location: String?, repo: String): ReleaseInfo? {
        val slug = repo.trim().trim('/')
        if (slug.isEmpty()) return null
        val loc = location?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val path = try {
            val uri = URI(loc)
            if (uri.isAbsolute && !"github.com".equals(uri.host, ignoreCase = true)) return null
            uri.path ?: return null
        } catch (e: Exception) {
            return null
        }
        val match = TAG_PATH.matchEntire(path) ?: return null
        val tag = match.groupValues[1]
        val versionCode = Version.parseVersionCode(tag)
        if (versionCode <= 0) return null
        val base = "https://github.com/$slug"
        return ReleaseInfo(
            tagName = tag,
            versionCode = versionCode,
            apkUrl = "$base/releases/download/$tag/Susui-$tag.apk",
            releaseUrl = "$base/releases/tag/$tag",
            notes = ""
        )
    }
}
