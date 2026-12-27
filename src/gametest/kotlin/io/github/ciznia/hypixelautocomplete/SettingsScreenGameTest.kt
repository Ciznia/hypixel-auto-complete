package io.github.ciznia.hypixelautocomplete

import com.terraformersmc.modmenu.api.ModMenuApi
import io.github.ciznia.hypixelautocomplete.config.LogLevel
import io.github.ciznia.hypixelautocomplete.screen.SettingsScreen
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.TitleScreen
import java.nio.file.Files
import java.nio.file.Path
import kotlin.math.abs

@Suppress("UnstableApiUsage")
object SettingsScreenGameTest : FabricClientGameTest {
    private const val WINDOW_WIDTH = 1280

    private val file = FabricLoader.getInstance().configDir.resolve("hypixel-auto-complete.json")

    /** Opens the settings from the chat, then from Mod Menu, and changes the log level by clicking. */
    override fun runTest(context: ClientGameTestContext) {
        context.worldBuilder().create().use {
            context.runCommand("autocomplete loglevel none")
            context.waitForSaved(LogLevel.NONE)

            context.runCommand("autocomplete")
            context.waitForScreen(SettingsScreen::class.java)
            context.clickAtEveryGuiScale()
            context.clickButton("Done")
            context.waitForScreen(null)
        }

        context.waitForScreen(TitleScreen::class.java)
        context.setScreen { ModMenuApi.createModsScreen(TitleScreen()) }
        val mods = context.computeOnClient<Screen, RuntimeException> { it.gui.screen()!! }
        // The mod is the first of the list, so Mod Menu has already selected it
        context.clickButton("Configure...")
        context.waitForScreen(SettingsScreen::class.java)
        context.clickButton("Log level: completions")
        context.waitForSaved(LogLevel.COMMANDS)
        context.clickButton("Done")
        // Back to the mod list it came from
        context.waitForScreen(mods.javaClass)
        context.takeScreenshot("mod-menu")
        // Where every test must end
        context.setScreen { TitleScreen() }
    }

    /** Goes from `none` to `completions`, once around, with one click at each scale. */
    private fun ClientGameTestContext.clickAtEveryGuiScale() {
        // The smallest 4:3 window where Minecraft allows a scale of 4
        input.resizeWindow(WINDOW_WIDTH, 960)
        var level = LogLevel.NONE
        for (scale in 1..4) {
            setGuiScale(scale)
            waitFor { it.window.guiScale == scale }
            clickButton("Log level: ${level.id}")
            level = level.next()
            waitForSaved(level)
            waitForTooltip(level)
            checkDrawnSize(takeScreenshot("settings-screen-scale-$scale"), scale)
        }
        checkTooltipDisappears()
        setGuiScale(0)
        input.resizeWindow(854, 480)
    }

    private fun ClientGameTestContext.waitForTooltip(level: LogLevel) {
        val expected =
            when (level) {
                LogLevel.NONE -> "only warnings and errors"
                LogLevel.COMPLETIONS -> "completions shown while you type"
                LogLevel.COMMANDS -> "every command the server knows"
            }
        waitFor { ShownTooltip.text?.contains(expected) == true }
    }

    private fun ClientGameTestContext.checkTooltipDisappears() {
        input.setCursorPos(0.0, 0.0)
        waitTicks(2)
        ShownTooltip.text = null
        waitTicks(5)
        check(ShownTooltip.text == null) { "The tooltip is still shown away from the button" }
    }

    /** The button is 200 x 20 at scale 1, and must grow with the scale and stay centred. */
    private fun checkDrawnSize(
        screenshot: Path,
        scale: Int,
    ) {
        val (columns, rows) = findSelectedButton(screenshot)
        val size = "${columns.count()} x ${rows.count()}"
        val expected = "${200 * scale} x ${20 * scale}"
        check(size == expected) { "At GUI scale $scale, the button is drawn as $size pixels instead of $expected" }
        // Minecraft rounds positions to its own pixels, which are [scale] wide
        val offset = abs(columns.first + columns.last + 1 - WINDOW_WIDTH) / 2
        check(offset <= scale) { "At GUI scale $scale, the button is $offset pixels away from the centre" }
    }

    /** 0 is Minecraft's "Auto". */
    private fun ClientGameTestContext.setGuiScale(scale: Int) = runOnClient<RuntimeException> { it.options.guiScale().set(scale) }

    private fun ClientGameTestContext.waitForSaved(level: LogLevel) = waitFor { "\"${level.id}\"" in Files.readString(file) }
}
