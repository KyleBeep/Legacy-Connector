package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;

/**
 * Loot table handlers of legacy mods whose data was not there yet. 1.16 let a mod put a data loader in front of the loot tables (Abnormals Core), so that its
 * {@code LootTableLoadEvent} handler knew what to change; 1.21.1 reads the loot tables before any data loader runs, and the handler fails on the first load. When
 * such a loader was asked for ({@link #wanted}), the handler calls that failed run again once the load's loaders are done, on the tables in the registry.
 */
public final class LateLootHandlers {
    private static final List<Runnable> FAILED = new ArrayList<>();
    private static volatile boolean wanted;
    private static boolean listening;

    private LateLootHandlers() {}

    /** A mod asked for its data loader to run before the loot tables. */
    public static void wanted() {
        wanted = true;
    }

    /** A legacy mod's handler of {@code event} failed and was contained. */
    public static synchronized void failed(LootTableLoadEvent event, Runnable again) {
        if (!listening) {
            listening = true;
            NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent e) -> {
                if (e.getUpdateCause() == TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) replay();
            });
        }
        LootTable table = event.getTable();
        FAILED.add(() -> thawed(table, again));
    }

    static void replay() {
        List<Runnable> calls;
        synchronized (LateLootHandlers.class) {
            calls = new ArrayList<>(FAILED);
            FAILED.clear();
        }
        if (!wanted) return;
        for (Runnable call : calls) {
            try {
                call.run();
            } catch (RuntimeException | LinkageError e) {
                org.slf4j.LoggerFactory.getLogger("LegacyConnector/Loot").warn("A legacy mod's loot table handler failed again after the data loaders ran", e);
                return; // one report; the rest most likely fail the same way
            }
        }
    }

    /** Runs {@code change} with the table and its pools open for changes, as they were while the event was posted. */
    static void thawed(LootTable table, Runnable change) {
        try {
            var tableFrozen = LootTable.class.getDeclaredField("isFrozen");
            var poolFrozen = LootPool.class.getDeclaredField("isFrozen");
            tableFrozen.setAccessible(true);
            poolFrozen.setAccessible(true);
            tableFrozen.setBoolean(table, false);
            for (LootPool pool : table.pools) poolFrozen.setBoolean(pool, false);
            try {
                change.run();
            } finally {
                table.freeze();
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("cannot open a loot table for changes", e);
        }
    }
}
