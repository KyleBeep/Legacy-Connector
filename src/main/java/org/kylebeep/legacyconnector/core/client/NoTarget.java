package org.kylebeep.legacyconnector.core.client;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Old mods write "nothing under the crosshair" as null into {@code Minecraft.objectMouseOver}. Since 1.13 the game always has a result there while a world
 * is shown, a miss when there is nothing, and newer mods read it without asking for null: they get a miss, the old mods null again.
 */
public final class NoTarget {
    private static HitResult last;

    private NoTarget() {}

    /** {@code result}, or a miss at the eyes of {@code viewer} for null. */
    public static HitResult orMiss(HitResult result, Entity viewer) {
        if (result != null) return result;
        Vec3 at = viewer == null ? Vec3.ZERO : viewer.getEyePosition();
        return last = BlockHitResult.miss(at, Direction.UP, BlockPos.containing(at));
    }

    /** Whether {@code result} is the miss that stands for an old mod's null. */
    public static boolean is(HitResult result) {
        return result != null && result == last;
    }
}
