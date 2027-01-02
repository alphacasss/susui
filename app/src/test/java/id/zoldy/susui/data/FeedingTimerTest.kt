package id.zoldy.susui.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedingTimerTest {

    @Test fun elapsedSeconds_neverNegativeAndTruncatesToWholeSeconds() {
        assertEquals(0L, FeedingTimer.elapsedSeconds(10_000L, 10_000L))
        assertEquals(0L, FeedingTimer.elapsedSeconds(10_000L, 5_000L))
        assertEquals(4L, FeedingTimer.elapsedSeconds(10_000L, 14_999L))
        assertEquals(5L, FeedingTimer.elapsedSeconds(10_000L, 15_000L))
    }

    @Test fun formatElapsed_switchesFromMinutesToHours() {
        val start = 1_000_000L
        assertEquals("00:00", FeedingTimer.formatElapsed(start, start))
        assertEquals("01:05", FeedingTimer.formatElapsed(start, start + 65_000L))
        assertEquals("59:59", FeedingTimer.formatElapsed(start, start + 3_599_000L))
        assertEquals("1:00:00", FeedingTimer.formatElapsed(start, start + 3_600_000L))
        assertEquals("1:02:05", FeedingTimer.formatElapsed(start, start + 3_725_000L))
        assertEquals("00:00", FeedingTimer.formatElapsed(start, start - 30_000L))
    }

    @Test fun durationMinutes_roundsToNearestMinuteWithMinimumOne() {
        val start = 0L
        assertEquals(1, FeedingTimer.durationMinutes(start, 0L))
        assertEquals(1, FeedingTimer.durationMinutes(start, 20_000L))
        assertEquals(1, FeedingTimer.durationMinutes(start, 89_999L))
        assertEquals(2, FeedingTimer.durationMinutes(start, 90_000L))
        assertEquals(3, FeedingTimer.durationMinutes(start, 150_000L))
        assertEquals(20, FeedingTimer.durationMinutes(start, 20 * 60_000L + 10_000L))
    }

    @Test fun durationMinutes_capsAtFourHoursAndFlagsOverMax() {
        val start = 0L
        assertEquals(240, FeedingTimer.durationMinutes(start, 4 * 3_600_000L + 20 * 60_000L))
        assertFalse(FeedingTimer.isOverMax(start, 239 * 60_000L))
        assertTrue(FeedingTimer.isOverMax(start, 240 * 60_000L))
        assertTrue(FeedingTimer.isOverMax(start, 999 * 60_000L))
    }

    @Test fun finalSide_marksBothWhenSidesWereSwitchedOrStartedBoth() {
        assertEquals(Side.LEFT, FeedingTimer.finalSide(Side.LEFT, bothUsed = false))
        assertEquals(Side.RIGHT, FeedingTimer.finalSide(Side.RIGHT, bothUsed = false))
        assertEquals(Side.BOTH, FeedingTimer.finalSide(Side.LEFT, bothUsed = true))
        assertEquals(Side.BOTH, FeedingTimer.finalSide(Side.RIGHT, bothUsed = true))
        assertEquals(Side.BOTH, FeedingTimer.finalSide(Side.BOTH, bothUsed = false))
    }

    @Test fun otherSide_togglesSinglesAndLeavesBothUnchanged() {
        assertEquals(Side.RIGHT, FeedingTimer.otherSide(Side.LEFT))
        assertEquals(Side.LEFT, FeedingTimer.otherSide(Side.RIGHT))
        assertEquals(Side.BOTH, FeedingTimer.otherSide(Side.BOTH))
    }

    @Test fun sideSplitWithoutSwitchGivesAllMinutesToFirstSide() {
        assertEquals(SideSplit(20, 0), FeedingTimer.sideSplit(0L, 20 * 60_000L, Side.LEFT, null))
        assertEquals(SideSplit(0, 20), FeedingTimer.sideSplit(0L, 20 * 60_000L, Side.RIGHT, null))
    }

    @Test fun sideSplitAtSwitchCountsRemainderForOtherSide() {
        assertEquals(SideSplit(8, 12), FeedingTimer.sideSplit(0L, 20 * 60_000L, Side.LEFT, 8 * 60_000L))
        assertEquals(SideSplit(12, 8), FeedingTimer.sideSplit(0L, 20 * 60_000L, Side.RIGHT, 8 * 60_000L))
    }

    @Test fun sideSplitClampsSwitchOutsideSession() {
        // Switch at/before the start: everything belongs to the first side.
        assertEquals(SideSplit(20, 0), FeedingTimer.sideSplit(10_000L, 10_000L + 20 * 60_000L, Side.LEFT, 10_000L))
        assertEquals(SideSplit(20, 0), FeedingTimer.sideSplit(10_000L, 10_000L + 20 * 60_000L, Side.LEFT, 5_000L))
        // Switch after the end: clamped to the end, still everything on the first side.
        assertEquals(SideSplit(0, 20), FeedingTimer.sideSplit(0L, 20 * 60_000L, Side.RIGHT, 30 * 60_000L))
    }

    @Test fun sideSplitAlwaysSumsToRoundedTotalAndBothStartIsUnknown() {
        val split = FeedingTimer.sideSplit(0L, 7 * 60_000L + 23_000L, Side.LEFT, 3 * 60_000L + 10_000L)!!
        assertEquals(7, split.leftMinutes + split.rightMinutes)
        assertEquals(SideSplit(3, 4), split)
        assertEquals(null, FeedingTimer.sideSplit(0L, 20 * 60_000L, Side.BOTH, null))
        assertEquals(null, FeedingTimer.sideSplit(0L, 20 * 60_000L, Side.BOTH, 8 * 60_000L))
    }
}
