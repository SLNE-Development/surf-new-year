package dev.slne.surf.newyear.microservice.logic

import dev.slne.surf.newyear.api.ClaimPhase
import dev.slne.surf.newyear.api.ClaimSchedule
import dev.slne.surf.newyear.api.NewYearTime
import java.time.Instant

/** Decides when the shulker can be claimed. */
object ClaimRules {

    /** The schedule from [from] (inclusive) until [until] (exclusive, null for no end) as seen at [now]. */
    fun schedule(from: Instant, until: Instant?, now: Instant) = ClaimSchedule(
        from = from,
        until = until,
        // Half a year ahead, so starts shortly before and after midnight belong to the same new year.
        season = from.atZone(NewYearTime.ZONE).plusMonths(6).year,
        phase = when {
            now < from -> ClaimPhase.NOT_OPEN
            until != null && now >= until -> ClaimPhase.ENDED
            else -> ClaimPhase.OPEN
        },
    )

    fun isValidRange(from: Instant, until: Instant?): Boolean = until == null || until > from
}
