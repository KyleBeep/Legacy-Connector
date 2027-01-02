package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.Lifecycle;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.16 mods add dimension types to the data pack registry at server start. */
class LateDataRegistrationTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aFrozenDataRegistryTakesTheEntryAndStaysFrozen() {
        var registry = new MappedRegistry<String>(ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath("a", "data")), Lifecycle.stable());
        registry.freeze();
        var key = ResourceKey.create(registry.key(), ResourceLocation.fromNamespaceAndPath("a", "late"));
        var holder = LateRegistration1201.registerData(registry, key, () -> registry.register(key, "x", RegistrationInfo.BUILT_IN));
        assertSame(holder, registry.getHolderOrThrow(key));
        assertTrue(registry.frozen);
        assertFalse(holder.is(TagKey.create(registry.key(), ResourceLocation.fromNamespaceAndPath("a", "t"))));
        assertSame(holder, LateRegistration1201.registerData(registry, key, () -> null));
    }
}
