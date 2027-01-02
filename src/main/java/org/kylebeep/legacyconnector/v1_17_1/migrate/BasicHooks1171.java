package org.kylebeep.legacyconnector.v1_17_1.migrate;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * The tick events of Forge 36/37's {@code BasicEventHooks}, which a mod that ticks a level or a player itself calls to keep other mods' tick handlers
 * running (a sleep mod that speeds time up): NeoForge's tick events. Rows in {@code forward/1.17.1/mc-calls.tsv}.
 */
public final class BasicHooks1171 {
    private BasicHooks1171() {}

    public static void playerPre(Player player) {
        EventHooks.firePlayerTickPre(player);
    }

    public static void playerPost(Player player) {
        EventHooks.firePlayerTickPost(player);
    }

    public static void levelPre(Level level) {
        EventHooks.fireLevelTickPre(level, () -> true);
    }

    public static void levelPost(Level level) {
        EventHooks.fireLevelTickPost(level, () -> true);
    }

    public static void serverPre() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) EventHooks.fireServerTickPre(() -> true, server);
    }

    public static void serverPost() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) EventHooks.fireServerTickPost(() -> true, server);
    }
}
