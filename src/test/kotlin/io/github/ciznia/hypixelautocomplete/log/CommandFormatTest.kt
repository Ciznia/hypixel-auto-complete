package io.github.ciznia.hypixelautocomplete.log

import com.mojang.brigadier.Command
import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.arguments.IntegerArgumentType.integer
import com.mojang.brigadier.arguments.StringArgumentType.greedyString
import com.mojang.brigadier.builder.LiteralArgumentBuilder.literal
import com.mojang.brigadier.builder.RequiredArgumentBuilder.argument
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CommandFormatTest {
    private val runs = Command<Any> { 0 }

    @Test
    fun `marks what is optional and what the server completes`() {
        val name = argument<Any, String>("name", greedyString()).suggests { _, builder -> builder.buildFuture() }

        assertEquals(
            "warp [<name: greedy_phrase, server>]",
            describe(literal<Any>("warp").executes(runs).then(name).build()),
        )
    }

    @Test
    fun `lists choices and required arguments`() {
        val add = literal<Any>("add").then(argument("amount", integer()))

        assertEquals(
            "coins (add <amount: integer()> | reset)",
            describe(literal<Any>("coins").then(literal("reset")).then(add).build()),
        )
    }

    @Test
    fun `follows a redirect by name only`() {
        val dispatcher = CommandDispatcher<Any>()
        val message = dispatcher.register(literal<Any>("msg").then(argument("text", greedyString())))

        assertEquals("w -> msg", describe(literal<Any>("w").redirect(message).build()))
        assertEquals("run -> any command", describe(literal<Any>("run").redirect(dispatcher.root).build()))
    }

    @Test
    fun `finds the name of an argument type`() {
        assertEquals("GameModeArgument", typeName("net.minecraft.commands.arguments.GameModeArgument@285d8db3"))
        assertEquals("EntityArgument", typeName("ContextFreeBrigadierWrapper[argument=net.minecraft.EntityArgument@1f]"))
        assertEquals("integer(0, 5)", typeName("integer(0, 5)"))
    }
}
