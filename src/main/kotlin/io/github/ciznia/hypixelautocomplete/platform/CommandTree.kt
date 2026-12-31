package io.github.ciznia.hypixelautocomplete.platform

import com.mojang.brigadier.suggestion.Suggestions
import com.mojang.brigadier.suggestion.SuggestionsBuilder
import com.mojang.brigadier.tree.ArgumentCommandNode
import com.mojang.brigadier.tree.CommandNode
import com.mojang.brigadier.tree.LiteralCommandNode
import io.github.ciznia.hypixelautocomplete.HypixelAutoComplete
import io.github.ciznia.hypixelautocomplete.completion.AuctionItems
import io.github.ciznia.hypixelautocomplete.completion.BazaarItems
import io.github.ciznia.hypixelautocomplete.completion.Completion
import io.github.ciznia.hypixelautocomplete.completion.SackItems
import io.github.ciznia.hypixelautocomplete.completion.Warps
import io.github.ciznia.hypixelautocomplete.config.Feature
import java.util.concurrent.CompletableFuture

/** Receives every command the server declares, before Minecraft stores it. */
object CommandTree {
    private fun complete(
        feature: Feature,
        typed: String,
    ): Completion =
        when (feature) {
            Feature.WARPS -> Completion(Warps.complete(typed))
            Feature.SACK_ITEMS -> SackItems.complete(typed, ::freeSpace)
            Feature.BAZAAR -> Completion(BazaarItems.complete(typed))
            Feature.AUCTIONS -> Completion(AuctionItems.complete(typed))
        }

    @JvmStatic
    fun <S> adapt(node: CommandNode<S>): CommandNode<S> =
        guarded("Command completion", fallback = node) {
            val feature = Feature.entries.find { node.name in it.commands }
            val argument = hypixelArgument(node)
            if (feature == null || argument == null) node else addSuggestions(node, argument, feature)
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

    /**
     * A copy of [node] that suggests what [feature] completes, or what the server does while it is off.
     *
     * The server only declares its commands when joining, so the setting is read each time something is typed.
     */
    private fun <S> addSuggestions(
        node: CommandNode<S>,
        argument: ArgumentCommandNode<S, *>,
        feature: Feature,
    ): CommandNode<S> {
        val suggesting =
            argument.createBuilder().suggests { context, builder ->
                if (HypixelAutoComplete.config.isOn(feature)) {
                    suggest(feature, builder)
                } else {
                    argument.listSuggestions(context, builder)
                }
            }
        return node.createBuilder().then(suggesting).build()
    }

    private fun suggest(
        feature: Feature,
        builder: SuggestionsBuilder,
    ): CompletableFuture<Suggestions> {
        val completion =
            guarded("Command completion", fallback = Completion(emptyList())) { complete(feature, builder.remaining) }
        val shown = builder.createOffset(builder.start + completion.start)
        completion.suggestions.forEach { suggestion ->
            // Given as a number, an amount is sorted by its value: 64 before 160
            suggestion.toIntOrNull()?.let(shown::suggest) ?: shown.suggest(suggestion)
        }
        return shown.buildFuture()
    }
}
