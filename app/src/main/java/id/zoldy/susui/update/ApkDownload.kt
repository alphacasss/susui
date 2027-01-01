package id.zoldy.susui.update

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

/**
 * Downloads a release APK with manual redirects. The optional token is sent only on the first request,
 * never to the CDN host a redirect points to. The downloaded file must start with the ZIP magic "PK".
 */
object ApkDownload {
    private const val MAX_REDIRECTS = 5
    private const val BUFFER_SIZE = 8192

    fun downloadTo(
        apkUrl: String,
        token: String,
        target: File,
        openConnection: (String) -> HttpURLConnection = { URL(it).openConnection() as HttpURLConnection },
        onProgress: (Int) -> Unit = {}
    ): File {
        var currentUrl = apkUrl
        var sendToken = token.isNotBlank()
        var redirects = 0
        var connection: HttpURLConnection? = null
        try {
            while (true) {
                val conn = openConnection(currentUrl).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    connectTimeout = UpdatePolicy.CONNECT_TIMEOUT_MS
                    readTimeout = UpdatePolicy.READ_TIMEOUT_MS
                    setRequestProperty("Accept", "application/octet-stream")
                    setRequestProperty("User-Agent", "Susui")
                    if (sendToken) setRequestProperty("Authorization", "Bearer $token")
                }
                connection = conn
                val code = conn.responseCode
                if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                    val location = conn.getHeaderField("Location") ?: throw IOException("Pengalihan tanpa alamat.")
                    redirects += 1
                    if (redirects > MAX_REDIRECTS) throw IOException("Terlalu banyak pengalihan.")
                    currentUrl = URI(currentUrl).resolve(location).toString()
                    sendToken = false
                    conn.disconnect()
                    connection = null
                    continue
                }
                if (code != 200) throw IOException("Server menjawab HTTP $code.")
                val total = conn.contentLengthLong
                target.parentFile?.mkdirs()
                var written = 0L
                var lastPercent = -1
                conn.inputStream.use { input ->
                    FileOutputStream(target).use { output ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            written += read
                            if (total > 0L) {
                                val percent = ((written * 100L) / total).toInt().coerceIn(0, 100)
                                if (percent != lastPercent) {
                                    lastPercent = percent
                                    onProgress(percent)
                                }
                            }
                        }
                    }
                }
                conn.disconnect()
                connection = null
                if (written < 4L) throw IOException("Berkas terlalu kecil.")
                verifyZipMagic(target)
                if (lastPercent != 100) onProgress(100)
                return target
            }
        } catch (e: Exception) {
            connection?.disconnect()
            target.delete()
            throw if (e is IOException) e else IOException(e.message, e)
        }
    }

    private fun verifyZipMagic(file: File) {
        val header = ByteArray(2)
        file.inputStream().use { it.read(header) }
        if (header[0] != 0x50.toByte() || header[1] != 0x4B.toByte()) {
            throw IOException("Berkas yang diunduh bukan APK.")
        }
    }
}
