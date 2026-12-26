package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntitySheep;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.village.MerchantRecipe;
import legacyconnector.v1_7_10.net.minecraft.world.chunk.EmptyChunk;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.OwnBody1710;
import testmod1710.Remembering1710;

/** Small members of 1.7.10 the layer did not have. */
class Leftovers1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
    }

    @Test
    void aMobLandsWithItsOwnSound() throws ReflectiveOperationException {
        var own = HostedMob1710.host(HostedMob1710.of(Remembering1710.class)).getFallSounds();
        assertEquals(SoundEvents.EMPTY, own.small(), "a mod's null is silence");
        assertEquals(SoundEvents.GENERIC_EXPLODE.value(), own.big());
        var plain = HostedMob1710.host(HostedMob1710.of(OwnBody1710.class)).getFallSounds();
        assertEquals(SoundEvents.GENERIC_SMALL_FALL, plain.small());
        assertEquals(SoundEvents.GENERIC_BIG_FALL, plain.big());
    }

    @Test
    void aMobFromTheSaveIsTold() throws ReflectiveOperationException {
        var mob = HostedMob1710.of(Remembering1710.class);
        var host = HostedMob1710.host(mob);
        LegacyHosts.readWithItsChunk(new EntityJoinLevelEvent(host, host.level(), false));
        assertEquals(0, mob.read, "a new one is not");
        LegacyHosts.readWithItsChunk(new EntityJoinLevelEvent(host, host.level(), true));
        assertEquals(1, mob.read);
    }

    @Test
    void tradesCompareTheirAmounts() {
        var three = new MerchantRecipe(new ItemStack(Items.emerald, 3), null, new ItemStack(Items.bread));
        var five = new MerchantRecipe(new ItemStack(Items.emerald, 5), null, new ItemStack(Items.bread));
        assertTrue(five.hasSameItemsAs(three));
        assertTrue(three.hasSameItemsAs(three));
        assertFalse(three.hasSameItemsAs(five));
        assertFalse(three.hasSameItemsAs(new MerchantRecipe(new ItemStack(Items.emerald, 3), null, new ItemStack(Items.apple))));
    }

    @Test
    void theRestAnswers() {
        assertEquals(EntitySheep.getRandomSheepColor(new Random(5L)), EntitySheep.getRandomFleeceColor(new Random(5L)));
        assertTrue(new ItemStack(Items.bread).canEditBlocks());
        List<Object> found = new ArrayList<>();
        new EmptyChunk(null, 0, 0).getEntitiesWithinAABBForEntity(null, null, found, null);
        assertEquals(List.of(), found);
    }
}
