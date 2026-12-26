package legacyconnector.v1_7_10.net.minecraft.block;

/**
 * The 1.7.10 class {@code net.minecraft.block.BlockDaylightDetector} (hand-written: do not regenerate). A mod's sensor that extends it lives by
 * these methods: the slab, the tile entity that has the power worked out again every 20 ticks, and the metadata, which is the signal. The game's
 * own sensor is the modern block.
 */
public class BlockDaylightDetector extends legacyconnector.v1_7_10.net.minecraft.block.BlockContainer {
    public BlockDaylightDetector(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    protected BlockDaylightDetector(legacyconnector.v1_7_10.net.minecraft.block.material.Material material) {
        super(material);
    }

    public BlockDaylightDetector() {
        this(legacyconnector.v1_7_10.net.minecraft.block.material.Material.wood);
        setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.375F, 1.0F);
        setCreativeTab(legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs.tabRedstone);
    }

    @Override
    public void setBlockBoundsBasedOnState(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        if (mcc$vanilla != null) super.setBlockBoundsBasedOnState(world, x, y, z);
        else setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.375F, 1.0F);
    }

    @Override
    public boolean canProvidePower() {
        return mcc$vanilla == null || super.canProvidePower();
    }

    @Override
    public int isProvidingWeakPower(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z, int side) {
        return mcc$vanilla != null ? super.isProvidingWeakPower(world, x, y, z, side) : world.getBlockMetadata(x, y, z);
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity createNewTileEntity(legacyconnector.v1_7_10.net.minecraft.world.World world, int meta) {
        return new legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityDaylightDetector();
    }

    /** Works out the power from the sky light and the height of the sun, and stores it as the metadata. */
    public void func_149957_e(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z) {
        if (mcc$vanilla != null || legacyconnector.v1_7_10.net.minecraft.world.World.mcc$get$provider(world).hasNoSky) return;
        int sky = world.getSavedLightValue(legacyconnector.v1_7_10.net.minecraft.world.EnumSkyBlock.Sky, x, y, z)
                - legacyconnector.v1_7_10.net.minecraft.world.World.mcc$get$skylightSubtracted(world);
        int power = mcc$power(sky, world.getCelestialAngleRadians(1.0F));
        if (world.getBlockMetadata(x, y, z) != power) world.setBlockMetadataWithNotify(x, y, z, power, 3);
    }

    /** The signal, 0 to 15, for that much sky light with the sun at that angle (0 at noon), which is drawn a fifth of the way to noon. */
    static int mcc$power(int sky, float angle) {
        angle += ((angle < (float) Math.PI ? 0.0F : (float) Math.PI * 2.0F) - angle) * 0.2F;
        return Math.max(0, Math.min(15, Math.round(sky * legacyconnector.v1_7_10.net.minecraft.util.MathHelper.cos(angle))));
    }
}
