package io.github.ciznia.hypixelautocomplete

import com.mojang.brigadier.Command
import com.mojang.brigadier.builder.LiteralArgumentBuilder.literal
import com.mojang.brigadier.builder.RequiredArgumentBuilder.argument
import com.mojang.brigadier.tree.ArgumentCommandNode
import com.mojang.brigadier.tree.CommandNode
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback
import net.minecraft.commands.CommandSourceStack

@Suppress("UnstableApiUsage", "UNCHECKED_CAST")
object WarpGameTest : FabricClientGameTest {
    /** What the server got after `/warp`. */
    @Volatile
    private var destination: String? = null

    /** Completes `/warp` with Tab on a server that declares it like Hypixel, with its own suggestions. */
    override fun runTest(context: ClientGameTestContext) {
        CommandRegistrationCallback.EVENT.register { dispatcher, _, _ ->
            // Since 26.4, a server only accepts types and suggestions made by Minecraft, so these are borrowed
            val anyText = dispatcher.root.argument("help", "command")
            val fromServer = dispatcher.root.argument("datapack", "disable", "name")
            val param =
                argument<CommandSourceStack, Any>("param", anyText.type)
                    .suggests(fromServer.customSuggestions)
                    .executes {
                        destination = it.input.substringAfter(' ')
                        Command.SINGLE_SUCCESS
                    }
            dispatcher.register(literal<CommandSourceStack>("warp").then(param))
        }
        context.worldBuilder().create().use {
            // The first one of the list, where the server would have put its own
            context.runCommand("warp ", complete = true)
            context.waitFor { destination == "arachne" }

            context.runCommand("warp dhu", complete = true)
            context.waitFor { destination == "dhub" }
        }
    }

    private fun CommandNode<CommandSourceStack>.argument(vararg path: String) =
        path.fold(this) { node, name -> node.getChild(name) } as ArgumentCommandNode<CommandSourceStack, Any>
}
