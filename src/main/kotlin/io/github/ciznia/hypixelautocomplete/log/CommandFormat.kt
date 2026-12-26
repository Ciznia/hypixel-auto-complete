package io.github.ciznia.hypixelautocomplete.log

import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.tree.ArgumentCommandNode
import com.mojang.brigadier.tree.CommandNode

/**
 * Writes a command and everything that can follow it on one line.
 *
 * `[x]` is optional, `(x | y)` is a choice, `-> x` continues as another command, and an argument
 * marked `server` gets its completions from the server: `/warp [<name: greedy_phrase, server>]`.
 */
internal fun describe(node: CommandNode<*>): String {
    val redirect = node.redirect
    val next = node.children.sortedBy { it.name }.map(::describe)
    val rest =
        when {
            redirect != null -> " -> ${redirect.name.ifEmpty { "any command" }}"
            next.isEmpty() -> ""
            node.command != null -> " [${next.joinToString(" | ")}]"
            next.size == 1 -> " ${next.single()}"
            else -> " (${next.joinToString(" | ")})"
        }
    return label(node) + rest
}

private fun label(node: CommandNode<*>): String {
    if (node !is ArgumentCommandNode<*, *>) return node.name
    val type =
        when (val kind = node.type) {
            // Brigadier calls them all string()
            is StringArgumentType -> kind.type.name.lowercase()

            else -> typeName(kind.toString())
        }
    return "<${node.name}: $type${if (node.customSuggestions != null) ", server" else ""}>"
}

/** Minecraft's own types only have Java's default `package.Name@hash`, which 26.4 also puts in a `Wrapper[argument=...]`. */
internal fun typeName(text: String): String = Regex("""(\w+)@[0-9a-f]+""").find(text)?.groupValues?.get(1) ?: text
