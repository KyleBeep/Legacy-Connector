package org.kylebeep.legacyconnector.core.drive.compat;

/** Failures the driver meets that are a mod's own, read from its code: the original throws the same. Only where no general rule tells them. */
public final class KnownDriveDefects {
    private record Known(String object, String step, Class<? extends Throwable> type, String at, String why) {}

    private static final Known[] KNOWN = {
        new Known("unifiedstorage:network_card", "use on a block", IndexOutOfBoundsException.class,
                "me.astero.unifiedstoragemod.items.StorageNetworkCard.onItemUse",
                "the card prints its first linked storage without looking; a card with nothing linked has none")
    };

    private KnownDriveDefects() {}

    /** Why this failure is the mod's own, or null. */
    public static String why(String object, String step, Throwable root) {
        for (Known known : KNOWN) {
            if (!known.object().equals(object) || !known.step().equals(step) || !known.type().isInstance(root)) continue;
            for (StackTraceElement f : root.getStackTrace()) {
                if ((f.getClassName() + "." + f.getMethodName()).equals(known.at())) return known.why();
            }
        }
        return null;
    }
}
