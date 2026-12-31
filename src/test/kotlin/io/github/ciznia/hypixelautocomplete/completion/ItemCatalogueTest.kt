package io.github.ciznia.hypixelautocomplete.completion

import com.google.gson.JsonParseException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ItemCatalogueTest {
    @Test
    fun `reads the ID, the name and the uses of an item`() {
        val items = read("""{"id": "COAL", "name": "Coal", "in": ["sack", "craft"]}""")

        assertEquals(listOf("COAL Coal [SACK, CRAFT]"), items)
    }

    /** Written by a newer version of the mod, which knows more. */
    @Test
    fun `ignores the uses and fields it doesn't know`() {
        val items = read("""{"id": "COAL", "name": "Coal", "in": ["museum", "sack", 3], "rarity": "common"}""")

        assertEquals(listOf("COAL Coal [SACK]"), items)
    }

    @Test
    fun `accepts an item without uses`() {
        assertEquals(listOf("COAL Coal []"), read("""{"id": "COAL", "name": "Coal"}"""))
        assertEquals(listOf("COAL Coal []"), read("""{"id": "COAL", "name": "Coal", "in": "sack"}"""))
    }

    @Test
    fun `skips a bad item and keeps the others`() {
        val bad = listOf("""{"id": "NO_NAME"}""", """{"name": "No ID"}""", """{"id": 3, "name": "Three"}""", """{"id": "X", "name": " "}""")
        val items = read(*bad.toTypedArray(), "null", "[]", "\"text\"", """{"id": "COAL", "name": "Coal"}""")

        assertEquals(listOf("COAL Coal []"), items)
    }

    /** `items` turns these errors into an empty list. */
    @Test
    fun `rejects a broken file`() {
        assertThrows(JsonParseException::class.java) { ItemCatalogue.read("""{"items": [{"id": "CO""".reader()) }
        listOf("", "[]", "{}", """{"items": 3}""").forEach { broken ->
            assertThrows(RuntimeException::class.java, { ItemCatalogue.read(broken.reader()) }, broken)
        }
    }

    @Test
    fun `reads every item of the file in the mod`() {
        val items = ItemCatalogue.items

        val lines = checkNotNull(ItemCatalogue::class.java.getResource("items.json")).readText().lines()
        assertEquals(lines.count { it.trimStart().startsWith("""{"id":""") }, items.size)
        assertEquals(items.map { it.id to it.name }.distinct().size, items.size)
        // An item only has more lines for its other names in the auction house
        (Use.entries - Use.AUCTION).forEach { use ->
            val ids = items.filter { use in it.uses }.map { it.id }
            assertEquals(ids.distinct(), ids, "items twice in $use")
        }
        Use.entries.forEach { use -> assertTrue(items.any { use in it.uses }, "no item in $use") }
        val coloured = items.filter { '§' in it.name || "%%" in it.name }.map { it.name }
        assertTrue(coloured.isEmpty(), "names with colour codes: $coloured")
    }

    private fun read(vararg items: String) =
        ItemCatalogue.read("""{"items": [${items.joinToString()}]}""".reader()).map { "${it.id} ${it.name} ${it.uses}" }
}
