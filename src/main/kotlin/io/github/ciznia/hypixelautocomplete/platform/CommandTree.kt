package io.github.ciznia.hypixelautocomplete.platform

import com.mojang.brigadier.tree.CommandNode

/** Receives every command the server declares, before Minecraft stores it. */
object CommandTree {
    @JvmStatic
    fun <S> adapt(node: CommandNode<S>): CommandNode<S> =
        guarded("Command completion", fallback = node) {
            // No completions yet: every command stays as the server sent it
            node
        }
}
