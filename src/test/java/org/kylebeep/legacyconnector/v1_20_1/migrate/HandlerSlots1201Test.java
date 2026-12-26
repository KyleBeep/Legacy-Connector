package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class HandlerSlots1201Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** Turns down everything but paper as it is inserted, and says nothing in isItemValid. */
    private static final class PaperOnly extends ItemStackHandler {
        final List<Integer> changed = new ArrayList<>();

        PaperOnly() {
            super(2);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack.is(Items.PAPER) ? super.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        protected void onContentsChanged(int slot) {
            changed.add(slot);
        }
    }

    @Test
    void whatInsertItemTurnsDownDoesNotFitTheSlot() {
        PaperOnly handler = new PaperOnly();
        ItemStack stone = new ItemStack(Items.COBBLESTONE, 16), paper = new ItemStack(Items.PAPER, 16);
        assertTrue(handler.isItemValid(0, stone), "the defect: the only question NeoForge's slot asks");
        assertEquals(0, HandlerSlots1201.limit(handler, 0, stone));
        assertTrue(HandlerSlots1201.refuses(handler, 0, stone));
        assertEquals(64, HandlerSlots1201.limit(handler, 0, paper));
        assertFalse(HandlerSlots1201.refuses(handler, 0, paper));
        assertEquals(List.of(), handler.changed, "asking about an empty slot changes nothing");
        assertEquals(16, stone.getCount());
    }

    @Test
    void aFilledSlotKeepsItsStack() {
        PaperOnly handler = new PaperOnly();
        handler.setStackInSlot(1, new ItemStack(Items.PAPER, 64));
        assertEquals(64, HandlerSlots1201.limit(handler, 1, new ItemStack(Items.PAPER)));
        assertFalse(HandlerSlots1201.refuses(handler, 1, new ItemStack(Items.PAPER)));
        assertEquals(64, handler.getStackInSlot(1).getCount());
    }

    @Test
    void onlyTranslatedHandlersAreAsked() {
        assertFalse(HandlerSlots1201.asked(new ItemStackHandler(1)));
        assertFalse(HandlerSlots1201.asked(null));
    }
}
