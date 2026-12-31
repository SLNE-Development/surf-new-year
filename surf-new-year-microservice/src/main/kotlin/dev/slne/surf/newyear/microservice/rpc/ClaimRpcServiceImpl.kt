package dev.slne.surf.newyear.microservice.rpc

import dev.slne.surf.api.core.util.logger
import dev.slne.surf.newyear.api.ClaimPhase
import dev.slne.surf.newyear.api.ClaimResult
import dev.slne.surf.newyear.api.ClaimSchedule
import dev.slne.surf.newyear.api.ClaimStats
import dev.slne.surf.newyear.api.ClaimStatus
import dev.slne.surf.newyear.api.NewYearTime
import dev.slne.surf.newyear.api.SetDateResult
import dev.slne.surf.newyear.core.rpc.ClaimRpcService
import dev.slne.surf.newyear.microservice.db.repository.ClaimRepository
import dev.slne.surf.newyear.microservice.db.repository.SettingsRepository
import dev.slne.surf.newyear.microservice.logic.ClaimRules
import dev.slne.surf.newyear.microservice.logic.NewYearClock
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.UUID

/** Microservice side of [ClaimRpcService]. */
class ClaimRpcServiceImpl(private val clock: NewYearClock) : ClaimRpcService {

    private val log = logger()

    /**
     * Serializes every write, so nothing changes between a check and the write that follows it. Valid
     * because only one microservice instance runs.
     */
    private val writeLock = Mutex()

    override suspend fun status(player: UUID): ClaimStatus {
        val schedule = schedule()
        return ClaimStatus(schedule, ClaimRepository.hasClaimed(schedule.season, player))
    }

    override suspend fun claim(operationId: UUID, player: UUID): ClaimResult = writeLock.withLock {
        // First: a repeated call must succeed again even if the claim period changed meanwhile.
        if (ClaimRepository.isStored(operationId, player)) return@withLock ClaimResult.SUCCESS
        val schedule = schedule()
        when {
            schedule.phase == ClaimPhase.NOT_OPEN -> ClaimResult.NOT_OPEN
            schedule.phase == ClaimPhase.ENDED -> ClaimResult.ENDED
            ClaimRepository.hasClaimed(schedule.season, player) -> ClaimResult.ALREADY_CLAIMED
            else -> {
                ClaimRepository.insert(schedule.season, player, operationId, clock.now())
                ClaimResult.SUCCESS
            }
        }
    }

    override suspend fun setStart(from: Instant): SetDateResult = writeLock.withLock {
        if (!ClaimRules.isValidRange(from, until())) return@withLock SetDateResult.EndNotAfterStart
        SettingsRepository.set(SettingsRepository.CLAIM_FROM, from.toString())
        SetDateResult.Success(schedule())
    }

    override suspend fun setEnd(until: Instant?): SetDateResult = writeLock.withLock {
        if (!ClaimRules.isValidRange(from(), until)) return@withLock SetDateResult.EndNotAfterStart
        SettingsRepository.set(SettingsRepository.CLAIM_UNTIL, until?.toString())
        SetDateResult.Success(schedule())
    }

    override suspend fun stats(): ClaimStats {
        val schedule = schedule()
        return ClaimStats(schedule, ClaimRepository.count(schedule.season))
    }

    private suspend fun schedule(): ClaimSchedule = ClaimRules.schedule(from(), until(), clock.now())

    private suspend fun from(): Instant = date(SettingsRepository.CLAIM_FROM) ?: NewYearTime.DEFAULT_START

    private suspend fun until(): Instant? = date(SettingsRepository.CLAIM_UNTIL)

    /** The date stored under [key]; null if there is none or it is unreadable, which is logged. */
    private suspend fun date(key: String): Instant? = SettingsRepository.get(key)?.let {
        try {
            Instant.parse(it)
        } catch (_: DateTimeParseException) {
            log.atSevere().log("Setting '%s' holds no date and is ignored: '%s'", key, it)
            null
        }
    }
}
