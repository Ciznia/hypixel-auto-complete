package io.github.ciznia.hypixelautocomplete.mixin;

import com.mojang.brigadier.tree.RootCommandNode;
import io.github.ciznia.hypixelautocomplete.log.DebugLog;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sees the whole command tree, once per server. */
@Mixin(ClientboundCommandsPacket.class)
abstract class CommandsPacketMixin {
    @Inject(method = "getRoot", at = @At("RETURN"))
    private void logCommands(CallbackInfoReturnable<RootCommandNode<?>> info) {
        DebugLog.commands(info.getReturnValue());
    }
}
