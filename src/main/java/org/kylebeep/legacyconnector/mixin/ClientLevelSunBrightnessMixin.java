package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import org.kylebeep.legacyconnector.v1_12_2.client.LegacyDimensionEffects1122;
import org.kylebeep.legacyconnector.v1_7_10.client.LegacyDimensionEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The light map's sky brightness in a 1.7.10 or 1.12.2 mod's dimension is its provider's {@code getSunBrightness}. */
@Mixin(ClientLevel.class)
public abstract class ClientLevelSunBrightnessMixin {
    @Inject(method = "getSkyDarken(F)F", at = @At("RETURN"), cancellable = true)
    private void legacyconnector$providerSunBrightness(float partialTick, CallbackInfoReturnable<Float> cir) {
        float now = cir.getReturnValueF();
        float asked = LegacyDimensionEffects.sunBrightness((ClientLevel) (Object) this, now, partialTick);
        if (asked == now) asked = LegacyDimensionEffects1122.sunBrightness((ClientLevel) (Object) this, now, partialTick);
        if (asked != now) cir.setReturnValue(asked);
    }
}
