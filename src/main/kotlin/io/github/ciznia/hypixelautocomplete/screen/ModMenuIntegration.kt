package io.github.ciznia.hypixelautocomplete.screen

import com.terraformersmc.modmenu.api.ConfigScreenFactory
import com.terraformersmc.modmenu.api.ModMenuApi

/** The settings button in Mod Menu, which is the only one to load this class: the mod works without it. */
object ModMenuIntegration : ModMenuApi {
    override fun getModConfigScreenFactory() = ConfigScreenFactory { parent -> SettingsScreen(parent) }
}
