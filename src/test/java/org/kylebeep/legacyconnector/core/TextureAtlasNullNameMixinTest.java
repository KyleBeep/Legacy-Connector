package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.mixin.TextureAtlasNullNameMixin;
import org.spongepowered.asm.mixin.injection.Inject;

/** The mixin that answers a null sprite name is applied on the client and sits on the atlas's lookup. */
class TextureAtlasNullNameMixinTest {
    @Test
    void itsMethodIsTheAtlasLookupAndItIsListed() throws Exception {
        var handler = Arrays.stream(TextureAtlasNullNameMixin.class.getDeclaredMethods()).filter(m -> m.isAnnotationPresent(Inject.class)).findFirst()
                .orElseThrow();
        var name = handler.getAnnotation(Inject.class).method()[0];
        var given = Arrays.asList(handler.getParameterTypes());
        assertEquals(1, Arrays.stream(TextureAtlas.class.getDeclaredMethods()).filter(m -> m.getName().equals(name)
                && Arrays.asList(m.getParameterTypes()).equals(given.subList(0, given.size() - 1))).count());
        try (var in = getClass().getClassLoader().getResourceAsStream("legacyconnector.mixins.json")) {
            String config = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(config.substring(config.indexOf("\"client\"")).contains("\"TextureAtlasNullNameMixin\""));
        }
    }
}
