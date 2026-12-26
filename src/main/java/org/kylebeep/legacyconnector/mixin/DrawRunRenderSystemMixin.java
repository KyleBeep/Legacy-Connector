package org.kylebeep.legacyconnector.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import org.kylebeep.legacyconnector.v1_7_10.client.DrawRun;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A shader chosen for a draw, other matrices or other lights: what a legacy renderer drew before comes first ({@link DrawRun}). */
@Mixin(value = RenderSystem.class, remap = false)
public abstract class DrawRunRenderSystemMixin {
    @Inject(method = {"setShader", "setProjectionMatrix", "applyModelViewMatrix", "setShaderLights"}, at = @At("HEAD"))
    private static void legacyconnector$settle(CallbackInfo ci) {
        DrawRun.settle();
    }
}
