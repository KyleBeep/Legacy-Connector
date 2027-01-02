package org.kylebeep.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.mixin.ServerPlayerMenuListener1165Mixin;

class MenuPlayers1165Test {
    @Test
    void playersListenedUpTo1165() {
        for (String v : List.of("1.13.2", "1.14.4", "1.15.2", "1.16.5", "1.16.4")) assertTrue(MenuPlayers1165.playersListened(v), v);
        for (String v : List.of("", "1.17.1", "1.18.2", "1.20.1", "1.12.2", "1.7.10", "1.6.4")) assertFalse(MenuPlayers1165.playersListened(v), v);
    }

    @Test
    void aModsOwnListenerHearsTheCallItself() {
        List<String> heard = new ArrayList<>();
        ContainerListener own = new ContainerListener() {
            @Override
            public void slotChanged(AbstractContainerMenu menu, int slot, ItemStack stack) {
                heard.add("slot " + slot);
            }

            @Override
            public void dataChanged(AbstractContainerMenu menu, int id, int value) {
                heard.add("data " + id + "=" + value);
            }
        };
        MenuPlayers1165.slotChanged(own, null, 3, null);
        MenuPlayers1165.setContainerData(own, null, 1, 70000);
        assertEquals(List.of("slot 3", "data 1=70000"), heard);
    }

    @Test
    void thePlayerIsAListener() {
        assertTrue(ContainerListener.class.isAssignableFrom(ServerPlayerMenuListener1165Mixin.class)); // the interface goes to ServerPlayer with the mixin
    }
}
