package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import org.kylebeep.legacyconnector.v1_20_1.migrate.CompatBufferBuilder;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.19.2's private {@code ItemRenderer.fillRect(builder, x, y, width, height, r, g, b, a)} on {@code GuiGraphics}: 1.20 moved the item decorations
 * there, and a mixin that took {@code ItemRenderer} to draw its own bar or cooldown over a slot moves with them, its {@code @Shadow} of the helper
 * included ({@code E} row of {@code forward/1.20.1/mixin-targets.tsv}). The quad is drawn under this graphics' pose on the overlay layer, as
 * 1.21.1 draws its own bar and cooldown.
 */
@Mixin(value = GuiGraphics.class, priority = 100)
public abstract class GuiGraphicsFillRectLegacy1192Mixin {
    private void fillRect(CompatBufferBuilder builder, int x, int y, int width, int height, int red, int green, int blue, int alpha) {
        int argb = (alpha & 0xFF) << 24 | (red & 0xFF) << 16 | (green & 0xFF) << 8 | blue & 0xFF;
        ((GuiGraphics) (Object) this).fill(RenderType.guiOverlay(), x, y, x + width, y + height, argb);
    }
}
