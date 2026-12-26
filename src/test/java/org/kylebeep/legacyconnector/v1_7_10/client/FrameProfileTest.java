package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class FrameProfileTest {
    private static StackTraceElement at(String cls, String method) {
        return new StackTraceElement(cls, method, null, 1);
    }

    @Test
    void sharesByMethod() {
        var stacks = List.of(
                new StackTraceElement[] {at("java.util.HashMap", "get"), at("a.Batch", "find"), at("a.Model", "render"), at("a.Model", "render"), at("a.Game", "run")},
                new StackTraceElement[] {at("a.Model", "render"), at("a.Game", "run")},
                new StackTraceElement[] {at("org.lwjgl.system.JNI", "invoke"), at("a.Game", "run")},
                new StackTraceElement[] {at("a.Game", "run")});
        assertEquals("4 samples: Game.run=50.0% Batch.find=25.0% Model.render=25.0%", FrameProfile.top(stacks, true, "", 9));
        assertEquals("4 samples: Game.run=100.0% Model.render=50.0%", FrameProfile.top(stacks, false, "^a", 2));
    }
}
