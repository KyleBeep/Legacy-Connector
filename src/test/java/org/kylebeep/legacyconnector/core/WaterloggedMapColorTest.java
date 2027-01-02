package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A copy of the barrier's properties carries its colour function onto a block that has no waterlogged property. */
class WaterloggedMapColorTest {
    @BeforeAll
    static void boot() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void aStateWithoutTheProperty() {
        var colour = WaterloggedMapColor.of(MapColor.NONE);
        assertEquals(MapColor.NONE, colour.apply(Blocks.STONE.defaultBlockState()));
        assertEquals(MapColor.NONE, colour.apply(Blocks.BARRIER.defaultBlockState()));
        assertEquals(MapColor.WATER, colour.apply(Blocks.BARRIER.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true)));
    }
}
