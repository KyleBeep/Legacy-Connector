package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Map;
import net.minecraft.client.renderer.blockentity.HangingSignRenderer;
import net.minecraft.world.level.block.state.properties.WoodType;
import org.kylebeep.legacyconnector.core.client.LateSigns;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A sign whose wood was unknown when this renderer was made gets its model now ({@link LateSigns}); it ended the game. */
@Mixin(HangingSignRenderer.class)
public abstract class HangingSignRendererLateWoodMixin {
    @WrapOperation(method = "render(Lnet/minecraft/world/level/block/entity/SignBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE", target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"), require = 0)
    private Object legacyconnector$lateWood(Map<?, ?> models, Object wood, Operation<Object> original) {
        Object model = original.call(models, wood);
        return model == null && wood instanceof WoodType w ? LateSigns.hangingModel(w) : model;
    }
}
