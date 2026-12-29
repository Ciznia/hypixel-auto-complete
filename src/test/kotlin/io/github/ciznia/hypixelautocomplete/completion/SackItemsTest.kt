package io.github.ciznia.hypixelautocomplete.completion

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SackItemsTest {
    private val all = complete("")

    @Test
    fun `finds an item by any word of its name`() {
        val iron = listOf("enchanted iron block", "enchanted iron ingot", "iron ingot")

        assertEquals(iron, complete("iron"))
        assertEquals(iron, complete("IRO"))
        assertEquals(iron.take(2), complete("enchanted ir"))
        assertTrue(complete("ron").isEmpty())
    }

    @Test
    fun `finds an item by its ID`() {
        assertTrue("enchanted iron ingot" in complete("ENCHANTED_IRON"))
        assertEquals(listOf("lapis lazuli"), complete("ink_sack:4"))
    }

    @Test
    fun `suggests the amounts that fit after an item`() {
        assertEquals(Completion(listOf("1", "64", "160", "640", "2240"), start = 11), amounts("iron ingot ", space = 2240))
        assertEquals(listOf("1", "64", "100"), amounts("iron ingot ", space = 100).suggestions)
        assertEquals(listOf("1", "64"), amounts("iron ingot ", space = 64).suggestions)
        assertEquals(listOf("1"), amounts("iron ingot ", space = 0).suggestions)
        assertEquals(listOf("1", "64", "160", "640"), amounts("iron ingot ", space = null).suggestions)
    }

    @Test
    fun `narrows the amounts to what is typed`() {
        assertEquals(listOf("64", "640"), amounts("ENCHANTED_IRON 6", space = 2240).suggestions)
        assertEquals(listOf("640"), amounts("iron ingot 64", space = 2240).suggestions)
        assertTrue(amounts("iron ingot 7", space = 2240).suggestions.isEmpty())
    }

    @Test
    fun `keeps finding longer names after an item`() {
        assertTrue("1" in amounts("coal ", space = 2240).suggestions)
        assertTrue("enchanted coal block" in complete("coal b"))
    }

    @Test
    fun `counts 16 per slot for the items that stack to 16`() {
        val asked = mutableListOf<Pair<String, Int>>()
        listOf("ender_pearl ", "iron ingot ").forEach { typed ->
            SackItems.complete(typed) { name, stackSize ->
                asked += name to stackSize
                null
            }
        }

        assertEquals(listOf("ender pearl" to 16, "iron ingot" to 64), asked)
    }

    /** Hypixel takes names and IDs alike, so a name that is also the ID of another item could give that one. */
    @Test
    fun `suggests the ID of an item named like the ID of another`() {
        assertTrue("enchanted_melon_block" in all)
        assertTrue("sulphur_ore" in all)
        assertFalse("enchanted melon" in all)
    }

    @Test
    fun `reads every item of the file`() {
        assertEquals(702, all.size)
        assertEquals(all.distinct(), all)
        val unusual = all.filterNot { it.matches(Regex("[a-z0-9_'. -]+")) }
        assertTrue(unusual.isEmpty(), "unusual names: $unusual")
    }

    private fun complete(typed: String) = SackItems.complete(typed) { _, _ -> null }.suggestions

    private fun amounts(
        typed: String,
        space: Int?,
    ) = SackItems.complete(typed) { _, _ -> space }
}
