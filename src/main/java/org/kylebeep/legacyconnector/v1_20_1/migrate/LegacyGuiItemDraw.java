package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** What the item renderer answers to for the put-back {@code tryRenderGuiItem} (ItemRendererTryGuiItemLegacy1192Mixin). */
public interface LegacyGuiItemDraw {
    /** Runs {@code draw}, 1.21.1's drawing of the item, inside 1.19.2's {@code tryRenderGuiItem(entity, stack, x, y, seed)}. */
    void legacyconnector$guiItem(LivingEntity entity, ItemStack stack, int x, int y, int seed, Runnable draw);
}
