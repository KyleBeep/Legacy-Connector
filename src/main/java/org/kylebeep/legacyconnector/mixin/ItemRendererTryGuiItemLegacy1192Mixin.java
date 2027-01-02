package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyGuiItemDraw;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * 1.19.2's {@code ItemRenderer.tryRenderGuiItem}, through which the GUI drew every item of a slot: put back ({@code E} rows of
 * {@code forward/1.20.1/mixin-targets.tsv}) around 1.21.1's drawing in {@code GuiGraphics}, so that a hook before, after or instead of it applies.
 */
@Mixin(value = ItemRenderer.class, priority = 100)
public abstract class ItemRendererTryGuiItemLegacy1192Mixin implements LegacyGuiItemDraw {
    @Unique
    private Runnable legacyconnector$guiDraw;

    private void tryRenderGuiItem(LivingEntity entity, ItemStack stack, int x, int y, int seed) {
        tryRenderGuiItem(entity, stack, x, y, seed, 0);
    }

    private void tryRenderGuiItem(LivingEntity entity, ItemStack stack, int x, int y, int seed, int z) {
        Runnable draw = legacyconnector$guiDraw;
        if (draw != null && !stack.isEmpty()) draw.run();
    }

    @Override
    public void legacyconnector$guiItem(LivingEntity entity, ItemStack stack, int x, int y, int seed, Runnable draw) {
        Runnable outer = legacyconnector$guiDraw;
        legacyconnector$guiDraw = draw;
        try {
            tryRenderGuiItem(entity, stack, x, y, seed);
        } finally {
            legacyconnector$guiDraw = outer;
        }
    }
}
