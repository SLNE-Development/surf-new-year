package dev.slne.surf.newyear.paper.midnight

import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NewYearCountdownTest {

    private val midnight = Instant.parse("2026-12-31T23:00:00Z")

    @Test
    fun `waiting as told celebrates exactly once, right at midnight`() {
        var now = midnight.minusSeconds(3600)
        val countdown = NewYearCountdown(now)
        val celebrated = mutableListOf<Pair<Instant, Int>>()
        while (now < midnight.plusSeconds(3600)) {
            countdown.poll(now)?.let { celebrated += now to it }
            now = now.plusMillis(countdown.waitMillis(now))
        }
        assertEquals(listOf(midnight to 2027), celebrated)
    }

    @Test
    fun `a clock set back does not repeat it`() {
        val countdown = NewYearCountdown(midnight.minusSeconds(5))
        assertEquals(2027, countdown.poll(midnight))
        assertNull(countdown.poll(midnight.minusSeconds(2)))
        assertNull(countdown.poll(midnight))
    }

    @Test
    fun `starting after midnight or waking up too late skips it, the next year comes`() {
        assertNull(NewYearCountdown(midnight).poll(midnight.plusSeconds(1)))
        val countdown = NewYearCountdown(midnight.minusSeconds(5))
        assertNull(countdown.poll(midnight.plusSeconds(600)))
        assertEquals(2028, countdown.poll(Instant.parse("2027-12-31T23:00:00Z")))
    }
}
