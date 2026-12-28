package dev.slne.surf.newyear.microservice.db.repository

import dev.slne.surf.database.libs.org.jetbrains.exposed.v1.core.and
import dev.slne.surf.database.libs.org.jetbrains.exposed.v1.core.eq
import dev.slne.surf.database.libs.org.jetbrains.exposed.v1.r2dbc.insert
import dev.slne.surf.database.libs.org.jetbrains.exposed.v1.r2dbc.selectAll
import dev.slne.surf.database.libs.org.jetbrains.exposed.v1.r2dbc.transactions.suspendTransaction
import dev.slne.surf.newyear.microservice.db.table.ClaimsTable
import kotlinx.coroutines.flow.singleOrNull
import java.time.Instant
import java.util.UUID

/** Database access for [ClaimsTable]. */
object ClaimRepository {

    suspend fun hasClaimed(season: Int, player: UUID): Boolean = suspendTransaction {
        ClaimsTable.selectAll()
            .where { (ClaimsTable.season eq season) and (ClaimsTable.player eq player) }
            .singleOrNull() != null
    }

    /** Whether the claim of [player] with this [operationId] is stored, in any season. */
    suspend fun isStored(operationId: UUID, player: UUID): Boolean = suspendTransaction {
        ClaimsTable.selectAll()
            .where { (ClaimsTable.operationId eq operationId) and (ClaimsTable.player eq player) }
            .singleOrNull() != null
    }

    suspend fun insert(season: Int, player: UUID, operationId: UUID, claimedAt: Instant) {
        suspendTransaction {
            ClaimsTable.insert {
                it[ClaimsTable.season] = season
                it[ClaimsTable.player] = player
                it[ClaimsTable.operationId] = operationId
                it[ClaimsTable.claimedAt] = claimedAt
            }
        }
    }

    suspend fun count(season: Int): Long = suspendTransaction {
        ClaimsTable.selectAll().where { ClaimsTable.season eq season }.count()
    }
}
