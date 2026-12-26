package io.github.ciznia.hypixelautocomplete

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext
import net.fabricmc.loader.api.FabricLoader
import java.nio.file.Files

@Suppress("UnstableApiUsage")
object SettingsGameTest : FabricClientGameTest {
    /** Changes the log level from the chat, where its values complete with Tab. */
    override fun runTest(context: ClientGameTestContext) {
        val file = FabricLoader.getInstance().configDir.resolve("hypixel-auto-complete.json")
        context.worldBuilder().create().use {
            context.runCommand("autocomplete loglevel none")
            context.waitFor { "\"none\"" in Files.readString(file) }

            context.runCommand("autocomplete loglevel comp", complete = true)
            context.waitFor { "\"completions\"" in Files.readString(file) }
            context.takeScreenshot("settings")
        }
    }
}
