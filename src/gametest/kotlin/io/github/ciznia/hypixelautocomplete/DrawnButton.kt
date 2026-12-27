package io.github.ciznia.hypixelautocomplete

import java.nio.file.Path
import javax.imageio.ImageIO

private const val WHITE = 0xFFFFFF

/** The pixels a button covers in a screenshot. */
internal data class DrawnButton(
    val columns: IntRange,
    val rows: IntRange,
)

/** Where the selected button is drawn in [screenshot]: its white border makes the longest white lines. */
internal fun findSelectedButton(screenshot: Path): DrawnButton {
    val image = ImageIO.read(screenshot.toFile())

    fun isWhite(
        x: Int,
        y: Int,
    ) = image.getRGB(x, y) and WHITE == WHITE

    val horizontalLines = (0 until image.height).map { y -> longestRun(image.width) { x -> isWhite(x, y) } }
    val verticalLines = (0 until image.width).map { x -> longestRun(image.height) { y -> isWhite(x, y) } }
    return DrawnButton(columns = horizontalLines.maxBy { it.count() }, rows = verticalLines.maxBy { it.count() })
}

/** The longest range of numbers below [size] that all [match]. */
private fun longestRun(
    size: Int,
    match: (Int) -> Boolean,
): IntRange {
    var longest = IntRange.EMPTY
    var start = 0
    for (i in 0 until size) {
        if (!match(i)) {
            start = i + 1
        } else if (i - start >= longest.count()) {
            longest = start..i
        }
    }
    return longest
}
