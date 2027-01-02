package org.kylebeep.legacyconnector.api.internal;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.lang.reflect.Proxy;
import org.junit.jupiter.api.Test;

class MissingSidedSlotTest {
    private static Object sided(Class<?> type, int size, int... slots) {
        return Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type},
                (p, m, a) -> m.getReturnType() == int.class ? size : m.getReturnType() == int[].class ? slots : null);
    }

    @Test
    void aSideThatNamesASlotTheInventoryLacksIsTheModsOwn() {
        for (Class<?> type : new Class<?>[] {legacyconnector.v1_12_2.net.minecraft.inventory.ISidedInventory.class,
                legacyconnector.v1_7_10.net.minecraft.inventory.ISidedInventory.class}) {
            assertNotNull(BuiltinAdapters.missingSidedSlot(sided(type, 5, 0, 2, 3, 4, 5)));
            assertNull(BuiltinAdapters.missingSidedSlot(sided(type, 5, 0, 2, 3, 4)));
        }
        assertNull(BuiltinAdapters.missingSidedSlot(null));
    }
}
