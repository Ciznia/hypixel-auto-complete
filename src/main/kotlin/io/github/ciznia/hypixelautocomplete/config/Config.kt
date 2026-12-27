package io.github.ciznia.hypixelautocomplete.config

import com.google.gson.GsonBuilder
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import io.github.ciznia.hypixelautocomplete.HypixelAutoComplete.logger
import java.nio.file.Files
import java.nio.file.Path

/** How much the mod writes to the game's log. Each level includes the ones above it. */
enum class LogLevel {
    /** Nothing beyond warnings and errors. */
    NONE,

    /** The completions shown while typing a command. */
    COMPLETIONS,

    /** Every command a server declares, each time one is joined. */
    COMMANDS,
    ;

    /** How players write it, in the settings file and in commands. */
    val id = name.lowercase()

    /** The level after this one, back to the first after the last. */
    fun next() = entries[(ordinal + 1) % entries.size]
}

data class Config(
    val logLevel: LogLevel = LogLevel.NONE,
) {
    companion object {
        private const val LOG_LEVEL = "logLevel"

        /** Reads [file], creating it when missing. A setting that can't be read keeps its default. */
        fun load(file: Path): Config =
            try {
                if (Files.notExists(file)) Config().also { it.save(file) } else parse(Files.readString(file))
            } catch (e: Exception) {
                logger.warn("Can't read {}, using the default settings", file, e)
                Config()
            }

        private fun parse(text: String): Config {
            val name = JsonParser.parseString(text).asJsonObject[LOG_LEVEL]?.asString ?: return Config()
            val level = LogLevel.entries.find { it.id.equals(name, ignoreCase = true) }
            if (level == null) {
                logger.warn("Unknown {} \"{}\", expected one of {}", LOG_LEVEL, name, LogLevel.entries.map { it.id })
            }
            return Config(level ?: LogLevel.NONE)
        }
    }

    fun save(file: Path) {
        val json = JsonObject().apply { addProperty(LOG_LEVEL, logLevel.id) }
        Files.createDirectories(file.parent)
        Files.writeString(file, GsonBuilder().setPrettyPrinting().create().toJson(json) + "\n")
    }
}
