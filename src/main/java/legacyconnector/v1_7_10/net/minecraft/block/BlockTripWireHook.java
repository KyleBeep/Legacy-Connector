package legacyconnector.v1_7_10.net.minecraft.block;

/**
 * Generated shell of the 1.7.10 class {@code net.minecraft.block.BlockTripWireHook}: correct type hierarchy for {@code instanceof} checks and
 * subclassing, legacy constructors, inherited default behaviour. Vanilla-specific logic is not ported yet.
 * Regenerate with tools/gen_vanilla_shims.py; replace with a hand-written class to add behaviour.
 */
public class BlockTripWireHook extends legacyconnector.v1_7_10.net.minecraft.block.Block {
    public BlockTripWireHook(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    protected BlockTripWireHook(legacyconnector.v1_7_10.net.minecraft.block.material.Material material) {
        super(material);
        setCreativeTab(legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs.tabRedstone);
        setTickRandomly(true);
    }

    public BlockTripWireHook() {
        this(legacyconnector.v1_7_10.net.minecraft.block.material.Material.circuits);
    }

    /** 1.7.10: the hook hangs on the wall behind the clicked side when that block is a normal cube (0 south, 1 west, 2 north, 3 east). */
    @Override
    public int onBlockPlaced(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ, int meta) {
        int result = 0;
        if (side == 2 && world.getBlock(x, y, z + 1).isNormalCube()) result = 2;
        if (side == 3 && world.getBlock(x, y, z - 1).isNormalCube()) result = 0;
        if (side == 4 && world.getBlock(x + 1, y, z).isNormalCube()) result = 1;
        if (side == 5 && world.getBlock(x - 1, y, z).isNormalCube()) result = 3;
        return result;
    }

    /**
     * {@code func_150136_a} as a mod's wire calls it: the game's hook looks along its line because the wire {@code wireAt} blocks away has the metadata
     * {@code wireMeta} now (1 pulled, 2 nothing solid under it, 4 attached, 8 disarmed). 1.7.10 took the wire at that place for what it says, whatever block
     * it is, so the line is connected; ten ticks later the hook looks again by itself, does not know the mod's block, and lets go. That second look is the
     * modern hook's own tick. The modern hook is not asked for the first one: it would write the game's wire in the place of the mod's.
     */
    static void mcc$wireChanged(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, int wireAt, int wireMeta) {
        int meta = world.getBlockMetadata(x, y, z), direction = meta & 3;
        boolean wasAttached = (meta & 4) != 0, wasPowered = (meta & 8) != 0, attached = true, powered = false;
        boolean hangs = !world.isSideSolid(x, y - 1, z, legacyconnector.v1_7_10.net.minecraftforge.common.util.ForgeDirection.UP);
        int dx = legacyconnector.v1_7_10.net.minecraft.util.Direction.offsetX[direction], dz = legacyconnector.v1_7_10.net.minecraft.util.Direction.offsetZ[direction];
        int back = legacyconnector.v1_7_10.net.minecraft.util.Direction.rotateOpposite[direction], end = 0;
        int[] line = new int[42];
        for (int i = 1; i < 42; i++) {
            Block block = world.getBlock(x + dx * i, y, z + dz * i);
            if (block == legacyconnector.v1_7_10.net.minecraft.init.Blocks.tripwire_hook) {
                if ((world.getBlockMetadata(x + dx * i, y, z + dz * i) & 3) == back) end = i;
                break;
            }
            if (block != legacyconnector.v1_7_10.net.minecraft.init.Blocks.tripwire && i != wireAt) {
                line[i] = -1;
                attached = false;
                continue;
            }
            int wire = line[i] = i == wireAt ? wireMeta : world.getBlockMetadata(x + dx * i, y, z + dz * i);
            boolean armed = (wire & 8) == 0;
            powered |= armed && (wire & 1) != 0;
            if (i == wireAt) {
                attached &= armed && ((wire & 2) != 0) == hangs; // the game's own wire has no such bit any more
                world.scheduleBlockUpdate(x, y, z, legacyconnector.v1_7_10.net.minecraft.init.Blocks.tripwire_hook, 10);
            }
        }
        attached &= end > 1;
        powered &= attached;
        int bits = (attached ? 4 : 0) | (powered ? 8 : 0);
        if (end > 0) {
            int fx = x + dx * end, fz = z + dz * end;
            world.setBlockMetadataWithNotify(fx, y, fz, back | bits, 3);
            mcc$tellAround(world, fx, y, fz, back);
            mcc$sound(world, fx, y, fz, attached, powered, wasAttached, wasPowered);
        }
        mcc$sound(world, x, y, z, attached, powered, wasAttached, wasPowered);
        world.setBlockMetadataWithNotify(x, y, z, direction | bits, 3);
        mcc$tellAround(world, x, y, z, direction);
        if (wasAttached == attached) return;
        for (int i = 1; i < end; i++) {
            if (line[i] >= 0) world.setBlockMetadataWithNotify(x + dx * i, y, z + dz * i, attached ? line[i] | 4 : line[i] & ~4, 3);
        }
    }

    /** {@code func_150134_a}: the blocks around the hook and around the block it hangs on. */
    private static void mcc$tellAround(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, int direction) {
        Block hook = legacyconnector.v1_7_10.net.minecraft.init.Blocks.tripwire_hook;
        world.notifyBlocksOfNeighborChange(x, y, z, hook);
        world.notifyBlocksOfNeighborChange(x - legacyconnector.v1_7_10.net.minecraft.util.Direction.offsetX[direction], y,
                z - legacyconnector.v1_7_10.net.minecraft.util.Direction.offsetZ[direction], hook);
    }

    /** {@code func_150135_a}. */
    private static void mcc$sound(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, boolean attached, boolean powered, boolean wasAttached, boolean wasPowered) {
        if (powered && !wasPowered) world.playSoundEffect(x + 0.5D, y + 0.1D, z + 0.5D, "random.click", 0.4F, 0.6F);
        else if (!powered && wasPowered) world.playSoundEffect(x + 0.5D, y + 0.1D, z + 0.5D, "random.click", 0.4F, 0.5F);
        else if (attached && !wasAttached) world.playSoundEffect(x + 0.5D, y + 0.1D, z + 0.5D, "random.click", 0.4F, 0.7F);
        else if (!attached && wasAttached) world.playSoundEffect(x + 0.5D, y + 0.1D, z + 0.5D, "random.bowhit", 0.4F, 1.2F / (world.rand.nextFloat() * 0.2F + 0.9F));
    }
}
