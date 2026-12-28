package dev.slne.surf.newyear.paper.midnight

import com.github.shynixn.mccoroutine.folia.launch
import dev.slne.surf.newyear.paper.i18n.sendTranslated
import dev.slne.surf.newyear.paper.plugin
import dev.slne.surf.newyear.paper.util.runOnThread
import kotlinx.coroutines.delay
import net.kyori.adventure.audience.Audience
import net.kyori.adventure.text.Component
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import kotlin.time.Duration.Companion.milliseconds

/** The new year message of the server team and firework rockets at every player. */
object Celebration {

    private const val ROCKETS = 3
    private val ROCKET_DELAY = 500.milliseconds

    /** The lines of the message below its title. */
    private val lines = listOf("thanks", "wishes", "shulker", "signature")

    /** Celebrates the beginning of [year] with everyone on this server. */
    fun start(year: Int) {
        Bukkit.getConsoleSender().sendMessage(year)
        Bukkit.getOnlinePlayers().toList().forEach { show(it, year) }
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
