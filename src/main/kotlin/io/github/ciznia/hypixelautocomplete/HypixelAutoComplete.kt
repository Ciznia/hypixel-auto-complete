package io.github.ciznia.hypixelautocomplete

import io.github.ciznia.hypixelautocomplete.command.SettingsCommand
import io.github.ciznia.hypixelautocomplete.config.Config
import io.github.ciznia.hypixelautocomplete.platform.guarded
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.loader.api.FabricLoader
import org.slf4j.Logger
import org.slf4j.LoggerFactory

object HypixelAutoComplete : ClientModInitializer {
    private const val ID = "hypixel-auto-complete"

    val logger: Logger = LoggerFactory.getLogger(ID)

    private val configFile = FabricLoader.getInstance().configDir.resolve("$ID.json")

    @Volatile
    var config = Config()
        private set

    override fun onInitializeClient() {
        config = Config.load(configFile)
        guarded("Settings command", fallback = Unit) { SettingsCommand.register() }
        logger.info("Hypixel Auto Complete loaded, log level: {}", config.logLevel.id)
    }

    /** Applies [new] at once. Returns whether it was also saved for the next start. */
    fun update(new: Config): Boolean {
        config = new
        return guarded("Saving the settings", fallback = false) {
            new.save(configFile)
            true
        }
    }
}
