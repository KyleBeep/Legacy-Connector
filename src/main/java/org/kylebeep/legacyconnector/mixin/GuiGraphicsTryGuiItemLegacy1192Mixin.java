package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyGuiItemDraw;
import org.spongepowered.asm.mixin.Mixin;

/** The GUI's item drawing goes through the put-back {@code tryRenderGuiItem} (ItemRendererTryGuiItemLegacy1192Mixin). */
@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsTryGuiItemLegacy1192Mixin {
    @WrapMethod(method = "renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;IIII)V",
            require = 0)
    private void legacyconnector$legacyGuiItem(LivingEntity entity, Level level, ItemStack stack, int x, int y, int seed, int offset,
            Operation<Void> original) {
        if (Minecraft.getInstance().getItemRenderer() instanceof LegacyGuiItemDraw renderer) {
            renderer.legacyconnector$guiItem(entity, stack, x, y, seed, () -> original.call(entity, level, stack, x, y, seed, offset));
        } else {
            original.call(entity, level, stack, x, y, seed, offset);
        }
    }
}
