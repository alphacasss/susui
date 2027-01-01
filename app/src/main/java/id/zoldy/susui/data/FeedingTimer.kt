package id.zoldy.susui.data

import java.util.Locale

/** Pure helpers for the live breastfeeding timer: elapsed display, saved duration, and side tracking. */
object FeedingTimer {
    const val MIN_MINUTES = 1
    const val MAX_MINUTES = 240

    /** Elapsed whole seconds; never negative even if the wall clock moved backwards. */
    fun elapsedSeconds(startAt: Long, now: Long): Long = ((now - startAt) / 1000L).coerceAtLeast(0L)

    /** Elapsed time as MM:SS, or H:MM:SS once at least an hour has passed. */
    fun formatElapsed(startAt: Long, now: Long): String {
        val total = elapsedSeconds(startAt, now)
        val hours = total / 3600
        val minutes = (total % 3600) / 60
        val seconds = total % 60
        return if (hours > 0) {
            String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
        }
    }

    /** Elapsed true when the timer has run past the 240-minute record cap. */
    fun isOverMax(startAt: Long, now: Long): Boolean = elapsedSeconds(startAt, now) >= MAX_MINUTES * 60L

    /**
     * Duration saved with the record: rounded to the nearest minute (half up), at least 1 minute
     * so a very short feed is still recorded, and capped at [MAX_MINUTES].
     */
    fun durationMinutes(startAt: Long, now: Long): Int {
        val seconds = elapsedSeconds(startAt, now)
        val rounded = ((seconds + 30L) / 60L).toInt()
        return rounded.coerceIn(MIN_MINUTES, MAX_MINUTES)
    }

    /** Final recorded side: BOTH once the mother has used both sides, otherwise the current side. */
    fun finalSide(currentSide: Side, bothUsed: Boolean): Side =
        if (bothUsed || currentSide == Side.BOTH) Side.BOTH else currentSide

    /** The opposite single side; BOTH stays BOTH. */
    fun otherSide(side: Side): Side = when (side) {
        Side.LEFT -> Side.RIGHT
        Side.RIGHT -> Side.LEFT
        Side.BOTH -> Side.BOTH
    }
}
