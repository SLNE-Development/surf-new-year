package dev.slne.surf.newyear.api

import kotlinx.serialization.Serializable

/** Outcome of claiming the shulker. */
@Serializable
enum class ClaimResult {
    /** The claim is stored; hand out the shulker. */
    SUCCESS,

    /** The player already claimed in this season. */
    ALREADY_CLAIMED,

    /** The start has not been reached. */
    NOT_OPEN,

    /** The end has passed. */
    ENDED,
}

/** Outcome of changing the start or the end. */
@Serializable
sealed interface SetDateResult {

    /** The date is stored; [schedule] is the new schedule. */
    @Serializable
    data class Success(val schedule: ClaimSchedule) : SetDateResult

    /** Nothing changed, because the end would not be after the start. */
    @Serializable
    data object EndNotAfterStart : SetDateResult
}
