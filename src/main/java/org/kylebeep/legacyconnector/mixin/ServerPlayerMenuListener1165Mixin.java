package org.kylebeep.legacyconnector.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_16_5.migrate.MenuPlayers1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The player is a menu listener, as up to 1.16.5, and joins the menus of mods of that time ({@link MenuPlayers1165}). */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMenuListener1165Mixin implements ContainerListener {
    @Inject(method = "initMenu", at = @At("TAIL"))
    private void legacyconnector$listen(AbstractContainerMenu menu, CallbackInfo ci) {
        MenuPlayers1165.opened((ServerPlayer) (Object) this, menu);
    }

    /** The game's own call: the menu's synchronizer sends the change. A mod's call goes to {@link MenuPlayers1165#slotChanged}. */
    @Override
    public void slotChanged(AbstractContainerMenu menu, int slot, ItemStack stack) {}

    /** As {@link #slotChanged}. */
    @Override
    public void dataChanged(AbstractContainerMenu menu, int id, int value) {}
}
