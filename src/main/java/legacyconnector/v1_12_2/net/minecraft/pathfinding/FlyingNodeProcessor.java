package legacyconnector.v1_12_2.net.minecraft.pathfinding;

import java.util.LinkedHashSet;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;

/** The 1.12 flying node processor: paths through the air (and water), also straight up, down and across the diagonals. */
public class FlyingNodeProcessor extends WalkNodeProcessor {
    public FlyingNodeProcessor() {
    }

    @Override
    public PathPoint getStart() {
        int y;
        if (getCanSwim() && entity.isInWater()) {
            y = (int) entity.getEntityBoundingBox().minY;
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(MathHelper.floor(entity.mcc$x()), y, MathHelper.floor(entity.mcc$z()));
            for (Block block = blockaccess.getBlockState(pos).getBlock(); block == Blocks.FLOWING_WATER || block == Blocks.WATER;
                    block = blockaccess.getBlockState(pos).getBlock()) {
                ++y;
                pos.setPos(MathHelper.floor(entity.mcc$x()), y, MathHelper.floor(entity.mcc$z()));
            }
        } else {
            y = MathHelper.floor(entity.getEntityBoundingBox().minY + 0.5D);
        }
        BlockPos at = new BlockPos(entity);
        if (entity.getPathPriority(mcc$typeFor(at.getX(), y, at.getZ())) < 0.0F) {
            AxisAlignedBB bb = entity.getEntityBoundingBox();
            Set<BlockPos> corners = new LinkedHashSet<>();
            corners.add(new BlockPos(bb.minX, y, bb.minZ));
            corners.add(new BlockPos(bb.minX, y, bb.maxZ));
            corners.add(new BlockPos(bb.maxX, y, bb.minZ));
            corners.add(new BlockPos(bb.maxX, y, bb.maxZ));
            for (BlockPos corner : corners) {
                if (entity.getPathPriority(mcc$typeFor(corner.getX(), corner.getY(), corner.getZ())) >= 0.0F) {
                    return super.openPoint(corner.getX(), corner.getY(), corner.getZ());
                }
            }
        }
        return super.openPoint(at.getX(), y, at.getZ());
    }

    private PathNodeType mcc$typeFor(int x, int y, int z) {
        return getPathNodeType(blockaccess, x, y, z, entity, entitySizeX, entitySizeY, entitySizeZ, getCanOpenDoors(), getCanEnterDoors());
    }

    @Override
    public PathPoint getPathPointToCoords(double x, double y, double z) {
        return super.openPoint(MathHelper.floor(x), MathHelper.floor(y), MathHelper.floor(z));
    }

    @Override
    public int findPathOptions(PathPoint[] pathOptions, PathPoint currentPoint, PathPoint targetPoint, float maxDistance) {
        int px = currentPoint.x, py = currentPoint.y, pz = currentPoint.z;
        PathPoint south = openPoint(px, py, pz + 1);
        PathPoint west = openPoint(px - 1, py, pz);
        PathPoint east = openPoint(px + 1, py, pz);
        PathPoint north = openPoint(px, py, pz - 1);
        PathPoint up = openPoint(px, py + 1, pz);
        PathPoint down = openPoint(px, py - 1, pz);
        int i = 0;
        for (PathPoint p : new PathPoint[] {south, west, east, north, up, down}) {
            i = mcc$add(pathOptions, i, p, targetPoint, maxDistance);
        }
        // a diagonal is tried past a neighbour that is not there or costs something, as 1.12.2 asked it
        boolean n = north == null || north.costMalus != 0.0F;
        boolean s = south == null || south.costMalus != 0.0F;
        boolean e = east == null || east.costMalus != 0.0F;
        boolean w = west == null || west.costMalus != 0.0F;
        boolean u = up == null || up.costMalus != 0.0F;
        boolean d = down == null || down.costMalus != 0.0F;
        if (n && w) i = mcc$add(pathOptions, i, openPoint(px - 1, py, pz - 1), targetPoint, maxDistance);
        if (n && e) i = mcc$add(pathOptions, i, openPoint(px + 1, py, pz - 1), targetPoint, maxDistance);
        if (s && w) i = mcc$add(pathOptions, i, openPoint(px - 1, py, pz + 1), targetPoint, maxDistance);
        if (s && e) i = mcc$add(pathOptions, i, openPoint(px + 1, py, pz + 1), targetPoint, maxDistance);
        if (n && u) i = mcc$add(pathOptions, i, openPoint(px, py + 1, pz - 1), targetPoint, maxDistance);
        if (s && u) i = mcc$add(pathOptions, i, openPoint(px, py + 1, pz + 1), targetPoint, maxDistance);
        if (e && u) i = mcc$add(pathOptions, i, openPoint(px + 1, py + 1, pz), targetPoint, maxDistance);
        if (w && u) i = mcc$add(pathOptions, i, openPoint(px - 1, py + 1, pz), targetPoint, maxDistance);
        if (n && d) i = mcc$add(pathOptions, i, openPoint(px, py - 1, pz - 1), targetPoint, maxDistance);
        if (s && d) i = mcc$add(pathOptions, i, openPoint(px, py - 1, pz + 1), targetPoint, maxDistance);
        if (e && d) i = mcc$add(pathOptions, i, openPoint(px + 1, py - 1, pz), targetPoint, maxDistance);
        if (w && d) i = mcc$add(pathOptions, i, openPoint(px - 1, py - 1, pz), targetPoint, maxDistance);
        return i;
    }

    private static int mcc$add(PathPoint[] options, int i, PathPoint p, PathPoint target, float maxDistance) {
        if (p != null && !p.visited && p.distanceTo(target) < maxDistance) options[i++] = p;
        return i;
    }

    /** A place a flying mob may be at, with what it costs; null where its path priority forbids it. */
    @Override
    protected PathPoint openPoint(int x, int y, int z) {
        PathNodeType type = mcc$typeFor(x, y, z);
        float priority = entity.getPathPriority(type);
        if (!(priority >= 0.0F)) return null;
        PathPoint point = super.openPoint(x, y, z);
        point.nodeType = type;
        point.costMalus = Math.max(point.costMalus, priority);
        if (type == PathNodeType.WALKABLE) ++point.costMalus;
        return point;
    }

    @Override
    public PathNodeType getPathNodeType(IBlockAccess access, int x, int y, int z) {
        PathNodeType type = getPathNodeTypeRaw(access, x, y, z);
        if (type == PathNodeType.OPEN && y >= 1) {
            Block under = access.getBlockState(new BlockPos(x, y - 1, z)).getBlock();
            type = mcc$over(getPathNodeTypeRaw(access, x, y - 1, z), under == Blocks.MAGMA);
        }
        return checkNeighborBlocks(access, x, y, z, type);
    }

    /** What the air above a block of this kind is to a flying mob. */
    static PathNodeType mcc$over(PathNodeType below, boolean magma) {
        if (below == PathNodeType.DAMAGE_FIRE || magma || below == PathNodeType.LAVA) return PathNodeType.DAMAGE_FIRE;
        if (below == PathNodeType.DAMAGE_CACTUS || below == PathNodeType.DAMAGE_OTHER) return below;
        return below == PathNodeType.WALKABLE || below == PathNodeType.OPEN || below == PathNodeType.WATER ? PathNodeType.OPEN : PathNodeType.WALKABLE;
    }
}
