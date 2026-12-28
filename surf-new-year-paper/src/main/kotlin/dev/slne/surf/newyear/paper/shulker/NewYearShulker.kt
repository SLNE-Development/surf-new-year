package dev.slne.surf.newyear.paper.shulker

import com.nexomc.nexo.api.NexoItems
import dev.slne.surf.api.core.util.logger
import dev.slne.surf.api.paper.builder.buildLore
import dev.slne.surf.api.paper.builder.displayName
import dev.slne.surf.newyear.paper.config.NewYearConfig
import dev.slne.surf.newyear.paper.i18n.translate
import org.bukkit.DyeColor
import org.bukkit.Material
import org.bukkit.block.ShulkerBox
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.BlockStateMeta

/** Builds the shulker box with the Nexo items of the config. */
object NewYearShulker {

    private val log = logger()

    /** What is wrong with the config; empty if the shulker can be built. Nexo must have loaded its items. */
    fun problems(): List<String> {
        val color = if (material() == null) {
            listOf("Unknown shulker color '${NewYearConfig.getConfig().shulkerColor}'")
        } else {
            emptyList()
        }
        return color + plan().problems
    }

    fun logProblems() = problems().forEach { log.atSevere().log("Nobody can claim the new year shulker: %s", it) }

    /** The filled shulker with texts in [language], or null if the config has [problems]. */
    fun create(language: String, season: Int): ItemStack? {
        val material = material() ?: return null
        val plan = plan()
        if (plan.problems.isNotEmpty()) return null
        val contents = plan.slots.map { slot -> (nexoItem(slot.id) ?: return null).apply { amount = slot.amount } }

        val shulker = ItemStack.of(material)
        shulker.editMeta(BlockStateMeta::class.java) { meta ->
            val state = meta.blockState as ShulkerBox
            contents.forEachIndexed { slot, item -> state.inventory.setItem(slot, item) }
            meta.blockState = state
        }
        // The new year the shulker celebrates, not the year claiming starts in.
        val year = (season + 1).toString()
        shulker.displayName { append(translate(language, "newyear.shulker.name", "year" to year)) }
        shulker.buildLore {
            emptyLine()
            line { append(translate(language, "newyear.shulker.lore")) }
            emptyLine()
        }
        return shulker
    }

    private fun plan() = ShulkerPlan.of(NewYearConfig.getConfig().items) { nexoItem(it)?.maxStackSize }

    private fun nexoItem(id: String): ItemStack? = NexoItems.itemFromId(id)?.build()

    private fun material(): Material? {
        val name = NewYearConfig.getConfig().shulkerColor.trim().uppercase()
        return DyeColor.entries.find { it.name == name }?.let { Material.getMaterial("${it.name}_SHULKER_BOX") }
    }
}
