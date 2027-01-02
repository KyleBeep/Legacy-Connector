package org.kylebeep.legacyconnector.v1_12_2.bridge;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.EntityType;

/**
 * The tag of a painting or item frame as 1.12.2 wrote it: {@code Facing} numbered as the four horizontal facings (south, west, north, east). 1.21.1's painting
 * reads {@code facing}, so an old one faced south whatever it said and fell off its wall, and its item frame numbers all six sides. The anchor
 * ({@code TileX}, the block the picture is in) and the offset of pictures of an even size are the same in both.
 */
public final class OldHangingTags1122 {
    private OldHangingTags1122() {}

    /** The tag as the entity of {@code type} reads it: the tag itself when nothing in it is old, else a copy. */
    public static CompoundTag present(EntityType<?> type, CompoundTag tag) {
        if (!tag.contains("Facing", Tag.TAG_ANY_NUMERIC)) return tag;
        if (type == EntityType.PAINTING && !tag.contains("facing")) {
            CompoundTag out = tag.copy();
            out.putByte("facing", tag.getByte("Facing"));
            return out;
        }
        // today's save of a frame always says whether it is fixed in place, 1.12.2's never did
        if (type == EntityType.ITEM_FRAME && !tag.contains("Fixed")) {
            CompoundTag out = tag.copy();
            out.putByte("Facing", (byte) Direction.from2DDataValue(tag.getByte("Facing")).get3DDataValue());
            return out;
        }
        return tag;
    }
}
