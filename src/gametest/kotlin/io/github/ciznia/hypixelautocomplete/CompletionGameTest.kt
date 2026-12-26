package io.github.ciznia.hypixelautocomplete

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext

@Suppress("UnstableApiUsage")
object CompletionGameTest : FabricClientGameTest {
    /** Completes a vanilla command with Tab and runs it: the mod must leave both working. */
    override fun runTest(context: ClientGameTestContext) {
        val world = context.worldBuilder().adjustSettings { it.isAllowCommands = true }
        world.create().use {
            context.runCommand("gamemode sp", complete = true)

            context.waitFor { minecraft -> minecraft.player?.isSpectator == true }
            context.takeScreenshot("completion")
        }
    }
}
