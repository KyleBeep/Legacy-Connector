package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class LateSignsTest {
    private static ModelLayerLocation layer(String path, String layer) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("some_mod", path), layer);
    }

    @Test
    void aSignLayerNobodyDefinedHasTheSignsBoxes() {
        assertDoesNotThrow(() -> LateSigns.layer(layer("sign/bloodshroom", "main")).bakeRoot().getChild("stick"));
        assertDoesNotThrow(() -> LateSigns.layer(layer("hanging_sign/bloodshroom", "main")).bakeRoot().getChild("board"));
    }

    @Test
    void anyOtherMissingLayerStaysMissing() {
        assertNull(LateSigns.layer(layer("golem", "main")));
        assertNull(LateSigns.layer(layer("sign/bloodshroom", "outer")));
    }
}
