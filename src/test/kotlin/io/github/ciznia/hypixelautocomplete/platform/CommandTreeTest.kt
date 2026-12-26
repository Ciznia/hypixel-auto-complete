package io.github.ciznia.hypixelautocomplete.platform

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CommandTreeTest {
    /** The mixin is optional in game, so only this test notices when Minecraft moves the hook. */
    @Test
    fun `hooks into the command tree of this Minecraft version`() {
        val resolver = Class.forName("net.minecraft.network.protocol.game.ClientboundCommandsPacket\$NodeResolver")

        assertTrue(resolver.declaredMethods.any { "adaptChild" in it.name })
    }
}
