package io.github.ciznia.hypixelautocomplete.completion

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.EnumSet

class BazaarItemsTest {
    private val all = BazaarItems.complete("")

    @Test
    fun `finds an item by any word of its name`() {
        assertEquals(listOf("enchanted coal block"), BazaarItems.complete("coal bl"))
        assertEquals(listOf("looting vi", "looting vii"), BazaarItems.complete("LOOTING"))
        assertTrue(BazaarItems.complete("ooting").isEmpty())
    }

    /** `/bz` refuses IDs, so they only help to find the name. */
    @Test
    fun `finds an item by its ID, and suggests its name`() {
        assertEquals(listOf("enchanted diamond", "enchanted diamond block"), BazaarItems.complete("ENCHANTED_DIA"))
        assertEquals(listOf("looting vii"), BazaarItems.complete("enchantment_looting_new_7"))
    }

    @Test
    fun `finds a level typed as a number`() {
        assertEquals(listOf("looting vii"), BazaarItems.complete("looting 7"))
        assertEquals(listOf("looting vii"), BazaarItems.complete("looting vii"))
        assertEquals(listOf("acacia minion xii upgrade stone"), BazaarItems.complete("acacia minion 12"))
        // The names that already have a number keep it
        assertEquals(listOf("scuba 2"), BazaarItems.complete("scuba 2"))
    }

    @Test
    fun `reads every level of the bazaar as a number`() {
        val roman = all.map { it.substringAfterLast(' ') }.filter { it.matches(Regex("[ivx]+")) }.distinct()

        assertTrue("x" in roman)
        roman.forEach { level ->
            // Without a number in its ID, which would find it too
            val item = BazaarItems.bazaarItems(listOf(item("BOOK", "Book $level", Use.BAZAAR)))
            assertTrue((1..20).any { item.search("book $it").isNotEmpty() }, "$level is not read")
        }
    }

    @Test
    fun `suggests a name once when several items share it`() {
        val items =
            BazaarItems.bazaarItems(
                listOf(
                    item("ENCHANTED_HAY_BALE", "Enchanted Hay Bale", Use.BAZAAR),
                    item("ENCHANTED_HAY_BLOCK", "Enchanted Hay Bale", Use.BAZAAR),
                ),
            )

        // Still found by the ID of each
        listOf("", "hay", "enchanted_hay_bale", "enchanted_hay_block").forEach {
            assertEquals(listOf("enchanted hay bale"), items.search(it), "for \"$it\"")
        }
    }

    @Test
    fun `leaves out what is not on the bazaar`() {
        val items = listOf(item("COAL", "Coal", Use.BAZAAR, Use.SACK), item("ABICASE", "Abicase"), item("STICK", "Stick", Use.SACK))

        assertEquals(listOf("coal"), BazaarItems.bazaarItems(items).search(""))
    }

    /** Hypixel still lists them, but nobody trades them and `/bz` does not find them. */
    @Test
    fun `leaves out the products nobody trades`() {
        listOf("tightly-tied hay bale", "TIGHTLY_TIED_HAY_BALE", "ENCHANTMENT_VENOMOUS_4").forEach {
            assertTrue(BazaarItems.complete(it).isEmpty(), it)
        }
    }

    @Test
    fun `suggests names only, in lowercase and once each`() {
        assertTrue(all.size > 1500, "only ${all.size} items")
        assertEquals(all.distinct(), all)
        val wrong = all.filter { '_' in it || it != it.lowercase() }
        assertTrue(wrong.isEmpty(), "not names in lowercase: $wrong")
    }

    private fun item(
        id: String,
        name: String,
        vararg uses: Use,
    ) = Item(id, name, uses.toCollection(EnumSet.noneOf(Use::class.java)))
}
