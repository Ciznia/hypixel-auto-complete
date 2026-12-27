package io.github.ciznia.hypixelautocomplete.completion

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WarpsTest {
    @Test
    fun `lists only the main names at first`() {
        assertTrue("dungeon_hub" in Warps.complete(""))
        assertFalse("dhub" in Warps.complete(""))
    }

    @Test
    fun `finds the other names once typing`() {
        assertEquals(listOf("dhub", "dh"), Warps.complete("dh"))
        assertEquals(listOf("wizard", "wiz", "wizard_tower"), Warps.complete("WIZ"))
        assertTrue(Warps.complete("nowhere").isEmpty())
    }

    @Test
    fun `has no name twice`() {
        val names = ('a'..'z').flatMap { Warps.complete(it.toString()) }
        val duplicates =
            names
                .groupingBy { it }
                .eachCount()
                .filterValues { it > 1 }
                .keys

        assertTrue(duplicates.isEmpty(), "listed twice: $duplicates")
        assertTrue(names.all { it.matches(Regex("[a-z_]+")) })
    }
}
