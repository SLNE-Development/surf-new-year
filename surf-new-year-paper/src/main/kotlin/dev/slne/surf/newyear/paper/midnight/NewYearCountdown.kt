package dev.slne.surf.newyear.paper.midnight

import java.time.Duration
import java.time.Instant

/**
 * Tells once per turn of the year that it happened, for the turns after [start]. A turn that is noticed much
 * too late, because the server was suspended, is skipped.
 */
class NewYearCountdown(start: Instant) {

    private var next = NewYearCalendar.nextNewYear(start)

    /** The year that has just begun at [now], or null if none has since the last call. */
    fun poll(now: Instant): Int? {
        if (now < next) return null
        val begun = next
        // Never earlier than the last one, so a clock set back does not repeat it.
        next = NewYearCalendar.nextNewYear(now)
        return NewYearCalendar.yearOf(begun).takeIf { now < begun.plus(MAX_LATE) }
    }

    /** How long to wait before the next [poll]; short steps, so a corrected system clock is noticed. */
    fun waitMillis(now: Instant): Long = Duration.between(now, next).toMillis().coerceIn(1, MAX_WAIT_MILLIS)

    private companion object {
        const val MAX_WAIT_MILLIS = 10_000L
        val MAX_LATE: Duration = Duration.ofMinutes(1)
    }
}
