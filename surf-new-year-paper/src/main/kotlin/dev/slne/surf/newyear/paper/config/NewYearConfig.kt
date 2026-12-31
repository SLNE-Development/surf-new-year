package dev.slne.surf.newyear.paper.config

import dev.slne.surf.api.core.config.SpongeYmlConfigClass
import dev.slne.surf.newyear.paper.plugin
import org.spongepowered.configurate.objectmapping.ConfigSerializable
import org.spongepowered.configurate.objectmapping.meta.Comment

/** The `config.yml` of the plugin. */
@ConfigSerializable
data class NewYearConfig(
    @field:Comment("Color of the shulker box, e.g. LIGHT_BLUE, RED or WHITE.")
    val shulkerColor: String = "LIGHT_BLUE",
    @field:Comment(
        "Nexo items in the shulker, at most 27 slots. While the list is empty or invalid nobody can claim. Example:\n" +
                "items:\n" +
                "  - id: my_nexo_item\n" +
                "    amount: 16",
    )
    val items: List<ShulkerItemConfig> = emptyList(),
) {
    companion object : SpongeYmlConfigClass<NewYearConfig>(NewYearConfig::class.java, plugin.dataPath, "config.yml")
}

/** One kind of item in the shulker: the Nexo item [id] and how many of it a player gets. */
@ConfigSerializable
data class ShulkerItemConfig(
    val id: String = "",
    val amount: Int = 1,
)
