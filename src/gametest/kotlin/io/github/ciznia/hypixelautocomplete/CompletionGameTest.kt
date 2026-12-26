package io.github.ciznia.hypixelautocomplete

import com.mojang.blaze3d.platform.InputConstants
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext

@Suppress("UnstableApiUsage")
object CompletionGameTest : FabricClientGameTest {
    /** Completes a vanilla command with Tab and runs it: the mod must leave both working. */
    override fun runTest(context: ClientGameTestContext) {
        val world = context.worldBuilder().adjustSettings { it.isAllowCommands = true }
        world.create().use {
            val input = context.input
            input.pressKey { options -> options.keyCommand }
            input.typeChars("gamemode sp")
            // The suggestions arrive a moment later
            context.waitTicks(10)
            input.pressKey(InputConstants.KEY_TAB)
            input.pressKey(InputConstants.KEY_RETURN)

            context.waitFor { minecraft -> minecraft.player?.isSpectator == true }
            context.takeScreenshot("completion")
        }
    }
}
