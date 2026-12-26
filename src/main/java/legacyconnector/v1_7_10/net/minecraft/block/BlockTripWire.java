package legacyconnector.v1_7_10.net.minecraft.block;

/** The tripwire string between two hooks (metadata: 1 powered, 2 suspended, 4 attached); RenderBlocks draws it (render type 30). */
public class BlockTripWire extends Block {
    public BlockTripWire(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    public BlockTripWire() {
        super(legacyconnector.v1_7_10.net.minecraft.block.material.Material.circuits);
        setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.15625F, 1.0F);
        setTickRandomly(true);
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public int getRenderBlockPass() {
        return 1;
    }

    @Override
    public int getRenderType() {
        return 30;
    }

    @Override
    public void setBlockBoundsBasedOnState(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        int meta = world.getBlockMetadata(x, y, z);
        boolean attached = (meta & 4) == 4;
        boolean suspended = (meta & 2) == 2;
        if (!suspended) setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.09375F, 1.0F);
        else if (!attached) setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.5F, 1.0F);
        else setBlockBounds(0.0F, 0.0625F, 0.0F, 1.0F, 0.15625F, 1.0F);
    }

    /** Whether the wire at a position connects towards {@code direction} (0-3): to a hook facing it or to wire in the same state. */
    public static boolean func_150139_a(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z, int meta, int direction) {
        int nx = x + legacyconnector.v1_7_10.net.minecraft.util.Direction.offsetX[direction];
        int nz = z + legacyconnector.v1_7_10.net.minecraft.util.Direction.offsetZ[direction];
        Block block = world.getBlock(nx, y, nz);
        boolean suspended = (meta & 2) == 2;
        if (block == legacyconnector.v1_7_10.net.minecraft.init.Blocks.tripwire_hook) {
            return (world.getBlockMetadata(nx, y, nz) & 3) == legacyconnector.v1_7_10.net.minecraft.util.Direction.rotateOpposite[direction];
        }
        if (block == legacyconnector.v1_7_10.net.minecraft.init.Blocks.tripwire || block instanceof BlockTripWire) {
            return suspended == ((world.getBlockMetadata(nx, y, nz) & 2) == 2);
        }
        return false;
    }

    /** One walks through it. */
    @Override
    public legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB getCollisionBoundingBoxFromPool(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z) {
        return null;
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.item.Item getItemDropped(int meta, java.util.Random random, int fortune) {
        return mcc$vanilla != null ? super.getItemDropped(meta, random, fortune) : legacyconnector.v1_7_10.net.minecraft.init.Items.string;
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.item.Item getItem(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z) {
        return mcc$vanilla != null ? super.getItem(world, x, y, z) : legacyconnector.v1_7_10.net.minecraft.init.Items.string;
    }

    /** A wire whose ground came or went (bit 2 no longer agrees) falls off. */
    @Override
    public void onNeighborBlockChange(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, Block neighbor) {
        if (mcc$vanilla != null) {
            super.onNeighborBlockChange(world, x, y, z, neighbor);
            return;
        }
        int meta = world.getBlockMetadata(x, y, z);
        if (((meta & 2) == 2) == legacyconnector.v1_7_10.net.minecraft.world.World.doesBlockHaveSolidTopSurface(world, x, y - 1, z)) {
            dropBlockAsItem(world, x, y, z, meta, 0);
            world.setBlockToAir(x, y, z);
        }
    }

    /** 1.7.10: bit 2 of the metadata says that nothing solid is under the wire; then the hooks at the ends of the line look at it. */
    @Override
    public void onBlockAdded(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z) {
        if (mcc$vanilla != null) {
            super.onBlockAdded(world, x, y, z);
            return;
        }
        int meta = legacyconnector.v1_7_10.net.minecraft.world.World.doesBlockHaveSolidTopSurface(world, x, y - 1, z) ? 0 : 2;
        world.setBlockMetadataWithNotify(x, y, z, meta, 3);
        mcc$tellHooks(world, x, y, z, meta);
    }

    /** A wire that goes away pulls the hooks once more, as if stepped on. */
    @Override
    public void breakBlock(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, Block block, int meta) {
        if (mcc$vanilla != null) super.breakBlock(world, x, y, z, block, meta);
        else mcc$tellHooks(world, x, y, z, meta | 1);
    }

    /** Cut with shears it is disarmed first (bit 8), so that the hooks do not give a signal. */
    @Override
    public void onBlockHarvested(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, int meta, legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player) {
        if (mcc$vanilla != null) {
            super.onBlockHarvested(world, x, y, z, meta, player);
            return;
        }
        var held = world.isRemote ? null : player.getCurrentEquippedItem();
        if (held != null && held.getItem() == legacyconnector.v1_7_10.net.minecraft.init.Items.shears) world.setBlockMetadataWithNotify(x, y, z, meta | 8, 4);
    }

    @Override
    public void onEntityCollidedWithBlock(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, legacyconnector.v1_7_10.net.minecraft.entity.Entity entity) {
        if (mcc$vanilla != null) super.onEntityCollidedWithBlock(world, x, y, z, entity);
        else if (!world.isRemote && (world.getBlockMetadata(x, y, z) & 1) != 1) mcc$look(world, x, y, z);
    }

    @Override
    public void updateTick(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, java.util.Random random) {
        if (mcc$vanilla != null) super.updateTick(world, x, y, z, random);
        else if (!world.isRemote && (world.getBlockMetadata(x, y, z) & 1) == 1) mcc$look(world, x, y, z);
    }

    /** {@code func_150140_e}: whether something stands in the wire now (bit 1); a change goes to the hooks, and it looks again after a while. */
    private void mcc$look(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z) {
        int meta = world.getBlockMetadata(x, y, z);
        boolean was = (meta & 1) == 1, pulled = false;
        for (Object found : world.getEntitiesWithinAABBExcludingEntity(null, legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB.getBoundingBox(
                x + minX, y + minY, z + minZ, x + maxX, y + maxY, z + maxZ))) {
            if (((legacyconnector.v1_7_10.net.minecraft.entity.Entity) found).doesEntityNotTriggerPressurePlate()) continue;
            pulled = true;
            break;
        }
        if (pulled != was) {
            meta = pulled ? meta | 1 : meta & ~1;
            world.setBlockMetadataWithNotify(x, y, z, meta, 3);
            mcc$tellHooks(world, x, y, z, meta);
        }
        if (pulled) world.scheduleBlockUpdate(x, y, z, this, tickRate(world));
    }

    /** {@code func_150138_a}: south and west along the game's own wire to a hook that faces this way; that hook looks at the whole line. */
    private void mcc$tellHooks(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, int meta) {
        for (int direction = 0; direction < 2; direction++) {
            for (int i = 1; i < 42; i++) {
                int nx = x + legacyconnector.v1_7_10.net.minecraft.util.Direction.offsetX[direction] * i;
                int nz = z + legacyconnector.v1_7_10.net.minecraft.util.Direction.offsetZ[direction] * i;
                Block block = world.getBlock(nx, y, nz);
                if (block == legacyconnector.v1_7_10.net.minecraft.init.Blocks.tripwire_hook) {
                    if ((world.getBlockMetadata(nx, y, nz) & 3) == legacyconnector.v1_7_10.net.minecraft.util.Direction.rotateOpposite[direction]) {
                        BlockTripWireHook.mcc$wireChanged(world, nx, y, nz, i, meta);
                    }
                    break;
                }
                if (block != legacyconnector.v1_7_10.net.minecraft.init.Blocks.tripwire) break;
            }
        }
    }
}
