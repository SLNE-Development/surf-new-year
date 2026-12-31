package dev.slne.surf.newyear.paper.shulker

import dev.slne.surf.newyear.paper.config.ShulkerItemConfig
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class ShulkerPlanTest {

    private val stackSizes = mapOf("hat" to 1, "rocket" to 64)

    private fun plan(vararg items: Pair<String, Int>) =
        ShulkerPlan.of(items.map { (id, amount) -> ShulkerItemConfig(id, amount) }, stackSizes::get)

    @Test
    fun `amounts are split by stack size and nothing is lost`() {
        val plan = plan("hat" to 2, "rocket" to 130)
        assertEquals(emptyList(), plan.problems)
        assertEquals(listOf("hat" to 1, "hat" to 1, "rocket" to 64, "rocket" to 64, "rocket" to 2), plan.slots.map { it.id to it.amount })
    }

    @Test
    fun `27 slots fit and 28 do not`() {
        assertEquals(27, plan("rocket" to 27 * 64).slots.size)
        assertEquals(1, plan("rocket" to 27 * 64, "hat" to 1).problems.size)
        assertEquals(1, plan("rocket" to Int.MAX_VALUE).problems.size)
    }

    @Test
    fun `every invalid item is reported and nothing is planned`() {
        val plan = plan("hat" to 1, "unknown" to 1, "rocket" to 0)
        assertEquals(2, plan.problems.size)
        assertEquals(emptyList(), plan.slots)
    }

    @Test
    fun `an empty list is a problem`() {
        assertEquals(1, plan().problems.size)
    }
}
