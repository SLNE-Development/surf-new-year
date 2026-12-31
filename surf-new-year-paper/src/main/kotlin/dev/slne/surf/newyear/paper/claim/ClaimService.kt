package dev.slne.surf.newyear.paper.claim

import com.github.shynixn.mccoroutine.folia.launch
import com.github.shynixn.mccoroutine.folia.scope
import dev.slne.surf.api.core.util.logger
import dev.slne.surf.api.core.util.runWithFixedDelay
import dev.slne.surf.newyear.api.ClaimPhase
import dev.slne.surf.newyear.api.ClaimResult
import dev.slne.surf.newyear.api.ClaimSchedule
import dev.slne.surf.newyear.core.client.rpc.RpcOutcome
import dev.slne.surf.newyear.core.client.rpc.claimRpc
import dev.slne.surf.newyear.core.client.rpc.rpcCall
import dev.slne.surf.newyear.paper.i18n.language
import dev.slne.surf.newyear.paper.i18n.sendTranslated
import dev.slne.surf.newyear.paper.journal.Journal
import dev.slne.surf.newyear.paper.journal.JournalEntry
import dev.slne.surf.newyear.paper.plugin
import dev.slne.surf.newyear.paper.shulker.NewYearShulker
import dev.slne.surf.newyear.paper.time.DateInput
import dev.slne.surf.newyear.paper.util.runOnThread
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import net.kyori.adventure.key.Key
import net.kyori.adventure.sound.Sound
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.seconds

/**
 * Claims the shulker for players and hands it out. A claim is written to the [Journal] before the
 * microservice hears of it and repeated with the same id until it answers, so a player gets exactly one
 * shulker even across lost replies and restarts.
 */
object ClaimService {

    private val log = logger()
    private val sound = Sound.sound(Key.key("entity.player.levelup"), Sound.Source.MASTER, 0.6f, 1.6f)

    private lateinit var journal: Journal
    private var job: Job? = null

    /** Ids of the claims being carried out right now. */
    private val running = ConcurrentHashMap.newKeySet<UUID>()

    /** Players whose click is being handled, so further clicks do nothing meanwhile. */
    private val claiming = ConcurrentHashMap.newKeySet<UUID>()

    /** Set while the plugin stops: nothing can be scheduled on a player's thread anymore. */
    @Volatile
    private var stopping = false

    fun start() {
        stopping = false
        journal = Journal(plugin.dataPath.resolve("journal")) { file, e ->
            log.atSevere().withCause(e).log("Unreadable journal entry %s", file)
        }
        job = plugin.scope.runWithFixedDelay(15.seconds, taskName = "new-year-journal") { tick() }
    }

    /**
     * Gives open claims a moment to finish and hands out what is waiting; the rest stays in the journal for
     * the next start. Must run on the thread that disables the plugin.
     */
    suspend fun shutdown() {
        // Enabling failed before the journal was opened.
        if (!::journal.isInitialized) return
        stopping = true
        job?.cancel()
        job = null
        withTimeoutOrNull(10.seconds) {
            runPending()
            while (running.isNotEmpty()) delay(50)
        }
        Bukkit.getOnlinePlayers().forEach { handOut(it) }
    }

    /** Claims the shulker for [player], or tells them why they cannot have it. Does nothing while it already runs. */
    suspend fun claim(player: Player) {
        if (!claiming.add(player.uniqueId)) return
        try {
            claimNow(player)
        } finally {
            claiming.remove(player.uniqueId)
        }
    }

    private suspend fun claimNow(player: Player) {
        if (journal.of(player.uniqueId).isNotEmpty()) {
            player.runOnThread { continueClaim(player) }
            return
        }

        val status = (rpcCall { claimRpc.status(player.uniqueId) } as? RpcOutcome.Ok)?.value
            ?: return player.sendTranslated("newyear.common.unavailable")
        val schedule = status.schedule
        when {
            schedule.phase == ClaimPhase.NOT_OPEN -> player.sendNotOpen(schedule)
            status.claimed -> player.sendTranslated("newyear.claim.already-claimed")
            schedule.phase == ClaimPhase.ENDED -> player.sendTranslated("newyear.claim.ended")
            else -> player.runOnThread { submit(player, schedule.season) }?.join()
        }
    }

    /** Hands out what is waiting for [player]. Must run on the player's thread. */
    fun deliver(player: Player) {
        if (handOut(player)) player.confirm()
    }

    /** For a player with an unfinished claim: hands out the shulker or says what it waits for. */
    private fun continueClaim(player: Player) {
        when {
            handOut(player) -> player.confirm()
            journal.of(player.uniqueId).any { it.shulker == null } -> player.sendTranslated("newyear.claim.pending")
            else -> player.sendTranslated("newyear.claim.no-space")
        }
    }

