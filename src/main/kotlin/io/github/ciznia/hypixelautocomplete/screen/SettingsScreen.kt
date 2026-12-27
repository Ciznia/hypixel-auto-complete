package io.github.ciznia.hypixelautocomplete.screen

import io.github.ciznia.hypixelautocomplete.HypixelAutoComplete
import io.github.ciznia.hypixelautocomplete.config.LogLevel
import io.github.ciznia.hypixelautocomplete.platform.guarded
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.CommonComponents
import net.minecraft.network.chat.Component

/** The mod's settings, applied and saved at each click. Closing it goes back to [parent], or to the game. */
class SettingsScreen(
    private val parent: Screen?,
) : Screen(Component.literal("Hypixel Auto Complete")) {
    companion object {
        /** Opens it from a command. The chat closes the current screen after running one, so this waits for that. */
        fun openAfterChat() {
            val minecraft = Minecraft.getInstance()
            minecraft.schedule {
                guarded("Settings screen", fallback = Unit) { minecraft.gui.setScreen(SettingsScreen(null)) }
            }
        }
    }

    /** Also called when the window is resized. */
    override fun init() =
        guarded("Settings screen", fallback = Unit) {
            val layout = HeaderAndFooterLayout(this)
            layout.addTitleHeader(title, font)
            layout.addToContents(logLevelButton())
            layout.addToFooter(Button.builder(CommonComponents.GUI_DONE) { onClose() }.build())
            layout.arrangeElements()
            layout.visitWidgets { addRenderableWidget(it) }
        }

    override fun onClose() = minecraft.gui.setScreen(parent)

    private fun logLevelButton(): Button {
        val current = HypixelAutoComplete.config.logLevel
        return Button
            .builder(label(current)) { button ->
                val next = HypixelAutoComplete.config.logLevel.next()
                val saved = HypixelAutoComplete.update(HypixelAutoComplete.config.copy(logLevel = next))
                button.setMessage(label(next, saved))
                button.setTooltip(tooltip(next))
            }.width(200)
            .tooltip(tooltip(current))
            .build()
    }

    private fun label(
        level: LogLevel,
        saved: Boolean = true,
    ) = Component.literal("Log level: ${level.id}" + if (saved) "" else " (not saved)")

    private fun tooltip(level: LogLevel) =
        Tooltip.create(
            Component.literal(
                when (level) {
                    LogLevel.NONE -> {
                        "Logs only warnings and errors."
                    }

                    LogLevel.COMPLETIONS -> {
                        "Logs the completions shown while you type a command. They can contain player names."
                    }

                    LogLevel.COMMANDS -> {
                        "Logs the completions, and every command the server knows each time you join one. " +
                            "They can contain player names."
                    }
                },
            ),
        )
}
