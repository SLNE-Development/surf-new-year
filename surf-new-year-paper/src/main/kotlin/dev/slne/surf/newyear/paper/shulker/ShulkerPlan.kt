package dev.slne.surf.newyear.paper.shulker

import dev.slne.surf.newyear.paper.config.ShulkerItemConfig
import kotlin.math.min

/**
 * How the configured items are spread over the slots of a shulker box.
 *
 * @property slots one entry per used slot; empty if there are [problems]
 * @property problems what is wrong with the config, for the console and staff; empty if it is valid
 */
data class ShulkerPlan(val slots: List<Slot>, val problems: List<String>) {

    data class Slot(val id: String, val amount: Int)

    companion object {
        const val SLOTS = 27

        /** Plans [items]; [maxStackSize] gives the stack size of a Nexo item or null for an unknown id. */
        fun of(items: List<ShulkerItemConfig>, maxStackSize: (String) -> Int?): ShulkerPlan {
            if (items.isEmpty()) return ShulkerPlan(emptyList(), listOf("No items are configured"))

            val problems = mutableListOf<String>()
            val stackSizes = items.map { item ->
                val size = maxStackSize(item.id)
                if (size == null) problems += "Nexo item '${item.id}' does not exist"
                if (item.amount < 1) problems += "The amount of '${item.id}' must be at least 1, but is ${item.amount}"
                size
            }
            if (problems.isNotEmpty()) return ShulkerPlan(emptyList(), problems)

            val sized = items.zip(stackSizes.filterNotNull())
            // Counted before anything is split, so a huge amount cannot fill the memory.
            val needed = sized.sumOf { (item, size) -> (item.amount.toLong() + size - 1) / size }
            if (needed > SLOTS) {
                return ShulkerPlan(emptyList(), listOf("The items need $needed slots, but a shulker box has only $SLOTS"))
            }
            return ShulkerPlan(sized.flatMap { (item, size) -> split(item, size) }, emptyList())
        }

        private fun split(item: ShulkerItemConfig, size: Int): List<Slot> =
            (0 until item.amount step size).map { Slot(item.id, min(size, item.amount - it)) }
    }
}
