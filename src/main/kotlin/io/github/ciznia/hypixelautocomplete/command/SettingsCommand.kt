package io.github.ciznia.hypixelautocomplete.command

import com.mojang.brigadier.Command
import com.mojang.brigadier.builder.LiteralArgumentBuilder
import io.github.ciznia.hypixelautocomplete.HypixelAutoComplete
import io.github.ciznia.hypixelautocomplete.config.LogLevel
import io.github.ciznia.hypixelautocomplete.screen.SettingsScreen
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback
import net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource
import net.minecraft.network.chat.Component

/** `/autocomplete`, which stays on the client: the server never sees it. */
object SettingsCommand {
    fun register() =
        ClientCommandRegistrationCallback.EVENT.register { dispatcher, _ ->
            dispatcher.register(literal("autocomplete").executes { openSettings() }.then(logLevel()))
        }

    private fun openSettings(): Int {
        SettingsScreen.openAfterChat()
        return Command.SINGLE_SUCCESS
    }

    private fun logLevel(): LiteralArgumentBuilder<FabricClientCommandSource> {
        val command = literal("loglevel").executes { reply(it.source, "Log level: ${HypixelAutoComplete.config.logLevel.id}") }
        LogLevel.entries.forEach { level ->
            command.then(literal(level.id).executes { reply(it.source, set(level)) })
        }
        return command
    }

    private fun set(level: LogLevel): String {
        val saved = HypixelAutoComplete.update(HypixelAutoComplete.config.copy(logLevel = level))
        return "Log level set to ${level.id}" + if (saved) "" else ", but not saved: see the log"
    }

    private fun reply(
        source: FabricClientCommandSource,
        text: String,
    ): Int {
        source.sendFeedback(Component.literal("[Hypixel Auto Complete] $text"))
        return Command.SINGLE_SUCCESS
    }
}
