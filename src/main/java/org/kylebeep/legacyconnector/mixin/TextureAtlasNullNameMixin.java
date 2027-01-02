package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * No name is the missing sprite, as up to 1.19.2, whose atlases held their sprites in a hash map: a mod asks with the texture of the empty fluid, which
 * is null there and here (a tank gauge of an empty tank), and the immutable map of later atlases throws for it.
 */
@Mixin(TextureAtlas.class)
public abstract class TextureAtlasNullNameMixin {
    @Shadow
    private TextureAtlasSprite missingSprite;

    @Inject(method = "getSprite", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$noName(ResourceLocation name, CallbackInfoReturnable<TextureAtlasSprite> cir) {
        if (name == null && missingSprite != null) cir.setReturnValue(missingSprite);
    }
}
