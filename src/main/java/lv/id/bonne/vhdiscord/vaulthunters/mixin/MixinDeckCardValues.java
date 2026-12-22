//
// Created by Masuary
// Copyright - 2026
//


package lv.id.bonne.vhdiscord.vaulthunters.mixin;


import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import lv.id.bonne.vhdiscord.vaulthunters.CardTextViewerLevel;


/**
 * Supplies the linking player's clamped vault level to {@code DeckCardValues.viewerLevel()} while building a stat card's
 * tooltip on a dedicated server (without this, {@code viewerLevel()} sees no client player and always returns the level cap).
 */
@Pseudo
@Mixin(targets = "iskallia.vault.core.card.deck.DeckCardValues", remap = false)
public abstract class MixinDeckCardValues
{
    @Inject(method = "viewerLevel()I", at = @At("HEAD"), cancellable = true, require = 0)
    private static void vhdiscord$requestedViewerLevel(CallbackInfoReturnable<Integer> callback)
    {
        Integer level = CardTextViewerLevel.get();

        if (level != null)
        {
            callback.setReturnValue(level);
        }
    }
}
