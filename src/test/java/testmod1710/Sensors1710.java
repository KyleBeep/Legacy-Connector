package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.block.BlockBrewingStand;
import legacyconnector.v1_7_10.net.minecraft.block.BlockDaylightDetector;
import legacyconnector.v1_7_10.net.minecraft.block.BlockEndPortalFrame;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A mod's own blocks of vanilla kinds that something else reads: they add nothing, what they answer is inherited. */
public final class Sensors1710 {
    private Sensors1710() {}

    public static class Stand extends BlockBrewingStand {}

    public static class Frame extends BlockEndPortalFrame {}

    public static class Daylight extends BlockDaylightDetector {
        public int asked;

        @Override
        public void func_149957_e(World world, int x, int y, int z) {
            asked++;
        }
    }
}
