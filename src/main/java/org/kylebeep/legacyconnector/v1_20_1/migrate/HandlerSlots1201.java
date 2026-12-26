package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import org.kylebeep.legacyconnector.util.LegacyCallers;

/**
 * Up to Forge 47 a {@code SlotItemHandler} found out how much of a stack fits by a simulated {@code insertItem}, so a handler that turns a stack down there
 * and nowhere else (it does not override {@code isItemValid}) kept it out of its slots by hand as well. NeoForge asks {@code isItemValid} and
 * {@code getSlotLimit} only: the player could put any item into such a slot, and the machine then failed on it. Handlers of translated mods are asked the
 * old way again ({@code SlotItemHandlerLimitLegacy1201Mixin}).
 */
public final class HandlerSlots1201 {
    private static final ClassValue<Boolean> LEGACY = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> handler) {
            for (Class<?> c = handler; c != null && c != Object.class; c = c.getSuperclass()) if (LegacyCallers.fromTranslatedJar(c)) return true;
            return false;
        }
    };

    private HandlerSlots1201() {}

    /** Whether the handler, or a class it extends, is a translated mod's. */
    public static boolean asked(IItemHandler handler) {
        return handler != null && LEGACY.get(handler.getClass());
    }

    /** Forge 47's {@code SlotItemHandler.getMaxStackSize(ItemStack)}; an empty slot is not emptied first, which would only tell the handler of a change. */
    public static int limit(IItemHandler handler, int slot, ItemStack stack) {
        int most = stack.getMaxStackSize();
        ItemStack all = stack.copyWithCount(most), there = handler.getStackInSlot(slot);
        if (there.isEmpty()) return most - handler.insertItem(slot, all, true).getCount();
        if (!(handler instanceof IItemHandlerModifiable modifiable)) return there.getCount() + most - handler.insertItem(slot, all, true).getCount();
        modifiable.setStackInSlot(slot, ItemStack.EMPTY);
        try {
            return most - modifiable.insertItem(slot, all, true).getCount();
        } finally {
            modifiable.setStackInSlot(slot, there);
        }
    }

    /**
     * Whether an empty slot takes nothing of the stack. The slot says so in {@code mayPlace} too: 1.21 moves a shift-clicked stack by the slot's limit for the
     * stack and calls it moved even when that is 0, and the menu then tries again without an end.
     */
    public static boolean refuses(IItemHandler handler, int slot, ItemStack stack) {
        return handler.getStackInSlot(slot).isEmpty() && limit(handler, slot, stack) <= 0;
    }
}
