package io.github.ciznia.hypixelautocomplete.completion

/** The items players can sell in the auction house, for `/ahs` and `/auctionsearch`, which search by name and find no ID. */
object AuctionItems {
    private val items by lazy { auctionItems(ItemCatalogue.items) }

    /** The names with [typed] at the start of any word, or of their ID. */
    fun complete(typed: String): List<String> = items.search(typed)

    internal fun auctionItems(catalogue: List<Item>): List<SearchedItem> = catalogue.searchedByName(Use.AUCTION)
}
