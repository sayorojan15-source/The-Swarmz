package com.theswarm.mixin;

import com.theswarm.client.SkyEffects;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Dims the stars as the fleet fills the sky. */
@Mixin(ClientLevel.class)
public class StarBrightnessMixin {
    @Inject(method = "getStarBrightness", at = @At("RETURN"), cancellable = true)
    private void theswarm$hideStars(float partialTick, CallbackInfoReturnable<Float> callback) {
        callback.setReturnValue(callback.getReturnValueF() * SkyEffects.starsVisible());
    }
}
