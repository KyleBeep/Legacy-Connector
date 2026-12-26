package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.kylebeep.legacyconnector.v1_7_10.client.DrawRun;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A legacy renderer's next render type goes on in the builder of the one before ({@link DrawRun}); whoever ends that builder draws all of them. */
@Mixin(MultiBufferSource.BufferSource.class)
public abstract class DrawRunBufferSourceMixin {
    @Shadow
    protected RenderType lastSharedType;

    @Shadow
    protected Map<RenderType, BufferBuilder> startedBuilders;

    @Inject(method = "getBuffer", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$goOn(RenderType type, CallbackInfoReturnable<VertexConsumer> cir) {
        if (!DrawRun.asking() || lastSharedType == null || startedBuilders.containsKey(type)) return;
        BufferBuilder same = DrawRun.goOn(startedBuilders.get(lastSharedType), type);
        if (same == null) return;
        startedBuilders.remove(lastSharedType);
        startedBuilders.put(type, same);
        lastSharedType = type;
        cir.setReturnValue(same);
    }

    @WrapMethod(method = "endBatch(Lnet/minecraft/client/renderer/RenderType;Lcom/mojang/blaze3d/vertex/BufferBuilder;)V")
    private void legacyconnector$run(RenderType type, BufferBuilder builder, Operation<Void> original) {
        if (!DrawRun.ends((MultiBufferSource.BufferSource) (Object) this, builder)) {
            original.call(type, builder);
            return;
        }
        if (type.equals(lastSharedType)) lastSharedType = null;
        DrawRun.play();
    }
}
