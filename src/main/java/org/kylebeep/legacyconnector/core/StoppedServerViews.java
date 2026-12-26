package org.kylebeep.legacyconnector.core;

import com.google.common.collect.MapMaker;
import java.util.Collections;
import java.util.Set;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;

/**
 * The legacy {@code World} views of server levels, so that each lets its level go once the server has stopped. Old mods keep worlds, tile entities and
 * entities in static fields for the whole game (a set of tile entities that listen for clicks, the last popup); in 1.7.10 as here one of them held the
 * whole server of a singleplayer world that was left, with all its chunks. The mod keeps its object, but behind it is no level any more: the view answers
 * like a world a mod builds itself, which sees empty space. Views are held weakly here.
 */
public final class StoppedServerViews {
    /** A view of a level. */
    public interface View {
        /** The server has stopped: drop the level and what was read from it. */
        void mcc$letGo();

        /** What the view stands on, or null. */
        LevelAccessor mcc$standsOn();
    }

    private static final Set<View> VIEWS = Collections.newSetFromMap(new MapMaker().weakKeys().makeMap());

    static {
        LevelReleases.onServerStopped(StoppedServerViews::letGo);
    }

    private StoppedServerViews() {}

    /** Remembers a view over {@code access} when that belongs to a server. */
    public static void track(View view, LevelAccessor access) {
        if (access instanceof WorldGenLevel) VIEWS.add(view);
    }

    static void letGo(MinecraftServer server) {
        for (View view : VIEWS) {
            LevelAccessor on = view.mcc$standsOn();
            if (on != null && (!(on instanceof WorldGenLevel level) || level.getLevel() == null || level.getLevel().getServer() != server)) continue;
            VIEWS.remove(view);
            if (on != null) view.mcc$letGo();
        }
    }
}
