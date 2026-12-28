package dev.slne.surf.newyear.core.rpc

import dev.slne.surf.newyear.api.ClaimResult
import dev.slne.surf.newyear.api.ClaimStats
import dev.slne.surf.newyear.api.ClaimStatus
import dev.slne.surf.newyear.api.SetDateResult
import dev.slne.surf.rabbitmq.api.rpc.RpcService
import java.time.Instant
import java.util.UUID

/** Claims of the new year shulker and the network-wide dates they are possible in. */
@RpcService
interface ClaimRpcService {

    suspend fun status(player: UUID): ClaimStatus

    /**
     * Claims the shulker of the current season for [player]. Repeating a successful call with the same
     * [operationId] succeeds again and stores nothing new, also after the end.
     */
    suspend fun claim(operationId: UUID, player: UUID): ClaimResult

    suspend fun setStart(from: Instant): SetDateResult

    /** Sets the end, or removes it with null. */
    suspend fun setEnd(until: Instant?): SetDateResult

    suspend fun stats(): ClaimStats
}
