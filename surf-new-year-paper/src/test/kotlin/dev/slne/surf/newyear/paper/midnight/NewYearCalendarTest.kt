package dev.slne.surf.newyear.paper.midnight

import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals

class NewYearCalendarTest {

    private val newYear2027 = Instant.parse("2026-12-31T23:00:00Z")

    @Test
    fun `the year turns at midnight in Berlin`() {
        assertEquals(newYear2027, NewYearCalendar.nextNewYear(Instant.parse("2026-12-28T12:00:00Z")))
        assertEquals(newYear2027, NewYearCalendar.nextNewYear(newYear2027.minusMillis(1)))
        assertEquals(2027, NewYearCalendar.yearOf(newYear2027))
        assertEquals(2026, NewYearCalendar.yearOf(newYear2027.minusMillis(1)))
    }

    @Test
    fun `at the turn itself the next one is a year away`() {
        assertEquals(Instant.parse("2027-12-31T23:00:00Z"), NewYearCalendar.nextNewYear(newYear2027))
    }

    @Test
    fun `the new year is greeted on January 1st and 2nd in Berlin`() {
        val january3rd = Instant.parse("2027-01-02T23:00:00Z")

        assertEquals(null, NewYearCalendar.greetingYear(newYear2027.minusMillis(1)))
        assertEquals(2027, NewYearCalendar.greetingYear(newYear2027))
        assertEquals(2027, NewYearCalendar.greetingYear(january3rd.minusMillis(1)))
        assertEquals(null, NewYearCalendar.greetingYear(january3rd))
    }
}
