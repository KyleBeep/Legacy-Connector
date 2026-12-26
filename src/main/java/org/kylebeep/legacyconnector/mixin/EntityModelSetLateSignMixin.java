package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Map;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import org.kylebeep.legacyconnector.core.client.LateSigns;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The model layer of a sign whose wood was unknown when the layers were made ({@link LateSigns}); only a layer that would throw is looked at. */
@Mixin(EntityModelSet.class)
public abstract class EntityModelSetLateSignMixin {
    @WrapOperation(method = "bakeLayer", at = @At(value = "INVOKE", target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"), require = 0)
    private Object legacyconnector$lateSign(Map<?, ?> roots, Object layer, Operation<Object> original) {
        Object root = original.call(roots, layer);
        return root == null && layer instanceof ModelLayerLocation l ? LateSigns.layer(l) : root;
    }
}
