package org.kylebeep.legacyconnector.core.worldgen;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A server level's random as legacy features saw it. Up to 1.18.2 {@code Level.random} was a {@code java.util.Random}, safe to draw from any thread,
 * and legacy features drew from it while chunks generated off the server thread, often through vanilla code they ran there: Productive Bees creates
 * the bee of a solitary nest with the real level, and vanilla's bee goals draw from {@code level.random} in their constructors. Since 1.19 the level's
 * random belongs to the server thread (C2ME checks it and throws; without C2ME the draws race, and two at once throw). Off that thread, a draw with a
 * hosted legacy mod's code below it (a generator, feature, structure piece or processor of the mod, calling vanilla or not), or made for the mod's data
 * (the mobs of its biomes and structures, {@link LegacyFeatureGuard#forData}), goes to a random of that thread; every other draw, vanilla's and every
 * modern mod's included, goes to the level's own random unchanged, so C2ME still reports their off-thread draws.
 */
public final class LegacyLevelRandom implements RandomSource {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/LevelRandom");
    private static final ThreadLocal<RandomSource> THREAD_RANDOM =
            ThreadLocal.withInitial(() -> RandomSource.create(java.util.concurrent.ThreadLocalRandom.current().nextLong()));

    final RandomSource level;
    /** whether the calling thread is the level's own (the server thread) */
    private final java.util.function.BooleanSupplier onOwnThread;
    /** whether the draw is a legacy mod's: asked only off the level's own thread */
    private final java.util.function.BooleanSupplier legacy;

    LegacyLevelRandom(RandomSource level, java.util.function.BooleanSupplier onOwnThread) {
        this(level, onOwnThread, LegacyFeatureGuard::legacyHere);
    }

    LegacyLevelRandom(RandomSource level, java.util.function.BooleanSupplier onOwnThread, java.util.function.BooleanSupplier legacy) {
        this.level = level;
        this.onOwnThread = onOwnThread;
        this.legacy = legacy;
    }

    private static volatile boolean installed;

    /** Wraps the random of every server level as it loads (before other load listeners map it; {@code Random1182} keys the wrapper). */
    public static void install() {
        if (installed) return;
        installed = true;
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGHEST,
                (net.neoforged.neoforge.event.level.LevelEvent.Load e) -> {
                    if (e.getLevel() instanceof ServerLevel level) wrap(level);
                });
    }

    private static volatile java.lang.reflect.Field randomField;

    static void wrap(ServerLevel level) {
        if (level.random instanceof LegacyLevelRandom) return;
        try {
            java.lang.reflect.Field f = randomField;
            if (f == null) {
                f = net.minecraft.world.level.Level.class.getDeclaredField("random");
                org.kylebeep.legacyconnector.compat.jdk.ReflectionCompat.setAccessible(f, true);
                randomField = f;
            }
            MinecraftServer server = level.getServer();
            f.set(level, new LegacyLevelRandom(level.random, server::isSameThread));
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOG.warn("Could not give level {} a random legacy features can draw from off the server thread ({}): such draws stay on the level's random",
                    level.dimension().location(), e.toString());
        }
    }

    /** The random a draw goes to on this thread. */
    RandomSource current() {
        if (onOwnThread.getAsBoolean() || !legacy.getAsBoolean()) return level;
        return THREAD_RANDOM.get();
    }

    @Override
    public RandomSource fork() {
        return current().fork();
    }

    @Override
    public PositionalRandomFactory forkPositional() {
        return current().forkPositional();
    }

    @Override
    public void setSeed(long seed) {
        current().setSeed(seed);
    }

    @Override
    public int nextInt() {
        return current().nextInt();
    }

    @Override
    public int nextInt(int bound) {
        return current().nextInt(bound);
    }

    @Override
    public int nextIntBetweenInclusive(int min, int max) {
        return current().nextIntBetweenInclusive(min, max);
    }

    @Override
    public int nextInt(int origin, int bound) {
        return current().nextInt(origin, bound);
    }

    @Override
    public long nextLong() {
        return current().nextLong();
    }

    @Override
    public boolean nextBoolean() {
        return current().nextBoolean();
    }

    @Override
    public float nextFloat() {
        return current().nextFloat();
    }

    @Override
    public double nextDouble() {
        return current().nextDouble();
    }

    @Override
    public double nextGaussian() {
        return current().nextGaussian();
    }

    @Override
    public double triangle(double center, double spread) {
        return current().triangle(center, spread);
    }

    @Override
    public void consumeCount(int count) {
        current().consumeCount(count);
    }
}
