package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** An effect only the client was given goes when its time is over: nothing else ever removes it. */
class ClientOnlyEffectsTest {
    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    @Test
    void anEffectAtNoTimeLeftIsRemovedAndOneStillRunningStays() {
        Map<String, MobEffectInstance> active = new HashMap<>();
        active.put("over", new MobEffectInstance(MobEffects.BLINDNESS, 0));
        active.put("running", new MobEffectInstance(MobEffects.BLINDNESS, 20));
        active.put("endless", new MobEffectInstance(MobEffects.BLINDNESS, MobEffectInstance.INFINITE_DURATION));
        Set<String> given = new HashSet<>(Set.of("over", "running", "endless", "gone"));
        List<String> removed = new ArrayList<>();
        ClientOnlyEffects.expire(given, active::get, removed::add);
        assertEquals(List.of("over"), removed);
        assertEquals(Set.of("running", "endless"), given);
    }
}
