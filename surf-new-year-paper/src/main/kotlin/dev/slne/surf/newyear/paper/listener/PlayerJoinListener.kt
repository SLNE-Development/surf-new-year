package dev.slne.surf.newyear.paper.listener

import com.github.shynixn.mccoroutine.folia.launch
import dev.slne.surf.newyear.paper.claim.ClaimService
import dev.slne.surf.newyear.paper.midnight.Celebration
import dev.slne.surf.newyear.paper.midnight.NewYearCalendar
import dev.slne.surf.newyear.paper.plugin
import dev.slne.surf.newyear.paper.util.runOnThread
import kotlinx.coroutines.delay
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent
import java.time.Instant
import kotlin.time.Duration.Companion.seconds

/** Greets a joining player in the first days of a year and hands them the shulker waiting for them. */
object PlayerJoinListener : Listener {

    @EventHandler
    fun onJoin(event: PlayerJoinEvent) {
        val player = event.player
        plugin.launch {
            // After the join messages, so it does not get lost among them.
            delay(3.seconds)
            player.runOnThread {
                NewYearCalendar.greetingYear(Instant.now())?.let { Celebration.greet(player, it) }
                ClaimService.deliver(player)
            }
        }
    }
}
