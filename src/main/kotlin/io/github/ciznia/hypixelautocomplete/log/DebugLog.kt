package io.github.ciznia.hypixelautocomplete.log

import com.mojang.brigadier.suggestion.Suggestions
import com.mojang.brigadier.tree.RootCommandNode
import io.github.ciznia.hypixelautocomplete.HypixelAutoComplete
import io.github.ciznia.hypixelautocomplete.config.LogLevel
import io.github.ciznia.hypixelautocomplete.platform.guarded

/** What the mod writes to the game's log at the higher log levels. */
object DebugLog {
    private const val MAX_COMPLETIONS = 50

    private var last = ""

    /** Every command of a server, once each time it is joined. */
    @JvmStatic
    fun commands(root: RootCommandNode<*>) =
        at(LogLevel.COMMANDS) {
            root.children
                .sortedBy { it.name }
                .joinToString("", "The server declares ${root.children.size} commands:") { "\n  /${describe(it)}" }
        }

    /** The completions shown for [input], unless they are the ones already logged. */
    @JvmStatic
    fun completions(
        input: String,
        suggestions: Suggestions,
    ) = at(LogLevel.COMPLETIONS) { completionsLine(input, suggestions)?.takeIf { it != last }?.also { last = it } }

    /** Leaves out what was typed after the command's name: it can be a private message. */
    internal fun completionsLine(
        input: String,
        suggestions: Suggestions,
    ): String? {
        if (!input.startsWith("/")) return null
        val texts = suggestions.list.map { it.text }
        val more = if (texts.size > MAX_COMPLETIONS) " and ${texts.size - MAX_COMPLETIONS} more" else ""
        val command = if (' ' in input) "/${input.drop(1).substringBefore(' ')}" else "command names"
        return "Completions for $command: ${texts.take(MAX_COMPLETIONS).joinToString()}$more"
    }

    private fun at(
        level: LogLevel,
        message: () -> String?,
    ) = guarded("Debug log", fallback = Unit) {
        if (HypixelAutoComplete.config.logLevel >= level) message()?.let(HypixelAutoComplete.logger::info)
    }
}
