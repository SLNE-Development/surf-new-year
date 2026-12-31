package dev.slne.surf.newyear.paper.time

import dev.slne.surf.newyear.api.NewYearTime
import java.time.Instant
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/** Reads dates typed by staff and formats dates for players, in [NewYearTime.ZONE]. */
object DateInput {

    /** Example shown in error messages; the format of [parse]. */
    const val EXAMPLE = "2026-12-31T00:00"

    private val displayFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(NewYearTime.ZONE)

    /** Parses `yyyy-MM-ddTHH:mm` in [NewYearTime.ZONE], so daylight saving time is applied; null if invalid. */
    fun parse(input: String): Instant? = try {
        LocalDateTime.parse(input.trim()).atZone(NewYearTime.ZONE).toInstant()
    } catch (_: DateTimeParseException) {
        null
    }

    /** `dd.MM.yyyy HH:mm` in [NewYearTime.ZONE], as shown to players. */
    fun format(instant: Instant): String = displayFormat.format(instant)
}
