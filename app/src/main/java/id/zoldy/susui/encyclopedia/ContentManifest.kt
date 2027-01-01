package id.zoldy.susui.encyclopedia

import org.json.JSONException
import org.json.JSONObject

data class ContentManifest(
    val version: Int,
    val updated: String,
    val file: String,
    val sha256: String
)

object ContentManifestParser {
    private val SHA256 = Regex("^[0-9a-f]{64}$")

    fun parse(json: String): ContentManifest? {
        val obj = try {
            JSONObject(json)
        } catch (e: JSONException) {
            return null
        }
        if (obj.optInt("schema", 1) != 1) return null
        val version = obj.optInt("version", 0)
        if (version < 1) return null
        val updated = obj.optString("updated", "").trim()
        val file = obj.optString("file", "").trim()
        val sha256 = obj.optString("sha256", "").trim()
        if (updated.isEmpty() || file.isEmpty()) return null
        if (file.contains("/") || file.contains("\\") || file.contains("..")) return null
        if (!SHA256.matches(sha256)) return null
        return ContentManifest(version, updated, file, sha256)
    }
}
