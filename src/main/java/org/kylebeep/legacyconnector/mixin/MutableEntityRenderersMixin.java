package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Up to 1.16.5 the dispatcher's renderers were a HashMap that mods changed in place, also from their own mixins after a reload (which the redirect of
 * the field's readers does not reach): 1.21.1's map is immutable and the change threw.
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class MutableEntityRenderersMixin {
    @ModifyExpressionValue(method = "onResourceManagerReload", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderers;createEntityRenderers(Lnet/minecraft/client/renderer/entity/EntityRendererProvider$Context;)Ljava/util/Map;"))
    private Map<?, ?> lc$mutable(Map<?, ?> renderers) {
        return new HashMap<>(renderers);
    }
}
