package id.zoldy.susui.update

/** Pure update UX rules: cadence, snooze, dialog labels, and install/browser fallbacks. */
object UpdatePolicy {
    const val CONNECT_TIMEOUT_MS = 15_000
    const val READ_TIMEOUT_MS = 30_000
    const val AUTO_CHECK_MS = 24L * 60L * 60L * 1000L
    const val SNOOZE_MS = 24L * 60L * 60L * 1000L
    const val RETRY_MS = 15L * 60L * 1000L
    const val DOWNLOAD = "Unduh & pasang"
    const val SNOOZE = "Nanti"
    const val BROWSER = "Buka di GitHub"

    fun dialogActions(): List<String> = listOf(DOWNLOAD, SNOOZE, BROWSER)

    fun dismissSnoozes(): Boolean = false

    fun canInstall(canRequestPackageInstalls: Boolean): Boolean = canRequestPackageInstalls

    fun shouldFallbackToBrowser(canRequestPackageInstalls: Boolean, dispatched: Boolean): Boolean =
        !canRequestPackageInstalls || !dispatched

    fun downloadComplete(expectedBytes: Long, actualBytes: Long): Boolean =
        expectedBytes > 0L && expectedBytes == actualBytes

    fun shouldAutoCheck(autoEnabled: Boolean, lastChecked: Long, now: Long, force: Boolean): Boolean {
        if (force) return true
        if (!autoEnabled) return false
        if (lastChecked <= 0L) return true
        return now - lastChecked >= AUTO_CHECK_MS
    }

    /**
     * A failed check does not count as the daily check; the next foreground retries, but not
     * more often than [RETRY_MS]. A zero or future timestamp (clock moved back) allows a retry.
     */
    fun shouldRetryAfterFailure(lastFailureAt: Long, now: Long): Boolean =
        lastFailureAt <= 0L || now < lastFailureAt || now - lastFailureAt >= RETRY_MS

    fun shouldOffer(latestCode: Int, currentCode: Int, snoozed: Boolean): Boolean =
        !snoozed && Version.isNewer(latestCode, currentCode)
}
