package id.zoldy.susui.encyclopedia

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import id.zoldy.susui.data.SettingsStore
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Wires the pure update engine to HTTPS, SharedPreferences, and the encyclopedia repository. */
class ContentUpdateManager(
    context: Context,
    private val baseUrl: String,
    private val settings: SettingsStore,
    private val repository: EncyclopediaRepository,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val fetch: (String) -> ByteArray? = ::httpGetBytes,
    private val networkMetered: () -> Boolean = { defaultMetered(context) }
) {
    private val filesDir: File = context.applicationContext.filesDir

    private fun buildEngine(): ContentUpdateEngine = ContentUpdateEngine(
        baseUrl = baseUrl,
        fetch = fetch,
        isMetered = { settings.state.value.contentWifiOnly && networkMetered() },
        clock = clock,
        installedVersion = { maxOf(repository.content.value.version, settings.state.value.contentVersion) },
        lastChecked = { settings.state.value.contentLastChecked },
        onChecked = { settings.setContentLastChecked(it) },
        installPack = { bytes, manifest -> install(bytes, manifest) }
    )

    private fun install(bytes: ByteArray, manifest: ContentManifest) {
        val dir = File(filesDir, "content").apply { mkdirs() }
        val target = File(dir, "encyclopedia.json")
        val tmp = File(dir, "encyclopedia.json.tmp")
        tmp.writeBytes(bytes)
        if (target.exists() && !target.delete()) {
            tmp.delete()
            throw IOException("Tidak dapat mengganti konten lama.")
        }
        if (!tmp.renameTo(target)) {
            tmp.delete()
            throw IOException("Tidak dapat menyimpan konten baru.")
        }
        settings.setContentCheck(manifest.version, manifest.updated, clock())
        repository.reload()
    }

    fun checkNow(): ContentUpdateResult =
        runCatching { buildEngine().check(force = true) }
            .getOrElse { ContentUpdateResult.Failed(it.message ?: "unexpected") }

    fun autoCheckIfDue(): ContentUpdateResult {
        if (!settings.state.value.contentAutoUpdate) return ContentUpdateResult.Skipped
        return runCatching { buildEngine().check(force = false) }
            .getOrElse { ContentUpdateResult.Failed(it.message ?: "unexpected") }
    }

    companion object {
        private fun defaultMetered(context: Context): Boolean {
            val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
            val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return true
            return !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        }

        fun httpGetBytes(url: String): ByteArray? {
            var connection: HttpURLConnection? = null
            return try {
                connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    instanceFollowRedirects = true
                    requestMethod = "GET"
                    setRequestProperty("Accept", "*/*")
                    setRequestProperty("User-Agent", "Susui")
                }
                if (connection.responseCode !in 200..299) return null
                connection.inputStream.use { it.readBytes() }
            } catch (e: Exception) {
                null
            } finally {
                connection?.disconnect()
            }
        }
    }
}
