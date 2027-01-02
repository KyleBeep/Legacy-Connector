package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.core.registries.Registries;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyEnchantments;

/** Where a registration under a 1.20.1 registry key or name goes: register events, deferred registers and holders all ask these two. */
class RegistrationKeys1201Test {
    @Test
    void enchantmentsGoToTheLegacyRegistryByKeyAndByName() {
        assertEquals(LegacyEnchantments.KEY, ForgeApiTail1201.registrationKey(Registries.ENCHANTMENT));
        assertEquals(LegacyEnchantments.KEY.location(), ForgeApiTail1201.hostRegistryName(Registries.ENCHANTMENT.location()));
        assertEquals(Registries.PAINTING_VARIANT, ForgeApiTail1201.registrationKey(Registries.PAINTING_VARIANT));
        assertEquals(Registries.BANNER_PATTERN.location(), ForgeApiTail1201.hostRegistryName(Registries.BANNER_PATTERN.location()));
    }
}
