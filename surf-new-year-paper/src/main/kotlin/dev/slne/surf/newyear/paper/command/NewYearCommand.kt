package dev.slne.surf.newyear.paper.command

import dev.jorel.commandapi.arguments.ArgumentSuggestions
import dev.jorel.commandapi.kotlindsl.commandTree
import dev.jorel.commandapi.kotlindsl.greedyStringArgument
import dev.jorel.commandapi.kotlindsl.literalArgument
import dev.jorel.commandapi.kotlindsl.stringArgument
import dev.slne.surf.api.core.util.logger
import dev.slne.surf.api.paper.command.executors.anyExecutorSuspend
import dev.slne.surf.newyear.api.ClaimPhase
import dev.slne.surf.newyear.api.ClaimSchedule
import dev.slne.surf.newyear.api.SetDateResult
import dev.slne.surf.newyear.core.client.rpc.RpcOutcome
import dev.slne.surf.newyear.core.client.rpc.claimRpc
import dev.slne.surf.newyear.core.client.rpc.rpcCall
import dev.slne.surf.newyear.paper.config.NewYearConfig
import dev.slne.surf.newyear.paper.i18n.sendTranslated
import dev.slne.surf.newyear.paper.midnight.Celebration
import dev.slne.surf.newyear.paper.midnight.NewYearCalendar
import dev.slne.surf.newyear.paper.npc.NewYearNpcs
import dev.slne.surf.newyear.paper.shulker.NewYearShulker
import dev.slne.surf.newyear.paper.time.DateInput
import dev.slne.surf.newyear.paper.util.NewYearPermissions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.kyori.adventure.audience.Audience
import java.io.UncheckedIOException
import java.time.Instant

/** `/newyear`: staff commands to link NPCs, set the claim period, preview midnight and reload the config. */
fun newYearCommand() = commandTree("newyear") {
    withPermission(NewYearPermissions.COMMAND_NEW_YEAR)

    literalArgument("info") {
        withPermission(NewYearPermissions.COMMAND_INFO)
        anyExecutorSuspend { sender, _ -> sender.showInfo() }
    }

    // npc <npc> [remove]: links a surf-npc NPC to the shulker or removes the link
    literalArgument("npc") {
        withPermission(NewYearPermissions.COMMAND_NPC)
        stringArgument("npc") {
            replaceSuggestions(ArgumentSuggestions.strings { NewYearNpcs.names().toTypedArray() })
            anyExecutorSuspend { sender, args -> sender.linkNpc(args["npc"] as String) }
            literalArgument("remove") {
                anyExecutorSuspend { sender, args -> sender.unlinkNpc(args["npc"] as String) }
            }
        }
    }

    // start <yyyy-MM-ddTHH:mm>
    literalArgument("start") {
        withPermission(NewYearPermissions.COMMAND_START)
        greedyStringArgument("date") {
            anyExecutorSuspend { sender, args -> sender.setStart(args["date"] as String) }
        }
    }

    // end <yyyy-MM-ddTHH:mm|none>
    literalArgument("end") {
        withPermission(NewYearPermissions.COMMAND_END)
        greedyStringArgument("date") {
            anyExecutorSuspend { sender, args -> sender.setEnd(args["date"] as String) }
        }
    }

    // preview: midnight message and rocket, only for the sender
    literalArgument("preview") {
        withPermission(NewYearPermissions.COMMAND_PREVIEW)
        anyExecutorSuspend { sender, _ ->
            Celebration.show(sender, NewYearCalendar.yearOf(NewYearCalendar.nextNewYear(Instant.now())))
        }
    }

    // reload: reads config.yml again
    literalArgument("reload") {
        withPermission(NewYearPermissions.COMMAND_RELOAD)
        anyExecutorSuspend { sender, _ -> sender.reloadConfig() }
    }
}

private suspend fun Audience.setStart(input: String) {
    val from = DateInput.parse(input) ?: return sendInvalidDate(input)
    val schedule = changeDate { claimRpc.setStart(from) } ?: return
    sendTranslated("newyear.command.start.set", "date" to DateInput.format(from), "season" to schedule.season.toString())
}

