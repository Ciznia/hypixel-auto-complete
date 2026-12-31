package io.github.ciznia.hypixelautocomplete.completion

/** What to suggest for an item, and the [names] that find it, such as its ID. */
class SearchedItem(
    val suggestion: String,
    val names: List<String>,
) {
    private val searched = names.map(::toWords)

    /** Whether any word of a name starts with [words], which come from [toWords]. */
    fun matches(words: String) = searched.any { words in it }
}

/** The suggestions of the items with [typed] at the start of any word of their names. */
fun List<SearchedItem>.search(typed: String): List<String> {
    val words = toWords(typed)
    return filter { it.matches(words) }.map { it.suggestion }
}

private val levels =
    listOf("i", "ii", "iii", "iv", "v", "vi", "vii", "viii", "ix", "x", "xi", "xii")
        .withIndex()
        .associate { (index, roman) -> roman to "${index + 1}" }

/**
 * The items with this [use], for a command that takes names only: IDs find an item, but are not suggested.
 *
 * One entry per name, as several items can share it.
 */
internal fun List<Item>.searchedByName(use: Use): List<SearchedItem> =
    filter { use in it.uses }
        .groupBy { it.name.lowercase() }
        .map { (name, sameName) -> SearchedItem(name, listOf(name, withNumbers(name)) + sameName.map { it.id }) }
        .sortedBy { it.suggestion }

/** `looting vii` as `looting 7`. */
private fun withNumbers(name: String) = name.split(' ').joinToString(" ") { levels[it] ?: it }

/** A space before each word, so that finding the text also finds where a word starts. */
private fun toWords(text: String) = " ${withSpaces(text.lowercase())}"

internal fun withSpaces(text: String) = text.replace('_', ' ')
