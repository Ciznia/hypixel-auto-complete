package io.github.ciznia.hypixelautocomplete

import net.minecraft.util.FormattedCharSequence

/** The text of the last tooltip Minecraft showed. */
object ShownTooltip {
    @Volatile
    var text: String? = null

    fun onShown(lines: List<FormattedCharSequence>) {
        text = lines.joinToString(" ") { it.asString() }
    }

    private fun FormattedCharSequence.asString() =
        buildString {
            accept { _, _, character ->
                appendCodePoint(character)
                true
            }
        }
}
