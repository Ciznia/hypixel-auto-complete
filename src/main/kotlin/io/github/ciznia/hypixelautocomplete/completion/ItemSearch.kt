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

/** A space before each word, so that finding the text also finds where a word starts. */
private fun toWords(text: String) = " ${withSpaces(text.lowercase())}"

internal fun withSpaces(text: String) = text.replace('_', ' ')
