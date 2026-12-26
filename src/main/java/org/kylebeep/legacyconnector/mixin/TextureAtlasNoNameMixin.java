package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Up to 1.19.2 the atlas looked a sprite up in a map that takes null and answered the missing texture for it: the still texture of the empty fluid is null, and
 * a mod's gauge asks for it before it looks how full the tank is. 1.19.3's map throws for null, which ended the game as soon as such a screen was drawn.
 */
@Mixin(TextureAtlas.class)
public abstract class TextureAtlasNoNameMixin {
    @ModifyVariable(method = "getSprite", at = @At("HEAD"), argsOnly = true)
    private ResourceLocation legacyconnector$orMissing(ResourceLocation name) {
        return name == null ? MissingTextureAtlasSprite.getLocation() : name;
    }
}
