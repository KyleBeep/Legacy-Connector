package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.v1_16_5.client.Sprites1165;

class AtlasSprites1201Test {
    @Test
    void aModPutsItsSpriteIntoTheAtlas() throws Exception {
        TextureAtlas atlas = Allocated.of(TextureAtlas.class);
        Allocated.set(atlas, TextureAtlas.class, "texturesByName", Map.copyOf(Map.of()));
        Map<ResourceLocation, TextureAtlasSprite> sprites = AtlasSprites1201.texturesByName(atlas);
        ResourceLocation name = ResourceLocation.parse("test:procedural");
        sprites.put(name, null);
        assertTrue(atlas.texturesByName.containsKey(name));
        assertSame(sprites, AtlasSprites1201.texturesByName(atlas));
    }

    @Test
    void aModChangesTheTickedSprites() throws Exception {
        TextureAtlas atlas = Allocated.of(TextureAtlas.class);
        TextureAtlasSprite.Ticker ticker = new TextureAtlasSprite.Ticker() {
            @Override
            public void tickAndUpload() {}

            @Override
            public void close() {}
        };
        Allocated.set(atlas, TextureAtlas.class, "animatedTextures", List.of(ticker));
        List<TextureAtlasSprite> animated = Sprites1165.animatedTextures(atlas);
        assertNull(animated.remove(0));
        assertTrue(atlas.animatedTextures.isEmpty());
    }
}
