package dev.slne.surf.newyear.paper

import com.github.shynixn.mccoroutine.folia.SuspendingJavaPlugin
import dev.slne.surf.newyear.core.client.rabbit.RabbitService
import dev.slne.surf.newyear.paper.claim.ClaimService
import dev.slne.surf.newyear.paper.command.newYearCommand
import dev.slne.surf.newyear.paper.config.NewYearConfig
import dev.slne.surf.newyear.paper.i18n.registerTranslations
import dev.slne.surf.newyear.paper.listener.PaperListenerManager
import dev.slne.surf.newyear.paper.midnight.MidnightTicker
import org.bukkit.plugin.java.JavaPlugin

/**
 * Paper entry point of surf-new-year. Players claim a shulker with Nexo items at an NPC, and at the turn of
 * the year, or when joining on January 1st or 2nd, everyone gets a message and firework rockets. The claims live in the new year microservice,
 * which the plugin reaches through RabbitMQ.
 */
class PaperMain : SuspendingJavaPlugin() {
    private val midnightTicker = MidnightTicker()

    override suspend fun onLoadAsync() {
        registerTranslations(javaClass.classLoader, slF4JLogger)
    }

    override suspend fun onEnableAsync() {
        NewYearConfig.init()
        RabbitService.connect(dataPath)
        ClaimService.start()

        newYearCommand()
        PaperListenerManager.registerAll()
        midnightTicker.start()
    }

    override suspend fun onDisableAsync() {
        midnightTicker.stop()
        // Before the connection closes: open claims get a moment to finish.
        ClaimService.shutdown()
        RabbitService.disconnect()
    }
}

/** The running plugin instance. */
val plugin get() = JavaPlugin.getPlugin(PaperMain::class.java)
