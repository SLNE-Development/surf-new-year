package dev.slne.surf.newyear.paper.npc

import dev.slne.surf.npc.api.SurfNpcApi
import dev.slne.surf.npc.api.npc.Npc
import dev.slne.surf.npc.api.npc.property.NpcProperty
import dev.slne.surf.npc.api.npc.property.NpcPropertyType

/**
 * Links between surf-npc NPCs and the shulker. The NPC itself is created and styled with surf-npc;
 * `/newyear npc <npc>` only marks it with a property, so a click on it claims the shulker. Any number of
 * NPCs can be linked.
 */
object NewYearNpcs {

    private const val PROPERTY = "surf_new_year_claim"

    fun isLinked(npc: Npc) = npc.getProperty(PROPERTY) != null

    fun link(npc: Npc) = npc.addProperty(NpcProperty(PROPERTY, "true", NpcPropertyType.Types.STRING_TYPE))

    fun unlink(npc: Npc) = npc.removeProperty(PROPERTY)

    fun find(uniqueName: String): Npc? = SurfNpcApi.getNpc(uniqueName)

    /** Unique names of every NPC, for command suggestions. */
    fun names(): List<String> = SurfNpcApi.getNpcs().map { it.uniqueName }.sorted()

    /** Unique names of the linked NPCs. */
    fun linked(): List<String> = SurfNpcApi.getNpcs().filter(::isLinked).map { it.uniqueName }.sorted()
}
