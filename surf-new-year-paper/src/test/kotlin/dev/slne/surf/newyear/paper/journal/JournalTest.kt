package dev.slne.surf.newyear.paper.journal

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.IOException
import java.nio.file.Path
import java.util.UUID
import kotlin.io.path.createDirectory
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.writeText
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class JournalTest {

    @TempDir
    lateinit var directory: Path

    private val entry = JournalEntry(UUID.randomUUID(), UUID.randomUUID(), "de", 2026)
    private val shulker = byteArrayOf(1, 2, 3)

    @Test
    fun `a pending claim survives a restart`() {
        Journal(directory).put(entry)

        val restored = Journal(directory).pending().single()

        assertEquals(entry.id, restored.id)
        assertEquals(entry.player, restored.player)
        assertEquals("de", restored.language)
        assertEquals(2026, restored.season)
    }

    @Test
    fun `the shulker replaces the pending claim`() {
        val journal = Journal(directory)
        journal.put(entry)
        journal.put(entry.withShulker(shulker))

        val restarted = Journal(directory)

        assertEquals(emptyList(), restarted.pending())
        assertContentEquals(shulker, restarted.of(entry.player).single().shulker)
        assertEquals(emptyList(), restarted.of(UUID.randomUUID()))
    }

    @Test
    fun `removed entries are gone and broken files are kept`() {
        val journal = Journal(directory)
        journal.put(entry)
        journal.remove(entry.id)
        directory.resolve("${UUID.randomUUID()}.json").writeText("{")

        val unreadable = mutableListOf<Path>()
        assertNull(Journal(directory) { file, _ -> unreadable.add(file) }[entry.id])
        assertEquals(1, unreadable.size)
        assertEquals(1, directory.listDirectoryEntries().size)
    }

    @Test
    fun `an entry that cannot be written stays as it was`() {
        val journal = Journal(directory)
        journal.put(entry)

        // A directory in the place of the temporary file makes every write fail.
        directory.resolve("${entry.id}.tmp").createDirectory()
        assertFailsWith<IOException> { journal.put(entry.withShulker(shulker)) }
        assertEquals(entry.id, journal.pending().single().id)
        assertEquals(entry.id, Journal(directory).pending().single().id)
    }
}
