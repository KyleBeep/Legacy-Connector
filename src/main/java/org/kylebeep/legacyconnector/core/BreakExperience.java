package org.kylebeep.legacyconnector.core;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/**
 * The experience a legacy handler of Forge's {@code BlockEvent.BreakEvent} set ({@code setExpToDrop}). The game's break event has none any more: a
 * block's experience is part of its drops, which the game makes within the same break.
 */
public final class BreakExperience {
    private record Set(Level level, BlockPos pos, long time, int exp) {}

    private static final ThreadLocal<Set> SET = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> NONE = ThreadLocal.withInitial(() -> false);

    private BreakExperience() {}

    public static void set(Level level, BlockPos pos, int exp) {
        SET.set(new Set(level, pos.immutable(), level.getGameTime(), exp));
    }

    /** Legacy code harvests a block of the game: that gave its drops alone, the experience is the caller's to drop (it has it from the break event). */
    public static void without(Runnable harvest) {
        boolean before = NONE.get();
        NONE.set(true);
        try {
            harvest.run();
        } finally {
            NONE.set(before);
        }
    }

    /** The experience set for the block that drops now, or null; it is given once. */
    public static Integer take(Level level, BlockPos pos) {
        Set s = SET.get();
        if (s == null || s.level != level || !s.pos.equals(pos)) return null;
        SET.remove();
        return s.time == level.getGameTime() ? s.exp : null;
    }

    public static void onDrops(BlockDropsEvent e) {
        if (NONE.get()) {
            e.setDroppedExperience(0);
            return;
        }
        Integer exp = take(e.getLevel(), e.getPos());
        if (exp != null) e.setDroppedExperience(Math.max(0, exp));
    }
}
