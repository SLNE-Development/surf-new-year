package dev.slne.surf.newyear.microservice.db.table

import dev.slne.surf.database.columns.nativeUuid
import dev.slne.surf.database.libs.org.jetbrains.exposed.v1.core.Table
import dev.slne.surf.database.libs.org.jetbrains.exposed.v1.javatime.timestamp

/** Claimed shulkers. The primary key allows each player one claim per season. */
object ClaimsTable : Table("new_year_claims") {
    val season = integer("season")
    val player = nativeUuid("player")

    /** The caller's operation id, so a repeated call is recognized. */
    val operationId = nativeUuid("operation_id").uniqueIndex()
    val claimedAt = timestamp("claimed_at")

    override val primaryKey = PrimaryKey(season, player)
}
