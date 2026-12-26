package legacyconnector.v1_7_10.net.minecraft.block;

/** 1.7.10's redstone wire. The game's own runs on the modern dust; for a mod's wire that extends this class the methods do what 1.7.10's bytecode does. */
public class BlockRedstoneWire extends legacyconnector.v1_7_10.net.minecraft.block.Block {
    /**
     * Vanilla's first declared field ({@code field_150181_a}, 1.5.2 {@code wiresProvidePower}); RedLogic reads it as {@code getDeclaredFields()[0]} and asserts its
     * type. Keep it first.
     */
    private boolean wiresProvidePower = true;

    public BlockRedstoneWire(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    protected BlockRedstoneWire(legacyconnector.v1_7_10.net.minecraft.block.material.Material material) {
        super(material);
    }

    public BlockRedstoneWire() {
        this(legacyconnector.v1_7_10.net.minecraft.block.material.Material.circuits);
        setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.0625F, 1.0F);
    }

    public legacyconnector.v1_7_10.net.minecraft.util.IIcon redstoneCrossIcon, redstoneLineIcon, redstoneCrossOverlayIcon, redstoneLineOverlayIcon;

    @Override
    public void registerBlockIcons(legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.IIconRegister register) {
        redstoneCrossIcon = register.registerIcon(getTextureName() + "_cross");
        redstoneLineIcon = register.registerIcon(getTextureName() + "_line");
        redstoneCrossOverlayIcon = register.registerIcon(getTextureName() + "_cross_overlay");
        redstoneLineOverlayIcon = register.registerIcon(getTextureName() + "_line_overlay");
        blockIcon = redstoneCrossIcon;
    }

    /** The wire's icons by part ("cross", "line", "cross_overlay", "line_overlay"), from the vanilla wire. */
    public static legacyconnector.v1_7_10.net.minecraft.util.IIcon getRedstoneWireIcon(String part) {
        BlockRedstoneWire wire = legacyconnector.v1_7_10.net.minecraft.init.Blocks.redstone_wire;
        legacyconnector.v1_7_10.net.minecraft.util.IIcon icon = switch (part) {
            case "cross" -> wire.redstoneCrossIcon;
            case "line" -> wire.redstoneLineIcon;
            case "cross_overlay" -> wire.redstoneCrossOverlayIcon;
            case "line_overlay" -> wire.redstoneLineOverlayIcon;
            default -> null;
        };
        if (icon != null) return icon;
        return switch (part) {
            case "cross", "line", "cross_overlay", "line_overlay" -> mcc$vanillaIcon("redstone_dust_" + part);
            default -> null;
        };
    }

    /** Whether power from the wire reaches the block there: also a powered repeater that points that way. */
    public static boolean func_150176_g(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z, int direction) {
        if (isPowerProviderOrWire(world, x, y, z, direction)) return true;
        return world.getBlock(x, y, z) == legacyconnector.v1_7_10.net.minecraft.init.Blocks.powered_repeater && direction == (world.getBlockMetadata(x, y, z) & 3);
    }

    /** Whether the wire at a neighbour position connects to it: wire, a diode facing the wire, or any power source. */
    public static boolean isPowerProviderOrWire(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z, int direction) {
        Block block = world.getBlock(x, y, z);
        if (block == legacyconnector.v1_7_10.net.minecraft.init.Blocks.redstone_wire) return true;
        if (block == legacyconnector.v1_7_10.net.minecraft.init.Blocks.unpowered_repeater || block == legacyconnector.v1_7_10.net.minecraft.init.Blocks.powered_repeater) {
            int meta = world.getBlockMetadata(x, y, z);
            return direction == (meta & 3) || direction == legacyconnector.v1_7_10.net.minecraft.util.Direction.rotateOpposite[meta & 3];
        }
        return block.canConnectRedstone(world, x, y, z, direction);
    }

