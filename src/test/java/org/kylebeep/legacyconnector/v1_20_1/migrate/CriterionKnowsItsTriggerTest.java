package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Optional;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.critereon.PlayerTrigger;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** {@code Criterion.getTrigger()} of 1.20.1 and older: the condition names its trigger, also where several triggers share one condition class. */
class CriterionKnowsItsTriggerTest {
    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    @Test
    void triggersThatShareAConditionClassAreToldApart() {
        var tick = new Criterion<>(CriteriaTriggers.TICK, new PlayerTrigger.TriggerInstance(Optional.empty()));
        var slept = new Criterion<>(CriteriaTriggers.SLEPT_IN_BED, new PlayerTrigger.TriggerInstance(Optional.empty()));
        assertEquals(ResourceLocation.withDefaultNamespace("tick"), Round6Compat.criterionId(Round6Compat.criterionInstance(tick)));
        assertEquals(ResourceLocation.withDefaultNamespace("slept_in_bed"), Round6Compat.criterionId(Round6Compat.criterionInstance(slept)));
        assertNull(Round6Compat.criterionInstance(new Criterion<>(CriteriaTriggers.TICK, null)), "a criterion the server sent has no condition");
    }
}
