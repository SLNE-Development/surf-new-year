package dev.slne.surf.newyear.paper.midnight

import dev.slne.surf.newyear.api.NewYearTime
import java.time.Instant
import java.time.LocalDate
import java.time.Month

/** Knows when a year begins in [NewYearTime.ZONE]. */
object NewYearCalendar {

    /** The first January 1st, 00:00, that is strictly after [instant]. */
    fun nextNewYear(instant: Instant): Instant {
        val year = instant.atZone(NewYearTime.ZONE).year + 1
        return LocalDate.of(year, 1, 1).atStartOfDay(NewYearTime.ZONE).toInstant()
    }

    /** The year that begins at or began before [instant]. */
    fun yearOf(instant: Instant): Int = instant.atZone(NewYearTime.ZONE).year

    /** The new year to greet joining players with at [instant]: only on January 1st and 2nd, otherwise null. */
    fun greetingYear(instant: Instant): Int? {
        val date = instant.atZone(NewYearTime.ZONE)
        return date.year.takeIf { date.month == Month.JANUARY && date.dayOfMonth <= 2 }
    }
}