    /** Dust in the colour of the wire while it carries power. */
    @Override
    public void randomDisplayTick(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, java.util.Random random) {
        if (mcc$vanilla != null) {
            super.randomDisplayTick(world, x, y, z, random); // the game's own block shows its own
            return;
        }
        int power = world.getBlockMetadata(x, y, z);
        if (power <= 0) return;
        double px = x + 0.5D + (random.nextFloat() - 0.5D) * 0.2D;
        double py = y + 0.0625F;
        double pz = z + 0.5D + (random.nextFloat() - 0.5D) * 0.2D;
        float f = power / 15.0F;
        float red = f * 0.6F + 0.4F;
        float green = Math.max(0.0F, f * f * 0.7F - 0.5F);
        float blue = Math.max(0.0F, f * f * 0.6F - 0.7F);
        world.spawnParticle("reddust", px, py, pz, red, green, blue);
    }

    /** 1.7.10: a placed wire takes its power, then tells the blocks above and below and the wires it can connect to. */
    @Override
    public void onBlockAdded(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z) {
        super.onBlockAdded(world, x, y, z);
        if (mcc$vanilla != null || world.isRemote) return;
        mcc$updatePower(world, x, y, z);
        world.notifyBlocksOfNeighborChange(x, y + 1, z, this);
        world.notifyBlocksOfNeighborChange(x, y - 1, z, this);
        mcc$tellWires(world, x, y, z);
    }

    /** The wires that can be connected to this place: beside it, one up over a full block, one down past an open one. */
    private void mcc$tellWires(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z) {
        for (int[] side : MCC$SIDES) mcc$tellWire(world, x + side[0], y, z + side[1]);
        for (int[] side : MCC$SIDES) {
            int nx = x + side[0], nz = z + side[1];
            mcc$tellWire(world, nx, world.getBlock(nx, y, nz).isNormalCube() ? y + 1 : y - 1, nz);
        }
    }

    private static final int[][] MCC$SIDES = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

    /** {@code func_150177_e}: works the wire's power out again and, when it changed, tells the blocks around it and around its neighbours. */
    private void mcc$updatePower(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z) {
        int old = world.getBlockMetadata(x, y, z);
        int source;
        wiresProvidePower = false; // wires of this kind do not power each other through the blocks around them
        try {
            source = world.getStrongestIndirectPower(x, y, z);
        } finally {
            wiresProvidePower = true;
        }
        int power = mcc$stronger(world, x, y, z, 0);
        if (source > 0 && source > power - 1) power = source;
        int wires = 0;
        boolean open = !world.getBlock(x, y + 1, z).isNormalCube();
        for (int[] side : MCC$SIDES) {
            int nx = x + side[0], nz = z + side[1];
            wires = mcc$stronger(world, nx, y, nz, wires);
            if (!world.getBlock(nx, y, nz).isNormalCube()) wires = mcc$stronger(world, nx, y - 1, nz, wires);
            else if (open) wires = mcc$stronger(world, nx, y + 1, nz, wires);
        }
        power = wires > power ? wires - 1 : Math.max(0, power - 1);
        if (source > power - 1) power = source;
        if (power == old) return;
        world.setBlockMetadataWithNotify(x, y, z, power, 2);
        // a set, as in the original: its order is the order of the calls
        var around = new java.util.HashSet<legacyconnector.v1_7_10.net.minecraft.world.ChunkPosition>();
        around.add(new legacyconnector.v1_7_10.net.minecraft.world.ChunkPosition(x, y, z));
        for (int[] d : new int[][] {{-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}}) {
            around.add(new legacyconnector.v1_7_10.net.minecraft.world.ChunkPosition(x + d[0], y + d[1], z + d[2]));
        }
        for (var at : around) world.notifyBlocksOfNeighborChange(at.chunkPosX, at.chunkPosY, at.chunkPosZ, this);
    }

    /** {@code func_150178_a}: the power of a wire of this kind there, if it is more than {@code power}. */
    private int mcc$stronger(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, int power) {
        return world.getBlock(x, y, z) == this ? Math.max(power, world.getBlockMetadata(x, y, z)) : power;
    }

    /** {@code func_150172_m}: a wire of this kind there tells its neighbours and theirs. */
    private void mcc$tellWire(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z) {
        if (world.getBlock(x, y, z) != this) return;
        world.notifyBlocksOfNeighborChange(x, y, z, this);
        for (int[] side : MCC$SIDES) world.notifyBlocksOfNeighborChange(x + side[0], y, z + side[1], this);
        world.notifyBlocksOfNeighborChange(x, y - 1, z, this);
        world.notifyBlocksOfNeighborChange(x, y + 1, z, this);
    }

