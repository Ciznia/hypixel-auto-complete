package io.github.ciznia.hypixelautocomplete.test.mixin;

import io.github.ciznia.hypixelautocomplete.ShownTooltip;
import java.util.List;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Minecraft splits a tooltip into lines at each frame it shows it, and only then. */
@Mixin(Tooltip.class)
abstract class TooltipMixin {
    @Inject(method = "toCharSequence", at = @At("RETURN"))
    private void onShown(CallbackInfoReturnable<List<FormattedCharSequence>> info) {
        ShownTooltip.INSTANCE.onShown(info.getReturnValue());
    }
}
