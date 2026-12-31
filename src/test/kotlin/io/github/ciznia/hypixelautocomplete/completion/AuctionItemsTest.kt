package io.github.ciznia.hypixelautocomplete.completion

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.EnumSet

class AuctionItemsTest {
    private val all = AuctionItems.complete("")

    @Test
    fun `finds an item by any word of its name`() {
        listOf("wither cloak", "CLOAK SW", "wither cloak sword").forEach {
            assertEquals(listOf("wither cloak sword"), AuctionItems.complete(it), "for \"$it\"")
        }
        assertTrue(AuctionItems.complete("loak sw").isEmpty())
    }

    /** `/ahs` finds nothing with an ID, so they only help to find the name. */
    @Test
    fun `finds an item by its ID, and suggests its name`() {
        assertEquals(listOf("wither cloak sword"), AuctionItems.complete("WITHER_CLOAK"))
        // Its skins have the same word in their ID
        assertTrue("t-rex" in AuctionItems.complete("tyrannosaurus"))
    }

    @Test
    fun `finds a level typed as a number`() {
        assertEquals(listOf("cobblestone minion xi"), AuctionItems.complete("cobblestone minion 11"))
    }

    @Test
    fun `suggests a pet once, without its level`() {
        assertEquals(1, all.count { it == "bat" })
        val levels = all.filter { "lvl" in it || '{' in it }
        assertTrue(levels.isEmpty(), "names with a level: $levels")
        // Sold only as a pet of a given name, not as "Pet"
        assertFalse("pet" in all)
    }

    @Test
    fun `leaves out the pets bound to a player`() {
        listOf("kuudra", "grandma wolf", "rift ferret").forEach { assertFalse(it in all, it) }
    }

    /** Hypixel's list of items misses these or garbles their names, though players auction them. */
    @Test
    fun `suggests dyes, skins and runes`() {
        listOf("lava dye", "candy cane superior dragon skin", "dark wolf skin", "lava rune i", "yellow bandana").forEach {
            assertTrue(it in all, it)
        }
    }

    @Test
    fun `suggests potions, with their level`() {
        listOf("speed vii potion", "harvest harbinger v potion", "spirit i potion").forEach { assertTrue(it in all, it) }
        assertTrue("speed vii potion" in AuctionItems.complete("speed 7"))
    }

    @Test
    fun `suggests the splash version of a potion`() {
        assertEquals(listOf("healing viii potion", "healing viii splash potion"), AuctionItems.complete("healing viii"))
        val twice = all.filter { "splash splash" in it }
        assertTrue(twice.isEmpty(), "splash twice: $twice")
    }

    @Test
    fun `suggests the journals of the dungeons, which share one ID`() {
        val journals = AuctionItems.complete("DUNGEON_LORE_PAPER")
        listOf("karylle's diary", "grim adversity", "the watcher").forEach { assertTrue(it in journals, it) }
    }

    /** Only NotEnoughUpdates knows these, which have nothing in common but a rarity at the end of their description. */
    @Test
    fun `suggests the other items Hypixel's list misses`() {
        listOf(
            "inferno minion fuel",
            "dead man's chestplate",
            "black 5th anniversary balloon hat",
            "red 7th anniversary cake hat",
            "noisy pearl",
            "dreamspire torch",
            "knuckle sandwich",
            "snow",
        ).forEach { assertTrue(it in all, it) }
    }

    /** NotEnoughUpdates describes them like items. */
    @Test
    fun `leaves out what is not an item players hold`() {
        listOf("water", "lava", "command block", "monster spawner", "enchanted book", "bit", "north star").forEach {
            assertFalse(it in all, it)
        }
        val described = all.filter { "creature)" in it || "(npc)" in it || "monster)" in it || it.endsWith(" shard") }
        assertTrue(described.isEmpty(), "not items: $described")
    }

    @Test
    fun `suggests the name in the auction house when Hypixel's list has another one`() {
        listOf("carrot-colored vinyl set", "tasty cat food", "candy cane bench").forEach { assertTrue(it in all, it) }
        listOf("empty carrot-colored vinyl set", "dead cat food", "candy cane chair").forEach { assertFalse(it in all, it) }
        // Hypixel's is right when the other one only adds a detail
        assertTrue("new year cake" in all && "cake soul" in all)
    }

    @Test
    fun `suggests every name an item is sold under`() {
        assertEquals(
            listOf("pulse artifact", "pulse heirloom", "pulse relic", "pulse ring"),
            AuctionItems.complete("PULSE_RING"),
        )
        listOf("dante ring", "dante's ring", "emerald armor boots", "emerald boots", "great spook cloak", "greater spook cloak")
            .forEach { assertTrue(it in all, it) }
    }

    /** `/bz` does not find them any more, so players can only auction them. */
    @Test
    fun `suggests what the bazaar stopped selling`() {
        listOf("rotting branch", "amalgamated crimsonite (old)").forEach { assertTrue(it in all, it) }
    }

    @Test
    fun `suggests a name once when several items share it`() {
        val items = AuctionItems.auctionItems(listOf(item("BAT;0", "Bat", Use.AUCTION), item("BAT;4", "Bat", Use.AUCTION)))

        listOf("", "bat", "BAT;0", "BAT;4").forEach { assertEquals(listOf("bat"), items.search(it), "for \"$it\"") }
    }

    @Test
    fun `leaves out what can't be auctioned`() {
        val items = listOf(item("COAL", "Coal", Use.BAZAAR, Use.SACK), item("STICK", "Stick"), item("HYPERION", "Hyperion", Use.AUCTION))

        assertEquals(listOf("hyperion"), AuctionItems.auctionItems(items).search(""))
    }

    @Test
    fun `leaves out everything the bazaar sells`() {
        val both = ItemCatalogue.items.filter { Use.AUCTION in it.uses && Use.BAZAAR in it.uses }.map { it.id }
        assertTrue(both.isEmpty(), "on both: $both")
    }

    @Test
    fun `suggests names only, in lowercase and once each`() {
        assertTrue(all.size > 4500, "only ${all.size} items")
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
