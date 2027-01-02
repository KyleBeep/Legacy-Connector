package org.kylebeep.legacyconnector.core;

import java.util.function.Function;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;

/** Vanilla's map colour of a waterlogged block, also for a state without that property ({@code BlocksStateMapColorMixin}). */
public final class WaterloggedMapColor {
    private WaterloggedMapColor() {}

    public static Function<BlockState, MapColor> of(MapColor dry) {
        return state -> state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(BlockStateProperties.WATERLOGGED) ? MapColor.WATER : dry;
    }
}
