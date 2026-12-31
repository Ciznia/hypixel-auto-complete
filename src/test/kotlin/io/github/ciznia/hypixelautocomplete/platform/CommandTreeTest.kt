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
    fun `completes the items of the sacks`() {
        val iron = listOf("enchanted iron block", "enchanted iron ingot", "iron ingot")

        assertEquals(iron, complete("gfs iron", command = "gfs", argument = "param"))
        assertEquals(iron, complete("getfromsacks iron", command = "getfromsacks", argument = "param"))

        // Sorted by value, and without the most that fits, as there is no inventory here
        assertEquals(listOf("1", "64", "160", "640"), complete("gfs iron ingot ", command = "gfs", argument = "param"))
    }

    @Test
    fun `completes the items of the bazaar`() {
        assertEquals(listOf("looting vii"), complete("bz looting 7", command = "bz", argument = "param"))
        assertEquals(listOf("looting vii"), complete("bazaar looting 7", command = "bazaar", argument = "param"))
    }

    @Test
    fun `completes the items of the auction house`() {
        assertEquals(listOf("wither cloak sword"), complete("ahs cloak sw", command = "ahs", argument = "param"))
        val sameItem = complete("auctionsearch WITHER_CLOAK", command = "auctionsearch", argument = "param")
        assertEquals(listOf("wither cloak sword"), sameItem)

        // It takes the name of a player
        assertEquals(listOf("Player"), complete("ah wither", command = "ah", argument = "param"))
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
