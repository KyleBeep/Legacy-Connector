package org.kylebeep.legacyconnector.v1_16_5.migrate;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.util.LegacyCallers;

/**
 * Up to 1.16.5 the player who opened a menu was one of its listeners: {@code ServerPlayer} was a {@code ContainerListener} and the game added it with
 * {@code addSlotListener(player)}. Mods send what their screens show to the players among the listeners (a tank's fluid, an energy bar, or every slot when
 * they do not call the game's {@code broadcastChanges} at all). 1.17 keeps the players out of that list and syncs through the menu's synchronizer, so such a
 * screen showed what the client had made up itself and never changed. The player is a listener again of menus of mods of that time
 * ({@code ServerPlayerMenuListener1165Mixin}); what the game tells it is dropped there, because the synchronizer sends it, and what a mod tells it is sent here.
 */
public final class MenuPlayers1165 {
    private static final ClassValue<Boolean> LISTENS = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> menu) {
            for (Class<?> c = menu; c != null && c != AbstractContainerMenu.class; c = c.getSuperclass())
                if (playersListened(LegacyCallers.sourceVersion(c))) return true;
            return false;
        }
    };

    private MenuPlayers1165() {}

    /** Whether a mod for this Minecraft version found the players among a menu's listeners, of those that run in place (1.13.2 to 1.16.5). */
    static boolean playersListened(String version) {
        return version.matches("1\\.1[3-6](\\..*)?");
    }

    /** The game gave the menu its listener and its synchronizer: the player joins, as in 1.16.5. */
    public static void opened(ServerPlayer player, AbstractContainerMenu menu) {
        if (!LISTENS.get(menu.getClass()) || !((Object) player instanceof ContainerListener listener)) return;
        boolean before = JOINING.get();
        JOINING.set(true);
        try {
            menu.addSlotListener(listener);
        } finally {
            JOINING.set(before);
        }
    }

    /** Whether the layer itself is adding the player to a menu's listeners (any other such call is a mod opening its menu by hand). */
    public static boolean joining() {
        return JOINING.get();
    }

    private static final ThreadLocal<Boolean> JOINING = ThreadLocal.withInitial(() -> false);

    /** A mod's {@code listener.slotChanged(menu, slot, stack)} (Forge 36: {@code sendSlotContents}). */
    public static void slotChanged(ContainerListener listener, AbstractContainerMenu menu, int slot, ItemStack stack) {
        if (listener instanceof ServerPlayer player) Level1165.slotChanged(player, menu, slot, stack);
        else listener.slotChanged(menu, slot, stack);
    }

    /** A mod's {@code listener.setContainerData(menu, id, value)} (Forge 36: {@code sendWindowProperty}). */
    public static void setContainerData(ContainerListener listener, AbstractContainerMenu menu, int id, int value) {
        if (listener instanceof ServerPlayer player) Level1165.setContainerData(player, menu, id, value);
        else listener.dataChanged(menu, id, value);
    }
}
