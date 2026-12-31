package dev.slne.surf.newyear.paper.listener

import dev.slne.surf.api.paper.event.register

/** Registers every Bukkit listener of the plugin. */
object PaperListenerManager {

    fun registerAll() {
        FireworkDamageListener.register()
        NexoItemsListener.register()
        NpcInteractListener.register()
        PlayerJoinListener.register()
    }
}
