package id.zoldy.susui.encyclopedia

import java.security.MessageDigest

sealed interface ContentUpdateResult {
    data class Updated(val version: Int, val updated: String) : ContentUpdateResult
    data object UpToDate : ContentUpdateResult
    data object Skipped : ContentUpdateResult
    data object NotConfigured : ContentUpdateResult
    data class Failed(val reason: String) : ContentUpdateResult
}

fun sha256Hex(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

/**
 * Checks an HTTPS content pack and installs it only when the manifest parses, the version is newer,
 * the checksum matches, and the pack itself parses. Any failure leaves the installed content untouched.
 */
class ContentUpdateEngine(
    private val baseUrl: String,
    private val fetch: (String) -> ByteArray?,
    private val isMetered: () -> Boolean,
    private val clock: () -> Long,
    private val installedVersion: () -> Int,
    private val lastChecked: () -> Long,
    private val onChecked: (Long) -> Unit,
    private val installPack: (ByteArray, ContentManifest) -> Unit,
    private val parsePack: (String) -> EncyclopediaContent? = { runCatching { EncyclopediaParser.parse(it) }.getOrNull() }
) {
    fun check(force: Boolean): ContentUpdateResult {
        val base = baseUrl.trim().trimEnd('/')
        if (base.isBlank()) return ContentUpdateResult.NotConfigured
        val now = clock()
        val last = lastChecked()
        if (!force && last > 0L && now - last in 0 until AUTO_CHECK_INTERVAL_MS) return ContentUpdateResult.Skipped
        if (!force && isMetered()) return ContentUpdateResult.Skipped

        val manifestBytes = fetch("$base/manifest.json")
        if (manifestBytes == null) {
            onChecked(now)
            return ContentUpdateResult.Failed("manifest")
        }
        val manifest = ContentManifestParser.parse(manifestBytes.toString(Charsets.UTF_8))
        if (manifest == null) {
            onChecked(now)
            return ContentUpdateResult.Failed("manifest")
        }
        if (manifest.version <= installedVersion()) {
            onChecked(now)
            return ContentUpdateResult.UpToDate
        }
        val packBytes = fetch("$base/${manifest.file}")
        if (packBytes == null) {
            onChecked(now)
            return ContentUpdateResult.Failed("pack")
        }
        if (sha256Hex(packBytes) != manifest.sha256) {
            onChecked(now)
            return ContentUpdateResult.Failed("checksum")
        }
        val parsed = parsePack(packBytes.toString(Charsets.UTF_8))
        if (parsed == null || parsed.version != manifest.version) {
            onChecked(now)
            return ContentUpdateResult.Failed("content")
        }
        installPack(packBytes, manifest)
        onChecked(now)
        return ContentUpdateResult.Updated(manifest.version, manifest.updated)
    }

    companion object {
        const val AUTO_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L
    }
}
