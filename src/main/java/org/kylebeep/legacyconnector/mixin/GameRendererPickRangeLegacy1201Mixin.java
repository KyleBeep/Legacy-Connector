package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyPickRange;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The crosshair's block and entity reach follow what the hooks on the put-back {@code getPickRange} answer ({@link LegacyPickRange}). */
@Mixin(GameRenderer.class)
public abstract class GameRendererPickRangeLegacy1201Mixin {
    @ModifyExpressionValue(method = "pick(F)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;blockInteractionRange()D"), require = 0)
    private double legacyconnector$blockReach(double range) {
        return legacyconnector$asked(range);
    }

    @ModifyExpressionValue(method = "pick(F)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;entityInteractionRange()D"), require = 0)
    private double legacyconnector$entityReach(double range) {
        return legacyconnector$asked(range);
    }

    private static double legacyconnector$asked(double range) {
        Minecraft game = Minecraft.getInstance();
        LocalPlayer player = game.player;
        if (player == null || !(game.gameMode instanceof LegacyPickRange mode)) return range;
        return LegacyPickRange.reach(range, mode.legacyconnector$pickRange(), (float) player.blockInteractionRange());
    }
}