    /**
     * Writes the claim to the journal and starts it. Must run on the player's thread.
     *
     * @return completes after the first attempt; null if nothing was started
     */
    private fun submit(player: Player, season: Int): Job? {
        // Checked again here: clicks of one player can overlap until they reach this thread.
        if (journal.of(player.uniqueId).isNotEmpty() || stopping) return null
        if (NewYearShulker.problems().isNotEmpty()) {
            NewYearShulker.logProblems()
            player.sendTranslated("newyear.claim.not-configured")
            return null
        }
        if (player.inventory.firstEmpty() < 0) {
            player.sendTranslated("newyear.claim.no-space")
            return null
        }

        val entry = JournalEntry(UUID.randomUUID(), player.uniqueId, player.language(), season)
        try {
            journal.put(entry)
        } catch (e: Exception) {
            log.atSevere().withCause(e).log("Could not write the journal of %s", player.name)
            player.sendTranslated("newyear.common.error")
            return null
        }
        return plugin.launch { run(entry.id, report = true) }
    }

    /**
     * Puts waiting shulkers into the inventory of [player]; what does not fit keeps waiting. Returns whether
     * anything was handed out. Must run on the player's thread.
     */
    private fun handOut(player: Player): Boolean {
        // Items given to a dead player are lost on respawn.
        if (player.isDead) return false
        // Not any { }: it would stop at the first shulker that was handed out.
        val handedOut = journal.of(player.uniqueId).count { handOut(player, it) } > 0
        if (handedOut) player.saveData()
        return handedOut
    }

    /** If the journal cannot be updated, the shulker is not given: it would be handed out again later. */
    private fun handOut(player: Player, entry: JournalEntry): Boolean {
        val bytes = entry.shulker ?: return false
        val inventory = player.inventory
        val slot = inventory.firstEmpty()
        if (slot < 0) return false
        return try {
            inventory.setItem(slot, ItemStack.deserializeBytes(bytes))
            journal.remove(entry.id)
            true
        } catch (e: Exception) {
            inventory.setItem(slot, null)
            log.atSevere().withCause(e).log("Could not hand out journal entry %s to %s", entry.id, player.name)
            false
        }
    }

    private suspend fun tick() {
        runPending()
        Bukkit.getOnlinePlayers().toList().forEach { player ->
            if (journal.of(player.uniqueId).any { it.shulker != null }) player.runOnThread { deliver(player) }
        }
    }

    private suspend fun runPending() = coroutineScope {
        journal.pending().forEach { launch { run(it.id, report = false) } }
    }

    /**
     * Asks the microservice about the claim [id] and turns its entry into the shulker. With [report] the
     * player learns if the answer has to be waited for.
     */
    private suspend fun run(id: UUID, report: Boolean) {
        if (!running.add(id)) return
        try {
            val entry = journal[id]?.takeIf { it.shulker == null } ?: return
            val player = Bukkit.getPlayer(entry.player)
            val outcome = rpcCall { claimRpc.claim(id, entry.player) }
            if (outcome !is RpcOutcome.Ok) {
                if (report) player?.sendTranslated("newyear.claim.pending")
                return
            }

            if (outcome.value != ClaimResult.SUCCESS) {
                journal.remove(id)
                player?.sendTranslated(refusalKey(outcome.value))
                return
            }

            val shulker = NewYearShulker.create(entry.language, entry.season)
            if (shulker == null) {
                // The claim is stored; it stays pending until the config is repaired.
                NewYearShulker.logProblems()
                if (report) player?.sendTranslated("newyear.claim.pending")
                return
            }
            journal.put(entry.withShulker(shulker.serializeAsBytes()))
            if (!stopping) player?.runOnThread { continueClaim(player) }
        } catch (e: Exception) {
            log.atSevere().withCause(e).log("Could not finish journal entry %s", id)
        } finally {
            running.remove(id)
        }
    }

    private fun refusalKey(result: ClaimResult) = when (result) {
        ClaimResult.ALREADY_CLAIMED -> "newyear.claim.already-claimed"
        ClaimResult.NOT_OPEN -> "newyear.claim.not-open"
        ClaimResult.ENDED -> "newyear.claim.ended"
        ClaimResult.SUCCESS -> error("A successful claim is not refused")
    }

    private fun Player.sendNotOpen(schedule: ClaimSchedule) =
        sendTranslated("newyear.claim.not-open-until", "date" to DateInput.format(schedule.from))

    private fun Player.confirm() {
        sendTranslated("newyear.claim.success")
        playSound(sound)
    }
}
