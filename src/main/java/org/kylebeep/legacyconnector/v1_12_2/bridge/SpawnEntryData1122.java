package org.kylebeep.legacyconnector.v1_12_2.bridge;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import org.kylebeep.legacyconnector.core.degraded.LegacyCall;

/**
 * A spawn list entry whose class makes the mob itself ({@code SpawnListEntry.newInstance}, giving it stored data: the mobs a planet's settings
 * describe). 1.12's spawner made every mob through the entry it had chosen; the modern spawner makes it from the entity type, so what such an entry
 * gives its mob is copied onto it when the mob is finished. The entries are those of the spawn list asked last, which is the one the spawner chose
 * from (it asks again for each position it tries).
 */
public final class SpawnEntryData1122 {
    private static final ThreadLocal<List<Biome.SpawnListEntry>> LAST = new ThreadLocal<>();
    private static final Random RANDOM = new Random();

    private SpawnEntryData1122() {}

    /** A new list is being asked for. */
    static void forget() {
        LAST.remove();
    }

    /** The entries a list was answered with; those of earlier answers to the same question stay. */
    static void offered(List<Biome.SpawnListEntry> list) {
        boolean own = false;
        for (Biome.SpawnListEntry entry : list) own |= makesItsOwn(entry);
        List<Biome.SpawnListEntry> held = LAST.get();
        if (!own && held == null) return;
        List<Biome.SpawnListEntry> all = held == null ? new ArrayList<>() : held;
        for (Biome.SpawnListEntry entry : list) if (entry != null && entry.entityClass != null && entry.itemWeight > 0) all.add(entry);
        LAST.set(all);
    }

    static boolean makesItsOwn(Biome.SpawnListEntry entry) {
        if (entry == null || entry.entityClass == null) return false;
        for (Class<?> c = entry.getClass(); c != Biome.SpawnListEntry.class; c = c.getSuperclass()) {
            if (org.kylebeep.legacyconnector.util.OwnMethods.declares(c, "newInstance", legacyconnector.v1_12_2.net.minecraft.world.World.class)) return true;
        }
        return false;
    }

    /** The entry the mob of {@code type} came from, by the entries' weights; null when that is one that makes a mob like any other. */
    static Biome.SpawnListEntry chosen(List<Biome.SpawnListEntry> entries, Class<?> type, Random random) {
        int total = 0;
        for (Biome.SpawnListEntry entry : entries) if (entry.entityClass == type) total += entry.itemWeight;
        if (total <= 0) return null;
        int pick = random.nextInt(total);
        for (Biome.SpawnListEntry entry : entries) {
            if (entry.entityClass != type) continue;
            pick -= entry.itemWeight;
            if (pick < 0) return makesItsOwn(entry) ? entry : null;
        }
        return null;
    }

    /** Where the spawner put the mob and which one it is: the entry's own does not count. */
    private static final String[] KEPT = {"Pos", "Motion", "Rotation", "UUID", "UUIDMost", "UUIDLeast", "Dimension"};

    /** A naturally spawned mob, before it is finished. */
    static void apply(net.minecraft.world.entity.Mob mob) {
        List<Biome.SpawnListEntry> entries = LAST.get();
        if (entries == null) return;
        var view = EntityBridge1122.wrap(mob);
        if (view == null) return;
        Biome.SpawnListEntry entry = chosen(entries, view.getClass(), RANDOM);
        if (entry == null) return;
        try {
            var made = entry.newInstance(WorldBridge1122.wrap(mob.level()));
            if (made == null) return;
            NBTTagCompound from = made.writeToNBT(new NBTTagCompound());
            for (String key : KEPT) from.removeTag(key);
            NBTTagCompound onto = view.writeToNBT(new NBTTagCompound());
            onto.merge(from);
            view.readFromNBT(onto);
        } catch (Exception | LinkageError failure) {
            LegacyCall.failed("SpawnListEntry.newInstance", entry, failure, null);
        }
    }
}