private suspend fun Audience.setEnd(input: String) {
    val until = if (input.trim().equals("none", ignoreCase = true)) {
        null
    } else {
        DateInput.parse(input) ?: return sendInvalidDate(input)
    }
    val schedule = changeDate { claimRpc.setEnd(until) } ?: return
    when {
        until == null -> sendTranslated("newyear.command.end.cleared")
        schedule.phase == ClaimPhase.ENDED ->
            sendTranslated("newyear.command.end.set-passed", "date" to DateInput.format(until))
        else -> sendTranslated("newyear.command.end.set", "date" to DateInput.format(until))
    }
}

/** The schedule after [change]; null if it failed, which is reported. */
private suspend fun Audience.changeDate(change: suspend () -> SetDateResult): ClaimSchedule? {
    val outcome = rpcCall(block = change)
    if (outcome !is RpcOutcome.Ok) {
        sendTranslated("newyear.common.unavailable")
        return null
    }
    return when (val result = outcome.value) {
        is SetDateResult.Success -> result.schedule
        SetDateResult.EndNotAfterStart -> {
            sendTranslated("newyear.command.date.end-not-after-start")
            null
        }
    }
}

private fun Audience.sendInvalidDate(input: String) =
    sendTranslated("newyear.command.date.invalid", "input" to input, "example" to DateInput.EXAMPLE)

private suspend fun Audience.reloadConfig() {
    try {
        withContext(Dispatchers.IO) { NewYearConfig.reloadFromFile() }
    } catch (_: UncheckedIOException) {
        // The config manager logs the cause and keeps the previous config.
        return sendTranslated("newyear.command.reload.failed")
    }
    NewYearShulker.logProblems()
    sendTranslated("newyear.command.reload.success")
    showProblems()
}

private suspend fun Audience.showInfo() {
    val stats = (rpcCall { claimRpc.stats() } as? RpcOutcome.Ok)?.value
    if (stats == null) {
        sendTranslated("newyear.common.unavailable")
    } else {
        val schedule = stats.schedule
        sendTranslated(
            when (schedule.phase) {
                ClaimPhase.NOT_OPEN -> "newyear.command.info.phase-not-open"
                ClaimPhase.OPEN -> "newyear.command.info.phase-open"
                ClaimPhase.ENDED -> "newyear.command.info.phase-ended"
            },
        )
        sendTranslated("newyear.command.info.start", "date" to DateInput.format(schedule.from))
        val until = schedule.until
        if (until == null) {
            sendTranslated("newyear.command.info.end-none")
        } else {
            sendTranslated("newyear.command.info.end", "date" to DateInput.format(until))
        }
        sendTranslated("newyear.command.info.claims", "count" to stats.claims, "season" to schedule.season.toString())
    }

    val npcs = NewYearNpcs.linked()
    if (npcs.isEmpty()) {
        sendTranslated("newyear.command.info.npc-none")
    } else {
        sendTranslated("newyear.command.info.npc", "npcs" to npcs.joinToString(", "))
    }
    showProblems()
}

private fun Audience.showProblems() =
    NewYearShulker.problems().forEach { sendTranslated("newyear.command.info.problem", "problem" to it) }

private fun Audience.linkNpc(name: String) {
    val npc = NewYearNpcs.find(name) ?: return sendTranslated("newyear.command.npc.unknown", "npc" to name)
    if (NewYearNpcs.isLinked(npc)) return sendTranslated("newyear.command.npc.already-linked", "npc" to name)
    try {
        NewYearNpcs.link(npc)
    } catch (e: Exception) {
        log.atWarning().withCause(e).log("Could not link NPC %s", name)
        return sendTranslated("newyear.common.error")
    }
    sendTranslated("newyear.command.npc.linked", "npc" to name)
}

private fun Audience.unlinkNpc(name: String) {
    val npc = NewYearNpcs.find(name) ?: return sendTranslated("newyear.command.npc.unknown", "npc" to name)
    if (!NewYearNpcs.isLinked(npc)) return sendTranslated("newyear.command.npc.not-linked", "npc" to name)
    try {
        NewYearNpcs.unlink(npc)
    } catch (e: Exception) {
        log.atWarning().withCause(e).log("Could not unlink NPC %s", name)
        return sendTranslated("newyear.common.error")
    }
    sendTranslated("newyear.command.npc.unlinked", "npc" to name)
}

private val log = logger()
