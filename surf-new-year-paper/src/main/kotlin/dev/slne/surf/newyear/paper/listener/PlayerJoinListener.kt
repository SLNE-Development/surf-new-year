package dev.slne.surf.newyear.paper.listener

import com.github.shynixn.mccoroutine.folia.launch
import dev.slne.surf.newyear.paper.claim.ClaimService
import dev.slne.surf.newyear.paper.plugin
import dev.slne.surf.newyear.paper.util.runOnThread
import kotlinx.coroutines.delay
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent
import kotlin.time.Duration.Companion.seconds

/** Hands a joining player the shulker waiting for them. */
object PlayerJoinListener : Listener {

    @EventHandler
    fun onJoin(event: PlayerJoinEvent) {
        val player = event.player
        plugin.launch {
            // After the join messages, so it does not get lost among them.
            delay(3.seconds)
            player.runOnThread { ClaimService.deliver(player) }
        }
    }
}
