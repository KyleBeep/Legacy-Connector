package org.kylebeep.legacyconnector.core.worldgen;

import com.google.common.collect.ImmutableList;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.status.ChunkDependencies;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.status.ChunkStep;
import net.minecraft.world.ticks.ProtoChunkTicks;
import org.kylebeep.legacyconnector.core.LegacyConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Builds each structure an old mod makes in code once on throwaway ground, so that it has a structure file ({@link LegacyStructureFiles}) before
 * anyone comes near one: a tower that stands only in the mod's own dimension had none, and a viewer showed other mods' files of that name instead.
 *
 * <p>The ground is a flat piece of land of its own that never belongs to the world, far from where anyone plays: a preview region
 * ({@link RegionChunks#preview}), from which nothing reaches the level. Its top block is that of the mod's biomes first (many a structure stands on
 * nothing else), then the game's own. A structure that stands on none of them gets its file when one is built in the world, as before.
 * One thread works them off, one after the other, some seconds after the server started. Which ones stood on no ground is kept in the world
 * ({@link #NONE_FILE}): with the same mods and settings they do so again, and trying them at every start took half a minute of a processor core in a large pack.
 * Switch: {@code structures.files}.
 */
public final class StructurePreviews {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Structures");
    /** Chunks around the middle one that a structure may use. */
    static final int REACH = 4;
    /** The first block of air above the ground. */
    static final int SURFACE = 64;
    private static final int FAR = 60_000;
    /** In the world's data folder: a mark of the mods and settings it was written with, then the structures that stood on no ground, one per line. */
    static final String NONE_FILE = "legacyconnector_structures_without_file.txt";
    private static final long WAIT_MS = 10_000, PAUSE_MS = 50;

    private StructurePreviews() {}

    /** The top block of a piece of land and its biome. */
    public record Ground(BlockState top, ResourceKey<Biome> biome) {}

    /** Called when the server has started. */
    public static void start(MinecraftServer server) {
        if (!LegacyConfig.structureFiles() || LegacyStructureClasses.placeable().isEmpty()) return;
        Thread thread = new Thread(() -> work(server), "Legacy structure files");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        thread.setContextClassLoader(Thread.currentThread().getContextClassLoader());
        thread.start();
    }

    private static void work(MinecraftServer server) {
        int made = 0;
        List<String> none = new ArrayList<>(), big = new ArrayList<>();
        java.nio.file.Path file = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("data").resolve(NONE_FILE);
        String mods = mark(modFiles(), net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get());
        Set<String> before = read(file, mods), tried = new LinkedHashSet<>(before);
        try {
            Thread.sleep(WAIT_MS);
            for (Map.Entry<ResourceLocation, String> e : LegacyStructureClasses.placeable().entrySet()) {
                if (!server.isRunning()) return;
                ResourceLocation id = e.getKey();
                if (before.contains(id.toString()) || LegacyStructureFiles.present(server, id)) continue;
                Result result = Result.NOTHING;
                boolean[] failed = {false};
                for (ServerLevel level : levels(server, id.getNamespace())) {
                    for (Ground ground : grounds(id.getNamespace())) {
                        if (!server.isRunning()) return;
                        result = build(level, ground, id, e.getValue(), failed);
                        if (result != Result.NOTHING) break;
                    }
                    if (result != Result.NOTHING) break;
                }
                if (result == Result.BUILT) made++;
                else if (result == Result.TOO_BIG) big.add(id.toString()); // as big on any other ground
                else none.add(id.toString());
                if (result == Result.TOO_BIG || result == Result.NOTHING && !failed[0]) tried.add(id.toString()); // after an error it is tried again
                Thread.sleep(PAUSE_MS);
            }
        } catch (InterruptedException e) {
            return;
        } catch (RuntimeException | LinkageError e) {
            org.kylebeep.legacyconnector.core.degraded.Ledgers.swallowed("building structures for their files", null, e);
        } finally {
            if (!tried.equals(before)) write(file, mods, tried);
        }
        if (!big.isEmpty()) LOG.info("Structure files: {} too big for a file: {}", big.size(), big);
        if (made > 0 || !none.isEmpty()) {
            LOG.info("Structure files: {} built on throwaway ground; {} stand on none of it and get theirs when one is built in the world: {}", made, none.size(), none);
        }
    }

    /** The mod files of this start with their sizes and dates: another set, or another build of one, may build what this one did not. */
    private static List<String> modFiles() {
        List<String> out = new ArrayList<>();
        for (var info : net.neoforged.fml.ModList.get().getModFiles()) {
            java.nio.file.Path path = info.getFile().getFilePath();
            String mark = "";
            try {
                mark = java.nio.file.Files.size(path) + "@" + java.nio.file.Files.getLastModifiedTime(path).toMillis();
            } catch (java.io.IOException | RuntimeException e) {
                // a jar inside another one: its name and version do
            }
            out.add(info.getFile().getFileName() + ":" + info.versionString() + ":" + mark);
        }
        java.util.Collections.sort(out);
        return out;
    }

    /**
     * The mods with the settings old mods keep in {@code .cfg}, {@code .conf} and {@code .properties} files: a mod told to use other blocks may build what
     * it did not. By their text without comments, since such files are written anew at every start, often with the date in a comment.
     */
    static String mark(List<String> mods, java.nio.file.Path config) {
        List<String> out = new ArrayList<>(mods);
        try (var files = java.nio.file.Files.walk(config)) {
            for (var file : files.filter(f -> f.toString().matches("(?i).*\\.(cfg|conf|properties)")).filter(java.nio.file.Files::isRegularFile).sorted().toList()) {
                out.add(config.relativize(file).toString());
                try {
                    for (String line : java.nio.file.Files.readString(file, java.nio.charset.StandardCharsets.ISO_8859_1).split("\\R")) {
                        if (!line.isBlank() && !line.stripLeading().startsWith("#")) out.add(line.strip());
                    }
                } catch (java.io.IOException e) {
                    // unreadable now: only its name counts
                }
            }
        } catch (java.io.IOException | java.io.UncheckedIOException e) {
            // no settings
        }
        return java.util.UUID.nameUUIDFromBytes(String.join("\n", out).getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
    }

    /** The structures an earlier start with the same mod files found no ground for; none when the mods changed. */
    static Set<String> read(java.nio.file.Path file, String mods) {
        try {
            if (!java.nio.file.Files.isRegularFile(file)) return Set.of();
            List<String> lines = java.nio.file.Files.readAllLines(file);
            return lines.isEmpty() || !lines.get(0).equals(mods) ? Set.of() : new LinkedHashSet<>(lines.subList(1, lines.size()));
        } catch (java.io.IOException | RuntimeException e) {
            return Set.of(); // tried again
        }
    }

    static void write(java.nio.file.Path file, String mods, Set<String> ids) {
        List<String> lines = new ArrayList<>();
        lines.add(mods);
        lines.addAll(ids);
        try {
            java.nio.file.Files.createDirectories(file.getParent());
            java.nio.file.Files.write(file, lines);
        } catch (java.io.IOException e) {
            LOG.debug("The structures without a file were not noted: {}", e.toString());
        }
    }

    /** The mod's own dimensions first: a structure may ask which one it is in. */
    private static List<ServerLevel> levels(MinecraftServer server, String namespace) {
        List<ServerLevel> out = new ArrayList<>();
        for (ServerLevel level : server.getAllLevels()) if (level.dimension().location().getNamespace().equals(namespace)) out.add(level);
        out.add(server.overworld());
        return out;
    }

    static Set<Ground> grounds(String namespace) {
        Set<Ground> out = new LinkedHashSet<>(LegacyStructureClasses.grounds(namespace));
        out.add(new Ground(Blocks.GRASS_BLOCK.defaultBlockState(), Biomes.PLAINS));
        out.add(new Ground(Blocks.SAND.defaultBlockState(), Biomes.DESERT));
        out.add(new Ground(Blocks.STONE.defaultBlockState(), Biomes.PLAINS));
        out.add(new Ground(Blocks.NETHERRACK.defaultBlockState(), Biomes.NETHER_WASTES));
        out.add(new Ground(Blocks.END_STONE.defaultBlockState(), Biomes.THE_END));
        return out;
    }

    private enum Result { NOTHING, BUILT, TOO_BIG }

    private static Result build(ServerLevel level, Ground ground, ResourceLocation id, String className, boolean[] failed) {
        Registry<Biome> biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
        Holder<Biome> biome = biomes.getHolder(ground.biome()).map(h -> (Holder<Biome>) h).orElseGet(() -> biomes.getHolderOrThrow(Biomes.PLAINS));
        Land land = Land.of(level, ground.top(), biome, biomes);
        BlockPos at = land.getCenter().getBlockAt(8, SURFACE, 8);
        Result[] result = {Result.NOTHING};
        try {
            RegionChunks.previewing(land, () -> {
                LegacyStructureFiles.Run run = LegacyStructureFiles.beginPreview(land);
                try {
                    LegacyStructureClasses.place(land, className, at, id.hashCode(), failed);
                } finally {
                    LegacyStructureFiles.end(run);
                }
                if (LegacyStructureFiles.isStructure(run)) {
                    LegacyStructureFiles.keep(run, id, null);
                    result[0] = Result.BUILT;
                } else if (LegacyStructureFiles.tooBig(run)) {
                    result[0] = Result.TOO_BIG;
                }
            });
        } catch (RuntimeException | LinkageError e) {
            failed[0] = true;
            LOG.debug("Preview of {} on {} failed: {}", id, ground.top(), e.toString());
        }
        return result[0];
    }

    /** The throwaway land: chunks of its own over holders without any, which is what makes it a preview. */
    static final class Land extends WorldGenRegion {
        private final Map<ChunkPos, ProtoChunk> chunks;

        private Land(ServerLevel level, StaticCache2D<GenerationChunkHolder> cache, ChunkStep step, Map<ChunkPos, ProtoChunk> chunks, ChunkPos center) {
            super(level, cache, step, chunks.get(center));
            this.chunks = chunks;
        }

        static Land of(ServerLevel level, BlockState top, Holder<Biome> biome, Registry<Biome> biomes) {
            ChunkPos center = new ChunkPos(FAR, FAR);
            Map<ChunkPos, ProtoChunk> chunks = new java.util.HashMap<>();
            for (int x = -REACH; x <= REACH; x++) {
                for (int z = -REACH; z <= REACH; z++) {
                    ChunkPos pos = new ChunkPos(FAR + x, FAR + z);
                    ProtoChunk chunk = new ProtoChunk(pos, UpgradeData.EMPTY, sections(level, top, biome, biomes), new ProtoChunkTicks<>(), new ProtoChunkTicks<>(),
                            level, biomes, null);
                    chunk.setPersistedStatus(ChunkStatus.CARVERS);
                    chunks.put(pos, chunk);
                }
            }
            ImmutableList.Builder<ChunkStatus> near = ImmutableList.builder();
            for (int i = 0; i <= REACH; i++) near.add(ChunkStatus.CARVERS);
            ChunkDependencies all = new ChunkDependencies(near.build());
            ChunkStep step = new ChunkStep(ChunkStatus.FEATURES, all, all, REACH, (context, s, cache, chunk) -> java.util.concurrent.CompletableFuture.completedFuture(chunk));
            return new Land(level, StaticCache2D.create(FAR, FAR, REACH, (x, z) -> new NoChunk(new ChunkPos(x, z))), step, chunks, center);
        }

        /** The mod's ground from y 48 up to the surface, stone under it, air above. */
        private static LevelChunkSection[] sections(ServerLevel level, BlockState top, Holder<Biome> biome, Registry<Biome> biomes) {
            LevelChunkSection[] out = new LevelChunkSection[level.getSectionsCount()];
            for (int i = 0; i < out.length; i++) {
                int y = level.getSectionYFromSectionIndex(i) << 4;
                BlockState fill = y >= SURFACE ? Blocks.AIR.defaultBlockState() : y >= SURFACE - 16 ? top : Blocks.STONE.defaultBlockState();
                out[i] = new LevelChunkSection(new PalettedContainer<>(Block.BLOCK_STATE_REGISTRY, fill, PalettedContainer.Strategy.SECTION_STATES),
                        new PalettedContainer<>(biomes.asHolderIdMap(), biome, PalettedContainer.Strategy.SECTION_BIOMES));
            }
            return out;
        }

        @Override
        public ChunkAccess getChunk(int x, int z, ChunkStatus status, boolean must) {
            ChunkAccess chunk = chunks.get(new ChunkPos(x, z));
            return chunk != null || !must ? chunk : super.getChunk(x, z, status, true);
        }

        @Override
        public Holder<Biome> getUncachedNoiseBiome(int x, int y, int z) {
            return chunks.get(getCenter()).getNoiseBiome(x, y, z);
        }

        /** As the game's, but the level is not told: it keeps the beds, workstations and portals it hears of for its villages. */
        @Override
        public boolean setBlock(BlockPos pos, BlockState state, int flags, int limit) {
            if (!ensureCanWrite(pos)) return false;
            ChunkAccess chunk = getChunk(pos);
            chunk.setBlockState(pos, state, false);
            if (state.getBlock() instanceof EntityBlock block && state.hasBlockEntity()) {
                var tile = block.newBlockEntity(pos, state);
                if (tile != null) chunk.setBlockEntity(tile);
                else chunk.removeBlockEntity(pos);
            } else {
                chunk.removeBlockEntity(pos);
            }
            return true;
        }

        /** Mobs a structure comes with are not part of its file, and there is no world for them. */
        @Override
        public boolean addFreshEntity(net.minecraft.world.entity.Entity entity) {
            return true;
        }
    }

    private static final class NoChunk extends GenerationChunkHolder {
        NoChunk(ChunkPos pos) {
            super(pos);
        }

        @Override
        public int getTicketLevel() {
            return 0;
        }

        @Override
        public int getQueueLevel() {
            return 0;
        }
    }
}
