package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.mixin.MutableEntityRenderersMixin;

class MutableEntityRenderersMixinTest {
    @Test
    @SuppressWarnings("unchecked")
    void aModChangesTheRenderersAfterAReload() throws Exception {
        var handler = MutableEntityRenderersMixin.class.getDeclaredMethod("lc$mutable", Map.class);
        handler.setAccessible(true);
        var mixin = new MutableEntityRenderersMixin() {};
        var renderers = (Map<Object, Object>) handler.invoke(mixin, Map.of("pig", 1));
        renderers.clear();
        renderers.put("cow", null);
        assertEquals(1, renderers.size());
        // the injection's target is still vanilla's
        net.minecraft.client.renderer.entity.EntityRenderers.class.getDeclaredMethod("createEntityRenderers",
                net.minecraft.client.renderer.entity.EntityRendererProvider.Context.class);
        assertTrue(Files.readString(Path.of("src/main/resources/legacyconnector.mixins.json")).contains("\"MutableEntityRenderersMixin\""));
    }
}
