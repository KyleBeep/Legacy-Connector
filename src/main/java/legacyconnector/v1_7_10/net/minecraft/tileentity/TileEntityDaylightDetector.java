package legacyconnector.v1_7_10.net.minecraft.tileentity;

/**
 * The daylight sensor's tile entity: every 20 ticks it asks its block to update its power. The game's own sensor has the modern block entity, whose
 * view has nothing to do (mods test {@code instanceof TileEntityDaylightDetector}).
 */
public class TileEntityDaylightDetector extends TileEntity {
    @Override
    public void updateEntity() {
        if (worldObj == null || worldObj.isRemote || worldObj.getTotalWorldTime() % 20L != 0L) return;
        blockType = getBlockType();
        if (blockType instanceof legacyconnector.v1_7_10.net.minecraft.block.BlockDaylightDetector sensor) sensor.func_149957_e(worldObj, xCoord, yCoord, zCoord);
    }
}
