package dev.slne.surf.newyear.core

import dev.slne.surf.api.core.serializer.SurfSerializerModule
import dev.slne.surf.newyear.api.ClaimPhase
import dev.slne.surf.newyear.api.ClaimResult
import dev.slne.surf.newyear.api.ClaimSchedule
import dev.slne.surf.newyear.api.ClaimStats
import dev.slne.surf.newyear.api.ClaimStatus
import dev.slne.surf.newyear.api.NewYearTime
import dev.slne.surf.newyear.api.SetDateResult
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.cbor.Cbor
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.encodeToByteArray
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals

/** Verifies that every type sent between plugin and microservice survives serialization unchanged. */
@OptIn(ExperimentalSerializationApi::class)
class SerializationRoundtripTest {

    /** Same serializers surf-rabbitmq uses: the surf-api defaults. */
    private val cbor = Cbor { serializersModule = SurfSerializerModule.all }

    private inline fun <reified T> assertRoundtrip(value: T) =
        assertEquals(value, cbor.decodeFromByteArray<T>(cbor.encodeToByteArray(value)))

    private val open = ClaimSchedule(NewYearTime.DEFAULT_START, null, 2027, ClaimPhase.OPEN)
    private val ended = open.copy(until = Instant.parse("2027-01-06T23:00:00Z"), phase = ClaimPhase.ENDED)

    @Test
    fun `status and stats`() {
        assertRoundtrip(ClaimStatus(open, claimed = true))
        assertRoundtrip(ClaimStatus(ended, claimed = false))
        assertRoundtrip(ClaimStats(open, 42))
    }

    @Test
    fun `results`() {
        ClaimResult.entries.forEach { assertRoundtrip(it) }
        assertRoundtrip<SetDateResult>(SetDateResult.Success(ended))
        assertRoundtrip<SetDateResult>(SetDateResult.EndNotAfterStart)
    }
}
