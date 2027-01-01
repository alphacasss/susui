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

    @Test fun failedCheckRetriesAfterShortBackoff() {
        val now = 10_000_000L
        assertTrue(UpdatePolicy.shouldRetryAfterFailure(0L, now))
        assertFalse(UpdatePolicy.shouldRetryAfterFailure(now - 1L, now))
        assertFalse(UpdatePolicy.shouldRetryAfterFailure(now - UpdatePolicy.RETRY_MS + 1L, now))
        assertTrue(UpdatePolicy.shouldRetryAfterFailure(now - UpdatePolicy.RETRY_MS, now))
        assertTrue(UpdatePolicy.shouldRetryAfterFailure(now + 5_000L, now))
    }

    @Test fun offerRequiresNewerAndNotSnoozed() {
        assertTrue(UpdatePolicy.shouldOffer(10100, 10000, false))
        assertFalse(UpdatePolicy.shouldOffer(10100, 10000, true))
        assertFalse(UpdatePolicy.shouldOffer(10000, 10000, false))
        assertFalse(UpdatePolicy.shouldOffer(9999, 10000, false))
        assertFalse(UpdatePolicy.shouldOffer(-1, 10000, false))
    }
}
