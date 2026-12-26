package io.github.ciznia.hypixelautocomplete

import net.fabricmc.api.ClientModInitializer
import org.slf4j.Logger
import org.slf4j.LoggerFactory

object HypixelAutoComplete : ClientModInitializer {
    val logger: Logger = LoggerFactory.getLogger("hypixel-auto-complete")

    override fun onInitializeClient() {
        logger.info("Hypixel Auto Complete loaded")
    }
}
