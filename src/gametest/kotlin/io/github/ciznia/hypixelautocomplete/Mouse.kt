package io.github.ciznia.hypixelautocomplete

import com.mojang.blaze3d.platform.InputConstants
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext
import net.minecraft.client.gui.components.Button
import org.joml.Vector2d

/** Moves the mouse to the middle of the button labelled [text] and clicks. Fails if it isn't fully on screen. */
@Suppress("UnstableApiUsage")
internal fun ClientGameTestContext.clickButton(text: String) {
    val center =
        computeOnClient<Vector2d, RuntimeException> { minecraft ->
            val screen = minecraft.gui.screen()!!
            val button = screen.children().filterIsInstance<Button>().first { it.message.string == text }
            // Minecraft would accept a click outside the window
            check(button.x >= 0 && button.right <= screen.width && button.y >= 0 && button.bottom <= screen.height) {
                "\"$text\" is outside the screen"
            }
            val scale = minecraft.window.guiScale
            Vector2d((button.x + button.width / 2.0) * scale, (button.y + button.height / 2.0) * scale)
        }
    input.setCursorPos(center.x, center.y)
    waitTick()
    input.pressMouse(InputConstants.MOUSE_BUTTON_LEFT)
}
