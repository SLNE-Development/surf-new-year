package dev.slne.surf.newyear.paper.util

import dev.slne.surf.api.paper.permission.PermissionRegistry

/** Permissions of `/newyear`; players need none, they only use the NPC. */
object NewYearPermissions : PermissionRegistry() {
    private const val COMMAND = "surf.newyear.command"

    /** Base permission; required for every subcommand. */
    val COMMAND_NEW_YEAR = create("$COMMAND.newyear")

    val COMMAND_INFO = create("$COMMAND_NEW_YEAR.info")

    /** Linking surf-npc NPCs to the shulker. */
    val COMMAND_NPC = create("$COMMAND_NEW_YEAR.npc")

    /** Setting the start. */
    val COMMAND_START = create("$COMMAND_NEW_YEAR.start")

    /** Setting the end. */
    val COMMAND_END = create("$COMMAND_NEW_YEAR.end")

    /** Showing oneself the midnight message and rocket. */
    val COMMAND_PREVIEW = create("$COMMAND_NEW_YEAR.preview")

    /** Reloading the config. */
    val COMMAND_RELOAD = create("$COMMAND_NEW_YEAR.reload")
}
