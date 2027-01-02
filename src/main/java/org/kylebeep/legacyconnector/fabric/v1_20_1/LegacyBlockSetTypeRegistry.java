package org.kylebeep.legacyconnector.fabric.v1_20_1;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.BlockSetType;

/** Fabric API 1.20.1's {@code BlockSetTypeRegistry} (1.21 has only the builder): the types it made are vanilla's own. */
public final class LegacyBlockSetTypeRegistry {
    private LegacyBlockSetTypeRegistry() {}

    public static BlockSetType registerWood(ResourceLocation id) {
        return BlockSetType.register(new BlockSetType(id.toString()));
    }
}
