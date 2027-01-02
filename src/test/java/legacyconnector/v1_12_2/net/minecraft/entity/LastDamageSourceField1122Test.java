package legacyconnector.v1_12_2.net.minecraft.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** Mods read and write the last damage of a living entity by reflection, under 1.12.2's field names. */
class LastDamageSourceField1122Test {
    @Test
    void theFieldsHaveTheGamesNames() {
        var names = Arrays.stream(EntityLivingBase.class.getDeclaredFields()).map(java.lang.reflect.Field::getName).toList();
        assertEquals(true, names.contains("lastDamageSource"));
        assertEquals(true, names.contains("lastDamageStamp"));
    }
}
