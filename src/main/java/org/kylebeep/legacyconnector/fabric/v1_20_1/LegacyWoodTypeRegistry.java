package org.kylebeep.legacyconnector.fabric.v1_20_1;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;

/** Fabric API 1.20.1's {@code WoodTypeRegistry}, as {@link LegacyBlockSetTypeRegistry}. */
public final class LegacyWoodTypeRegistry {
    private LegacyWoodTypeRegistry() {}

    public static WoodType register(ResourceLocation id, BlockSetType setType) {
        return WoodType.register(new WoodType(id.toString(), setType));
    }
}
