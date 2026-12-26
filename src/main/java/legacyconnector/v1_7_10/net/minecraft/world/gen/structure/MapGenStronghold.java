package legacyconnector.v1_7_10.net.minecraft.world.gen.structure;

/**
 * The stronghold generator. The modern overworld has strongholds already; for dimensions that create one this places none. A mod's own generator that
 * extends it and says where gets 1.7.10's strongholds.
 */
public class MapGenStronghold extends MapGenStructure {
    public MapGenStronghold() {
    }

    @Override
    public String getStructureName() {
        return "Stronghold";
    }

    @Override
    protected boolean canSpawnStructureAtCoords(int x, int z) {
        return false;
    }

    @Override
    protected StructureStart getStructureStart(int x, int z) {
        if (getClass() == MapGenStronghold.class) return null; // the modern game's strongholds
        Start start = new Start(this.worldObj, this.rand, x, z);
        while (start.getComponents().isEmpty() || ((StructureStrongholdPieces.Stairs2) start.getComponents().get(0)).strongholdPortalRoom == null) {
            start = new Start(this.worldObj, this.rand, x, z);
        }
        return start;
    }

    /** A stronghold of 1.7.10's layout, for a mod's own generator (which decides where): from the first stairs on, below the sea. */
    public static class Start extends StructureStart {
        public Start() {
        }

        public Start(legacyconnector.v1_7_10.net.minecraft.world.World world, java.util.Random rand, int chunkX, int chunkZ) {
            super(chunkX, chunkZ);
            StructureStrongholdPieces.prepareStructurePieces();
            StructureStrongholdPieces.Stairs2 stairs = new StructureStrongholdPieces.Stairs2(0, rand, (chunkX << 4) + 2, (chunkZ << 4) + 2);
            this.components.add(stairs);
            stairs.buildComponent(stairs, this.components, rand);
            java.util.List open = stairs.field_75026_c;
            while (!open.isEmpty()) ((StructureComponent) open.remove(rand.nextInt(open.size()))).buildComponent(stairs, this.components, rand);
            this.updateBoundingBox();
            this.markAvailableHeight(world, rand, 10);
        }
    }

    /** The strongholds of the modern world this generator was given (1.7.10 listed each ring position's chunk centre at y 64). */
    @Override
    protected java.util.List getCoordList() {
        if (!(worldObj != null && worldObj.mcc$levelObject() instanceof net.minecraft.server.level.ServerLevel level)) return null;
        try {
            var sets = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET);
            var set = sets.get(net.minecraft.world.level.levelgen.structure.BuiltinStructureSets.STRONGHOLDS);
            if (set == null || !(set.placement() instanceof net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement rings)) return null;
            var positions = level.getChunkSource().getGeneratorState().getRingPositionsFor(rings);
            if (positions == null) return null;
            java.util.List<legacyconnector.v1_7_10.net.minecraft.world.ChunkPosition> out = new java.util.ArrayList<>(positions.size());
            for (var p : positions) out.add(new legacyconnector.v1_7_10.net.minecraft.world.ChunkPosition((p.x << 4) + 8, 64, (p.z << 4) + 8));
            return out;
        } catch (RuntimeException e) {
            return null;
        }
    }
}
