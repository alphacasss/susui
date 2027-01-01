package id.zoldy.susui.update

import org.json.JSONException
import org.json.JSONObject

/** Parses the GitHub "latest release" payload. Only assets named Susui-v*.apk are eligible. */
object ReleaseParser {
    val DEFAULT_ASSET = Regex("^Susui-v.*\\.apk$")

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
            val url = asset.optString("url", "").trim().ifEmpty { asset.optString("browser_download_url", "").trim() }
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
}
