package io.github.ciznia.hypixelautocomplete.platform

import net.minecraft.client.Minecraft

/**
 * How many of the item called [name] still fit in the inventory, by stacks of [stackSize], or null if unknown.
 *
 * The room left in stacks of that item counts, as Hypixel fills them too.
 */
internal fun freeSpace(
    name: String,
    stackSize: Int,
): Int? =
    guarded("Free space", fallback = null) {
        val inventory = Minecraft.getInstance().player?.inventory
        inventory?.nonEquipmentItems?.sumOf { stack ->
            when {
                stack.isEmpty -> stackSize
                stack.hoverName.string.equals(name, ignoreCase = true) -> (stackSize - stack.count).coerceAtLeast(0)
                else -> 0
            }
        }
    }
