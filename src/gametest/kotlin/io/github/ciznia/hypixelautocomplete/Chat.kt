package io.github.ciznia.hypixelautocomplete

import com.mojang.blaze3d.platform.InputConstants
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext

/** Types `/`[text] in the chat like a player, presses Tab when [complete] is set, then Enter. */
@Suppress("UnstableApiUsage")
internal fun ClientGameTestContext.runCommand(
    text: String,
    complete: Boolean = false,
) {
    input.pressKey { options -> options.keyCommand }
    input.typeChars(text)
    if (complete) {
        // The suggestions arrive a moment later
        waitTicks(10)
        input.pressKey(InputConstants.KEY_TAB)
    }
    input.pressKey(InputConstants.KEY_RETURN)
}
