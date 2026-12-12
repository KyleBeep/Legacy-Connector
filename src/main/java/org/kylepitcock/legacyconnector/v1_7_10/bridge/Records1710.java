package org.kylepitcock.legacyconnector.v1_7_10.bridge;

/** Legacy music discs played through the level event (1.20.1 has no jukebox song registry). */
public final class Records1710 {
    private Records1710() {}

    /**
     * The level event data that plays a legacy disc: in 1.20.1 the modern item id of a vanilla {@code RecordItem}, or -1.
     * shortcut: mod discs have no RecordItem host, so they play nothing; add one to make them work in jukeboxes.
     */
    public static int songId(net.minecraft.world.level.LevelAccessor level, int legacyItemId) {
        try {
            var stack = ItemBridge.toModern(ItemBridge.byId(legacyItemId), 1, 0);
            return stack.getItem() instanceof net.minecraft.world.item.RecordItem r ? net.minecraft.world.item.Item.getId(r) : -1;
        } catch (RuntimeException | LinkageError e) {
            return -1;
        }
    }

    /** 1.20.1 has no jukebox song registry: nothing to generate. */
    public static void contribute(java.util.Map<String, java.util.function.Supplier<byte[]>> out) {
    }
}
