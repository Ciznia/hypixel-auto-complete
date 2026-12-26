package io.github.ciznia.hypixelautocomplete.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.brigadier.tree.CommandNode;
import io.github.ciznia.hypixelautocomplete.platform.CommandTree;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Hooks the point where a node of the server's command tree gets its children. */
@Mixin(targets = "net.minecraft.network.protocol.game.ClientboundCommandsPacket$NodeResolver")
abstract class CommandTreeMixin {
    // Ordinal 0 resolves redirects, 1 resolves children
    @ModifyExpressionValue(
        method = "resolve",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/network/protocol/game/ClientboundCommandsPacket$NodeResolver;resolve(I)Lcom/mojang/brigadier/tree/CommandNode;",
            ordinal = 1
        )
    )
    private CommandNode<?> adaptChild(CommandNode<?> child) {
        return CommandTree.adapt(child);
    }
}
