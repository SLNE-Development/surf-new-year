package dev.slne.surf.newyear.paper.midnight

import com.github.shynixn.mccoroutine.folia.launch
import dev.slne.surf.newyear.paper.i18n.sendTranslated
import dev.slne.surf.newyear.paper.plugin
import dev.slne.surf.newyear.paper.util.runOnThread
import kotlinx.coroutines.delay
import net.kyori.adventure.audience.Audience
import net.kyori.adventure.text.Component
import org.bukkit.Bukkit
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.persistence.PersistentDataType
import kotlin.time.Duration.Companion.milliseconds

/**
 * The new year message of the server team and firework rockets at every player. Each player is celebrated once
 * per new year and server.
 */
object Celebration {

    private const val ROCKETS = 3
    private val ROCKET_DELAY = 500.milliseconds

    /** Holds the last year a player was celebrated with. */
    private val greetedKey by lazy { NamespacedKey(plugin, "greeted") }

    /** The lines of the message below its title. */
    private val lines = listOf("review", "wishes", "shulker", "signature")

    /** Celebrates the beginning of [year] with everyone on this server. */
    fun start(year: Int) {
        Bukkit.getConsoleSender().sendMessage(year)
        Bukkit.getOnlinePlayers().toList().forEach { player ->
            plugin.launch { player.runOnThread { greet(player, year) } }
        }
    }

    /** Celebrates [year] with [player] unless that happened before; call on the player's thread. */
    fun greet(player: Player, year: Int) {
        val data = player.persistentDataContainer
        if (data.get(greetedKey, PersistentDataType.INTEGER) == year) return
        data.set(greetedKey, PersistentDataType.INTEGER, year)
        show(player, year)
    }

    /** Shows message and rockets of [year] to [audience] only; the console gets no rockets. */
    fun show(audience: Audience, year: Int) {
        audience.sendMessage(year)
        if (audience is Player) plugin.launch { launchRockets(audience) }
    }

    /** Launches the rockets one after another, each where [player] is at that moment. */
    private suspend fun launchRockets(player: Player) = repeat(ROCKETS) { index ->
        if (index > 0) delay(ROCKET_DELAY)
        player.runOnThread { NewYearFirework.launchAt(player) }
    }

    private fun Audience.sendMessage(year: Int) {
        sendMessage(Component.empty())
        // As text, or it would be written with a thousands separator.
        sendTranslated("newyear.midnight.title", "year" to year.toString())
        lines.forEach { sendTranslated("newyear.midnight.$it") }
        sendMessage(Component.empty())
    }
}