    /** 1.7.10: the wire tells every side that it is gone, then the wires that were connected to it. */
    @Override
    public void breakBlock(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, Block block, int meta) {
        super.breakBlock(world, x, y, z, block, meta);
        if (mcc$vanilla != null || world.isRemote) return;
        for (int[] d : new int[][] {{0, 1, 0}, {0, -1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}}) world.notifyBlocksOfNeighborChange(x + d[0], y + d[1], z + d[2], this);
        mcc$updatePower(world, x, y, z);
        mcc$tellWires(world, x, y, z);
    }

    /** 1.7.10: a wire whose floor is gone drops; any other works its power out again. */
    @Override
    public void onNeighborBlockChange(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, Block neighbor) {
        if (mcc$vanilla == null && !world.isRemote) {
            if (canPlaceBlockAt(world, x, y, z)) {
                mcc$updatePower(world, x, y, z);
            } else {
                dropBlockAsItem(world, x, y, z, 0, 0);
                world.setBlockToAir(x, y, z);
            }
        }
        super.onNeighborBlockChange(world, x, y, z, neighbor);
    }

    @Override
    public boolean canPlaceBlockAt(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z) {
        if (mcc$vanilla != null) return super.canPlaceBlockAt(world, x, y, z);
        return legacyconnector.v1_7_10.net.minecraft.world.World.doesBlockHaveSolidTopSurface(world, x, y - 1, z)
                || world.getBlock(x, y - 1, z) == legacyconnector.v1_7_10.net.minecraft.init.Blocks.glowstone;
    }

    @Override
    public boolean canProvidePower() {
        return mcc$vanilla != null ? super.canProvidePower() : wiresProvidePower;
    }

    @Override
    public int isProvidingStrongPower(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z, int side) {
        if (mcc$vanilla != null) return super.isProvidingStrongPower(world, x, y, z, side);
        return wiresProvidePower ? isProvidingWeakPower(world, x, y, z, side) : 0;
    }

    /** The block below always gets the power; a block beside the wire when the wire is a line towards it, or a dot. */
    @Override
    public int isProvidingWeakPower(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z, int side) {
        if (mcc$vanilla != null) return super.isProvidingWeakPower(world, x, y, z, side);
        if (!wiresProvidePower) return 0;
        int power = world.getBlockMetadata(x, y, z);
        if (power == 0 || side == 1) return power;
        boolean open = !world.getBlock(x, y + 1, z).isNormalCube();
        boolean west = mcc$leads(world, x - 1, y, z, 1, open), east = mcc$leads(world, x + 1, y, z, 3, open);
        boolean north = mcc$leads(world, x, y, z - 1, 2, open), south = mcc$leads(world, x, y, z + 1, 0, open);
        boolean on = switch (side) {
            case 2 -> north && !west && !east;
            case 3 -> south && !west && !east;
            case 4 -> west && !north && !south;
            case 5 -> east && !north && !south;
            default -> false;
        };
        return on || side >= 2 && side <= 5 && !north && !east && !west && !south ? power : 0;
    }

    /** Whether the wire runs on to that side: at its height, one down past an open block, or one up over a full one. */
    private static boolean mcc$leads(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z, int direction, boolean open) {
        if (func_150176_g(world, x, y, z, direction)) return true;
        return world.getBlock(x, y, z).isNormalCube() ? open && func_150176_g(world, x, y + 1, z, -1) : func_150176_g(world, x, y - 1, z, -1);
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB getCollisionBoundingBoxFromPool(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z) {
        return null;
    }

    @Override
    public int colorMultiplier(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        return 0x800000;
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.item.Item getItemDropped(int meta, java.util.Random random, int fortune) {
        return legacyconnector.v1_7_10.net.minecraft.init.Items.redstone;
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.item.Item getItem(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z) {
        return legacyconnector.v1_7_10.net.minecraft.init.Items.redstone;
    }
}
