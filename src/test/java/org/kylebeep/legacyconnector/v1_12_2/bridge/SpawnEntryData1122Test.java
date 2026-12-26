package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import org.junit.jupiter.api.Test;

class SpawnEntryData1122Test {
    private static final class Stored extends Biome.SpawnListEntry {
        Stored(int weight) {
            super(legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombie.class, weight, 1, 1);
        }

        @Override
        public EntityLiving newInstance(World world) {
            return null;
        }
    }

    @Test
    void onlyAnEntryThatMakesItsOwnMobIsChosenByItsShare() {
        Biome.SpawnListEntry plain = new Biome.SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombie.class, 1, 1, 1);
        Biome.SpawnListEntry stored = new Stored(1);
        assertFalse(SpawnEntryData1122.makesItsOwn(plain));
        assertTrue(SpawnEntryData1122.makesItsOwn(stored));
        Class<?> zombie = legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombie.class;
        assertSame(stored, SpawnEntryData1122.chosen(List.of(stored), zombie, new Random(1)));
        assertNull(SpawnEntryData1122.chosen(List.of(plain), zombie, new Random(1)));
        assertNull(SpawnEntryData1122.chosen(List.of(stored), Object.class, new Random(1)));
    }
}
