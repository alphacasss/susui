package id.zoldy.susui.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatePolicyTest {
    @Test fun dialogHasThreeActions() {
        assertEquals(listOf("Unduh & pasang", "Nanti", "Buka di GitHub"), UpdatePolicy.dialogActions())
        assertEquals(3, UpdatePolicy.dialogActions().size)
    }

    @Test fun dismissingDialogDoesNotSnooze() {
        assertFalse(UpdatePolicy.dismissSnoozes())
    }

    @Test fun installPermissionRules() {
        assertTrue(UpdatePolicy.canInstall(true))
        assertFalse(UpdatePolicy.canInstall(false))
        assertFalse(UpdatePolicy.shouldFallbackToBrowser(true, true))
        assertTrue(UpdatePolicy.shouldFallbackToBrowser(false, true))
        assertTrue(UpdatePolicy.shouldFallbackToBrowser(true, false))
        assertTrue(UpdatePolicy.shouldFallbackToBrowser(false, false))
    }

    @Test fun downloadCompleteComparesBytes() {
        assertTrue(UpdatePolicy.downloadComplete(100, 100))
        assertFalse(UpdatePolicy.downloadComplete(100, 99))
        assertFalse(UpdatePolicy.downloadComplete(0, 0))
        assertFalse(UpdatePolicy.downloadComplete(-1, -1))
    }

    @Test fun autoCheckCadence() {
        val day = UpdatePolicy.AUTO_CHECK_MS
        assertFalse(UpdatePolicy.shouldAutoCheck(false, 0L, 1000L, force = false))
        assertTrue(UpdatePolicy.shouldAutoCheck(false, 0L, 1000L, force = true))
        assertTrue(UpdatePolicy.shouldAutoCheck(true, 0L, 1000L, force = false))
        assertFalse(UpdatePolicy.shouldAutoCheck(true, 1000L, 1000L + day - 1, force = false))
        assertTrue(UpdatePolicy.shouldAutoCheck(true, 1000L, 1000L + day, force = false))
        assertTrue(UpdatePolicy.shouldAutoCheck(true, 1000L + day - 1, 1000L + day, force = true))
    }

    @Test fun autoCheckCadenceIsFifteenMinutesAndToleratesClockRollback() {
        assertEquals(15L * 60L * 1000L, UpdatePolicy.AUTO_CHECK_MS)
        assertTrue(UpdatePolicy.shouldAutoCheck(true, 5_000_000L, 1_000L, force = false))
        assertTrue(UpdatePolicy.shouldAutoCheck(true, 1000L, 1000L + UpdatePolicy.AUTO_CHECK_MS, force = false))
        assertFalse(UpdatePolicy.shouldAutoCheck(true, 1000L, 1000L + UpdatePolicy.AUTO_CHECK_MS - 1, force = false))
    }

    @Test fun updateScreenRefreshesWhenResultIsStale() {
        val now = 10_000_000L
        val fresh = now - UpdatePolicy.SCREEN_REFRESH_MS + 1
        assertFalse(UpdatePolicy.shouldRefreshOnScreen(false, false, fresh, now))
        assertTrue(UpdatePolicy.shouldRefreshOnScreen(false, false, now - UpdatePolicy.SCREEN_REFRESH_MS, now))
        assertTrue(UpdatePolicy.shouldRefreshOnScreen(false, false, 0L, now))
        assertTrue(UpdatePolicy.shouldRefreshOnScreen(false, false, now + 5_000L, now))
        assertFalse(UpdatePolicy.shouldRefreshOnScreen(true, false, 0L, now))
        assertFalse(UpdatePolicy.shouldRefreshOnScreen(false, true, 0L, now))
    }

    @Test fun failedCheckRetriesAfterShortBackoff() {
        val now = 10_000_000L
        assertTrue(UpdatePolicy.shouldRetryAfterFailure(0L, now))
        assertFalse(UpdatePolicy.shouldRetryAfterFailure(now - 1L, now))
        assertFalse(UpdatePolicy.shouldRetryAfterFailure(now - UpdatePolicy.RETRY_MS + 1L, now))
        assertTrue(UpdatePolicy.shouldRetryAfterFailure(now - UpdatePolicy.RETRY_MS, now))
        assertTrue(UpdatePolicy.shouldRetryAfterFailure(now + 5_000L, now))
    }

    @Test fun newAppVersionChecksImmediatelyRegardlessOfOldTimestamp() {
        val now = 10_000_000L
        // Same version: normal 15-minute cadence applies.
        assertFalse(UpdatePolicy.shouldAutoCheckForVersion(true, 10600, 10600, now - 1_000L, now))
        assertTrue(UpdatePolicy.shouldAutoCheckForVersion(true, 10600, 10600, now - UpdatePolicy.AUTO_CHECK_MS, now))
        // Fresh install (never checked) and freshly installed update (timestamp from the old version).
        assertTrue(UpdatePolicy.shouldAutoCheckForVersion(true, 0, 10800, 0L, now))
        assertTrue(UpdatePolicy.shouldAutoCheckForVersion(true, 10600, 10800, now - 1_000L, now))
        assertTrue(UpdatePolicy.shouldAutoCheckForVersion(true, 10700, 10800, now + 60_000L, now))
        // Disabled stays disabled, even after an app update.
        assertFalse(UpdatePolicy.shouldAutoCheckForVersion(false, 10600, 10800, 0L, now))
    }

    @Test fun foregroundTickerAndFailureRetryAreShort() {
        assertEquals(60L * 1000L, UpdatePolicy.FOREGROUND_TICK_MS)
        assertEquals(5L * 60L * 1000L, UpdatePolicy.RETRY_MS)
        assertTrue(UpdatePolicy.FOREGROUND_TICK_MS <= UpdatePolicy.RETRY_MS)
        assertTrue(UpdatePolicy.RETRY_MS < UpdatePolicy.AUTO_CHECK_MS)
    }

    @Test fun knownReleaseIsOfferedAgainUnlessSnoozed() {
        assertTrue(UpdatePolicy.shouldReoffer(10700, 10600, snoozed = false, visible = false, busy = false))
        assertFalse(UpdatePolicy.shouldReoffer(10700, 10600, snoozed = true, visible = false, busy = false))
        assertFalse(UpdatePolicy.shouldReoffer(10700, 10600, snoozed = false, visible = true, busy = false))
        assertFalse(UpdatePolicy.shouldReoffer(10700, 10600, snoozed = false, visible = false, busy = true))
        assertFalse(UpdatePolicy.shouldReoffer(null, 10600, snoozed = false, visible = false, busy = false))
        assertFalse(UpdatePolicy.shouldReoffer(10600, 10600, snoozed = false, visible = false, busy = false))
        assertFalse(UpdatePolicy.shouldReoffer(10500, 10600, snoozed = false, visible = false, busy = false))
    }

    @Test fun offerRequiresNewerAndNotSnoozed() {
        assertTrue(UpdatePolicy.shouldOffer(10100, 10000, false))
        assertFalse(UpdatePolicy.shouldOffer(10100, 10000, true))
        assertFalse(UpdatePolicy.shouldOffer(10000, 10000, false))
        assertFalse(UpdatePolicy.shouldOffer(9999, 10000, false))
        assertFalse(UpdatePolicy.shouldOffer(-1, 10000, false))
    }
}
