package io.github.ciznia.hypixelautocomplete.platform

import com.mojang.brigadier.tree.ArgumentCommandNode
import com.mojang.brigadier.tree.CommandNode
import com.mojang.brigadier.tree.LiteralCommandNode
import io.github.ciznia.hypixelautocomplete.completion.Completion
import io.github.ciznia.hypixelautocomplete.completion.SackItems
import io.github.ciznia.hypixelautocomplete.completion.Warps

/** Receives every command the server declares, before Minecraft stores it. */
object CommandTree {
    private val completions: Map<String, (String) -> Completion> =
        mapOf(
            "warp" to ::completeWarp,
            "warps" to ::completeWarp,
            "gfs" to ::completeSackItem,
            "getfromsacks" to ::completeSackItem,
        )

    private fun completeWarp(typed: String) = Completion(Warps.complete(typed))

    private fun completeSackItem(typed: String) = SackItems.complete(typed, ::freeSpace)

    @JvmStatic
    fun <S> adapt(node: CommandNode<S>): CommandNode<S> =
        guarded("Command completion", fallback = node) {
            val complete = completions[node.name]
            val argument = hypixelArgument(node)
            if (complete == null || argument == null) node else replaceSuggestions(node, argument, complete)
        }

    /**
     * The argument of a command declared by Hypixel, which gives all of them the same one: `param`, any text.
     *
     * Other servers have commands with the same names, which must keep their own completions.
     */
    private fun <S> hypixelArgument(node: CommandNode<S>): ArgumentCommandNode<S, *>? {
        if (node !is LiteralCommandNode) return null
        val argument = node.children.singleOrNull() as? ArgumentCommandNode<S, *>
        return argument?.takeIf { it.name == "param" && it.children.isEmpty() }
    }

    /** A copy of [node] that suggests [complete] of what is typed, instead of asking the server. */
    private fun <S> replaceSuggestions(
        node: CommandNode<S>,
        argument: ArgumentCommandNode<S, *>,
        complete: (String) -> Completion,
    ): CommandNode<S> {
        val suggesting =
            argument.createBuilder().suggests { _, builder ->
                val completion =
                    guarded("Command completion", fallback = Completion(emptyList())) { complete(builder.remaining) }
                val shown = builder.createOffset(builder.start + completion.start)
                completion.suggestions.forEach { suggestion ->
                    // Given as a number, an amount is sorted by its value: 64 before 160
                    suggestion.toIntOrNull()?.let(shown::suggest) ?: shown.suggest(suggestion)
                }
                shown.buildFuture()
            }
        return node.createBuilder().then(suggesting).build()
    }
}
