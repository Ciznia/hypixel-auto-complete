package io.github.ciznia.hypixelautocomplete.completion

/** The items `/gfs` and `/getfromsacks` can take out of the sacks, including the ones a player doesn't have. */
object SackItems {
    /** What to suggest for an item, and the words that find it. */
    private class SackItem(
        val suggestion: String,
        id: String,
    ) {
        private val written = listOf(suggestion, id)
        private val searched = written.map { " ${withSpaces(it)}" }

        fun matches(typed: String) = searched.any { " $typed" in it }

        fun isWritten(typed: String) = written.any { it.equals(typed, ignoreCase = true) }
    }

    /** One, a stack, what most enchanted items are made of, and ten stacks. */
    private val usualAmounts = listOf(1, 64, 160, 640)

    private val stackedBy16 = setOf("egg", "enchanted egg", "ender pearl", "enchanted ender pearl", "snowball", "spirit leap")

    private val items by lazy { sackItems(ItemCatalogue.items) }

    /** Suggests names, except for an item named like the ID of another one: Hypixel takes both, and could give that one. */
    private fun sackItems(catalogue: List<Item>): List<SackItem> {
        val inSacks = catalogue.filter { Use.SACK in it.uses }
        val ids = inSacks.map { withSpaces(it.id.lowercase()) }.toSet()
        return inSacks
            .map { item ->
                val id = item.id.lowercase()
                val name = item.name.lowercase()
                val isAnotherId = name != withSpaces(id) && name in ids
                SackItem(suggestion = if (isAnotherId) id else name, id = id)
            }.sortedBy { it.suggestion }
    }

    /**
     * The items with [typed] at the start of any word of their name or ID, then the amounts once one is written.
     *
     * [freeSpace] tells how many of an item, with its stack size, fit in the inventory, or null if unknown.
     */
    fun complete(
        typed: String,
        freeSpace: (String, Int) -> Int?,
    ): Completion {
        val item = items.find { it.isWritten(typed.substringBeforeLast(' ', missingDelimiterValue = "")) }
        if (item != null) {
            val start = typed.lastIndexOf(' ') + 1
            val amount = typed.substring(start)
            val amounts = amounts(freeSpace(item.suggestion, stackSize(item))).filter { it.startsWith(amount) && it != amount }
            // Otherwise it is the next word of a longer name: "coal" is an item, and so is "coal block"
            if (amounts.isNotEmpty()) return Completion(amounts, start)
        }
        val words = withSpaces(typed.lowercase())
        return Completion(items.filter { it.matches(words) }.map { it.suggestion })
    }

    /** The usual amounts that fit, then the [most] that fits. Without any room, 1 still shows that an amount can follow. */
    private fun amounts(most: Int?): List<String> {
        if (most == null) return usualAmounts.map { it.toString() }
        return (usualAmounts.filter { it < most } + maxOf(most, 1)).map { it.toString() }
    }

    private fun stackSize(item: SackItem) = if (item.suggestion in stackedBy16) 16 else 64

    private fun withSpaces(text: String) = text.replace('_', ' ')
}
