package dev.slne.surf.newyear.microservice.rpc

import dev.slne.surf.database.libs.org.jetbrains.exposed.v1.r2dbc.R2dbcDatabase
import dev.slne.surf.database.libs.org.jetbrains.exposed.v1.r2dbc.SchemaUtils
import dev.slne.surf.database.libs.org.jetbrains.exposed.v1.r2dbc.transactions.suspendTransaction
import dev.slne.surf.newyear.api.ClaimResult
import dev.slne.surf.newyear.api.NewYearTime
import dev.slne.surf.newyear.api.SetDateResult
import dev.slne.surf.newyear.microservice.db.table.ClaimsTable
import dev.slne.surf.newyear.microservice.db.table.SettingsTable
import dev.slne.surf.newyear.microservice.logic.NewYearClock
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.testcontainers.DockerClientFactory
import org.testcontainers.containers.PostgreSQLContainer
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The service against a PostgreSQL container. A lost reply is simulated by repeating a call. */
class ClaimRpcServiceImplTest {

    private val player = UUID.randomUUID()
    private val start = NewYearTime.DEFAULT_START
    private val end = Instant.parse("2027-01-06T23:00:00Z")

    private fun at(now: Instant) = ClaimRpcServiceImpl(NewYearClock(Clock.fixed(now, ZoneOffset.UTC)))

    @BeforeEach
    fun resetDatabase(): Unit = runBlocking {
        suspendTransaction {
            SchemaUtils.drop(ClaimsTable, SettingsTable)
            SchemaUtils.create(ClaimsTable, SettingsTable)
        }
    }

    @Test
    fun `a player claims once per season`(): Unit = runBlocking {
        val service = at(start)
        assertFalse(service.status(player).claimed)
        assertEquals(ClaimResult.SUCCESS, service.claim(UUID.randomUUID(), player))
        assertTrue(service.status(player).claimed)
        assertEquals(ClaimResult.ALREADY_CLAIMED, service.claim(UUID.randomUUID(), player))
        assertEquals(ClaimResult.SUCCESS, service.claim(UUID.randomUUID(), UUID.randomUUID()))
        assertEquals(2, service.stats().claims)
    }

    @Test
    fun `parallel claims give one shulker`(): Unit = runBlocking {
        val service = at(start)
        val results = List(10) { async { service.claim(UUID.randomUUID(), player) } }.awaitAll()
        assertEquals(1, results.count { it == ClaimResult.SUCCESS })
    }

    @Test
    fun `a repeated operation succeeds again, also after the end`(): Unit = runBlocking {
        val operation = UUID.randomUUID()
        assertEquals(ClaimResult.SUCCESS, at(start).claim(operation, player))
        at(start).setEnd(end)

        assertEquals(ClaimResult.SUCCESS, at(end).claim(operation, player))
        assertEquals(1, at(end).stats().claims)
    }

    @Test
    fun `outside the period nothing is stored`(): Unit = runBlocking {
        at(start).setEnd(end)
        assertEquals(ClaimResult.NOT_OPEN, at(start.minusSeconds(1)).claim(UUID.randomUUID(), player))
        assertEquals(ClaimResult.ENDED, at(end).claim(UUID.randomUUID(), player))
        assertEquals(0, at(end).stats().claims)
    }

    @Test
    fun `the next season can be claimed again`(): Unit = runBlocking {
        at(start).claim(UUID.randomUUID(), player)
        val nextStart = Instant.parse("2027-12-30T23:00:00Z")
        assertIs<SetDateResult.Success>(at(start).setStart(nextStart))

        assertEquals(ClaimResult.SUCCESS, at(nextStart).claim(UUID.randomUUID(), player))
    }

    @Test
    fun `an end that is not after the start changes nothing`(): Unit = runBlocking {
        val service = at(start)
        assertEquals(SetDateResult.EndNotAfterStart, service.setEnd(start))
        service.setEnd(end)
        assertEquals(SetDateResult.EndNotAfterStart, service.setStart(end))
        assertEquals(start, service.stats().schedule.from)
        assertEquals(end, service.stats().schedule.until)
    }

    private companion object {
        @BeforeAll
        @JvmStatic
        fun startDatabase() {
            assumeTrue(DockerClientFactory.instance().isDockerAvailable, "Docker is needed for the database")
            // Removed again by Testcontainers when the test JVM exits.
            val database = PostgreSQLContainer("postgres:17-alpine").apply { start() }
            R2dbcDatabase.connect(
                "r2dbc:postgresql://${database.username}:${database.password}@" +
                        "${database.host}:${database.firstMappedPort}/${database.databaseName}",
            )
        }
    }
}
