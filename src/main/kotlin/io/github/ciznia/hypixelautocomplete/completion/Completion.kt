package io.github.ciznia.hypixelautocomplete.completion

/** What to suggest: [suggestions] replace what is typed from the position [start] on. */
data class Completion(
    val suggestions: List<String>,
    val start: Int = 0,
)
