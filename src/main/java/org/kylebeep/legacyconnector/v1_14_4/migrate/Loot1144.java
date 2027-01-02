package org.kylebeep.legacyconnector.v1_14_4.migrate;

/** 1.13 and 1.14 loot calls 1.15 dropped. Both sides: names no client class. */
public final class Loot1144 {
    private Loot1144() {}

    /** 1.13's {@code new TableLootEntry(table, weight, quality, conditions, entryName)}: the entry's name is not kept. */
    public static net.minecraft.world.level.storage.loot.entries.NestedLootTable tableEntry(net.minecraft.resources.ResourceLocation table, int weight,
            int quality, net.minecraft.world.level.storage.loot.predicates.LootItemCondition[] conditions, String name) {
        var entry = net.minecraft.world.level.storage.loot.entries.NestedLootTable.lootTableReference(net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.LOOT_TABLE, table)).setWeight(weight).setQuality(quality);
        for (var condition : conditions) entry.when(() -> condition);
        return (net.minecraft.world.level.storage.loot.entries.NestedLootTable) entry.build();
    }

    /** 1.14's {@code ForgeHooks.loadLootTable(gson, name, json, custom, manager)}: the table's JSON came as text. */
    public static net.minecraft.world.level.storage.loot.LootTable loadLootTable(com.google.gson.Gson gson, net.minecraft.resources.ResourceLocation name,
            String json, boolean custom, org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyLootData manager) {
        if (json == null) return null;
        return legacyconnector.v1_20_1.ForgeApiTail1201.loadLootTable(gson, name, com.google.gson.JsonParser.parseString(json), custom);
    }
}
