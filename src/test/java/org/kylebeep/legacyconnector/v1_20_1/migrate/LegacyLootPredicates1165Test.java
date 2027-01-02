package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertSame;

import com.mojang.serialization.Lifecycle;
import java.util.List;
import java.util.Map;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.predicates.ExplosionCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.16's {@code LootPredicateManager.conditions}: a mod reads the field by reflection on a data load. */
class LegacyLootPredicates1165Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void thePredicatesOfALoadStandInTheOldField() throws Exception {
        var predicates = new MappedRegistry<>(Registries.PREDICATE, Lifecycle.stable());
        LootItemCondition survives = ExplosionCondition.survivesExplosion().build();
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("a", "survives");
        Registry.register(predicates, id, survives);
        var holder = new net.minecraft.server.ReloadableServerRegistries.Holder(new RegistryAccess.ImmutableRegistryAccess(List.of(predicates)).freeze());
        var field = LegacyLootData.class.getDeclaredField("conditions");
        field.setAccessible(true);
        assertSame(survives, ((Map<?, ?>) field.get(new LegacyLootData(holder))).get(id));
    }
}
