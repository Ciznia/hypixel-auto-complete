package io.github.ciznia.hypixelautocomplete

import io.github.ciznia.hypixelautocomplete.config.Config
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
        logger.info("Hypixel Auto Complete loaded, log level: {}", config.logLevel.id)
    }
}
