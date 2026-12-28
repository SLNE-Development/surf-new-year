package dev.slne.surf.newyear.paper.midnight

import dev.slne.surf.newyear.paper.plugin
import org.bukkit.Color
import org.bukkit.FireworkEffect
import org.bukkit.NamespacedKey
import org.bukkit.entity.Entity
import org.bukkit.entity.Firework
import org.bukkit.entity.Player
import org.bukkit.persistence.PersistentDataType

/** Colorful firework rockets, marked so that they never hurt anyone. */
object NewYearFirework {

    private val key by lazy { NamespacedKey(plugin, "firework") }
    private val colors = listOf(Color.RED, Color.ORANGE, Color.YELLOW, Color.LIME, Color.AQUA, Color.FUCHSIA)

    /** Launches a rocket where [player] stands. Must run on the player's thread. */
    fun launchAt(player: Player) {
        player.world.spawn(player.location, Firework::class.java) { firework ->
            firework.persistentDataContainer.set(key, PersistentDataType.BOOLEAN, true)
            firework.isPersistent = false
            firework.fireworkMeta = firework.fireworkMeta.apply {
                power = 1
                addEffect(effect())
            }
        }
    }

    fun isNewYearFirework(entity: Entity): Boolean = entity is Firework && entity.persistentDataContainer.has(key)

    private fun effect(): FireworkEffect {
        val (first, second, fade) = colors.shuffled()
        return FireworkEffect.builder()
            .with(listOf(FireworkEffect.Type.BALL_LARGE, FireworkEffect.Type.STAR, FireworkEffect.Type.BURST).random())
            .withColor(first, second)
            .withFade(fade)
            .withFlicker()
            .withTrail()
            .build()
    }
}
