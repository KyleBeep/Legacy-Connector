package org.kylebeep.legacyconnector.core;

import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

/**
 * The game cannot upgrade saved data that holds an entity it has no schema for, a mod's: the whole list the entity stands in stays as it was. In a chunk
 * of 1.16.5 or older every entity of the chunk is then gone; in an entity file of 1.17 to 1.20.4 the items of its item frames, armor stands and dropped
 * stacks lose their data. Here such entities are taken out, the rest is upgraded by the game, and each entity is upgraded on its own, a mod's under
 * the names of the game's entities that save the same things.
 */
public final class EntityUpgrade {
    /** What of the game's data holds entities. */
    public enum Kind {
        CHUNK, ENTITY_CHUNK, STRUCTURE
    }

    private EntityUpgrade() {}

    /**
     * {@code root} upgraded, or null when it holds no mod's entity and the game can do it alone.
     *
     * @param whole   the game's upgrade of the data around the entities
     * @param entity  the game's upgrade of one entity without passengers
     * @param present whether an entity id has its type here. One that has none is saved as a marker that keeps it ({@link UnreadHosted}), for the game
     *                would drop it; a vehicle of a missing mod puts its riders down.
     */
    public static CompoundTag apart(Kind kind, CompoundTag root, UnaryOperator<CompoundTag> whole, UnaryOperator<CompoundTag> entity,
            Predicate<String> present) {
        CompoundTag holder = holder(kind, root);
        String key = holder.contains("Entities", Tag.TAG_LIST) ? "Entities" : "entities";
        ListTag list = holder.getList(key, Tag.TAG_COMPOUND);
        boolean any = false;
        for (int i = 0; i < list.size() && !any; i++) any = modded(tree(kind, list.getCompound(i)));
        if (!any) return null;
        CompoundTag rest = root.copy();
        holder(kind, rest).remove(key);
        CompoundTag upgraded = whole.apply(rest);
        ListTag out = new ListTag();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag saved = list.getCompound(i);
            if (kind == Kind.STRUCTURE) {
                CompoundTag entry = saved.copy();
                entry.put("nbt", upgrade(saved.getCompound("nbt"), entity, id -> true, null));
                out.add(entry);
            } else {
                ListTag down = new ListTag();
                CompoundTag result = upgrade(saved, entity, present, down);
                if (result != null) out.add(result);
                out.addAll(down);
            }
        }
        // a chunk's entities change their place and name on the way: Level.Entities, then entities
        String after = kind == Kind.ENTITY_CHUNK ? "Entities" : kind == Kind.CHUNK && upgraded.contains("Level", Tag.TAG_COMPOUND) ? "Entities" : "entities";
        holder(kind, upgraded).put(after, out);
        return upgraded;
    }

    private static CompoundTag holder(Kind kind, CompoundTag root) {
        return kind == Kind.CHUNK && root.contains("Level", Tag.TAG_COMPOUND) ? root.getCompound("Level") : root;
    }

    private static CompoundTag tree(Kind kind, CompoundTag saved) {
        return kind == Kind.STRUCTURE ? saved.getCompound("nbt") : saved;
    }

    private static boolean modded(CompoundTag entity) {
        if (ofMod(entity.getString("id"))) return true;
        ListTag passengers = entity.getList("Passengers", Tag.TAG_COMPOUND);
        for (int i = 0; i < passengers.size(); i++) if (modded(passengers.getCompound(i))) return true;
        return false;
    }

    private static boolean ofMod(String id) {
        return id.indexOf(':') > 0 && !id.startsWith("minecraft:");
    }

    /** The upgraded entity; null when it is missing and, with its riders, went to {@code down} (a marker carries and rides nothing). */
    private static CompoundTag upgrade(CompoundTag saved, UnaryOperator<CompoundTag> entity, Predicate<String> present, ListTag down) {
        CompoundTag alone = saved.copy();
        alone.remove("Passengers");
        String id = saved.getString("id");
        CompoundTag result = ofMod(id) ? upgradeModded(alone, entity) : entity.apply(alone);
        boolean missing = ofMod(id) && !present.test(id);
        ListTag passengers = new ListTag();
        for (Tag passenger : saved.getList("Passengers", Tag.TAG_COMPOUND)) {
            CompoundTag rider = upgrade((CompoundTag) passenger, entity, present, down);
            if (rider == null) continue;
            if (missing) down.add(rider);
            else passengers.add(rider);
        }
        if (missing) {
            down.add(marker(result));
            return null;
        }
        if (!passengers.isEmpty()) result.put("Passengers", passengers);
        return result;
    }

    private static CompoundTag marker(CompoundTag kept) {
        CompoundTag marker = new CompoundTag();
        marker.putString("id", "minecraft:marker");
        for (String key : new String[] {"Pos", "UUID"}) if (kept.contains(key)) marker.put(key, kept.get(key).copy());
        CompoundTag persistent = new CompoundTag();
        persistent.put(UnreadHosted.ENTITY_KEY, kept);
        persistent.putBoolean(UnreadHosted.MISSING_KEY, true);
        marker.put("NeoForgeData", persistent);
        return marker;
    }

    /** As a zombie, for what every entity and living creature saves; its {@code Items} as a chest cart's, its {@code Item} as a dropped stack's. */
    private static CompoundTag upgradeModded(CompoundTag saved, UnaryOperator<CompoundTag> entity) {
        CompoundTag zombie = saved.copy();
        zombie.putString("id", "minecraft:zombie");
        CompoundTag result = entity.apply(zombie);
        result.putString("id", saved.getString("id"));
        if (saved.contains("Items", Tag.TAG_LIST)) takeField(result, saved, "Items", "minecraft:chest_minecart", entity);
        if (saved.contains("Item", Tag.TAG_COMPOUND)) takeField(result, saved, "Item", "minecraft:item", entity);
        return result;
    }

    private static void takeField(CompoundTag result, CompoundTag saved, String field, String standIn, UnaryOperator<CompoundTag> entity) {
        CompoundTag only = new CompoundTag();
        only.putString("id", standIn);
        only.put(field, saved.get(field).copy());
        Tag upgraded = entity.apply(only).get(field);
        if (upgraded != null) result.put(field, upgraded);
    }
}
