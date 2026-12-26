package io.github.ciznia.hypixelautocomplete.mixin;

import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import io.github.ciznia.hypixelautocomplete.log.DebugLog;
import java.util.List;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sees the completions about to be shown, wherever they come from. */
@Mixin(CommandSuggestions.class)
abstract class CommandSuggestionsMixin {
    @Shadow
    @Final
    private EditBox input;

    @Inject(method = "sortSuggestions", at = @At("HEAD"))
    private void logCompletions(Suggestions suggestions, CallbackInfoReturnable<List<Suggestion>> info) {
        DebugLog.completions(input.getValue(), suggestions);
    }
}
