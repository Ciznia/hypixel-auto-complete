package io.github.ciznia.hypixelautocomplete.config

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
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
        val expected =
            """
            {
              "logLevel": "none",
              "enabled": true,
              "warps": true,
              "sackItems": true,
              "bazaar": true,
              "auctions": true
            }

            """.trimIndent()
        assertEquals(expected, Files.readString(file))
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
        Feature.entries.forEach {
            val config = Config(enabled = false).toggle(it)
            config.save(file)
            assertEquals(config, Config.load(file))
        }
    }

    @Test
    fun `turns off one feature, and all of them without forgetting which`() {
        val withoutWarps = load("""{"warps": false}""")
        assertEquals(listOf(Feature.SACK_ITEMS, Feature.BAZAAR, Feature.AUCTIONS), Feature.entries.filter(withoutWarps::isOn))

        val allOff = withoutWarps.copy(enabled = false)
        assertTrue(Feature.entries.none(allOff::isOn))
        assertEquals(withoutWarps, allOff.copy(enabled = true))
        assertEquals(Config(), withoutWarps.toggle(Feature.WARPS))
    }

    @Test
    fun `keeps the other settings when one is wrong`() {
        val config = load("""{"logLevel": {}, "enabled": "no", "warps": null, "sackItems": false}""")

        assertEquals(Config(disabledFeatures = setOf(Feature.SACK_ITEMS)), config)
    }

    @Test
    fun `keeps the defaults when the file is wrong, without touching it`() {
        listOf("", "not json", "[]", "{}", """{"logLevel": "loud"}""", """{"logLevel": null}""", """{"logLevel": {}}""").forEach {
            assertEquals(Config(), load(it), "for $it")
            assertEquals(it, Files.readString(file))
        }
    }
}
