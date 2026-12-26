package io.github.ciznia.hypixelautocomplete.platform

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class GuardTest {
    @Test
    fun `returns the result when nothing fails`() {
        assertEquals("ours", guarded("ok", fallback = "vanilla") { "ours" })
    }

    @Test
    fun `falls back when the code throws`() {
        assertEquals("vanilla", guarded("exception", fallback = "vanilla") { error("bug") })
    }

    @Test
    fun `falls back when Minecraft no longer has a method`() {
        assertEquals("vanilla", guarded("linkage", fallback = "vanilla") { throw NoSuchMethodError("renamed") })
    }
}
