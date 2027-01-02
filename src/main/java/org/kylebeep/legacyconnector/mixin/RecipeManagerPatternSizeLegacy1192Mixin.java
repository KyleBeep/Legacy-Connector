package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.item.crafting.RecipeManager;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ShapedPatternLimit1192;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The size legacy mods allow a shaped pattern, set before the recipes are read ({@link ShapedPatternLimit1192}). */
@Mixin(RecipeManager.class)
public abstract class RecipeManagerPatternSizeLegacy1192Mixin {
    @Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            at = @At("HEAD"), require = 0)
    private void legacyconnector$legacyPatternSize(CallbackInfo ci) {
        ShapedPatternLimit1192.apply();
    }
}
