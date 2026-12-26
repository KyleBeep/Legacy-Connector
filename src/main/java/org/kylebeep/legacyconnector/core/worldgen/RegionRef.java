package org.kylebeep.legacyconnector.core.worldgen;

import java.lang.ref.WeakReference;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelAccessor;

/**
 * What a legacy {@code World} view stands on. A generation region is held weakly: it lives for one generation step but holds every chunk around the one
 * being generated, and legacy objects keep the world they were made in (the view of a chest a generator filled, a mod's own object). One such object
 * kept all those chunks in memory for as long as it lived. The thread that generates keeps its region itself ({@link ThreadRegion}); once the region is gone the
 * view answers for the full level. Any other accessor is held as before.
 */
public final class RegionRef {
    private LevelAccessor strong;
    private final WeakReference<WorldGenRegion> region;
    private LevelAccessor level;
    /** The level once its server has stopped, see {@link #letGo}. */
    private volatile WeakReference<LevelAccessor> left;

    public RegionRef(LevelAccessor access) {
        if (access instanceof WorldGenRegion r) {
            strong = null;
            region = new WeakReference<>(r);
            level = r.getLevel();
        } else {
            strong = access;
            region = null;
            level = null;
        }
    }

    /** The accessor, or the full level when it was a region that no longer exists. */
    public LevelAccessor get() {
        LevelAccessor own = region == null ? null : region.get();
        if (own == null) own = region == null ? strong : level;
        if (own != null) return own;
        WeakReference<LevelAccessor> gone = left;
        return gone == null ? null : gone.get();
    }

    /** Holds the level only weakly from now on: its server has stopped, and what still has this view must not keep the server. */
    public void letGo() {
        LevelAccessor full = region == null ? strong : level;
        if (full == null) return;
        left = new WeakReference<>(full);
        strong = null;
        level = null;
    }
}
