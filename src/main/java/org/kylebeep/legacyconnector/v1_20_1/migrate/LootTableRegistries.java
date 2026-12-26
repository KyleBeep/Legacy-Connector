package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.RegistryLayer;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import org.kylebeep.legacyconnector.core.HostHas;

/**
 * The registries of the reload while its loot tables are parsed, for the {@code LootTableLoadEvent} handlers of legacy mods. Later NeoForge 21.1 builds hand
 * them over with each event; for the earlier ones they are kept from the start of the loot load, because the tables are parsed on worker threads.
 */
public final class LootTableRegistries {
    private static final boolean IN_EVENT = HostHas.method(LootTableLoadEvent.class, "getRegistries");

    private static volatile RegistryAccess loading;

    private LootTableRegistries() {}

    public static void remember(LootTableLoadEvent event) {
        if (IN_EVENT) {
            MigrateContext.remember(event.getRegistries());
            return;
        }
        RegistryAccess registries = loading;
        if (registries != null) MigrateContext.remember(registries);
    }

    public static void loadBegins(LayeredRegistryAccess<RegistryLayer> access) {
        if (!IN_EVENT) loading = access.getAccessForLoading(RegistryLayer.RELOADABLE);
    }

    /** Every table is parsed: the registries are not held on to. */
    public static void parsed() {
        loading = null;
    }
}
