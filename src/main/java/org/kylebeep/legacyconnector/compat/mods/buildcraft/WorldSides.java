package org.kylebeep.legacyconnector.compat.mods.buildcraft;

import legacyconnector.v1_7_10.net.minecraft.world.ChunkCache;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** The key of BuildCraft 3.1.x's table of pipes: 0 for the server's worlds, 1 for the client's (see the loader's {@code BuildCraftWorlds125}). */
public final class WorldSides {
    private WorldSides() {}

    public static long of(Object world) {
        if (world instanceof ChunkCache c && c.worldObj != null) world = c.worldObj;
        if (world instanceof World w) return w.isRemote ? 1 : 0;
        // a view without a world: a renderer's on the client, a path or collision lookup's on the server's thread
        var server = ServerLifecycleHooks.getCurrentServer();
        return server != null && server.isSameThread() ? 0 : 1;
    }
}
