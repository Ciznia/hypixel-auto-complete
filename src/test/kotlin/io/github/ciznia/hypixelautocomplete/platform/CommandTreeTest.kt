package io.github.ciznia.hypixelautocomplete.platform

import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.arguments.StringArgumentType.greedyString
import com.mojang.brigadier.builder.LiteralArgumentBuilder.literal
import com.mojang.brigadier.builder.RequiredArgumentBuilder.argument
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CommandTreeTest {
    /** The mixin is optional in game, so only this test notices when Minecraft moves the hook. */
    @Test
    fun `hooks into the command tree of this Minecraft version`() {
        val resolver = Class.forName("net.minecraft.network.protocol.game.ClientboundCommandsPacket\$NodeResolver")

        assertTrue(resolver.declaredMethods.any { "adaptChild" in it.name })
    }

    @Test
    fun `completes the warps of Hypixel`() {
        assertEquals(listOf("nuc", "nucleus"), complete("warp nu", command = "warp", argument = "param"))
        assertEquals(listOf("nuc", "nucleus"), complete("warps nu", command = "warps", argument = "param"))
    }

    @Test
    fun `keeps the completions of other commands and servers`() {
        assertEquals(listOf("Player"), complete("party ", command = "party", argument = "param"))
        assertEquals(listOf("Player"), complete("warp ", command = "warp", argument = "destination"))
    }

    /** Completes [input] with a [command] that suggests a player, like Hypixel's. */
    private fun complete(
        input: String,
        command: String,
        argument: String,
    ): List<String> {
        val players =
            argument<Any, String>(argument, greedyString()).suggests { _, builder -> builder.suggest("Player").buildFuture() }
        val dispatcher = CommandDispatcher<Any>()
        dispatcher.root.addChild(CommandTree.adapt(literal<Any>(command).then(players).build()))
        val suggestions = dispatcher.getCompletionSuggestions(dispatcher.parse(input, Any())).get()
        return suggestions.list.map { it.text }
    }
}
