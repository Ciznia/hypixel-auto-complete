package io.github.ciznia.hypixelautocomplete

import io.github.ciznia.hypixelautocomplete.screen.SettingsScreen
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext
import net.minecraft.client.gui.components.Button

@Suppress("UnstableApiUsage")
object FeatureSwitchesGameTest : FabricClientGameTest {
    /** Clicks the switches while staying on the same server, which must change what Tab completes at once. */
    override fun runTest(context: ClientGameTestContext) {
        HypixelLikeServer.start(context)
        val world = context.worldBuilder().adjustSettings { it.isAllowCommands = true }
        world.create().use {
            val fromServer = HypixelLikeServer.SUGGESTION
            context.checkCompletions(warp = "arachne", gfs = "absolute ender pearl")

            context.clickSetting("Warps: ON")
            context.checkCompletions(warp = fromServer, gfs = "absolute ender pearl")

            context.clickSetting("Completions: ON")
            context.checkCompletions(warp = fromServer, gfs = fromServer)

            // The warps were off before, so they stay off
            context.clickSetting("Completions: OFF")
            context.checkCompletions(warp = fromServer, gfs = "absolute ender pearl")

            context.clickSetting("Warps: OFF")
            context.checkCompletions(warp = "arachne", gfs = "absolute ender pearl")
        }
    }

    private fun ClientGameTestContext.checkCompletions(
        warp: String,
        gfs: String,
    ) {
        runCommand("warp ", complete = true)
        waitFor { HypixelLikeServer.received == "warp $warp" }
        runCommand("gfs ", complete = true)
        waitFor { HypixelLikeServer.received == "gfs $gfs" }
    }

    /** Also checks that the features can only be clicked while completions are on. */
    private fun ClientGameTestContext.clickSetting(text: String) {
        runCommand("autocomplete")
        waitForScreen(SettingsScreen::class.java)
        clickButton(text)
        waitTick()
        takeScreenshot("switches-after-${text.lowercase().replace(": ", "-")}")
        val clickable =
            computeOnClient<Boolean, RuntimeException> {
                featureButtons(it.gui.screen() as SettingsScreen).all { button ->
                    button.active
                }
            }
        check(clickable == HypixelAutoComplete.config.enabled) { "After \"$text\", features clickable: $clickable" }
        clickButton("Done")
        waitForScreen(null)
    }

    private fun featureButtons(screen: SettingsScreen) =
        screen.children().filterIsInstance<Button>().filter {
            it.message.string.startsWith("Warps") || it.message.string.startsWith("Sack items")
        }
}
