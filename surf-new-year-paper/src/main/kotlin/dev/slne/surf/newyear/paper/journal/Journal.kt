package dev.slne.surf.newyear.paper.journal

import dev.slne.surf.api.core.serializer.SurfSerializerModule
import kotlinx.serialization.Contextual
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.io.path.extension
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.readText

/**
 * A claim of [player] that is not finished: it waits for the answer of the microservice while [shulker] is
 * null, afterwards the shulker waits to be put into the player's inventory.
 *
 * @property id also the operation id of the claim
 * @property language the shulker's texts are in
 * @property season the new year shown on the shulker
 */
@Serializable
class JournalEntry(
    val id: @Contextual UUID,
    val player: @Contextual UUID,
    val language: String,
    val season: Int,
    val shulker: ByteArray? = null,
) {
    fun withShulker(bytes: ByteArray) = JournalEntry(id, player, language, season, bytes)
}

/**
 * The unfinished claims of this server, one file each, so they survive restarts and crashes. An entry is
 * replaced atomically. Thread-safe.
 */
class Journal(private val directory: Path, onUnreadable: (Path, Exception) -> Unit = { _, e -> throw e }) {

    private val json = Json { serializersModule = SurfSerializerModule.all }
    private val entries = ConcurrentHashMap<UUID, JournalEntry>()

    init {
        Files.createDirectories(directory)
        directory.listDirectoryEntries().filter { it.extension == "json" }.forEach { file ->
            try {
                val entry = json.decodeFromString<JournalEntry>(file.readText())
                entries[entry.id] = entry
            } catch (e: Exception) {
                // Kept on disk, so staff can recover the shulker.
                onUnreadable(file, e)
            }
        }
    }

    /**
     * Adds [entry] or replaces the one with its id. It is on disk when this returns; if this throws, the
     * journal is unchanged.
     */
    @Synchronized
    fun put(entry: JournalEntry) {
        val temporary = directory.resolve("${entry.id}.tmp")
        val options = arrayOf(StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)
        FileChannel.open(temporary, *options).use { channel ->
            val bytes = ByteBuffer.wrap(json.encodeToString(entry).toByteArray())
            while (bytes.hasRemaining()) channel.write(bytes)
            channel.force(true)
        }
        Files.move(temporary, file(entry.id), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        entries[entry.id] = entry
    }

    /** Removes the entry [id]; if this throws, the journal is unchanged. */
    @Synchronized
    fun remove(id: UUID) {
        Files.deleteIfExists(file(id))
        entries.remove(id)
    }

    operator fun get(id: UUID): JournalEntry? = entries[id]

    /** The entries still waiting for the microservice. */
    fun pending(): List<JournalEntry> = entries.values.filter { it.shulker == null }

    /** Every entry of [player]. */
    fun of(player: UUID): List<JournalEntry> = entries.values.filter { it.player == player }

    private fun file(id: UUID) = directory.resolve("$id.json")
}
