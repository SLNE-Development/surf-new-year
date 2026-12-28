package dev.slne.surf.newyear.api

import kotlinx.serialization.Contextual
import kotlinx.serialization.Serializable
import java.time.Instant

/** Whether the shulker can be claimed right now. */
@Serializable
enum class ClaimPhase { NOT_OPEN, OPEN, ENDED }

/**
 * When the shulker can be claimed, valid for the whole network.
 *
 * @property from start, inclusive
 * @property until end, exclusive; null for no end
 * @property season the new year that is celebrated, e.g. 2027 for a start on 2026-12-31 or 2027-01-01; each player
 * can claim once per season
 * @property phase decided by the microservice's clock
 */
@Serializable
data class ClaimSchedule(
    val from: @Contextual Instant,
    val until: @Contextual Instant?,
    val season: Int,
    val phase: ClaimPhase,
)

/** The [schedule] and whether one player already claimed in its season. */
@Serializable
data class ClaimStatus(val schedule: ClaimSchedule, val claimed: Boolean)

/** Numbers for staff: how many players claimed in the season of [schedule]. */
@Serializable
data class ClaimStats(val schedule: ClaimSchedule, val claims: Long)
