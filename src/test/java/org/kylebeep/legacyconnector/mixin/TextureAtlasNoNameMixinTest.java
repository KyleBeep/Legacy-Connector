package org.kylebeep.legacyconnector.mixin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** The atlas is asked for the missing texture when the caller has no name, and for the caller's own name otherwise. */
class TextureAtlasNoNameMixinTest {
    @Test
    void noNameIsTheMissingTexture() throws Exception {
        assertEquals(TextureAtlasSprite.class, TextureAtlas.class.getDeclaredMethod("getSprite", ResourceLocation.class).getReturnType());
        var m = TextureAtlasNoNameMixin.class.getDeclaredMethod("legacyconnector$orMissing", ResourceLocation.class);
        m.setAccessible(true);
        var mixin = new TextureAtlasNoNameMixin() {};
        assertNotNull(MissingTextureAtlasSprite.getLocation());
        assertSame(MissingTextureAtlasSprite.getLocation(), m.invoke(mixin, new Object[] {null}));
        ResourceLocation water = ResourceLocation.withDefaultNamespace("block/water_still");
        assertSame(water, m.invoke(mixin, water));
    }
}
