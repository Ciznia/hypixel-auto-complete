package io.github.ciznia.hypixelautocomplete.config

import com.google.gson.GsonBuilder
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.JsonPrimitive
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
    /** Turns every feature off at once, while remembering which ones were. */
    val enabled: Boolean = true,
    val disabledFeatures: Set<Feature> = emptySet(),
) {
    companion object {
        private const val LOG_LEVEL = "logLevel"
        private const val ENABLED = "enabled"

        /** Reads [file], creating it when missing. A setting that can't be read keeps its default. */
        fun load(file: Path): Config =
            try {
                if (Files.notExists(file)) Config().also { it.save(file) } else parse(Files.readString(file))
            } catch (e: Exception) {
                logger.warn("Can't read {}, using the default settings", file, e)
                Config()
            }

        private fun parse(text: String): Config {
            val json = JsonParser.parseString(text).asJsonObject
            return Config(
                logLevel = readLogLevel(json),
                enabled = readSwitch(json, ENABLED),
                disabledFeatures = Feature.entries.filterNot { readSwitch(json, it.id) }.toSet(),
            )
        }

        private fun readLogLevel(json: JsonObject): LogLevel {
            val value = json[LOG_LEVEL] ?: return LogLevel.NONE
            val name = (value as? JsonPrimitive)?.asString
            return LogLevel.entries.find { it.id.equals(name, ignoreCase = true) } ?: LogLevel.NONE.also {
                logger.warn("Unknown {} {}, expected one of {}", LOG_LEVEL, value, LogLevel.entries.map { it.id })
            }
        }

        /** On unless the file says otherwise, so a feature added by an update starts on. */
        private fun readSwitch(
            json: JsonObject,
            name: String,
        ): Boolean {
            val value = json[name] ?: return true
            if (value is JsonPrimitive && value.isBoolean) return value.asBoolean
            logger.warn("Unknown {} {}, expected true or false", name, value)
            return true
        }
    }

    /** Whether the player chose to have [feature], even if [enabled] turns it off for now. */
    fun isSelected(feature: Feature) = feature !in disabledFeatures

    fun isOn(feature: Feature) = enabled && isSelected(feature)

    fun toggle(feature: Feature) =
        copy(disabledFeatures = if (isSelected(feature)) disabledFeatures + feature else disabledFeatures - feature)

    fun save(file: Path) {
        val json =
            JsonObject().apply {
                addProperty(LOG_LEVEL, logLevel.id)
                addProperty(ENABLED, enabled)
                Feature.entries.forEach { addProperty(it.id, isSelected(it)) }
            }
        Files.createDirectories(file.parent)
        Files.writeString(file, GsonBuilder().setPrettyPrinting().create().toJson(json) + "\n")
    }
}
