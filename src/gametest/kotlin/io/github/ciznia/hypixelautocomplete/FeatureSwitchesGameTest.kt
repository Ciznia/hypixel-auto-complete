package io.github.ciznia.hypixelautocomplete

import io.github.ciznia.hypixelautocomplete.config.Feature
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
            context.checkCompletions(warp = "arachne", gfs = "absolute ender pearl", bz = "valley", ahs = "vanguard boots")

            context.clickSetting("Warps: ON")
            context.checkCompletions(warp = fromServer, gfs = "absolute ender pearl", bz = "valley", ahs = "vanguard boots")

            context.clickSetting("Completions: ON")
            context.checkCompletions(warp = fromServer, gfs = fromServer, bz = fromServer, ahs = fromServer)

            // The warps were off before, so they stay off
            context.clickSetting("Completions: OFF")
            context.checkCompletions(warp = fromServer, gfs = "absolute ender pearl", bz = "valley", ahs = "vanguard boots")

            context.clickSetting("Warps: OFF")
            context.checkCompletions(warp = "arachne", gfs = "absolute ender pearl", bz = "valley", ahs = "vanguard boots")

            context.clickSetting("Bazaar: ON")
            context.checkCompletions(warp = "arachne", gfs = "absolute ender pearl", bz = fromServer, ahs = "vanguard boots")

            context.clickSetting("Auctions: ON")
            context.checkCompletions(warp = "arachne", gfs = "absolute ender pearl", bz = fromServer, ahs = fromServer)
        }
    }

    private fun ClientGameTestContext.checkCompletions(
        warp: String,
        gfs: String,
        bz: String,
        ahs: String,
    ) {
        runCommand("warp ", complete = true)
        waitFor { HypixelLikeServer.received == "warp $warp" }
        runCommand("gfs ", complete = true)
        waitFor { HypixelLikeServer.received == "gfs $gfs" }
        // Few and short names: all of them make a list so wide that the mouse can be on it, which changes what Tab takes
        runCommand("bz va", complete = true)
        waitFor { HypixelLikeServer.received == "bz $bz" }
        runCommand("ahs van", complete = true)
        waitFor { HypixelLikeServer.received == "ahs $ahs" }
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
        screen.children().filterIsInstance<Button>().filter { button ->
            Feature.entries.any { button.message.string.startsWith("${it.label}:") }
        }
}
