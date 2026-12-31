package io.github.ciznia.hypixelautocomplete

import com.mojang.blaze3d.platform.InputConstants
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext

@Suppress("UnstableApiUsage")
object HypixelCommandsGameTest : FabricClientGameTest {
    /** Completes commands with Tab on a server that declares them like Hypixel, with its own suggestions. */
    override fun runTest(context: ClientGameTestContext) {
        HypixelLikeServer.start(context)
        val world = context.worldBuilder().adjustSettings { it.isAllowCommands = true }
        world.create().use {
            // The first one of the list, where the server would have put its own
            context.runCommand("warp ", complete = true)
            context.waitFor { HypixelLikeServer.received == "warp arachne" }

            context.runCommand("warp dhu", complete = true)
            context.waitFor { HypixelLikeServer.received == "warp dhub" }

            // Found by a word in the middle of the name, which Tab must replace as a whole
            context.runCommand("gfs coal bl", complete = true)
            context.waitFor { HypixelLikeServer.received == "gfs enchanted coal block" }

            // The names starting with what is typed come first
            context.input.pressKey { options -> options.keyCommand }
            context.input.typeChars("gfs iron")
            context.waitTicks(10)
            context.takeScreenshot("sack-items")
            context.input.pressKey(InputConstants.KEY_TAB)
            context.input.typeChars(" 64")
            context.input.pressKey(InputConstants.KEY_RETURN)
            context.waitFor { HypixelLikeServer.received == "gfs iron ingot 64" }

            // Found by a word in the middle, then by a level typed as a number: Tab must replace all that is typed
            context.runCommand("bz coal bl", complete = true)
            context.waitFor { HypixelLikeServer.received == "bz enchanted coal block" }
            context.runCommand("bz looting 7", complete = true)
            context.waitFor { HypixelLikeServer.received == "bz looting vii" }

            // Found by a word in the middle, then by an ID, which the server must not get
            context.runCommand("ahs cloak sw", complete = true)
            context.waitFor { HypixelLikeServer.received == "ahs wither cloak sword" }
            context.runCommand("auctionsearch WITHER_CLOAK", complete = true)
            context.waitFor { HypixelLikeServer.received == "auctionsearch wither cloak sword" }

            // A pet, without its level
            context.runCommand("ahs tarant", complete = true)
            context.waitFor { HypixelLikeServer.received == "ahs tarantula" }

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
            context.waitFor { HypixelLikeServer.received == "gfs iron ingot ${34 * 64 + 54}" }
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
}
