package org.kylebeep.legacyconnector.core.drive;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.kylebeep.legacyconnector.core.flags.Flags;

/**
 * Test runs with the driver only: logs both traces when one block entity instance is put into the world twice ({@code clearRemoved} again), which a mod that
 * sets itself up there does not expect.
 */
public final class BlockEntityRevivals {
    private BlockEntityRevivals() {}

    private static final boolean ON = Flags.DRIVE.on();
    private static final Map<BlockEntity, Throwable> FIRST = new WeakHashMap<>();
    private static int logged;

    public static void cleared(BlockEntity entity) {
        if (!ON || entity.getLevel() == null || entity.getLevel().isClientSide) return;
        Throwable now = new Throwable("clearRemoved again, removed before: " + entity.isRemoved());
        synchronized (FIRST) {
            Throwable first = FIRST.putIfAbsent(entity, new Throwable("first clearRemoved"));
            if (first == null || logged >= 12) return;
            logged++;
            now.addSuppressed(first);
        }
        Drive.LOG.warn("DRIVE REVIVED {} at {}", entity.getClass().getName(), entity.getBlockPos(), now);
    }
}
