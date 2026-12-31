package io.github.ciznia.hypixelautocomplete

import com.mojang.brigadier.Command
import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.builder.LiteralArgumentBuilder.literal
import com.mojang.brigadier.builder.RequiredArgumentBuilder.argument
import com.mojang.brigadier.tree.ArgumentCommandNode
import com.mojang.brigadier.tree.CommandNode
import io.github.ciznia.hypixelautocomplete.config.Config
import io.github.ciznia.hypixelautocomplete.config.LogLevel
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback
import net.minecraft.commands.CommandSourceStack

/** Makes the worlds of the tests declare commands like Hypixel, with the server's own suggestions. */
@Suppress("UnstableApiUsage", "UNCHECKED_CAST")
internal object HypixelLikeServer {
    /** The last of these commands the server got. */
    @Volatile
    var received: String? = null
        private set

    init {
        CommandRegistrationCallback.EVENT.register { dispatcher, _, _ ->
            register(dispatcher, "warp")
            register(dispatcher, "gfs")
            register(dispatcher, "bz")
            register(dispatcher, "ahs")
            register(dispatcher, "auctionsearch")
        }
    }

    /** Also resets the settings. Call it before creating a world, which gets its commands then. */
    fun start(context: ClientGameTestContext) {
        received = null
        context.runOnClient<RuntimeException> { HypixelAutoComplete.update(Config(logLevel = LogLevel.COMPLETIONS)) }
    }

    /** All the server suggests, whatever is typed: the only data pack it lists. */
    const val SUGGESTION = "vanilla"

    private fun register(
        dispatcher: CommandDispatcher<CommandSourceStack>,
        name: String,
    ) {
        // Since 26.4, a server only accepts types and suggestions made by Minecraft, so these are borrowed
        val anyText = dispatcher.root.argument("help", "command")
        val fromServer = dispatcher.root.argument("datapack", "disable", "name")
        val param =
            argument<CommandSourceStack, Any>("param", anyText.type)
                .suggests(fromServer.customSuggestions)
                .executes {
                    received = it.input
                    Command.SINGLE_SUCCESS
                }
        dispatcher.register(literal<CommandSourceStack>(name).then(param))
    }

    private fun CommandNode<CommandSourceStack>.argument(vararg path: String) =
        path.fold(this) { node, name -> node.getChild(name) } as ArgumentCommandNode<CommandSourceStack, Any>
}
