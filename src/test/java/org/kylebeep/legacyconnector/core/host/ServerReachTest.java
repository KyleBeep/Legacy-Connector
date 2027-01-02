package org.kylebeep.legacyconnector.core.host;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The saved reach an older build left in a player is taken back once (#941). */
class ServerReachTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
    }

    @Test
    void aSavedReachIsPutBackOnce() {
        var range = new AttributeMap(net.minecraft.world.entity.player.Player.createAttributes().build()).getInstance(Attributes.BLOCK_INTERACTION_RANGE);
        var data = new CompoundTag();
        range.setBaseValue(9.5); // a pike's 10, as the older build wrote it
        ServerReach.restore(data, range);
        assertEquals(4.5, range.getBaseValue());
        range.setBaseValue(6.0); // set on purpose afterwards: stays
        ServerReach.restore(data, range);
        assertEquals(6.0, range.getBaseValue());
    }

    @Test
    void theServersRange() {
        assertEquals(10.0, ServerReach.range(4.5, 0.0, 10.0));
        assertEquals(5.0, ServerReach.range(5.0, 0.5, 5.0), "creative");
        assertEquals(3.75, ServerReach.range(4.5, 0.0, 3.75), "a dagger's");
    }
}
