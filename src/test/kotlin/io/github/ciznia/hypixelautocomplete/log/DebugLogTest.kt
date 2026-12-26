package io.github.ciznia.hypixelautocomplete.log

import com.mojang.brigadier.context.StringRange
import com.mojang.brigadier.suggestion.Suggestion
import com.mojang.brigadier.suggestion.Suggestions
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DebugLogTest {
    private fun suggestions(vararg texts: String) = StringRange.at(0).let { at -> Suggestions(at, texts.map { Suggestion(at, it) }) }

    @Test
    fun `names the command and its completions`() {
        assertEquals("Completions for /warp: hub, home", DebugLog.completionsLine("/warp h", suggestions("hub", "home")))
        assertEquals("Completions for command names: warp", DebugLog.completionsLine("/war", suggestions("warp")))
    }

    @Test
    fun `never contains what was typed`() {
        val line = DebugLog.completionsLine("/msg Steve my secret", suggestions("secrets"))!!

        assertFalse("Steve" in line || "my secret" in line, line)
        assertNull(DebugLog.completionsLine("a chat message", suggestions("Steve")))
    }

    @Test
    fun `shortens long lists`() {
        val line = DebugLog.completionsLine("/bz ", suggestions(*Array(60) { "item$it" }))!!

        assertTrue(line.endsWith("item49 and 10 more"), line)
    }

    @Test
    fun `hooks into this Minecraft version`() {
        assertHooked("net.minecraft.network.protocol.game.ClientboundCommandsPacket", "logCommands")
        assertHooked("net.minecraft.client.gui.components.CommandSuggestions", "logCompletions")
    }

    private fun assertHooked(
        target: String,
        hook: String,
    ) {
        val type = Class.forName(target, false, javaClass.classLoader)
        assertTrue(type.declaredMethods.any { hook in it.name }, "$hook is missing from $target")
    }
}
