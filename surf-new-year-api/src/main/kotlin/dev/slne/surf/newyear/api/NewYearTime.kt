package dev.slne.surf.newyear.api

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Times shown to players and typed by staff are local to this zone. */
object NewYearTime {
    val ZONE: ZoneId = ZoneId.of("Europe/Berlin")

    /** From when the shulker can be claimed as long as staff set no other start. */
    val DEFAULT_START: Instant = LocalDate.of(2026, 12, 31).atStartOfDay(ZONE).toInstant()
}
