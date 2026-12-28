package dev.slne.surf.newyear.paper.listener

import com.github.shynixn.mccoroutine.folia.launch
import dev.slne.surf.newyear.paper.claim.ClaimService
import dev.slne.surf.newyear.paper.npc.NewYearNpcs
import dev.slne.surf.newyear.paper.plugin
import dev.slne.surf.newyear.paper.util.ClickCooldown
import dev.slne.surf.npc.api.event.NpcInteractEvent
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import kotlin.time.Duration.Companion.seconds

/** Claims the shulker when a player clicks a linked NPC. */
object NpcInteractListener : Listener {

    /** A click queries the database, so one per second is plenty. */
    private val cooldown = ClickCooldown(1.seconds)

    @EventHandler
    fun onInteract(event: NpcInteractEvent) {
        if (!NewYearNpcs.isLinked(event.npc)) return
        val player = event.player
        if (!cooldown.tryAcquire(player.uniqueId)) return
        plugin.launch { ClaimService.claim(player) }
    }
}
