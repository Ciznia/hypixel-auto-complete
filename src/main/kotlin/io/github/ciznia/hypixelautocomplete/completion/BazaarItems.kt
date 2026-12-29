package io.github.ciznia.hypixelautocomplete.completion

/** The items sold on the bazaar, for `/bz` and `/bazaar`, which search by name and refuse IDs. */
object BazaarItems {
    private val levels =
        listOf("i", "ii", "iii", "iv", "v", "vi", "vii", "viii", "ix", "x", "xi", "xii")
            .withIndex()
            .associate { (index, roman) -> roman to "${index + 1}" }

    private val items by lazy { bazaarItems(ItemCatalogue.items) }

    /** The names with [typed] at the start of any word, or of their ID. */
    fun complete(typed: String): List<String> = items.search(typed)

    /** One entry per name, as several items can share it. */
    internal fun bazaarItems(catalogue: List<Item>): List<SearchedItem> =
        catalogue
            .filter { Use.BAZAAR in it.uses }
            .groupBy { it.name.lowercase() }
            .map { (name, sameName) -> SearchedItem(name, listOf(name, withNumbers(name)) + sameName.map { it.id }) }
            .sortedBy { it.suggestion }

    /** `looting vii` as `looting 7`. */
    private fun withNumbers(name: String) = name.split(' ').joinToString(" ") { levels[it] ?: it }
}
