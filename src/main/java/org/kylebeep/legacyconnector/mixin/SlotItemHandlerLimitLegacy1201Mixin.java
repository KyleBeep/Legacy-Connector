package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.kylebeep.legacyconnector.v1_20_1.migrate.HandlerSlots1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The slot of a translated mod's item handler asks the handler by a simulated insert, as Forge's did ({@link HandlerSlots1201}). */
@Mixin(value = SlotItemHandler.class, remap = false)
public abstract class SlotItemHandlerLimitLegacy1201Mixin {
    @Shadow
    protected int index;

    @Shadow
    public abstract IItemHandler getItemHandler();

    @Shadow
    public abstract boolean mayPlace(ItemStack stack);

    @Inject(method = "mayPlace", at = @At("RETURN"), cancellable = true)
    private void legacyconnector$refused(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue()) return;
        IItemHandler handler = getItemHandler();
        if (HandlerSlots1201.asked(handler) && HandlerSlots1201.refuses(handler, index, stack)) cir.setReturnValue(false);
    }

    @Inject(method = "getMaxStackSize(Lnet/minecraft/world/item/ItemStack;)I", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$limit(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        IItemHandler handler = getItemHandler();
        if (!HandlerSlots1201.asked(handler)) return;
        int limit = HandlerSlots1201.limit(handler, index, stack);
        // a mod's own slot that wants the stack all the same: 0 would make a shift-click into it endless
        if (limit > 0 || !mayPlace(stack)) cir.setReturnValue(limit);
    }
}
