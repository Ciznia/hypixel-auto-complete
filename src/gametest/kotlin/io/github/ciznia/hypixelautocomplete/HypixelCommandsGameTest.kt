package io.github.ciznia.hypixelautocomplete

import com.mojang.blaze3d.platform.InputConstants
import com.mojang.brigadier.Command
import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.builder.LiteralArgumentBuilder.literal
import com.mojang.brigadier.builder.RequiredArgumentBuilder.argument
import com.mojang.brigadier.tree.ArgumentCommandNode
import com.mojang.brigadier.tree.CommandNode
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback
import net.minecraft.commands.CommandSourceStack

@Suppress("UnstableApiUsage", "UNCHECKED_CAST")
object HypixelCommandsGameTest : FabricClientGameTest {
    /** The last command the server got. */
    @Volatile
    private var received: String? = null

    /** Completes commands with Tab on a server that declares them like Hypixel, with its own suggestions. */
    override fun runTest(context: ClientGameTestContext) {
        CommandRegistrationCallback.EVENT.register { dispatcher, _, _ ->
            registerLikeHypixel(dispatcher, "warp")
            registerLikeHypixel(dispatcher, "gfs")
        }
        val world = context.worldBuilder().adjustSettings { it.isAllowCommands = true }
        world.create().use {
            // The first one of the list, where the server would have put its own
            context.runCommand("warp ", complete = true)
            context.waitFor { received == "warp arachne" }

            context.runCommand("warp dhu", complete = true)
            context.waitFor { received == "warp dhub" }

            // Found by a word in the middle of the name, which Tab must replace as a whole
            context.runCommand("gfs coal bl", complete = true)
            context.waitFor { received == "gfs enchanted coal block" }

            // The names starting with what is typed come first
            context.input.pressKey { options -> options.keyCommand }
            context.input.typeChars("gfs iron")
            context.waitTicks(10)
            context.takeScreenshot("sack-items")
            context.input.pressKey(InputConstants.KEY_TAB)
            context.input.typeChars(" 64")
            context.input.pressKey(InputConstants.KEY_RETURN)
            context.waitFor { received == "gfs iron ingot 64" }

            // The most that fits: 34 empty slots, and the room left in the stack of iron
            give(context, "stone", count = 1)
            give(context, "iron_ingot", count = 10)
            context.input.pressKey { options -> options.keyCommand }
            context.input.typeChars("gfs iron ingot ")
            context.waitTicks(10)
            context.takeScreenshot("sack-amounts")
            context.input.typeChars("2")
            context.waitTicks(10)
            context.input.pressKey(InputConstants.KEY_TAB)
            context.input.pressKey(InputConstants.KEY_RETURN)
            context.waitFor { received == "gfs iron ingot ${34 * 64 + 54}" }
        }
    }

    private fun give(
        context: ClientGameTestContext,
        item: String,
        count: Int,
    ) {
        context.runCommand("give @s $item $count")
        context.waitFor { minecraft ->
            minecraft.player?.inventory?.nonEquipmentItems.orEmpty().any { stack ->
                stack.count == count && stack.typeHolder().registeredName == "minecraft:$item"
            }
        }
    }

    private fun registerLikeHypixel(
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
