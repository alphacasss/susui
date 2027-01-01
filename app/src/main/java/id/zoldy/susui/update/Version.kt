package id.zoldy.susui.update

/** Version tags like v1.2.3 map to versionCode major*10000 + minor*100 + patch. */
object Version {
    private val TAG = Regex("^v?(\\d+)\\.(\\d+)\\.(\\d+)$")
    private const val MAX_CODE = 2_100_000_000

    fun parseVersionCode(tag: String?): Int {
        val match = TAG.matchEntire(tag?.trim() ?: return -1) ?: return -1
        val major = match.groupValues[1].toIntOrNull() ?: return -1
        val minor = match.groupValues[2].toIntOrNull() ?: return -1
        val patch = match.groupValues[3].toIntOrNull() ?: return -1
        if (major < 1 || minor !in 0..99 || patch !in 0..99) return -1
        val code = major.toLong() * 10_000L + minor * 100L + patch
        if (code > MAX_CODE) return -1
        return code.toInt()
    }

    fun isNewer(latest: Int, current: Int): Boolean =
        latest > 0 && current > 0 && latest > current
}
