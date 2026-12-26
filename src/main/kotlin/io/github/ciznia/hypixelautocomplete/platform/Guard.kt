package io.github.ciznia.hypixelautocomplete.platform

import io.github.ciznia.hypixelautocomplete.HypixelAutoComplete
import java.util.concurrent.ConcurrentHashMap

private val reported = ConcurrentHashMap.newKeySet<String>()

/**
 * Runs [block], or returns [fallback] if it fails, so a bug here never crashes the game.
 *
 * Each [feature] is logged only the first time it fails.
 */
internal fun <T> guarded(
    feature: String,
    fallback: T,
    block: () -> T,
): T =
    try {
        block()
    } catch (e: Exception) {
        report(feature, e)
        fallback
    } catch (e: LinkageError) {
        // A class or method this Minecraft version renamed or removed
        report(feature, e)
        fallback
    }

private fun report(
    feature: String,
    error: Throwable,
) {
    if (reported.add(feature)) {
        HypixelAutoComplete.logger.error("{} failed, using Minecraft's own behaviour", feature, error)
    }
}
