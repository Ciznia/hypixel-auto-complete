package io.github.ciznia.hypixelautocomplete.completion

/** The items sold on the bazaar, for `/bz` and `/bazaar`, which search by name and refuse IDs. */
object BazaarItems {
    private val items by lazy { bazaarItems(ItemCatalogue.items) }

    /** The names with [typed] at the start of any word, or of their ID. */
    fun complete(typed: String): List<String> = items.search(typed)

    internal fun bazaarItems(catalogue: List<Item>): List<SearchedItem> = catalogue.searchedByName(Use.BAZAAR)
}
