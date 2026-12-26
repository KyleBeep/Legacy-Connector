package org.kylebeep.legacyconnector.mixin;

import com.mojang.blaze3d.platform.GlStateManager;
import org.kylebeep.legacyconnector.v1_7_10.client.DrawRun;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Another target, a clear, a read, or a texture that changes: what a legacy renderer drew before comes first ({@link DrawRun}). */
@Mixin(value = GlStateManager.class, remap = false)
public abstract class DrawRunGlStateMixin {
    @Inject(method = {"_enableScissorTest", "_disableScissorTest", "_scissorBox", "_viewport", "_glBindFramebuffer", "_glBlitFrameBuffer", "_clear",
            "_readPixels", "_texImage2D", "_texSubImage2D", "_deleteTexture", "_deleteTextures"}, at = @At("HEAD"))
    private static void legacyconnector$settle(CallbackInfo ci) {
        DrawRun.settle();
    }
}
