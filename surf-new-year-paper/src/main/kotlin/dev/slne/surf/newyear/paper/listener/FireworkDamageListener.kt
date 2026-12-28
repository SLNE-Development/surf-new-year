package dev.slne.surf.newyear.paper.listener

import dev.slne.surf.newyear.paper.midnight.NewYearFirework
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageByEntityEvent

/** Cancels all damage by the rockets at midnight. */
object FireworkDamageListener : Listener {

    @EventHandler(priority = EventPriority.LOWEST)
    fun onDamage(event: EntityDamageByEntityEvent) {
        if (NewYearFirework.isNewYearFirework(event.damager)) event.isCancelled = true
    }
}
