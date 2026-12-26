package io.github.ciznia.hypixelautocomplete.config

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class ConfigTest {
    @TempDir
    lateinit var folder: Path

    private val file get() = folder.resolve("config/mod.json")

    private fun load(text: String): Config {
        Files.createDirectories(file.parent)
        Files.writeString(file, text)
        return Config.load(file)
    }

    @Test
    fun `creates a missing file with the defaults`() {
        assertEquals(LogLevel.NONE, Config.load(file).logLevel)
        assertEquals("{\n  \"logLevel\": \"none\"\n}\n", Files.readString(file))
    }

    @Test
    fun `reads every level, whatever its case`() {
        LogLevel.entries.forEach { assertEquals(it, load("""{"logLevel": "${it.name.lowercase()}"}""").logLevel) }
        assertEquals(LogLevel.COMMANDS, load("""{"logLevel": "Commands"}""").logLevel)
    }

    @Test
    fun `reads back what it saved`() {
        LogLevel.entries.forEach {
            Config(it).save(file)
            assertEquals(Config(it), Config.load(file))
        }
    }

    @Test
    fun `keeps the defaults when the file is wrong, without touching it`() {
        listOf("", "not json", "[]", "{}", """{"logLevel": "loud"}""", """{"logLevel": null}""", """{"logLevel": {}}""").forEach {
            assertEquals(Config(), load(it), "for $it")
            assertEquals(it, Files.readString(file))
        }
    }
}
