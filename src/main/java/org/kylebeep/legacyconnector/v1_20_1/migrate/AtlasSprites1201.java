package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;

/** An old mod's read of {@code TextureAtlas.texturesByName}: up to 1.20.1 a HashMap, which mods put their own sprites into after a stitch. */
public final class AtlasSprites1201 {
    private AtlasSprites1201() {}

    /** The atlas's own map, so that what the mod puts in is found by name; 1.21.1's immutable copy is replaced by a mutable one. */
    public static Map<ResourceLocation, TextureAtlasSprite> texturesByName(TextureAtlas atlas) {
        Map<ResourceLocation, TextureAtlasSprite> sprites = atlas.texturesByName;
        if (!(sprites instanceof HashMap)) atlas.texturesByName = sprites = new HashMap<>(sprites);
        return sprites;
    }
}
