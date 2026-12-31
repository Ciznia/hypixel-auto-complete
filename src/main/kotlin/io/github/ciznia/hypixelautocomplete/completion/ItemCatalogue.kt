package io.github.ciznia.hypixelautocomplete.completion

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.JsonPrimitive
import io.github.ciznia.hypixelautocomplete.HypixelAutoComplete.logger
import java.io.Reader
import java.util.EnumSet

/** Where an item can be used, which decides the commands that suggest it. */
enum class Use {
    SACK,
    BAZAAR,
    CRAFT,
    AUCTION,
    ;

    /** How the file writes it. */
    val id = name.lowercase()
}

/**
 * An item as Hypixel writes it: the ID `ENCHANTED_DIAMOND`, the name `Enchanted Diamond`.
 *
 * Several can have the same ID, as the auction house sells some items under more than one name.
 */
class Item(
    val id: String,
    val name: String,
    val uses: EnumSet<Use>,
)

/** The items of SkyBlock, from `items.json`. `nix run ./nix#update-items` writes that file. */
object ItemCatalogue {
    /** Read once, at the first use. Empty if the file can't be read, so that only costs the completions. */
    val items: List<Item> by lazy {
        try {
            val file = checkNotNull(ItemCatalogue::class.java.getResourceAsStream("items.json")) { "items.json is missing" }
            file.bufferedReader().use(::read)
        } catch (e: Exception) {
            logger.error("Can't read the item catalogue, so no item will be completed", e)
            emptyList()
        }
    }

    /** Skips what it doesn't know, as a newer file can hold more than this version of the mod understands. */
    fun read(json: Reader): List<Item> {
        val entries = JsonParser.parseReader(json).asJsonObject.getAsJsonArray("items")
        val items = entries.mapNotNull(::readItem)
        if (items.size < entries.size()) logger.warn("Skipped {} unreadable items of the catalogue", entries.size() - items.size)
        return items
    }

    private fun readItem(entry: JsonElement): Item? {
        val item = entry as? JsonObject ?: return null
        val id = readText(item["id"]) ?: return null
        val name = readText(item["name"]) ?: return null
        val written = (item["in"] as? JsonArray)?.mapNotNull(::readText).orEmpty()
        return Item(id, name, Use.entries.filterTo(EnumSet.noneOf(Use::class.java)) { it.id in written })
    }

    private fun readText(value: JsonElement?): String? =
        (value as? JsonPrimitive)?.takeIf { it.isString }?.asString?.takeIf { it.isNotBlank() }
}
