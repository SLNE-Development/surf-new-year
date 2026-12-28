package dev.slne.surf.newyear.paper.listener

import com.nexomc.nexo.api.events.NexoItemsLoadedEvent
import dev.slne.surf.newyear.paper.shulker.NewYearShulker
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener

/** Checks the configured items as soon as Nexo knows its items, after the start and every Nexo reload. */
object NexoItemsListener : Listener {

    @EventHandler
    fun onItemsLoaded(@Suppress("unused") event: NexoItemsLoadedEvent) = NewYearShulker.logProblems()
}
