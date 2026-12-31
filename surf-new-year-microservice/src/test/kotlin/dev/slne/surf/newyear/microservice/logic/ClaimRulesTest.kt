package dev.slne.surf.newyear.microservice.logic

import dev.slne.surf.newyear.api.ClaimPhase
import dev.slne.surf.newyear.api.NewYearTime
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ClaimRulesTest {

    private val start = NewYearTime.DEFAULT_START
    private val end = Instant.parse("2027-01-06T23:00:00Z")

    private fun phase(now: Instant, until: Instant? = end) = ClaimRules.schedule(start, until, now).phase

    @Test
    fun `default start is the 31st of December at midnight in Berlin`() {
        assertEquals(Instant.parse("2026-12-30T23:00:00Z"), start)
    }

    @Test
    fun `start is inclusive and end exclusive`() {
        assertEquals(ClaimPhase.NOT_OPEN, phase(start.minusMillis(1)))
        assertEquals(ClaimPhase.OPEN, phase(start))
        assertEquals(ClaimPhase.OPEN, phase(end.minusMillis(1)))
        assertEquals(ClaimPhase.ENDED, phase(end))
    }

    @Test
    fun `without an end it stays open`() {
        assertEquals(ClaimPhase.OPEN, phase(Instant.parse("2030-01-01T00:00:00Z"), until = null))
    }

    @Test
    fun `the season is the new year that is celebrated, for a start before and after midnight`() {
        fun season(start: String) = ClaimRules.schedule(Instant.parse(start), null, end).season

        // Midnight in Berlin is 23:00 UTC of the day before.
        assertEquals(2027, season("2026-12-30T23:00:00Z"))
        assertEquals(2027, season("2026-12-31T23:00:00Z"))
        assertEquals(2028, season("2027-12-30T23:00:00Z"))
    }

    @Test
    fun `the end must be after the start`() {
        assertTrue(ClaimRules.isValidRange(start, null))
        assertTrue(ClaimRules.isValidRange(start, end))
        assertFalse(ClaimRules.isValidRange(start, start))
        assertFalse(ClaimRules.isValidRange(end, start))
    }
}
