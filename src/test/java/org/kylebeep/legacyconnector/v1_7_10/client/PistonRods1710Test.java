package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.BlockPistonExtension;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.RenderBlocks;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_7_10.net.minecraft.util.IIcon;
import legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.bridge.BlockAccessView;

/** #949: a mod piston's rods are blocks of render type 0 whose box follows the place, and its head is cleared by {@code func_150087_e}. */
class PistonRods1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static final IIcon ICON = new IIcon() {
        public int getIconWidth() { return 16; }
        public int getIconHeight() { return 16; }
        public float getMinU() { return 0; }
        public float getMaxU() { return 1; }
        public float getInterpolatedU(double u) { return (float) u / 16; }
        public float getMinV() { return 0; }
        public float getMaxV() { return 1; }
        public float getInterpolatedV(double v) { return (float) v / 16; }
        public String getIconName() { return "test:rod"; }
    };

    /** As More Pistons' rod: a thin bar reaching a quarter out of its place, that answers true to renderAsNormalBlock. */
    private static class Rod extends Block {
        Rod() {
            super(Material.circuits);
        }

        @Override
        public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
            setBlockBounds(0.375F, 0.375F, -0.25F, 0.625F, 0.625F, 0.75F);
        }

        @Override
        public boolean isOpaqueCube() {
            return false;
        }

        @Override
        public boolean renderAsNormalBlock() {
            return true;
        }

        @Override
        public IIcon getIcon(int side, int meta) {
            return ICON;
        }
    }

    private static BlockAccessView alone() {
        var getter = (BlockAndTintGetter) java.lang.reflect.Proxy.newProxyInstance(BlockAndTintGetter.class.getClassLoader(), new Class<?>[] {BlockAndTintGetter.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getBlockState" -> args[0].equals(BlockPos.ZERO) ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState();
                    case "getFluidState" -> Blocks.AIR.defaultBlockState().getFluidState();
                    case "getBrightness" -> 0;
                    case "getHeight" -> 384;
                    case "getMinBuildHeight" -> -64;
                    default -> null;
                });
        return BlockAccessView.shifted(getter, 0, 0);
    }

    private static List<BakedQuad> baked(java.util.function.Consumer<RenderBlocks> draw) {
        var renderer = new RenderBlocks(alone());
        Tessellator t = Tessellator.mcc$get$instance();
        BlockAccessView.mcc$clearWorldLights();
        RenderContext.Capture capture = RenderContext.beginCapture();
        try {
            t.startDrawingQuads();
            draw.accept(renderer);
            t.draw();
        } finally {
            t.mcc$reset();
            RenderContext.endCapture();
        }
        return IsbrhQuads.bake(capture, 0, 0, 0, null);
    }

    /** The smallest and largest of each coordinate over all the quads. */
    private static float[] box(List<BakedQuad> quads) {
        float[] box = {9, 9, 9, -9, -9, -9};
        for (var quad : quads) {
            int[] data = quad.getVertices();
            for (int corner = 0; corner < 4; corner++) {
                for (int axis = 0; axis < 3; axis++) {
                    float at = Float.intBitsToFloat(data[corner * (data.length / 4) + axis]);
                    box[axis] = Math.min(box[axis], at);
                    box[3 + axis] = Math.max(box[3 + axis], at);
                }
            }
        }
        return box;
    }

    @Test
    void theRodIsDrawnByItsPlaceNotAsACube() {
        Block rod = new Rod();
        var handler = VanillaBlockRenderers.forBlock(rod, 0);
        assertNotNull(handler);
        var quads = baked(renderer -> handler.renderWorldBlock(renderer.blockAccess, 0, 0, 0, rod, 0, renderer));
        assertEquals(6, quads.size());
        assertArrayEquals(new float[] {0.375F, 0.375F, -0.25F, 0.625F, 0.625F, 0.75F}, box(quads), 0.001F);
    }

    @Test
    void aSolidCubeKeepsItsModel() {
        Block cube = new Rod() {
            @Override
            public boolean isOpaqueCube() {
                return true;
            }
        };
        assertFalse(VanillaBlockRenderers.worldBounds(cube));
    }

    /** The head in the chunk: a plate a quarter thick with both its large faces, and the four sides of its arm. */
    @Test
    void theHeadHasItsPlateAndItsArm() {
        var head = new BlockPistonExtension();
        var quads = baked(renderer -> {
            renderer.setOverrideBlockTexture(ICON);
            renderer.renderBlockByRenderType(head, 0, 0, 0);
        });
        assertEquals(10, quads.size());
        int large = 0;
        for (var quad : quads) {
            float[] box = box(List.of(quad));
            if (box[3] - box[0] > 0.99F && box[5] - box[2] > 0.99F) large++;
        }
        // the metadata of the place reads 0 here: the head faces down
        assertEquals(2, large);
    }

    @Test
    void theHeadTextureIsClearedByItsLegacyName() {
        var head = new BlockPistonExtension();
        head.func_150086_a(ICON);
        assertSame(ICON, head.getIcon(1, 1));
        head.func_150087_e();
        assertNull(head.field_150088_a);
        head.func_150086_a(ICON);
        head.clearHeadTexture();
        assertNull(head.field_150088_a);
    }
}
