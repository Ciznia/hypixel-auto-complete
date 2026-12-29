package io.github.ciznia.hypixelautocomplete.screen

import io.github.ciznia.hypixelautocomplete.HypixelAutoComplete
import io.github.ciznia.hypixelautocomplete.config.Config
import io.github.ciznia.hypixelautocomplete.config.Feature
import io.github.ciznia.hypixelautocomplete.config.LogLevel
import io.github.ciznia.hypixelautocomplete.platform.guarded
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout
import net.minecraft.client.gui.layouts.LinearLayout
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
            val settings = layout.addToContents(LinearLayout.vertical().spacing(4))
            settingButtons().forEach { settings.addChild(it) }
            layout.addToFooter(Button.builder(CommonComponents.GUI_DONE) { onClose() }.build())
            layout.arrangeElements()
            layout.visitWidgets { addRenderableWidget(it) }
        }

    override fun onClose() = minecraft.gui.setScreen(parent)

    private fun settingButtons(): List<Button> {
        val features = Feature.entries.map(::featureButton)

        fun updateFeatures(config: Config) = features.forEach { it.active = config.enabled }
        updateFeatures(HypixelAutoComplete.config)
        val all =
            settingButton(
                label = { "Completions: ${onOrOff(it.enabled)}" },
                tooltip = { "Turns all the completions below on or off. Your choices are kept." },
                changed = ::updateFeatures,
            ) { config -> config.copy(enabled = !config.enabled) }
        val logLevel =
            settingButton(
                label = { "Log level: ${it.logLevel.id}" },
                tooltip = { describe(it.logLevel) },
            ) { config -> config.copy(logLevel = config.logLevel.next()) }
        return listOf(all) + features + logLevel
    }

    private fun featureButton(feature: Feature): Button {
        val commands = feature.commands.joinToString(" and ") { "/$it" }
        return settingButton(
            label = { "${feature.label}: ${onOrOff(it.isSelected(feature))}" },
            tooltip = { "Completes $commands. Turn it off if another mod does it better." },
        ) { config -> config.toggle(feature) }
    }

    /** A button that shows a setting, and applies [change] to it at each click, then calls [changed]. */
    private fun settingButton(
        label: (Config) -> String,
        tooltip: (Config) -> String,
        changed: (Config) -> Unit = {},
        change: (Config) -> Config,
    ): Button {
        val current = HypixelAutoComplete.config
        return Button
            .builder(Component.literal(label(current))) { button ->
                val new = change(HypixelAutoComplete.config)
                val saved = HypixelAutoComplete.update(new)
                button.setMessage(Component.literal(label(new) + if (saved) "" else " (not saved)"))
                button.setTooltip(Tooltip.create(Component.literal(tooltip(new))))
                changed(new)
            }.width(200)
            .tooltip(Tooltip.create(Component.literal(tooltip(current))))
            .build()
    }

    private fun onOrOff(on: Boolean) = if (on) "ON" else "OFF"

    private fun describe(level: LogLevel) =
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
        }
}
