package dev.slne.surf.newyear.microservice

import com.google.auto.service.AutoService
import dev.slne.surf.database.DatabaseApi
import dev.slne.surf.database.libs.org.jetbrains.exposed.v1.r2dbc.SchemaUtils
import dev.slne.surf.database.libs.org.jetbrains.exposed.v1.r2dbc.transactions.suspendTransaction
import dev.slne.surf.microservice.api.microservice.Microservice
import dev.slne.surf.newyear.core.rpc.ClaimRpcService
import dev.slne.surf.newyear.microservice.db.table.ClaimsTable
import dev.slne.surf.newyear.microservice.db.table.SettingsTable
import dev.slne.surf.newyear.microservice.logic.NewYearClock
import dev.slne.surf.newyear.microservice.rpc.ClaimRpcServiceImpl
import dev.slne.surf.rabbitmq.api.ServerRabbitMQApi
import kotlin.io.path.Path

/**
 * Entry point of the new year microservice. It owns the database and answers the RPC calls of the Paper
 * plugins via RabbitMQ. Exactly one instance may run, because writes are serialized in memory.
 */
@AutoService(Microservice::class)
class NewYearMicroservice : Microservice() {
    override val dataPath = Path("config")
    val databaseApi = DatabaseApi.create(dataPath)
    val rabbitApi = ServerRabbitMQApi.create("surf-new-year", dataPath)

    override suspend fun onBootstrap(args: List<String>) {
        suspendTransaction { SchemaUtils.create(ClaimsTable, SettingsTable) }

        rabbitApi.registerRpcService<ClaimRpcService>(ClaimRpcServiceImpl(NewYearClock()))
        rabbitApi.freezeAndConnect()
    }

    override suspend fun onDisable() {
        rabbitApi.disconnect()
        databaseApi.shutdown()
    }
}
